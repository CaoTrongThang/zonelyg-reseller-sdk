package com.zonelyg.reseller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ServicesResource {
    private final ZonelyGHttpClient http;

    ServicesResource(ZonelyGHttpClient http) {
        this.http = http;
    }

    public Models.PageResult<Models.ResellerService> list() {
        return list(null, null, null, null, null);
    }

    public Models.PageResult<Models.ResellerService> list(
            Integer page,
            Integer limit,
            String type,
            String search,
            String locale
    ) {
        Map<String, String> query = new LinkedHashMap<>();
        if (page != null) query.put("page", String.valueOf(page));
        if (limit != null) query.put("limit", String.valueOf(limit));
        if (type != null) query.put("type", type);
        if (search != null) query.put("search", search);
        if (locale != null) query.put("locale", locale);

        Map<String, Object> data = http.request("GET", "/services", query, null, null, null);
        List<Models.ResellerService> items = new ArrayList<>();
        for (Object item : ZonelyGJson.asList(data.get("items"))) {
            items.add(new Models.ResellerService(ZonelyGJson.asMap(item)));
        }
        return new Models.PageResult<>(
                items,
                ZonelyGJson.asInt(data, "page", 1),
                ZonelyGJson.asInt(data, "limit", 20),
                ZonelyGJson.asInt(data, "total", items.size()),
                ZonelyGJson.asInt(data, "total_pages", 1)
        );
    }

    public Models.ServiceDetail get(String slug) {
        return get(slug, null, null, null, null, null);
    }

    public Models.ServiceDetail get(
            String slug,
            Integer page,
            Integer limit,
            String search,
            String sku,
            String locale
    ) {
        String encoded = URLEncoder.encode(slug.trim(), StandardCharsets.UTF_8);
        Map<String, String> query = new LinkedHashMap<>();
        if (page != null) query.put("page", String.valueOf(page));
        if (limit != null) query.put("limit", String.valueOf(limit));
        if (search != null) query.put("search", search);
        if (sku != null) query.put("sku", sku);
        if (locale != null) query.put("locale", locale);

        Map<String, Object> data = http.request("GET", "/services/" + encoded, query, null, null, null);
        return new Models.ServiceDetail(data);
    }

    public Models.CheckUidResult checkUid(String serviceSlug, String uid) {
        return checkUid(serviceSlug, uid, null);
    }

    public Models.CheckUidResult checkUid(String serviceSlug, String uid, String server) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service_slug", serviceSlug);
        body.put("uid", uid);
        if (server != null && !server.trim().isEmpty()) {
            body.put("server", server.trim());
        }
        return new Models.CheckUidResult(http.request("POST", "/check-uid", null, body, null, Boolean.TRUE));
    }
}
