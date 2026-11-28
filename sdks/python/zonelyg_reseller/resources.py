from __future__ import annotations

import time
import urllib.parse
import uuid
from typing import TYPE_CHECKING, Any, Dict, List, Mapping, Optional

from .errors import ZonelyGTimeoutError
from .types import (
    AccountProfile,
    CheckUidResult,
    CreatedDeposit,
    CreateOrderResult,
    DeliverMarketOrderResult,
    DepositsOverview,
    OrderListResponse,
    PaidResellerTier,
    ResellerOrder,
    RotateApiKeyResult,
    RotateWebhookSecretResult,
    ServiceCategoryType,
    ServiceDetailResponse,
    ServiceListResponse,
    SteamGiftDetail,
    SteamGiftListResponse,
    SubscribeResult,
    UpdateWebhookResult,
    VerifyDepositResult,
    WebhookConfig,
    WebhookTestResult,
)

if TYPE_CHECKING:
    from .client import ZonelyGClient

_TERMINAL_ORDER_STATUSES = {"completed", "failed", "refunded", "cancelled"}


class AccountResource:
    def __init__(self, client: ZonelyGClient) -> None:
        self._client = client

    def get(self) -> AccountProfile:
        """Get your account profile, wallet balance, active tier, stats, and plans."""
        return self._client.request("GET", "/me")

    def subscribe(
        self,
        tier: PaidResellerTier,
        *,
        idempotency_key: Optional[str] = None,
    ) -> SubscribeResult:
        """Subscribe to or extend a paid reseller plan (`bronze`, `gold`, or `platinum`)."""
        idem = (idempotency_key or "").strip() or f"sub-{tier}-{uuid.uuid4()}"
        return self._client.request(
            "POST",
            "/me",
            body={"action": "subscribe", "tier": tier},
            idempotency_key=idem,
            retry_safe=True,
        )

    def rotate_api_key(self) -> RotateApiKeyResult:
        """Generate a new API key (immediately invalidates the previous key)."""
        return self._client.request(
            "POST",
            "/me",
            body={"action": "generate_key"},
            retry_safe=False,
        )


class ServicesResource:
    def __init__(self, client: ZonelyGClient) -> None:
        self._client = client

    def list(
        self,
        *,
        page: Optional[int] = None,
        limit: Optional[int] = None,
        type: Optional[ServiceCategoryType] = None,
        search: Optional[str] = None,
        locale: Optional[str] = None,
    ) -> ServiceListResponse:
        """List available top-up and gift card services."""
        return self._client.request(
            "GET",
            "/services",
            query={
                "page": page,
                "limit": limit,
                "type": type,
                "search": search,
                "locale": locale,
            },
        )

    def get(
        self,
        slug: str,
        *,
        page: Optional[int] = None,
        limit: Optional[int] = None,
        search: Optional[str] = None,
        sku: Optional[str] = None,
        locale: Optional[str] = None,
    ) -> ServiceDetailResponse:
        """Get service metadata and paginated SKU pricing."""
        encoded = urllib.parse.quote(slug.strip(), safe="")
        return self._client.request(
            "GET",
            f"/services/{encoded}",
            query={
                "page": page,
                "limit": limit,
                "search": search,
                "sku": sku,
                "locale": locale,
            },
        )

    def check_uid(
        self,
        service_slug: str,
        uid: str,
        *,
        server: Optional[str] = None,
    ) -> CheckUidResult:
        """Validate a player UID (and optional server) before placing a top-up order."""
        payload: Dict[str, Any] = {"service_slug": service_slug, "uid": uid}
        if server:
            payload["server"] = server
        return self._client.request("POST", "/check-uid", body=payload, retry_safe=True)


class SteamGiftsResource:
    def __init__(self, client: ZonelyGClient) -> None:
        self._client = client

    def list(
        self,
        *,
        q: Optional[str] = None,
        page: Optional[int] = None,
        limit: Optional[int] = None,
        featured: bool = False,
    ) -> SteamGiftListResponse:
        """Search or browse the Steam Gift catalog."""
        return self._client.request(
            "GET",
            "/steam-gifts",
            query={
                "q": q,
                "page": page,
                "limit": limit,
                "featured": "1" if featured else None,
            },
        )

    def get(self, appid: int) -> SteamGiftDetail:
        """Fetch live reseller pricing, packages, SKUs, and regions for a Steam app."""
        return self._client.request("GET", f"/steam-gifts/{int(appid)}")


