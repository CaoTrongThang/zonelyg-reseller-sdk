package com.zonelyg.reseller;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

/**
 * Standalone helpers for verifying and parsing ZonelyG webhook deliveries.
 * No API key or ZonelyGClient instance is needed to verify incoming webhooks.
 */
public final class Webhooks {
    private Webhooks() {}

    /** Computes the `X-Webhook-Signature` value (`sha256=<hex>`) for a raw UTF-8 body. */
    public static String computeSignature(String rawBody, String secret) {
        return computeSignature(rawBody.getBytes(StandardCharsets.UTF_8), secret);
    }

    /** Computes the `X-Webhook-Signature` value (`sha256=<hex>`) for raw payload bytes. */
    public static String computeSignature(byte[] rawBody, String secret) {
        return "sha256=" + hmacSha256Hex(rawBody, secret);
    }

    /**
     * Verifies a ZonelyG `X-Webhook-Signature` header using constant-time HMAC-SHA256.
     * Always pass the exact raw request body string or bytes (do not re-serialize JSON).
     */
    public static boolean verifySignature(String rawBody, String signatureHeader, String secret) {
        if (rawBody == null) return false;
        return verifySignature(rawBody.getBytes(StandardCharsets.UTF_8), signatureHeader, secret);
    }

    /** Verifies a ZonelyG `X-Webhook-Signature` header against raw request body bytes. */
    public static boolean verifySignature(byte[] rawBody, String signatureHeader, String secret) {
        if (rawBody == null || signatureHeader == null || secret == null || secret.isEmpty()) {
            return false;
        }
        String provided = signatureHeader.trim();
        if (provided.toLowerCase().startsWith("sha256=")) {
            provided = provided.substring(7).trim();
        }
        provided = provided.toLowerCase();
        String expected = hmacSha256Hex(rawBody, secret);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Verifies the signature and parses the JSON webhook event.
     * Throws {@link ZonelyGWebhookSignatureException} if the signature is invalid or JSON is malformed.
     */
    public static Models.WebhookEvent parseEvent(String rawBody, String signatureHeader, String secret) {
        if (!verifySignature(rawBody, signatureHeader, secret)) {
            throw new ZonelyGWebhookSignatureException("Invalid ZonelyG webhook signature");
        }
        try {
            Map<String, Object> parsed = ZonelyGJson.parseObject(rawBody);
            String event = ZonelyGJson.asString(parsed, "event");
            if (event == null || event.isEmpty()) {
                throw new ZonelyGWebhookSignatureException("Webhook payload is missing an \"event\" field");
            }
            return new Models.WebhookEvent(
                    event,
                    ZonelyGJson.asString(parsed, "event_id"),
                    ZonelyGJson.asString(parsed, "timestamp"),
                    ZonelyGJson.asMap(parsed.get("data")),
                    parsed
            );
        } catch (ZonelyGWebhookSignatureException e) {
            throw e;
        } catch (Exception e) {
            throw new ZonelyGWebhookSignatureException("Webhook body is not valid JSON", e);
        }
    }

    private static String hmacSha256Hex(byte[] rawBody, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(rawBody);
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(Character.forDigit((b >>> 4) & 0x0f, 16));
                hex.append(Character.forDigit(b & 0x0f, 16));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new ZonelyGException("Failed to compute HMAC-SHA256 signature", e);
        }
    }
}
