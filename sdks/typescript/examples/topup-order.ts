/**
 * End-to-end direct top-up example in TypeScript:
 *   1. Inspect SKU price & required fields
 *   2. Verify the player UID
 *   3. Place the order with a deterministic Idempotency-Key
 *   4. Poll until completion
 */
import { ZonelyGApiError, ZonelyGClient } from '@zonelyg/reseller-sdk'

async function main() {
  const client = new ZonelyGClient({
    apiKey: process.env.ZONELYG_API_KEY!,
  })

  const serviceSlug = 'genshin-impact'
  const sku = 'genshin_welkin'
  const uid = '801234567'
  const server = 'asia'
  const shopOrderId = 'shop-ord-10041'

  // 1. Check live SKU pricing & stock
  const detail = await client.services.get(serviceSlug, { sku })
  const product = detail.products[0]
  if (!product || !product.in_stock) {
    throw new Error(`SKU ${sku} is unavailable or out of stock`)
  }
  console.log(`Buying ${product.name} at $${product.price_usd}`)

  // 2. Validate player UID before charging
  const check = await client.services.checkUid({ service_slug: serviceSlug, uid, server })
  if (!check.valid) {
    throw new Error(`Player UID ${uid} (${server}) is invalid`)
  }
  console.log(`Verified player: ${check.player_name ?? '(no name returned)'}`)

  // 3. Place the order using your shop order ID as the Idempotency-Key
  const { order } = await client.orders.create(
    {
      sku,
      quantity: 1,
      external_order_id: shopOrderId,
      fields: { uid, server },
    },
    { idempotencyKey: `topup-${shopOrderId}` },
  )
  console.log(`Order created: ${order.id} (status: ${order.status})`)

  // 4. Wait until finished (in production, prefer webhooks for high volume)
  const completed = await client.orders.waitForCompletion(order.id)
  console.log(`Final status: ${completed.status}`, completed.delivery_items)
}

main().catch((err) => {
  if (err instanceof ZonelyGApiError) {
    console.error(`[${err.code}] HTTP ${err.httpStatus} (retryable=${err.retryable}): ${err.message}`)
  } else {
    console.error(err)
  }
  process.exit(1)
})