class OrdersResource:
    def __init__(self, client: ZonelyGClient) -> None:
        self._client = client

    def create(
        self,
        sku: str,
        *,
        quantity: Optional[int] = None,
        external_order_id: Optional[str] = None,
        fields: Optional[Mapping[str, Any]] = None,
        idempotency_key: Optional[str] = None,
    ) -> CreateOrderResult:
        """Place a gift card, top-up, or Steam Gift order.

        Automatically generates a UUID `Idempotency-Key` if omitted and reuses it across
        retries so transient errors never double-charge your balance.
        """
        idem = (idempotency_key or "").strip() or str(uuid.uuid4())
        payload: Dict[str, Any] = {"sku": sku}
        if quantity is not None:
            payload["quantity"] = quantity
        if external_order_id:
            payload["external_order_id"] = external_order_id
        if fields:
            payload["fields"] = dict(fields)

        return self._client.request(
            "POST",
            "/orders",
            body=payload,
            idempotency_key=idem,
            retry_safe=True,
        )

    def list(
        self,
        *,
        page: Optional[int] = None,
        limit: Optional[int] = None,
        external_order_id: Optional[str] = None,
        search: Optional[str] = None,
        status: Optional[str] = None,
        source: Optional[str] = None,
    ) -> OrderListResponse:
        """List your orders with optional filters."""
        return self._client.request(
            "GET",
            "/orders",
            query={
                "page": page,
                "limit": limit,
                "external_order_id": external_order_id,
                "search": search,
                "status": status,
                "source": source,
            },
        )

    def get(self, order_id: str) -> ResellerOrder:
        """Fetch a single order by its ZonelyG order ID."""
        encoded = urllib.parse.quote(order_id.strip(), safe="")
        data = self._client.request("GET", f"/orders/{encoded}")
        return data["order"]

    def find_by_external_id(self, external_order_id: str) -> Optional[ResellerOrder]:
        """Look up an order by your own `external_order_id`, or `None` if not found."""
        res = self.list(external_order_id=external_order_id, limit=1)
        items = res.get("items") or []
        return items[0] if items else None

    def wait_for_completion(
        self,
        order_id: str,
        *,
        poll_interval: float = 2.0,
        timeout: float = 120.0,
    ) -> ResellerOrder:
        """Poll `orders.get(order_id)` until the order reaches a final status."""
        interval = max(0.25, float(poll_interval))
        max_wait = max(1.0, float(timeout))
        deadline = time.monotonic() + max_wait

        while True:
            order = self.get(order_id)
            status = str(order.get("status", "")).lower()
            if status in _TERMINAL_ORDER_STATUSES:
                return order
            remaining = deadline - time.monotonic()
            if remaining <= 0:
                raise ZonelyGTimeoutError(
                    f'Order "{order_id}" did not finish within {max_wait:.1f}s (last status: {status})'
                )
            time.sleep(min(interval, remaining))


class DepositsResource:
    def __init__(self, client: ZonelyGClient) -> None:
        self._client = client

    def list(
        self,
        *,
        page: Optional[int] = None,
        limit: Optional[int] = None,
    ) -> DepositsOverview:
        """Get USDT (BSC) wallet info, pending deposit requests, and deposit history."""
        return self._client.request("GET", "/deposits", query={"page": page, "limit": limit})

    def create(self, amount_usd: float) -> CreatedDeposit:
        """Create a new USDT (BSC) deposit request."""
        return self._client.request(
            "POST",
            "/deposits",
            body={"action": "create", "amount_usd": amount_usd},
            retry_safe=False,
        )

    def verify(
        self,
        *,
        request_id: Optional[str] = None,
        tx_hash: Optional[str] = None,
    ) -> VerifyDepositResult:
        """Check whether an on-chain USDT (BSC) transfer has been credited."""
        payload: Dict[str, Any] = {"action": "verify"}
        if request_id:
            payload["request_id"] = request_id
        if tx_hash:
            payload["tx_hash"] = tx_hash
        return self._client.request("POST", "/deposits", body=payload, retry_safe=True)


class WebhooksResource:
    def __init__(self, client: ZonelyGClient) -> None:
        self._client = client

    def get(self) -> WebhookConfig:
        """Get your current reseller webhook configuration."""
        return self._client.request("GET", "/webhooks")

    def update(self, url: str, *, enabled: bool = True) -> UpdateWebhookResult:
        """Save or update your webhook URL. Returns `signing_secret` on first setup."""
        return self._client.request("PUT", "/webhooks", body={"url": url, "enabled": enabled})

    def send_test(self) -> WebhookTestResult:
        """Send a signed `webhook.test` ping to your configured webhook URL."""
        return self._client.request("POST", "/webhooks", body={"action": "test"}, retry_safe=False)

    def rotate_secret(self) -> RotateWebhookSecretResult:
        """Rotate your webhook signing secret (shown only once)."""
        return self._client.request(
            "POST",
            "/webhooks",
            body={"action": "rotate_secret"},
            retry_safe=False,
        )


class MarketResource:
    def __init__(self, client: ZonelyGClient) -> None:
        self._client = client

    def deliver_order(
        self,
        order_id: str,
        delivered_secrets: List[str],
        *,
        message: Optional[str] = None,
    ) -> DeliverMarketOrderResult:
        """Deliver codes/credentials for a P2P Market seller order."""
        encoded = urllib.parse.quote(order_id.strip(), safe="")
        payload: Dict[str, Any] = {"delivered_secrets": list(delivered_secrets)}
        if message is not None:
            payload["message"] = message
        return self._client.request(
            "POST",
            f"/market/orders/{encoded}/deliver",
            body=payload,
            retry_safe=False,
        )
