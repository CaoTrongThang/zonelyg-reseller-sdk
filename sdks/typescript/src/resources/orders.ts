import { randomUUID } from 'node:crypto'
import type { ZonelyGClient } from '../client.js'
import { ZonelyGTimeoutError } from '../errors.js'
import type {
  CreateOrderOptions,
  CreateOrderParams,
  CreateOrderResult,
  ListOrdersParams,
  PaginatedResponse,
  ResellerOrder,
  WaitForCompletionOptions,
} from '../types.js'

const TERMINAL_ORDER_STATUSES = new Set(['completed', 'failed', 'refunded', 'cancelled'])

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

export class OrdersResource {
  constructor(private readonly client: ZonelyGClient) {}

  /**
   * Place a gift card, direct top-up, or Steam Gift order.
   * Automatically attaches a UUID `Idempotency-Key` if you don't provide one,
   * and reuses the same key across retries so you are never double-charged.
   */
  create(
    params: CreateOrderParams,
    options: CreateOrderOptions = {},
  ): Promise<CreateOrderResult> {
    const idempotencyKey = options.idempotencyKey?.trim() || randomUUID()
    const body: Record<string, unknown> = {
      sku: params.sku,
      ...(params.quantity !== undefined ? { quantity: params.quantity } : {}),
      ...(params.external_order_id ? { external_order_id: params.external_order_id } : {}),
      ...(params.fields ? { fields: params.fields } : {}),
    }

    return this.client.request<CreateOrderResult>('POST', '/orders', {
      body,
      idempotencyKey,
      retrySafe: true,
    })
  }

  /** List your orders with optional filters. */
  list(params: ListOrdersParams = {}): Promise<PaginatedResponse<ResellerOrder>> {
    return this.client.request<PaginatedResponse<ResellerOrder>>('GET', '/orders', {
      query: {
        page: params.page,
        limit: params.limit,
        external_order_id: params.external_order_id,
        search: params.search,
        status: params.status,
        source: params.source,
      },
    })
  }

  /** Fetch a single order by its ZonelyG order ID. */
  async get(orderId: string): Promise<ResellerOrder> {
    const encoded = encodeURIComponent(orderId.trim())
    const data = await this.client.request<{ order: ResellerOrder }>('GET', `/orders/${encoded}`)
    return data.order
  }

  /** Look up an order by your own `external_order_id`, or `null` if not found. */
  async findByExternalId(externalOrderId: string): Promise<ResellerOrder | null> {
    const res = await this.list({ external_order_id: externalOrderId, limit: 1 })
    return res.items[0] ?? null
  }

  /**
   * Poll `orders.get(orderId)` until the order reaches a final status
   * (`completed`, `failed`, `refunded`, or `cancelled`).
   * Useful in scripts or when you haven't set up webhooks yet.
   */
  async waitForCompletion(
    orderId: string,
    options: WaitForCompletionOptions = {},
  ): Promise<ResellerOrder> {
    const pollIntervalMs = Math.max(250, options.pollIntervalMs ?? 2_000)
    const timeoutMs = Math.max(1_000, options.timeoutMs ?? 120_000)
    const deadline = Date.now() + timeoutMs

    while (true) {
      const order = await this.get(orderId)
      if (TERMINAL_ORDER_STATUSES.has(order.status.toLowerCase())) {
        return order
      }
      if (Date.now() >= deadline) {
        throw new ZonelyGTimeoutError(
          `Order "${orderId}" did not finish within ${timeoutMs}ms (last status: ${order.status})`,
        )
      }
      await sleep(Math.min(pollIntervalMs, Math.max(50, deadline - Date.now())))
    }
  }
}
