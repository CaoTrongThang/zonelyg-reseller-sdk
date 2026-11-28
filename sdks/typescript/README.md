# ZonelyG Reseller SDK for TypeScript & JavaScript

Official zero-dependency SDK for **Node.js 18+**, **Bun**, **Deno**, and **Cloudflare Workers**. Ships both **ESM** (`import`) and **CommonJS** (`require`) with full TypeScript types.

## Install

Once published to npm:
```bash
npm install @zonelyg/reseller-sdk
# or
pnpm add @zonelyg/reseller-sdk
```

Or build from this repository:
```bash
cd sdks/typescript
npm install
npm run build
```

## Quickstart

### TypeScript / ESM (`import`)

```ts
import { ZonelyGClient, ZonelyGApiError } from '@zonelyg/reseller-sdk'

const client = new ZonelyGClient({
  apiKey: process.env.ZONELYG_API_KEY!,
  // Optional overrides:
  // baseUrl: 'https://zonelyg.com/api/reseller/v1',
  // timeoutMs: 30_000,
  // maxRetries: 2,
})

// Check account & balance
const me = await client.account.get()
console.log(`Logged in as ${me.username} — Balance: $${me.balance_usd}`)

// List services and inspect SKUs
const { items } = await client.services.list({ type: 'topup', search: 'genshin' })
const detail = await client.services.get(items[0].slug, { locale: 'en-US' })
console.log('First SKU:', detail.products[0])

// Validate a player UID before ordering
const uidCheck = await client.services.checkUid({
  service_slug: 'genshin-impact',
  uid: '801234567',
  server: 'asia',
})
if (!uidCheck.valid) throw new Error('Invalid UID')

// Place an order (UUID Idempotency-Key is generated automatically if omitted)
try {
  const { order, replayed } = await client.orders.create(
    {
      sku: 'genshin_welkin',
      quantity: 1,
      external_order_id: 'shop-ord-10041',
      fields: { uid: '801234567', server: 'asia' },
    },
    // Optional: pass your own stable key so retries across crashes never double-charge
    { idempotencyKey: 'ord-shop-10041' },
  )

  console.log('Created:', order.id, 'replayed:', replayed)

  // Poll until completed / failed / refunded (or use webhooks in production)
  const finalOrder = await client.orders.waitForCompletion(order.id)
  console.log('Final status:', finalOrder.status, finalOrder.delivery_items)
} catch (err) {
  if (err instanceof ZonelyGApiError) {
    console.error(`API error ${err.code} (HTTP ${err.httpStatus}, retryable=${err.retryable}): ${err.message}`)
  } else {
    throw err
  }
}
```

### CommonJS (`require`)

```js
const { ZonelyGClient } = require('@zonelyg/reseller-sdk')

const client = new ZonelyGClient(process.env.ZONELYG_API_KEY)
client.account.get().then((me) => console.log(me.balance_usd))
```

## Steam Gifts

```ts
// 1. Search Steam catalog
const catalog = await client.steamGifts.list({ q: 'wukong' })
const appId = catalog.items[0].appid

// 2. Get live reseller pricing & packages
const game = await client.steamGifts.get(appId)
const pkg = game.packages[0]

// 3. Place Steam Gift order
const { order } = await client.orders.create({
  sku: pkg.sku,
  external_order_id: 'shop-steam-1',
  fields: {
    invite_url: 'https://s.team/p/abcd-efgh/JKLMNPQR',
    steam_region: 'VN',
  },
})
```

## Deposits (USDT on BSC)

```ts
// Create a deposit invoice
const invoice = await client.deposits.create(50)
console.log(`Send EXACTLY ${invoice.exact_amount_usdt} USDT (BSC) to ${invoice.wallet_address}`)

// Verify after broadcasting on-chain
const check = await client.deposits.verify({
  request_id: invoice.request_id,
  tx_hash: '0x...',
})
console.log(check.status, check.credited_usd)
```

## Webhook Setup & Signature Verification

```ts
import { parseWebhookEvent, ZonelyGWebhookSignatureError } from '@zonelyg/reseller-sdk'

// Configure webhook URL once (save signing_secret securely!)
const setup = await client.webhooks.update({
  url: 'https://your-shop.example/webhooks/zonelyg',
  enabled: true,
})
console.log('Save this secret:', setup.signing_secret)

// In your HTTP handler (Next.js App Router / Fetch / Express raw body):
export async function POST(req: Request) {
  const rawBody = await req.text()
  const sig = req.headers.get('x-webhook-signature')

  try {
    const event = parseWebhookEvent(rawBody, sig, process.env.ZONELYG_WEBHOOK_SECRET!)
    if (event.event === 'order.status_changed') {
      console.log('Order', event.data.order_id, 'is now', event.data.status)
    }
    return new Response('ok', { status: 200 })
  } catch (err) {
    if (err instanceof ZonelyGWebhookSignatureError) {
      return new Response('Invalid signature', { status: 401 })
    }
    throw err
  }
}
```

## Examples & Tests

See [`examples/`](./examples):
- [`examples/quickstart.mjs`](./examples/quickstart.mjs)
- [`examples/topup-order.ts`](./examples/topup-order.ts)
- [`examples/webhook-server.mjs`](./examples/webhook-server.mjs)

Run the local test suite:
```bash
npm install
npm run build
npm test
```
