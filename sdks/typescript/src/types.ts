export type PaidResellerTier = 'bronze' | 'gold' | 'platinum'
export type ResellerTier = 'standard' | PaidResellerTier
export type ServiceCategoryType = 'topup' | 'gift_card'
export type OrderStatus = 'pending' | 'processing' | 'completed' | 'failed' | 'refunded' | (string & {})
export type WebhookDeliveryStatus = 'none' | 'pending' | 'delivered' | 'failed' | (string & {})

export interface RateLimitInfo {
  limit: number | null
  remaining: number | null
  resetEpochSec: number | null
  retryAfterSec: number | null
}

export interface ZonelyGClientOptions {
  /** Your reseller API key (`zlg_live_...`). */
  apiKey: string
  /** Override the API base URL. Defaults to `https://zonelyg.com/api/reseller/v1`. */
  baseUrl?: string
  /** Per-request timeout in milliseconds. Defaults to `30000` (30s). */
  timeoutMs?: number
  /** Automatic retry attempts for safe retryable errors (429 / 5xx / network). Defaults to `2`. */
  maxRetries?: number
  /** Custom `fetch` implementation (useful for testing or custom proxies). */
  fetch?: typeof globalThis.fetch
  /** Optional custom `User-Agent` suffix. */
  userAgent?: string
}

export interface PaginatedResponse<T> {
  items: T[]
  page: number
  limit: number
  total: number
  total_pages: number
}

// ── Account ──────────────────────────────────────────────────────────────────

export interface OrderStatsPeriod {
  spent_micros: number
  spent_usd: string
  completed: number
  failed: number
  refunded: number
}

export interface ResellerPlan {
  tier: PaidResellerTier
  name: string
  duration_days: number
  price_usd: string
}

export interface WebhookConfig {
  url: string | null
  enabled: boolean
  has_secret: boolean
}

export interface AccountProfile {
  id: string
  username: string
  email: string | null
  tier: ResellerTier
  is_reseller: boolean
  platform_disabled?: boolean
  steam_gift_enabled: boolean
  subscription_expires_at: string | null
  balance_usd: string
  balance_micros: number
  currency: string
  api_key_prefix: string | null
  webhook: WebhookConfig
  stats: {
    month_key: string
    monthly: OrderStatsPeriod
    all_time: OrderStatsPeriod
  }
  plans: ResellerPlan[]
}

export interface SubscribeResult {
  tier: ResellerTier
  subscription_expires_at: string | null
  balance_usd: string
}

export interface RotateApiKeyResult {
  api_key: string
  prefix: string
}

// ── Services & Catalog ───────────────────────────────────────────────────────

export interface ServerOption {
  code: string
  label: string
}

export interface RequiredField {
  key: string
  label: string
  type: string
  required?: boolean
  options?: ServerOption[]
}

export interface ResellerService {
  slug: string
  name: string
  localized_name: string
  thumbnail_url: string | null
  supports_uid_check: boolean
  only_sell_from_stock: boolean
  disabled?: boolean
  fulfillment_types?: string[]
  servers: ServerOption[]
}

export interface ResellerProduct {
  sku: string
  name: string
  localized_name: string
  fulfillment_type: 'topup' | 'gift_card' | 'manual' | (string & {})
  price_usd: string
  retail_price_usd: string
  in_stock: boolean
  disabled?: boolean
  min_quantity: number
  max_quantity: number
  required_fields: RequiredField[]
}

export interface ListServicesParams {
  page?: number
  limit?: number
  type?: ServiceCategoryType
  search?: string
  locale?: string
}

export interface GetServiceParams {
  page?: number
  limit?: number
  search?: string
  sku?: string
  locale?: string
}

export interface ServiceDetailResponse {
  service: ResellerService
  products: ResellerProduct[]
  page: number
  limit: number
  total: number
  total_pages: number
  has_next_page: boolean
}

export interface CheckUidParams {
  service_slug: string
  uid: string
  server?: string
}

export interface CheckUidResult {
  valid: boolean
  player_name: string | null
}

// ── Steam Gifts ──────────────────────────────────────────────────────────────

export interface SteamGiftSummary {
  appid: number
  name: string
  thumbnail_url: string
}

export interface ListSteamGiftsParams {
  q?: string
  page?: number
  limit?: number
  featured?: boolean
}

export interface SteamGiftListResponse extends PaginatedResponse<SteamGiftSummary> {
  featured: boolean
}

export interface SteamGiftRegionPrice {
  region: string
  price_usd: string
  retail_price_usd: string
}

export interface SteamGiftPackage {
  sku: string
  package_id?: string
  sub_id: number | null
  name: string
  regions: SteamGiftRegionPrice[]
}

export interface SteamGiftDetail {
  appid: number
  name: string
  thumbnail_url: string
  store_url: string
  required_fields: RequiredField[]
  packages: SteamGiftPackage[]
}

// ── Orders ───────────────────────────────────────────────────────────────────

