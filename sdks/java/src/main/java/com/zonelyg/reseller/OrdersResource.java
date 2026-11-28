package com.zonelyg.reseller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class OrdersResource {
    private static final Set<String> TERMINAL_STATUSES = Set.of("completed", "failed", "refunded", "cancelled");

    private final ZonelyGHttpClient http;

    OrdersResource(ZonelyGHttpClient http) {
        this.http = http;
    }

    /**
     * Place a gift card, direct top-up, or Steam Gift order.
     * Automatically generates a UUID {@code Idempotency-Key} if omitted and reuses it across retries.
     */
    public Models.CreateOrderResult create(Models.CreateOrderRequest request) {
        String idem = (request.getIdempotencyKey() != null && !request.getIdempotencyKey().trim().isEmpty())
                ? request.getIdempotencyKey().trim()
                : UUID.randomUUID().toString();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sku", request.getSku());
        if (request.getQuantity() != null) {
            body.put("quantity", request.getQuantity());
        }
        if (request.getExternalOrderId() != null && !request.getExternalOrderId().isEmpty()) {
            body.put("external_order_id", request.getExternalOrderId());
        }
        if (!request.getFields().isEmpty()) {
            body.put("fields", request.getFields());
        }

        Map<String, Object> data = http.request("POST", "/orders", null, body, idem, Boolean.TRUE);
        return new Models.CreateOrderResult(data);
    }

    public Models.PageResult<Models.ResellerOrder> list() {
        return list(null, null, null, null, null, null);
    }

    public Models.PageResult<Models.ResellerOrder> list(
            Integer page,
            Integer limit,
            String externalOrderId,
            String search,
            String status,
            String source
    ) {
        Map<String, String> query = new LinkedHashMap<>();
        if (page != null) query.put("page", String.valueOf(page));
        if (limit != null) query.put("limit", String.valueOf(limit));
        if (externalOrderId != null) query.put("external_order_id", externalOrderId);
        if (search != null) query.put("search", search);
        if (status != null) query.put("status", status);
        if (source != null) query.put("source", source);

        Map<String, Object> data = http.request("GET", "/orders", query, null, null, null);
        List<Models.ResellerOrder> items = new ArrayList<>();
        for (Object item : ZonelyGJson.asList(data.get("items"))) {
            items.add(new Models.ResellerOrder(ZonelyGJson.asMap(item)));
        }
        return new Models.PageResult<>(
                items,
                ZonelyGJson.asInt(data, "page", 1),
                ZonelyGJson.asInt(data, "limit", 20),
                ZonelyGJson.asInt(data, "total", items.size()),
                ZonelyGJson.asInt(data, "total_pages", 1)
        );
    }

    public Models.ResellerOrder get(String orderId) {
        String encoded = URLEncoder.encode(orderId.trim(), StandardCharsets.UTF_8);
        Map<String, Object> data = http.request("GET", "/orders/" + encoded, null, null, null, null);
        return new Models.ResellerOrder(ZonelyGJson.asMap(data.get("order")));
    }

    /** Look up an order by your own {@code external_order_id}, or {@code null} if not found. */
    public Models.ResellerOrder findByExternalId(String externalOrderId) {
        Models.PageResult<Models.ResellerOrder> page = list(1, 1, externalOrderId, null, null, null);
        return page.getItems().isEmpty() ? null : page.getItems().get(0);
    }

    /** Poll {@link #get(String)} until the order reaches a final status. */
    public Models.ResellerOrder waitForCompletion(String orderId, Duration pollInterval, Duration timeout) {
        long intervalMs = Math.max(250L, pollInterval != null ? pollInterval.toMillis() : 2_000L);
        long timeoutMs = Math.max(1_000L, timeout != null ? timeout.toMillis() : 120_000L);
        long deadline = System.currentTimeMillis() + timeoutMs;

        while (true) {
            Models.ResellerOrder order = get(orderId);
            String status = order.getStatus() != null ? order.getStatus().toLowerCase() : "";
            if (TERMINAL_STATUSES.contains(status)) {
                return order;
            }
            long remaining = deadline - System.currentTimeMillis();
            if (remaining <= 0) {
                throw new ZonelyGTimeoutException(
                        "Order \"" + orderId + "\" did not finish within " + timeoutMs + "ms (last status: " + status + ")"
                );
            }
            try {
                Thread.sleep(Math.min(intervalMs, remaining));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ZonelyGException("Interrupted while waiting for order " + orderId, e);
            }
        }
    }
}
