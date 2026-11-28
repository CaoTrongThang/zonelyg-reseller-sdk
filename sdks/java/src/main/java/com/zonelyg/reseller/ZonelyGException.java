package com.zonelyg.reseller;

/** Base runtime exception for all ZonelyG Reseller SDK errors. */
public class ZonelyGException extends RuntimeException {
    public ZonelyGException(String message) {
        super(message);
    }

    public ZonelyGException(String message, Throwable cause) {
        super(message, cause);
    }
}
