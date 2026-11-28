import type { ZonelyGClient } from '../client.js'
import type {
  CreatedDeposit,
  DepositsOverview,
  ListDepositsParams,
  VerifyDepositParams,
  VerifyDepositResult,
} from '../types.js'

export class DepositsResource {
  constructor(private readonly client: ZonelyGClient) {}

  /** Get your USDT (BSC) deposit wallet info, active pending requests, and deposit history. */
  list(params: ListDepositsParams = {}): Promise<DepositsOverview> {
    return this.client.request<DepositsOverview>('GET', '/deposits', {
      query: {
        page: params.page,
        limit: params.limit,
      },
    })
  }

  /** Create a new USDT (BSC) deposit request with a unique exact amount to transfer. */
  create(amountUsd: number): Promise<CreatedDeposit> {
    return this.client.request<CreatedDeposit>('POST', '/deposits', {
      body: { action: 'create', amount_usd: amountUsd },
      retrySafe: false,
    })
  }

  /** Check whether an on-chain USDT (BSC) transfer has been verified and credited. */
  verify(params: VerifyDepositParams): Promise<VerifyDepositResult> {
    return this.client.request<VerifyDepositResult>('POST', '/deposits', {
      body: {
        action: 'verify',
        ...(params.request_id ? { request_id: params.request_id } : {}),
        ...(params.tx_hash ? { tx_hash: params.tx_hash } : {}),
      },
      retrySafe: true,
    })
  }
}
