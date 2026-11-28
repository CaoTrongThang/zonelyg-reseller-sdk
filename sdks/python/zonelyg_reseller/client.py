from __future__ import annotations

import json
import random
import socket
import time
import urllib.error
import urllib.parse
import urllib.request
from typing import Any, Dict, Mapping, Optional

from .errors import RateLimitInfo, ZonelyGApiError, ZonelyGError, ZonelyGTimeoutError
from .resources import (
    AccountResource,
    DepositsResource,
    MarketResource,
    OrdersResource,
    ServicesResource,
    SteamGiftsResource,
    WebhooksResource,
)

DEFAULT_BASE_URL = "https://zonelyg.com/api/reseller/v1"
SDK_VERSION = "1.0.0"

_MAX_RETRY_DELAY_SEC = 30.0


def _parse_int_header(headers: Any, name: str) -> Optional[int]:
    raw = headers.get(name) if headers is not None else None
    if raw is None:
        return None
    try:
        return int(str(raw).strip())
    except ValueError:
        return None


def _extract_rate_limit(headers: Any) -> RateLimitInfo:
    return RateLimitInfo(
        limit=_parse_int_header(headers, "X-RateLimit-Limit"),
        remaining=_parse_int_header(headers, "X-RateLimit-Remaining"),
        reset_epoch_sec=_parse_int_header(headers, "X-RateLimit-Reset"),
        retry_after_sec=_parse_int_header(headers, "Retry-After"),
    )


def _compute_retry_delay(attempt: int, retry_after_sec: Optional[int]) -> float:
    if retry_after_sec is not None and retry_after_sec > 0:
        return min(float(retry_after_sec), _MAX_RETRY_DELAY_SEC)
    base = 0.5 * (2**attempt)
    jitter = random.uniform(0.0, 0.15)
    return min(base + jitter, _MAX_RETRY_DELAY_SEC)


class ZonelyGClient:
    """Official client for the ZonelyG Reseller API v1."""

    def __init__(
        self,
        api_key: str,
        *,
        base_url: str = DEFAULT_BASE_URL,
        timeout: float = 30.0,
        max_retries: int = 2,
        user_agent: Optional[str] = None,
    ) -> None:
        clean_key = (api_key or "").strip()
        if not clean_key:
            raise ZonelyGError("api_key is required to initialize ZonelyGClient")

        self._api_key = clean_key
        self._base_url = (base_url or DEFAULT_BASE_URL).strip().rstrip("/")
        self._timeout = float(timeout)
        self._max_retries = max(0, int(max_retries))
        self._user_agent = (
            f"zonelyg-reseller-sdk-py/{SDK_VERSION} {user_agent}"
            if user_agent
            else f"zonelyg-reseller-sdk-py/{SDK_VERSION}"
        )

        self.last_rate_limit: Optional[RateLimitInfo] = None

        self.account = AccountResource(self)
        self.services = ServicesResource(self)
        self.steam_gifts = SteamGiftsResource(self)
        self.orders = OrdersResource(self)
        self.deposits = DepositsResource(self)
        self.webhooks = WebhooksResource(self)
        self.market = MarketResource(self)

    def __enter__(self) -> ZonelyGClient:
        return self

    def __exit__(self, *_: Any) -> None:
        return None

    def request(
        self,
        method: str,
        path: str,
        *,
        query: Optional[Mapping[str, Any]] = None,
        body: Any = None,
        idempotency_key: Optional[str] = None,
        retry_safe: Optional[bool] = None,
    ) -> Any:
        clean_path = path if path.startswith("/") else f"/{path}"
        url = f"{self._base_url}{clean_path}"

        if query:
            filtered = {
                k: str(v) for k, v in query.items() if v is not None and str(v) != ""
            }
            if filtered:
                url = f"{url}?{urllib.parse.urlencode(filtered)}"

        headers: Dict[str, str] = {
            "X-API-Key": self._api_key,
            "Accept": "application/json",
            "User-Agent": self._user_agent,
        }
        if idempotency_key:
            headers["Idempotency-Key"] = idempotency_key

        data_bytes: Optional[bytes] = None
        if body is not None:
            headers["Content-Type"] = "application/json"
            data_bytes = json.dumps(body).encode("utf-8")

        can_retry = (
            retry_safe
            if retry_safe is not None
            else (method in ("GET", "PUT") or bool(idempotency_key))
        )

        attempt = 0
        while True:
            req = urllib.request.Request(url, data=data_bytes, headers=headers, method=method)
            status_code = 0
            resp_headers: Any = None
            raw_text = ""

            try:
                with urllib.request.urlopen(req, timeout=self._timeout) as resp:
                    status_code = resp.status
                    resp_headers = resp.headers
                    raw_text = resp.read().decode("utf-8", errors="replace")
            except urllib.error.HTTPError as err:
                status_code = err.code
                resp_headers = err.headers
                raw_text = err.read().decode("utf-8", errors="replace")
            except (TimeoutError, socket.timeout) as exc:
                if can_retry and attempt < self._max_retries:
                    time.sleep(_compute_retry_delay(attempt, None))
                    attempt += 1
                    continue
                raise ZonelyGTimeoutError(
                    f"Request {method} {clean_path} timed out after {self._timeout}s"
                ) from exc
            except urllib.error.URLError as exc:
                if isinstance(exc.reason, (TimeoutError, socket.timeout)):
                    if can_retry and attempt < self._max_retries:
                        time.sleep(_compute_retry_delay(attempt, None))
                        attempt += 1
                        continue
                    raise ZonelyGTimeoutError(
                        f"Request {method} {clean_path} timed out after {self._timeout}s"
                    ) from exc
                if can_retry and attempt < self._max_retries:
                    time.sleep(_compute_retry_delay(attempt, None))
                    attempt += 1
                    continue
                raise ZonelyGError(f"Network error during {method} {clean_path}: {exc.reason}") from exc

            rate_limit = _extract_rate_limit(resp_headers)
            self.last_rate_limit = rate_limit

            envelope: Optional[Dict[str, Any]] = None
            if raw_text:
                try:
                    parsed = json.loads(raw_text)
                    if isinstance(parsed, dict):
                        envelope = parsed
                except json.JSONDecodeError:
                    envelope = None

            if 200 <= status_code < 300 and envelope and envelope.get("ok") is True and "data" in envelope:
                return envelope["data"]

            err_obj = envelope.get("error") if isinstance(envelope, dict) else None
            if not isinstance(err_obj, dict):
                err_obj = {}

            code = str(err_obj.get("code") or ("api_error" if envelope is not None else "invalid_json"))
            message = str(
                err_obj.get("message")
                or (f"HTTP {status_code}: {raw_text[:200]}" if raw_text else f"HTTP {status_code}")
            )
            retryable_val = err_obj.get("retryable")
            retryable = (
                bool(retryable_val)
                if isinstance(retryable_val, bool)
                else (status_code == 429 or status_code >= 500)
            )

            if can_retry and retryable and attempt < self._max_retries:
                time.sleep(_compute_retry_delay(attempt, rate_limit.retry_after_sec))
                attempt += 1
                continue

            raise ZonelyGApiError(
                code=code,
                message=message,
                http_status=status_code,
                retryable=retryable,
                rate_limit=rate_limit,
            )
