package com.zonelyg.reseller;

/** Thrown when a ZonelyG webhook signature is invalid or the payload cannot be parsed. */
public class ZonelyGWebhookSignatureException extends ZonelyGException {
    public ZonelyGWebhookSignatureException(String message) {
        super(message);
    }

    public ZonelyGWebhookSignatureException(String message, Throwable cause) {
        super(message, cause);
    }
}
