from __future__ import annotations

from typing import Any, Dict, List, Literal, Optional, TypedDict

PaidResellerTier = Literal["bronze", "gold", "platinum"]
ResellerTier = Literal["standard", "bronze", "gold", "platinum"]
ServiceCategoryType = Literal["topup", "gift_card"]


class OrderStatsPeriod(TypedDict):
    spent_micros: int
    spent_usd: str
    completed: int
    failed: int
    refunded: int


class ResellerPlan(TypedDict):
    tier: PaidResellerTier
    name: str
    duration_days: int
    price_usd: str


class WebhookConfig(TypedDict):
    url: Optional[str]
    enabled: bool
    has_secret: bool


class AccountStats(TypedDict):
    month_key: str
    monthly: OrderStatsPeriod
    all_time: OrderStatsPeriod


class AccountProfile(TypedDict, total=False):
    id: str
    username: str
    email: Optional[str]
    tier: ResellerTier
    is_reseller: bool
    platform_disabled: bool
    steam_gift_enabled: bool
    subscription_expires_at: Optional[str]
    balance_usd: str
    balance_micros: int
    currency: str
    api_key_prefix: Optional[str]
    webhook: WebhookConfig
    stats: AccountStats
    plans: List[ResellerPlan]


class SubscribeResult(TypedDict):
    tier: ResellerTier
    subscription_expires_at: Optional[str]
    balance_usd: str


class RotateApiKeyResult(TypedDict):
    api_key: str
    prefix: str


class ServerOption(TypedDict):
    code: str
    label: str


class RequiredField(TypedDict, total=False):
    key: str
    label: str
    type: str
    required: bool
    options: List[ServerOption]


class ResellerService(TypedDict, total=False):
    slug: str
    name: str
    localized_name: str
    thumbnail_url: Optional[str]
    supports_uid_check: bool
    only_sell_from_stock: bool
    disabled: bool
    fulfillment_types: List[str]
    servers: List[ServerOption]


class ResellerProduct(TypedDict, total=False):
    sku: str
    name: str
    localized_name: str
    fulfillment_type: str
    price_usd: str
    retail_price_usd: str
    in_stock: bool
    disabled: bool
    min_quantity: int
    max_quantity: int
    required_fields: List[RequiredField]


class ServiceListResponse(TypedDict):
    items: List[ResellerService]
    page: int
    limit: int
    total: int
    total_pages: int


class ServiceDetailResponse(TypedDict):
    service: ResellerService
    products: List[ResellerProduct]
    page: int
    limit: int
    total: int
    total_pages: int
    has_next_page: bool


class CheckUidResult(TypedDict):
    valid: bool
    player_name: Optional[str]


class SteamGiftSummary(TypedDict):
    appid: int
    name: str
    thumbnail_url: str


class SteamGiftListResponse(TypedDict):
    items: List[SteamGiftSummary]
    page: int
    limit: int
    total: int
    total_pages: int
    featured: bool


class SteamGiftRegionPrice(TypedDict):
    region: str
    price_usd: str
    retail_price_usd: str


class SteamGiftPackage(TypedDict, total=False):
    sku: str
    package_id: str
    sub_id: Optional[int]
    name: str
    regions: List[SteamGiftRegionPrice]


class SteamGiftDetail(TypedDict):
    appid: int
    name: str
    thumbnail_url: str
    store_url: str
    required_fields: List[RequiredField]
    packages: List[SteamGiftPackage]


class DeliveryItem(TypedDict):
    type: str
    value: str


class OrderStatusHistoryEntry(TypedDict):
    status: str
    at: str


class ResellerOrder(TypedDict, total=False):
    id: str
    external_order_id: Optional[str]
    sku: str
    service_slug: Optional[str]
    service_name: Optional[str]
    product_name: Optional[str]
    thumbnail_url: Optional[str]
    fulfillment_type: str
    steam_appid: int
    quantity: int
    status: str
    charged_usd: str
    delivery_items: List[DeliveryItem]
    status_history: List[OrderStatusHistoryEntry]
    webhook_status: str
    created_at: str
    updated_at: str


class CreateOrderResult(TypedDict):
    order: ResellerOrder
    replayed: bool


class OrderListResponse(TypedDict):
    items: List[ResellerOrder]
    page: int
    limit: int
    total: int
    total_pages: int


class PendingDeposit(TypedDict):
    request_id: str
    status: str
    exact_amount_usdt: str
    credit_amount_usd: str
    wallet_address: str
    expires_at: str
    created_at: str


class CompletedDeposit(TypedDict):
    id: str
    status: str
    tx_hash: str
    paid_usdt: str
    credited_usd: str
    created_at: str


class DepositsOverview(TypedDict):
    coin: str
    network: str
    wallet_address: str
    min_amount_usd: float
    pending: List[PendingDeposit]
    completed: List[CompletedDeposit]
    page: int
    total: int
    total_pages: int


class CreatedDeposit(TypedDict):
    request_id: str
    coin: str
    network: str
    wallet_address: str
    exact_amount_usdt: str
    expires_at: str


class VerifyDepositResult(TypedDict, total=False):
    verified: bool
    status: str
    tx_hash: Optional[str]
    credited_usd: Optional[float]
    code: str


class UpdateWebhookResult(TypedDict, total=False):
    url: str
    enabled: bool
    signing_secret: str
    note: str


class WebhookTestResult(TypedDict):
    delivered: bool
    http_status: Optional[int]
    duration_ms: int
    error: Optional[str]


class RotateWebhookSecretResult(TypedDict):
    signing_secret: str
    note: str


class DeliverMarketOrderResult(TypedDict):
    order_id: str
    order_code: str
    delivered_count: int


class WebhookEvent(TypedDict):
    event: str
    event_id: str
    timestamp: str
    data: Dict[str, Any]
