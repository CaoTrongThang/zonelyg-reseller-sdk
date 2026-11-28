package com.zonelyg.reseller;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/** Internal HTTP transport with envelope unwrapping, rate-limit tracking, and safe retries. */
final class ZonelyGHttpClient {
    static final String SDK_VERSION = "1.0.0";
    private static final long MAX_RETRY_DELAY_MS = 30_000L;

    private final String apiKey;
    private final String baseUrl;
    private final Duration timeout;
    private final int maxRetries;
    private final HttpClient httpClient;
    private final String userAgent;

    private volatile Models.RateLimitInfo lastRateLimit;

    ZonelyGHttpClient(ZonelyGClientOptions options) {
        this.apiKey = options.getApiKey();
        this.baseUrl = options.getBaseUrl();
        this.timeout = options.getTimeout();
        this.maxRetries = options.getMaxRetries();
        this.httpClient = options.getHttpClient() != null
                ? options.getHttpClient()
                : HttpClient.newBuilder().connectTimeout(timeout).build();
        this.userAgent = options.getUserAgent() != null && !options.getUserAgent().isEmpty()
                ? "zonelyg-reseller-sdk-java/" + SDK_VERSION + " " + options.getUserAgent()
                : "zonelyg-reseller-sdk-java/" + SDK_VERSION;
    }

    Models.RateLimitInfo getLastRateLimit() {
        return lastRateLimit;
    }

    Map<String, Object> request(
            String method,
            String path,
            Map<String, String> query,
            Object body,
            String idempotencyKey,
            Boolean retrySafeOverride
    ) {
        String cleanPath = path.startsWith("/") ? path : "/" + path;
        StringBuilder url = new StringBuilder(baseUrl).append(cleanPath);

        if (query != null && !query.isEmpty()) {
            boolean first = true;
            for (Map.Entry<String, String> entry : query.entrySet()) {
                if (entry.getValue() == null || entry.getValue().isEmpty()) continue;
                url.append(first ? '?' : '&');
                first = false;
                url.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
                url.append('=');
                url.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            }
        }

        String serializedBody = body != null ? ZonelyGJson.stringify(body) : null;
        boolean canRetry = retrySafeOverride != null
                ? retrySafeOverride
                : ("GET".equals(method) || "PUT".equals(method) || (idempotencyKey != null && !idempotencyKey.isEmpty()));

        for (int attempt = 0; ; attempt++) {
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(url.toString()))
                    .timeout(timeout)
                    .header("X-API-Key", apiKey)
                    .header("Accept", "application/json")
                    .header("User-Agent", userAgent);

            if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
                reqBuilder.header("Idempotency-Key", idempotencyKey);
            }
            if (serializedBody != null) {
                reqBuilder.header("Content-Type", "application/json");
            }

            HttpRequest.BodyPublisher publisher = serializedBody != null
                    ? HttpRequest.BodyPublishers.ofString(serializedBody, StandardCharsets.UTF_8)
                    : HttpRequest.BodyPublishers.noBody();
            reqBuilder.method(method, publisher);

            HttpResponse<String> response;
            try {
                response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            } catch (HttpTimeoutException e) {
                if (canRetry && attempt < maxRetries) {
                    sleepQuietly(computeRetryDelayMs(attempt, null));
                    continue;
                }
                throw new ZonelyGTimeoutException("Request " + method + " " + cleanPath + " timed out", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ZonelyGException("Request interrupted during " + method + " " + cleanPath, e);
            } catch (IOException e) {
                if (canRetry && attempt < maxRetries) {
                    sleepQuietly(computeRetryDelayMs(attempt, null));
                    continue;
                }
                throw new ZonelyGException("Network error during " + method + " " + cleanPath + ": " + e.getMessage(), e);
            }

            int status = response.statusCode();
            Models.RateLimitInfo rateLimit = extractRateLimit(response.headers());
            this.lastRateLimit = rateLimit;

            String rawText = response.body() != null ? response.body() : "";
            Map<String, Object> envelope = null;
            if (!rawText.isEmpty()) {
                try {
                    envelope = ZonelyGJson.parseObject(rawText);
                } catch (Exception ignored) {
                    envelope = null;
                }
            }

            if (status >= 200 && status < 300
                    && envelope != null
                    && Boolean.TRUE.equals(envelope.get("ok"))
                    && envelope.containsKey("data")) {
                return ZonelyGJson.asMap(envelope.get("data"));
            }

            Map<String, Object> errObj = envelope != null ? ZonelyGJson.asMap(envelope.get("error")) : Map.of();
            String code = ZonelyGJson.asString(errObj, "code");
            if (code == null || code.isEmpty()) {
                code = envelope != null ? "api_error" : "invalid_json";
            }
            String message = ZonelyGJson.asString(errObj, "message");
            if (message == null || message.isEmpty()) {
                message = rawText.isEmpty()
                        ? "HTTP " + status
                        : "HTTP " + status + ": " + rawText.substring(0, Math.min(200, rawText.length()));
            }
            boolean retryable = errObj.get("retryable") instanceof Boolean
                    ? (Boolean) errObj.get("retryable")
                    : (status == 429 || status >= 500);

            if (canRetry && retryable && attempt < maxRetries) {
                sleepQuietly(computeRetryDelayMs(attempt, rateLimit.getRetryAfterSec()));
                continue;
            }

            throw new ZonelyGApiException(code, message, status, retryable, rateLimit);
        }
    }

    private static Models.RateLimitInfo extractRateLimit(HttpHeaders headers) {
        return new Models.RateLimitInfo(
                parseIntHeader(headers, "x-ratelimit-limit"),
                parseIntHeader(headers, "x-ratelimit-remaining"),
                parseIntHeader(headers, "x-ratelimit-reset"),
                parseIntHeader(headers, "retry-after")
        );
    }

    private static Integer parseIntHeader(HttpHeaders headers, String name) {
        Optional<String> val = headers.firstValue(name);
        if (val.isEmpty()) return null;
        try {
            return Integer.parseInt(val.get().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static long computeRetryDelayMs(int attempt, Integer retryAfterSec) {
        if (retryAfterSec != null && retryAfterSec > 0) {
            return Math.min(retryAfterSec * 1000L, MAX_RETRY_DELAY_MS);
        }
        long base = 500L << Math.min(attempt, 10);
        long jitter = ThreadLocalRandom.current().nextLong(0, 150);
        return Math.min(base + jitter, MAX_RETRY_DELAY_MS);
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ZonelyGException("Retry sleep interrupted", e);
        }
    }
}
