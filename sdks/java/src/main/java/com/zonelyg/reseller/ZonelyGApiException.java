package com.zonelyg.reseller;

/** Structured error returned by the ZonelyG Reseller API v1. */
public class ZonelyGApiException extends ZonelyGException {
    private final String code;
    private final String apiMessage;
    private final int httpStatus;
    private final boolean retryable;
    private final Models.RateLimitInfo rateLimit;

    public ZonelyGApiException(
            String code,
            String message,
            int httpStatus,
            boolean retryable,
            Models.RateLimitInfo rateLimit
    ) {
        super("[" + code + "] " + message);
        this.code = code;
        this.apiMessage = message;
        this.httpStatus = httpStatus;
        this.retryable = retryable;
        this.rateLimit = rateLimit;
    }

    public String getCode() {
        return code;
    }

    public String getApiMessage() {
        return apiMessage;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public Models.RateLimitInfo getRateLimit() {
        return rateLimit;
    }
}
