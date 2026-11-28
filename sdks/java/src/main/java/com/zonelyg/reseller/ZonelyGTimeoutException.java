package com.zonelyg.reseller;

/** Thrown when an HTTP request or waitForCompletion polling exceeds its timeout. */
public class ZonelyGTimeoutException extends ZonelyGException {
    public ZonelyGTimeoutException(String message) {
        super(message);
    }

    public ZonelyGTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
