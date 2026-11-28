import type { ZonelyGClient } from '../client.js'
import type {
  ListSteamGiftsParams,
  SteamGiftDetail,
  SteamGiftListResponse,
} from '../types.js'

export class SteamGiftsResource {
  constructor(private readonly client: ZonelyGClient) {}

  /** Search or browse the Steam Gift catalog. */
  list(params: ListSteamGiftsParams = {}): Promise<SteamGiftListResponse> {
    return this.client.request<SteamGiftListResponse>('GET', '/steam-gifts', {
      query: {
        q: params.q,
        page: params.page,
        limit: params.limit,
        featured: params.featured ? '1' : undefined,
      },
    })
  }

  /** Fetch live reseller pricing, packages, SKUs, and supported regions for a Steam app. */
  get(appId: number): Promise<SteamGiftDetail> {
    return this.client.request<SteamGiftDetail>('GET', `/steam-gifts/${Math.trunc(appId)}`)
  }
}
