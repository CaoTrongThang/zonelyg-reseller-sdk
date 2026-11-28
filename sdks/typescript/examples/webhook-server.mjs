/**
 * Minimal zero-dependency Node.js webhook receiver example.
 *
 * Run:
 *   ZONELYG_WEBHOOK_SECRET=whsec_... node examples/webhook-server.mjs
 */
import http from 'node:http'
import { parseWebhookEvent, ZonelyGWebhookSignatureError } from '../dist/esm/index.js'

const secret = process.env.ZONELYG_WEBHOOK_SECRET || ''
const port = Number(process.env.PORT || 8787)

if (!secret) {
  console.error('Set ZONELYG_WEBHOOK_SECRET before starting the webhook server.')
  process.exit(1)
}

const server = http.createServer((req, res) => {
  if (req.method !== 'POST' || req.url !== '/webhooks/zonelyg') {
    res.writeHead(404)
    res.end('Not found')
    return
  }

  const chunks = []
  req.on('data', (chunk) => chunks.push(chunk))
  req.on('end', () => {
    const rawBody = Buffer.concat(chunks)
    const signature = req.headers['x-webhook-signature']
    const sigHeader = Array.isArray(signature) ? signature[0] : signature

    try {
      const event = parseWebhookEvent(rawBody, sigHeader, secret)

      if (event.event === 'order.status_changed') {
        console.log(
          `[Webhook] Order ${event.data.order_id} (${event.data.external_order_id ?? 'no ext id'}) -> ${event.data.status}`,
        )
        // TODO: mark order completed/failed in your database using event.event_id for deduplication
      } else if (event.event === 'webhook.test') {
        console.log('[Webhook] Received test ping:', event.data.message)
      }

      res.writeHead(200, { 'Content-Type': 'application/json' })
      res.end(JSON.stringify({ received: true }))
    } catch (err) {
      if (err instanceof ZonelyGWebhookSignatureError) {
        console.warn('[Webhook] Rejected invalid signature')
        res.writeHead(401)
        res.end('Invalid signature')
        return
      }
      console.error(err)
      res.writeHead(500)
      res.end('Internal error')
    }
  })
})

server.listen(port, () => {
  console.log(`Listening for ZonelyG webhooks on http://localhost:${port}/webhooks/zonelyg`)
})
