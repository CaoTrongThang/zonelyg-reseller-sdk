from __future__ import annotations

import hashlib
import hmac
import json
from typing import Optional, Union

from .errors import ZonelyGWebhookSignatureError
from .types import WebhookEvent


def _to_bytes(raw_body: Union[bytes, bytearray, str]) -> bytes:
    if isinstance(raw_body, str):
        return raw_body.encode("utf-8")
    return bytes(raw_body)


def compute_webhook_signature(raw_body: Union[bytes, bytearray, str], secret: str) -> str:
    """Compute the `X-Webhook-Signature` header (`sha256=<hex>`) for a raw payload."""
    digest = hmac.new(secret.encode("utf-8"), _to_bytes(raw_body), hashlib.sha256).hexdigest()
    return f"sha256={digest}"


def verify_webhook_signature(
    raw_body: Union[bytes, bytearray, str],
    signature_header: Optional[str],
    secret: Optional[str],
) -> bool:
    """Verify a ZonelyG `X-Webhook-Signature` header using constant-time HMAC-SHA256.

    Always pass the exact raw request body bytes or UTF-8 string (never re-serialized JSON).
    """
    if not signature_header or not secret:
        return False

    provided = signature_header.strip()
    if provided.lower().startswith("sha256="):
        provided = provided[7:].strip()

    expected = hmac.new(secret.encode("utf-8"), _to_bytes(raw_body), hashlib.sha256).hexdigest()
    return hmac.compare_digest(expected, provided.lower())


def parse_webhook_event(
    raw_body: Union[bytes, bytearray, str],
    signature_header: Optional[str],
    secret: Optional[str],
) -> WebhookEvent:
    """Verify the signature and return the parsed JSON webhook event dict.

    Raises `ZonelyGWebhookSignatureError` if the signature is invalid or the JSON is malformed.
    """
    if not verify_webhook_signature(raw_body, signature_header, secret):
        raise ZonelyGWebhookSignatureError("Invalid ZonelyG webhook signature")

    try:
        text = raw_body if isinstance(raw_body, str) else bytes(raw_body).decode("utf-8")
        parsed = json.loads(text)
    except Exception as exc:
        raise ZonelyGWebhookSignatureError("Webhook body is not valid JSON") from exc

    if not isinstance(parsed, dict) or not isinstance(parsed.get("event"), str):
        raise ZonelyGWebhookSignatureError('Webhook payload is missing an "event" field')

    return parsed  # type: ignore[return-value]
