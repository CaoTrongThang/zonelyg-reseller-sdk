package com.zonelyg.reseller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MarketResource {
    private final ZonelyGHttpClient http;

    MarketResource(ZonelyGHttpClient http) {
        this.http = http;
    }

    public Models.DeliverMarketOrderResult deliverOrder(String orderId, List<String> deliveredSecrets, String message) {
        String encoded = URLEncoder.encode(orderId.trim(), StandardCharsets.UTF_8);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("delivered_secrets", deliveredSecrets);
        if (message != null) {
            body.put("message", message);
        }
        return new Models.DeliverMarketOrderResult(
                http.request("POST", "/market/orders/" + encoded + "/deliver", null, body, null, Boolean.FALSE)
        );
    }
}
