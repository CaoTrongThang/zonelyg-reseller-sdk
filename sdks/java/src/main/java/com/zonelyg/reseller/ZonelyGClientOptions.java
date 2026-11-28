package com.zonelyg.reseller;

import java.net.http.HttpClient;
import java.time.Duration;

/** Configuration options for {@link ZonelyGClient}. */
public final class ZonelyGClientOptions {
    public static final String DEFAULT_BASE_URL = "https://zonelyg.com/api/reseller/v1";

    private final String apiKey;
    private final String baseUrl;
    private final Duration timeout;
    private final int maxRetries;
    private final HttpClient httpClient;
    private final String userAgent;

    private ZonelyGClientOptions(Builder b) {
        this.apiKey = b.apiKey;
        this.baseUrl = b.baseUrl;
        this.timeout = b.timeout;
        this.maxRetries = b.maxRetries;
        this.httpClient = b.httpClient;
        this.userAgent = b.userAgent;
    }

    public static Builder builder(String apiKey) {
        return new Builder(apiKey);
    }

    public String getApiKey() { return apiKey; }
    public String getBaseUrl() { return baseUrl; }
    public Duration getTimeout() { return timeout; }
    public int getMaxRetries() { return maxRetries; }
    public HttpClient getHttpClient() { return httpClient; }
    public String getUserAgent() { return userAgent; }

    public static final class Builder {
        private final String apiKey;
        private String baseUrl = DEFAULT_BASE_URL;
        private Duration timeout = Duration.ofSeconds(30);
        private int maxRetries = 2;
        private HttpClient httpClient;
        private String userAgent;

        private Builder(String apiKey) {
            if (apiKey == null || apiKey.trim().isEmpty()) {
                throw new ZonelyGException("apiKey is required to initialize ZonelyGClient");
            }
            this.apiKey = apiKey.trim();
        }

        public Builder baseUrl(String baseUrl) {
            if (baseUrl != null && !baseUrl.trim().isEmpty()) {
                this.baseUrl = baseUrl.trim().replaceAll("/+$", "");
            }
            return this;
        }

        public Builder timeout(Duration timeout) {
            if (timeout != null && !timeout.isNegative() && !timeout.isZero()) {
                this.timeout = timeout;
            }
            return this;
        }

        public Builder maxRetries(int maxRetries) {
            this.maxRetries = Math.max(0, maxRetries);
            return this;
        }

        public Builder httpClient(HttpClient httpClient) {
            this.httpClient = httpClient;
            return this;
        }

        public Builder userAgent(String userAgent) {
            this.userAgent = userAgent;
            return this;
        }

        public ZonelyGClientOptions build() {
            return new ZonelyGClientOptions(this);
        }
    }
}
