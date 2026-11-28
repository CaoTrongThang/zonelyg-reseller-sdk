import { ZonelyGApiError, ZonelyGError, ZonelyGTimeoutError } from './errors.js'
import { AccountResource } from './resources/account.js'
import { DepositsResource } from './resources/deposits.js'
import { MarketResource } from './resources/market.js'
import { OrdersResource } from './resources/orders.js'
import { ServicesResource } from './resources/services.js'
import { SteamGiftsResource } from './resources/steamGifts.js'
import { WebhooksResource } from './resources/webhooks.js'
import type { RateLimitInfo, ZonelyGClientOptions } from './types.js'

export const DEFAULT_BASE_URL = 'https://zonelyg.com/api/reseller/v1'
export const SDK_VERSION = '1.0.0'

const DEFAULT_TIMEOUT_MS = 30_000
const DEFAULT_MAX_RETRIES = 2
const MAX_RETRY_DELAY_MS = 30_000

interface ApiEnvelope<T> {
  ok: boolean
  data?: T
  error?: {
    code?: string
    message?: string
    retryable?: boolean
  }
}

export interface RequestOptions {
  query?: Record<string, string | number | boolean | undefined | null>
  body?: unknown
  idempotencyKey?: string
  /** Whether this endpoint is safe to retry automatically on 429 / 5xx / transient errors. */
  retrySafe?: boolean
}

function parseIntHeader(headers: Headers, name: string): number | null {
  const raw = headers.get(name)
  if (!raw) return null
  const num = Number.parseInt(raw, 10)
  return Number.isFinite(num) ? num : null
}

function extractRateLimit(headers: Headers): RateLimitInfo {
  return {
    limit: parseIntHeader(headers, 'x-ratelimit-limit'),
    remaining: parseIntHeader(headers, 'x-ratelimit-remaining'),
    resetEpochSec: parseIntHeader(headers, 'x-ratelimit-reset'),
    retryAfterSec: parseIntHeader(headers, 'retry-after'),
  }
}

function normalizeBaseUrl(rawUrl?: string): string {
  const cleaned = (rawUrl?.trim() || DEFAULT_BASE_URL).replace(/\/+$/, '')
  return cleaned
}

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

function computeRetryDelayMs(attempt: number, retryAfterSec: number | null): number {
  if (retryAfterSec !== null && retryAfterSec > 0) {
    return Math.min(retryAfterSec * 1000, MAX_RETRY_DELAY_MS)
  }
  const base = 500 * 2 ** attempt
  const jitter = Math.floor(Math.random() * 150)
  return Math.min(base + jitter, MAX_RETRY_DELAY_MS)
}

export class ZonelyGClient {
  private readonly apiKey: string
  private readonly baseUrl: string
  private readonly timeoutMs: number
  private readonly maxRetries: number
  private readonly fetchFn: typeof globalThis.fetch
  private readonly userAgent: string

  /** The rate-limit metadata from the most recent HTTP response, if available. */
  public lastRateLimit: RateLimitInfo | null = null

  readonly account: AccountResource
  readonly services: ServicesResource
  readonly steamGifts: SteamGiftsResource
  readonly orders: OrdersResource
  readonly deposits: DepositsResource
  readonly webhooks: WebhooksResource
  readonly market: MarketResource

  constructor(options: ZonelyGClientOptions | string) {
    const opts = typeof options === 'string' ? { apiKey: options } : options
    const apiKey = opts?.apiKey?.trim() || ''
    if (!apiKey) {
      throw new ZonelyGError('apiKey is required to initialize ZonelyGClient')
    }

    this.apiKey = apiKey
    this.baseUrl = normalizeBaseUrl(opts.baseUrl)
    this.timeoutMs = opts.timeoutMs ?? DEFAULT_TIMEOUT_MS
    this.maxRetries = Math.max(0, Math.trunc(opts.maxRetries ?? DEFAULT_MAX_RETRIES))
    this.fetchFn = opts.fetch ?? globalThis.fetch.bind(globalThis)
    this.userAgent = opts.userAgent
      ? `zonelyg-reseller-sdk-js/${SDK_VERSION} ${opts.userAgent}`
      : `zonelyg-reseller-sdk-js/${SDK_VERSION}`

    this.account = new AccountResource(this)
    this.services = new ServicesResource(this)
    this.steamGifts = new SteamGiftsResource(this)
    this.orders = new OrdersResource(this)
    this.deposits = new DepositsResource(this)
    this.webhooks = new WebhooksResource(this)
    this.market = new MarketResource(this)
  }

  /** @internal */
  async request<T>(
    method: 'GET' | 'POST' | 'PUT',
    path: string,
    options: RequestOptions = {},
  ): Promise<T> {
    const cleanPath = path.startsWith('/') ? path : `/${path}`
    const url = new URL(`${this.baseUrl}${cleanPath}`)

    if (options.query) {
      for (const [key, value] of Object.entries(options.query)) {
        if (value === undefined || value === null || value === '') continue
        url.searchParams.set(key, String(value))
      }
    }

    const headers: Record<string, string> = {
      'X-API-Key': this.apiKey,
      Accept: 'application/json',
      'User-Agent': this.userAgent,
    }
    if (options.idempotencyKey) {
      headers['Idempotency-Key'] = options.idempotencyKey
    }
    const hasBody = options.body !== undefined
    if (hasBody) {
      headers['Content-Type'] = 'application/json'
    }

    const canRetry =
      options.retrySafe ??
      (method === 'GET' || method === 'PUT' || Boolean(options.idempotencyKey))

    const serializedBody = hasBody ? JSON.stringify(options.body) : undefined

    for (let attempt = 0; ; attempt += 1) {
      const controller = new AbortController()
      const timer = setTimeout(() => controller.abort(), this.timeoutMs)

      let response: Response
      try {
        response = await this.fetchFn(url.toString(), {
          method,
          headers,
          body: serializedBody,
          signal: controller.signal,
        })
      } catch (err) {
        clearTimeout(timer)
        const isAbort = err instanceof Error && err.name === 'AbortError'
        if (canRetry && attempt < this.maxRetries) {
          await sleep(computeRetryDelayMs(attempt, null))
          continue
        }
        if (isAbort) {
          throw new ZonelyGTimeoutError(
            `Request ${method} ${cleanPath} timed out after ${this.timeoutMs}ms`,
          )
        }
        throw new ZonelyGError(
          `Network error during ${method} ${cleanPath}: ${err instanceof Error ? err.message : String(err)}`,
        )
      } finally {
        clearTimeout(timer)
      }

      const rateLimit = extractRateLimit(response.headers)
      this.lastRateLimit = rateLimit

      const rawText = await response.text()
      let envelope: ApiEnvelope<T> | null = null
      if (rawText) {
        try {
          envelope = JSON.parse(rawText) as ApiEnvelope<T>
        } catch {
          envelope = null
        }
      }

      if (response.ok && envelope?.ok === true && 'data' in envelope) {
        return envelope.data as T
      }

      const code = envelope?.error?.code || (envelope ? 'api_error' : 'invalid_json')
      const message =
        envelope?.error?.message ||
        (rawText ? `HTTP ${response.status}: ${rawText.slice(0, 200)}` : `HTTP ${response.status}`)
      const retryable =
        envelope?.error?.retryable ?? (response.status === 429 || response.status >= 500)

      if (canRetry && retryable && attempt < this.maxRetries) {
        await sleep(computeRetryDelayMs(attempt, rateLimit.retryAfterSec))
        continue
      }

      throw new ZonelyGApiError({
        code,
        message,
        httpStatus: response.status,
        retryable,
        rateLimit,
      })
    }
  }
}
