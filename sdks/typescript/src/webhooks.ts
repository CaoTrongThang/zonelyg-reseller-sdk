import { createHmac, timingSafeEqual } from 'node:crypto'
import { ZonelyGWebhookSignatureError } from './errors.js'
import type { ZonelyGWebhookEvent } from './types.js'

function toUtf8Buffer(rawBody: string | Uint8Array): Buffer {
  return typeof rawBody === 'string' ? Buffer.from(rawBody, 'utf8') : Buffer.from(rawBody)
}

/**
 * Computes the `X-Webhook-Signature` header value (`sha256=<hex>`) for a raw payload.
 * Useful when writing unit tests for your webhook endpoint.
 */
export function computeWebhookSignature(rawBody: string | Uint8Array, secret: string): string {
  const digest = createHmac('sha256', secret).update(toUtf8Buffer(rawBody)).digest('hex')
  return `sha256=${digest}`
}

/**
 * Verifies a ZonelyG `X-Webhook-Signature` header using constant-time HMAC-SHA256.
 * Always pass the exact raw request body string or bytes (do not re-serialize parsed JSON).
 */
export function verifyWebhookSignature(
  rawBody: string | Uint8Array,
  signatureHeader: string | null | undefined,
  secret: string | null | undefined,
): boolean {
  if (!signatureHeader || !secret) return false

  let provided = signatureHeader.trim()
  if (provided.toLowerCase().startsWith('sha256=')) {
    provided = provided.slice(7)
  }
  provided = provided.trim().toLowerCase()

  const expected = createHmac('sha256', secret).update(toUtf8Buffer(rawBody)).digest('hex')
  if (provided.length !== expected.length) return false

  return timingSafeEqual(Buffer.from(expected, 'utf8'), Buffer.from(provided, 'utf8'))
}

/**
 * Verifies the webhook signature and parses the JSON event payload.
 * Throws `ZonelyGWebhookSignatureError` if verification fails or the body is invalid JSON.
 */
export function parseWebhookEvent(
  rawBody: string | Uint8Array,
  signatureHeader: string | null | undefined,
  secret: string | null | undefined,
): ZonelyGWebhookEvent {
  if (!verifyWebhookSignature(rawBody, signatureHeader, secret)) {
    throw new ZonelyGWebhookSignatureError('Invalid ZonelyG webhook signature')
  }

  const text = typeof rawBody === 'string' ? rawBody : Buffer.from(rawBody).toString('utf8')
  let parsed: unknown
  try {
    parsed = JSON.parse(text)
  } catch {
    throw new ZonelyGWebhookSignatureError('Webhook body is not valid JSON')
  }

  if (
    !parsed ||
    typeof parsed !== 'object' ||
    typeof (parsed as { event?: unknown }).event !== 'string'
  ) {
    throw new ZonelyGWebhookSignatureError('Webhook payload is missing an "event" field')
  }

  return parsed as ZonelyGWebhookEvent
}
