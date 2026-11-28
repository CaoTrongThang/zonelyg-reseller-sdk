import type { ZonelyGClient } from '../client.js'
import type {
  RotateWebhookSecretResult,
  UpdateWebhookParams,
  UpdateWebhookResult,
  WebhookConfig,
  WebhookTestResult,
} from '../types.js'

export class WebhooksResource {
  constructor(private readonly client: ZonelyGClient) {}

  /** Get your current reseller webhook URL, enabled flag, and secret status. */
  get(): Promise<WebhookConfig> {
    return this.client.request<WebhookConfig>('GET', '/webhooks')
  }

  /**
   * Save or update your reseller webhook URL.
   * On first setup, the response includes `signing_secret` (shown only once).
   */
  update(params: UpdateWebhookParams): Promise<UpdateWebhookResult> {
    return this.client.request<UpdateWebhookResult>('PUT', '/webhooks', {
      body: {
        url: params.url,
        ...(params.enabled !== undefined ? { enabled: params.enabled } : {}),
      },
    })
  }

  /** Send a signed `webhook.test` event to your configured webhook URL. */
  sendTest(): Promise<WebhookTestResult> {
    return this.client.request<WebhookTestResult>('POST', '/webhooks', {
      body: { action: 'test' },
      retrySafe: false,
    })
  }

  /** Rotate your webhook signing secret. Save the returned `signing_secret` immediately. */
  rotateSecret(): Promise<RotateWebhookSecretResult> {
    return this.client.request<RotateWebhookSecretResult>('POST', '/webhooks', {
      body: { action: 'rotate_secret' },
      retrySafe: false,
    })
  }
}
