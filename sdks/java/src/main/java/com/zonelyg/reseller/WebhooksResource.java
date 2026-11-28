package com.zonelyg.reseller;

import java.util.LinkedHashMap;
import java.util.Map;

public final class WebhooksResource {
    private final ZonelyGHttpClient http;

    WebhooksResource(ZonelyGHttpClient http) {
        this.http = http;
    }

    public Models.WebhookConfig get() {
        return new Models.WebhookConfig(http.request("GET", "/webhooks", null, null, null, null));
    }

    public Models.UpdateWebhookResult update(String url, boolean enabled) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("url", url);
        body.put("enabled", enabled);
        return new Models.UpdateWebhookResult(http.request("PUT", "/webhooks", null, body, null, null));
    }

    public Models.WebhookTestResult sendTest() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("action", "test");
        return new Models.WebhookTestResult(http.request("POST", "/webhooks", null, body, null, Boolean.FALSE));
    }

    public Models.RotateWebhookSecretResult rotateSecret() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("action", "rotate_secret");
        return new Models.RotateWebhookSecretResult(http.request("POST", "/webhooks", null, body, null, Boolean.FALSE));
    }
}
