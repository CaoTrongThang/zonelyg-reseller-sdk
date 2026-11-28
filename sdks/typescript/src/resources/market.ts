import type { ZonelyGClient } from '../client.js'
import type { DeliverMarketOrderParams, DeliverMarketOrderResult } from '../types.js'

export class MarketResource {
  constructor(private readonly client: ZonelyGClient) {}

  /** Deliver codes/credentials for a P2P Market seller order. */
  deliverOrder(
    orderId: string,
    params: DeliverMarketOrderParams,
  ): Promise<DeliverMarketOrderResult> {
    const encoded = encodeURIComponent(orderId.trim())
    return this.client.request<DeliverMarketOrderResult>(
      'POST',
      `/market/orders/${encoded}/deliver`,
      {
        body: {
          delivered_secrets: params.delivered_secrets,
          ...(params.message !== undefined ? { message: params.message } : {}),
        },
        retrySafe: false,
      },
    )
  }
}
