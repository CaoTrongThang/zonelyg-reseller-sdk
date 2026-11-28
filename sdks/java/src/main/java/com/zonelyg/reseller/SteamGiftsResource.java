package com.zonelyg.reseller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SteamGiftsResource {
    private final ZonelyGHttpClient http;

    SteamGiftsResource(ZonelyGHttpClient http) {
        this.http = http;
    }

    public Models.PageResult<Models.SteamGiftSummary> list() {
        return list(null, null, null, false);
    }

    public Models.PageResult<Models.SteamGiftSummary> list(
            String queryText,
            Integer page,
            Integer limit,
            boolean featured
    ) {
        Map<String, String> query = new LinkedHashMap<>();
        if (queryText != null && !queryText.isEmpty()) query.put("q", queryText);
        if (page != null) query.put("page", String.valueOf(page));
        if (limit != null) query.put("limit", String.valueOf(limit));
        if (featured) query.put("featured", "1");

        Map<String, Object> data = http.request("GET", "/steam-gifts", query, null, null, null);
        List<Models.SteamGiftSummary> items = new ArrayList<>();
        for (Object item : ZonelyGJson.asList(data.get("items"))) {
            items.add(new Models.SteamGiftSummary(ZonelyGJson.asMap(item)));
        }
        return new Models.PageResult<>(
                items,
                ZonelyGJson.asInt(data, "page", 1),
                ZonelyGJson.asInt(data, "limit", 24),
                ZonelyGJson.asInt(data, "total", items.size()),
                ZonelyGJson.asInt(data, "total_pages", 1)
        );
    }

    public Models.SteamGiftDetail get(int appId) {
        return new Models.SteamGiftDetail(http.request("GET", "/steam-gifts/" + appId, null, null, null, null));
    }
}