export interface DeliveryItem {
  type: 'code' | 'message' | (string & {})
  value: string
}

export interface OrderStatusHistoryEntry {
  status: string
  at: string
}

export interface ResellerOrder {
  id: string
  external_order_id: string | null
  sku: string
  service_slug: string | null
  service_name: string | null
  product_name: string | null
  thumbnail_url: string | null
  fulfillment_type: string
  steam_appid?: number
  quantity: number
  status: OrderStatus
  charged_usd: string
  delivery_items: DeliveryItem[]
  status_history: OrderStatusHistoryEntry[]
  webhook_status: WebhookDeliveryStatus
  created_at: string
  updated_at: string
}

export interface OrderFields {
  uid?: string
  server?: string
  username?: string
  password?: string
  invite_url?: string
  steam_region?: string
  [key: string]: string | number | boolean | undefined
}

export interface CreateOrderParams {
  sku: string
  quantity?: number
  external_order_id?: string
  fields?: OrderFields
}

export interface CreateOrderOptions {
  /** Unique idempotency key (1-255 chars). Auto-generated (UUID v4) if omitted. */
  idempotencyKey?: string
}

export interface CreateOrderResult {
  order: ResellerOrder
  replayed: boolean
}

export interface ListOrdersParams {
  page?: number
  limit?: number
  external_order_id?: string
  search?: string
  status?: OrderStatus
  source?: 'reseller_api'
}

export interface WaitForCompletionOptions {
  /** Milliseconds between status checks. Defaults to `2000`. */
  pollIntervalMs?: number
  /** Maximum milliseconds to wait before throwing `ZonelyGTimeoutError`. Defaults to `120000`. */
  timeoutMs?: number
}

// ── Deposits ─────────────────────────────────────────────────────────────────

export interface PendingDeposit {
  request_id: string
  status: 'pending'
  exact_amount_usdt: string
  credit_amount_usd: string
  wallet_address: string
  expires_at: string
  created_at: string
}

export interface CompletedDeposit {
  id: string
  status: 'completed'
  tx_hash: string
  paid_usdt: string
  credited_usd: string
  created_at: string
}

export interface DepositsOverview {
  coin: string
  network: string
  wallet_address: string
  min_amount_usd: number
  pending: PendingDeposit[]
  completed: CompletedDeposit[]
  page: number
  total: number
  total_pages: number
}

export interface ListDepositsParams {
  page?: number
  limit?: number
}

export interface CreatedDeposit {
  request_id: string
  coin: string
  network: string
  wallet_address: string
  exact_amount_usdt: string
  expires_at: string
}

export interface VerifyDepositParams {
  request_id?: string
  tx_hash?: string
}

export interface VerifyDepositResult {
  verified: boolean
  status: 'pending' | 'completed' | 'failed'
  tx_hash?: string | null
  credited_usd?: number | null
  code?: string
}

// ── Webhooks ─────────────────────────────────────────────────────────────────

export interface UpdateWebhookParams {
  url: string
  enabled?: boolean
}

export interface UpdateWebhookResult {
  url: string
  enabled: boolean
  signing_secret?: string
  note?: string
}

export interface WebhookTestResult {
  delivered: boolean
  http_status: number | null
  duration_ms: number
  error: string | null
}

export interface RotateWebhookSecretResult {
  signing_secret: string
  note: string
}

export interface WebhookOrderEventData extends ResellerOrder {
  order_id: string
}

export interface MarketBuyerInputEntry {
  name: string
  label: string
  value: string
  display_value?: string
  type?: string
}

export interface MarketOrderCreatedData {
  order_id: string
  order_code: string
  status: string
  item: {
    id: string
    title: string
    category: string
    stock_mode: string
    service_id: string | null
    sub_service_id: string | null
  }
  buyer: {
    id: string
    username: string
  }
  quantity: number
  currency: 'usd' | 'zoins'
  unit_price: number
  total_amount: number
  escrow_release_at: string | null
  buyer_inputs: Record<string, string>
  buyer_inputs_list: MarketBuyerInputEntry[]
  callback_deliver_url: string
}

export type ZonelyGWebhookEvent =
  | {
      event: 'order.status_changed'
      event_id: string
      timestamp: string
      data: WebhookOrderEventData
    }
  | {
      event: 'webhook.test'
      event_id: string
      timestamp: string
      data: { message: string }
    }
  | {
      event: 'market.order.created'
      event_id: string
      timestamp: string
      data: MarketOrderCreatedData
    }
  | {
      event: 'market.webhook.test'
      event_id: string
      timestamp: string
      data: { message: string }
    }
  | {
      event: string
      event_id: string
      timestamp: string
      data: Record<string, unknown>
    }

// ── P2P Market Seller API ────────────────────────────────────────────────────

export interface DeliverMarketOrderParams {
  delivered_secrets: string[]
  message?: string
}

export interface DeliverMarketOrderResult {
  order_id: string
  order_code: string
  delivered_count: number
}
