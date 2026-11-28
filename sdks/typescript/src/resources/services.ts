import type { ZonelyGClient } from '../client.js'
import type {
  CheckUidParams,
  CheckUidResult,
  GetServiceParams,
  ListServicesParams,
  PaginatedResponse,
  ResellerService,
  ServiceDetailResponse,
} from '../types.js'

export class ServicesResource {
  constructor(private readonly client: ZonelyGClient) {}

  /** List available top-up and gift card services (excluding Steam Gifts). */
  list(params: ListServicesParams = {}): Promise<PaginatedResponse<ResellerService>> {
    return this.client.request<PaginatedResponse<ResellerService>>('GET', '/services', {
      query: {
        page: params.page,
        limit: params.limit,
        type: params.type,
        search: params.search,
        locale: params.locale,
      },
    })
  }

  /** Get a single service's metadata and paginated SKU pricing. */
  get(slug: string, params: GetServiceParams = {}): Promise<ServiceDetailResponse> {
    const encoded = encodeURIComponent(slug.trim())
    return this.client.request<ServiceDetailResponse>('GET', `/services/${encoded}`, {
      query: {
        page: params.page,
        limit: params.limit,
        search: params.search,
        sku: params.sku,
        locale: params.locale,
      },
    })
  }

  /** Validate a player UID (and optional server) before placing a top-up order. */
  checkUid(params: CheckUidParams): Promise<CheckUidResult> {
    return this.client.request<CheckUidResult>('POST', '/check-uid', {
      body: {
        service_slug: params.service_slug,
        uid: params.uid,
        ...(params.server ? { server: params.server } : {}),
      },
      retrySafe: true,
    })
  }
}
