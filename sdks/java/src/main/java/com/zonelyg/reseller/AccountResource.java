package com.zonelyg.reseller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class AccountResource {
    private final ZonelyGHttpClient http;

    AccountResource(ZonelyGHttpClient http) {
        this.http = http;
    }

    /** Get your account profile, wallet balance, active tier, stats, and plans. */
    public Models.AccountProfile get() {
        return new Models.AccountProfile(http.request("GET", "/me", null, null, null, null));
    }

    /** Subscribe to or extend a paid reseller plan (`bronze`, `gold`, or `platinum`). */
    public Models.SubscribeResult subscribe(String tier) {
        return subscribe(tier, null);
    }

    /** Subscribe to or extend a paid reseller plan with an explicit idempotency key. */
    public Models.SubscribeResult subscribe(String tier, String idempotencyKey) {
        String idem = (idempotencyKey != null && !idempotencyKey.trim().isEmpty())
                ? idempotencyKey.trim()
                : "sub-" + tier + "-" + UUID.randomUUID();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("action", "subscribe");
        body.put("tier", tier);
        return new Models.SubscribeResult(http.request("POST", "/me", null, body, idem, Boolean.TRUE));
    }

    /** Generate a new reseller API key (immediately invalidates the previous key). */
    public Models.RotateApiKeyResult rotateApiKey() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("action", "generate_key");
        return new Models.RotateApiKeyResult(http.request("POST", "/me", null, body, null, Boolean.FALSE));
    }
}
