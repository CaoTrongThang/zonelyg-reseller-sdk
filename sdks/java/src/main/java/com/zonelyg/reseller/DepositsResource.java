package com.zonelyg.reseller;

import java.util.LinkedHashMap;
import java.util.Map;

public final class DepositsResource {
    private final ZonelyGHttpClient http;

    DepositsResource(ZonelyGHttpClient http) {
        this.http = http;
    }

    public Models.DepositsOverview list() {
        return list(null, null);
    }

    public Models.DepositsOverview list(Integer page, Integer limit) {
        Map<String, String> query = new LinkedHashMap<>();
        if (page != null) query.put("page", String.valueOf(page));
        if (limit != null) query.put("limit", String.valueOf(limit));
        return new Models.DepositsOverview(http.request("GET", "/deposits", query, null, null, null));
    }

    public Models.CreatedDeposit create(double amountUsd) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("action", "create");
        body.put("amount_usd", amountUsd);
        return new Models.CreatedDeposit(http.request("POST", "/deposits", null, body, null, Boolean.FALSE));
    }

    public Models.VerifyDepositResult verify(String requestId, String txHash) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("action", "verify");
        if (requestId != null && !requestId.isEmpty()) body.put("request_id", requestId);
        if (txHash != null && !txHash.isEmpty()) body.put("tx_hash", txHash);
        return new Models.VerifyDepositResult(http.request("POST", "/deposits", null, body, null, Boolean.TRUE));
    }
}
