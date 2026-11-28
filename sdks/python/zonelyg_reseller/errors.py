from __future__ import annotations

from dataclasses import dataclass
from typing import Optional


@dataclass(frozen=True)
class RateLimitInfo:
    limit: Optional[int] = None
    remaining: Optional[int] = None
    reset_epoch_sec: Optional[int] = None
    retry_after_sec: Optional[int] = None


class ZonelyGError(Exception):
    """Base exception for all ZonelyG Reseller SDK errors."""


class ZonelyGApiError(ZonelyGError):
    """Structured API error returned by ZonelyG Reseller API v1."""

    def __init__(
        self,
        *,
        code: str,
        message: str,
        http_status: int,
        retryable: bool,
        rate_limit: RateLimitInfo,
    ) -> None:
        super().__init__(f"[{code}] {message}")
        self.code = code
        self.api_message = message
        self.http_status = http_status
        self.retryable = retryable
        self.rate_limit = rate_limit


class ZonelyGTimeoutError(ZonelyGError):
    """Raised when an HTTP request or wait_for_completion times out."""


class ZonelyGWebhookSignatureError(ZonelyGError):
    """Raised when webhook signature verification or JSON parsing fails."""
