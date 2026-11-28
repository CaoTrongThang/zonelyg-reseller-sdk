import { randomUUID } from 'node:crypto'
import type { ZonelyGClient } from '../client.js'
import type {
  AccountProfile,
  PaidResellerTier,
  RotateApiKeyResult,
  SubscribeResult,
} from '../types.js'

export class AccountResource {
  constructor(private readonly client: ZonelyGClient) {}

  /** Get your account profile, wallet balance, active tier, stats, and available plans. */
  get(): Promise<AccountProfile> {
    return this.client.request<AccountProfile>('GET', '/me')
  }

  /**
   * Subscribe to or extend a paid reseller plan (`bronze` | `gold` | `platinum`)
   * using your USD wallet balance.
   */
  subscribe(
    tier: PaidResellerTier,
    options?: { idempotencyKey?: string },
  ): Promise<SubscribeResult> {
    const idempotencyKey = options?.idempotencyKey?.trim() || `sub-${tier}-${randomUUID()}`
    return this.client.request<SubscribeResult>('POST', '/me', {
      body: { action: 'subscribe', tier },
      idempotencyKey,
    })
  }

  /**
   * Generate a new reseller API key. Immediately invalidates your previous key.
   * Store the returned `api_key` securely — it is only shown once.
   */
  rotateApiKey(): Promise<RotateApiKeyResult> {
    return this.client.request<RotateApiKeyResult>('POST', '/me', {
      body: { action: 'generate_key' },
      retrySafe: false,
    })
  }
}
