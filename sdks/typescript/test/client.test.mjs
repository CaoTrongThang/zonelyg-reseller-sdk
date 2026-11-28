import assert from 'node:assert/strict'
import http from 'node:http'
import { createRequire } from 'node:module'
import test from 'node:test'
import {
  ZonelyGApiError,
  ZonelyGClient,
  ZonelyGWebhookSignatureError,
  computeWebhookSignature,
  parseWebhookEvent,
  verifyWebhookSignature,
} from '../dist/esm/index.js'

function startMockServer(handler) {
  return new Promise((resolve) => {
    const server = http.createServer((req, res) => {
      const chunks = []
      req.on('data', (c) => chunks.push(c))
      req.on('end', () => {
        const rawBody = Buffer.concat(chunks).toString('utf8')
        const body = rawBody ? JSON.parse(rawBody) : null
        handler(req, res, body)
      })
    })
    server.listen(0, '127.0.0.1', () => {
      const addr = server.address()
      resolve({
        baseUrl: `http://127.0.0.1:${addr.port}/api/reseller/v1`,
        close: () => new Promise((done) => server.close(done)),
      })
    })
  })
}

function sendJson(res, status, payload, extraHeaders = {}) {
  res.writeHead(status, {
    'Content-Type': 'application/json',
    'X-RateLimit-Limit': '60',
    'X-RateLimit-Remaining': '59',
    'X-RateLimit-Reset': '1763466180',
    ...extraHeaders,
  })
  res.end(JSON.stringify(payload))
}

test('CommonJS build loads and exports ZonelyGClient & webhook helpers', () => {
  const require = createRequire(import.meta.url)
  const cjs = require('../dist/cjs/index.js')
  assert.equal(typeof cjs.ZonelyGClient, 'function')
  assert.equal(typeof cjs.verifyWebhookSignature, 'function')
  assert.equal(typeof cjs.parseWebhookEvent, 'function')
})

test('account, services, steamGifts, orders, deposits, webhooks, and market endpoints', async () => {
  let orderPollCount = 0
  const seen = []

  const mock = await startMockServer((req, res, body) => {
    const url = new URL(req.url, 'http://127.0.0.1')
    seen.push({
      method: req.method,
      path: url.pathname,
      search: url.search,
      apiKey: req.headers['x-api-key'],
      idempotencyKey: req.headers['idempotency-key'],
      body,
    })

    if (req.method === 'GET' && url.pathname === '/api/reseller/v1/me') {
      return sendJson(res, 200, {
        ok: true,
        data: {
          id: 'u1',
          username: 'partner_shop',
          email: 'ops@example.com',
          tier: 'gold',
          is_reseller: true,
          steam_gift_enabled: true,
          subscription_expires_at: '2026-12-31T00:00:00.000Z',
          balance_usd: '100.000000',
          balance_micros: 100000000,
          currency: 'USD',
          api_key_prefix: 'zlg_live_123...abcd',
          webhook: { url: null, enabled: false, has_secret: false },
          stats: {
            month_key: '2026-11',
            monthly: { spent_micros: 0, spent_usd: '0.00', completed: 0, failed: 0, refunded: 0 },
            all_time: { spent_micros: 0, spent_usd: '0.00', completed: 0, failed: 0, refunded: 0 },
          },
          plans: [],
        },
      })
    }

    if (req.method === 'GET' && url.pathname === '/api/reseller/v1/services') {
      return sendJson(res, 200, {
        ok: true,
        data: {
          items: [
            {
              slug: 'genshin-impact',
              name: 'Genshin Impact',
              localized_name: 'Genshin Impact',
              thumbnail_url: null,
              supports_uid_check: true,
              only_sell_from_stock: false,
              servers: [{ code: 'asia', label: 'Asia' }],
            },
          ],
          page: 1,
          limit: 20,
          total: 1,
          total_pages: 1,
        },
      })
    }

    if (req.method === 'GET' && url.pathname === '/api/reseller/v1/services/genshin-impact') {
      return sendJson(res, 200, {
        ok: true,
        data: {
          service: {
            slug: 'genshin-impact',
            name: 'Genshin Impact',
            localized_name: 'Genshin Impact',
            thumbnail_url: null,
            supports_uid_check: true,
            only_sell_from_stock: false,
            servers: [{ code: 'asia', label: 'Asia' }],
          },
          products: [
            {
              sku: 'genshin_welkin',
              name: 'Welkin Moon',
              localized_name: 'Welkin Moon',
              fulfillment_type: 'topup',
              price_usd: '3.85',
              retail_price_usd: '4.29',
              in_stock: true,
              min_quantity: 1,
              max_quantity: 1,
              required_fields: [],
            },
          ],
          page: 1,
          limit: 20,
          total: 1,
          total_pages: 1,
          has_next_page: false,
        },
      })
    }

    if (req.method === 'POST' && url.pathname === '/api/reseller/v1/check-uid') {
      return sendJson(res, 200, { ok: true, data: { valid: true, player_name: 'Traveler' } })
    }

    if (req.method === 'GET' && url.pathname === '/api/reseller/v1/steam-gifts') {
      return sendJson(res, 200, {
        ok: true,
        data: {
          items: [{ appid: 2358720, name: 'Black Myth: Wukong', thumbnail_url: 'https://img/1.jpg' }],
          page: 1,
          limit: 24,
          total: 1,
          total_pages: 1,
          featured: true,
        },
      })
    }

    if (req.method === 'GET' && url.pathname === '/api/reseller/v1/steam-gifts/2358720') {
      return sendJson(res, 200, {
        ok: true,
        data: {
          appid: 2358720,
          name: 'Black Myth: Wukong',
          thumbnail_url: 'https://img/1.jpg',
          store_url: 'https://store.steampowered.com/app/2358720/',
          required_fields: [],
          packages: [
            {
              sku: 'steam_gift_2358720_987654',
              sub_id: 987654,
              name: 'Standard',
              regions: [{ region: 'VN', price_usd: '44.90', retail_price_usd: '46.50' }],
            },
          ],
        },
      })
    }

    if (req.method === 'POST' && url.pathname === '/api/reseller/v1/orders') {
      return sendJson(res, 201, {
        ok: true,
        data: {
          order: {
            id: 'ord_1',
            external_order_id: body.external_order_id ?? null,
            sku: body.sku,
            service_slug: 'genshin-impact',
            service_name: 'Genshin Impact',
            product_name: 'Welkin Moon',
            thumbnail_url: null,
            fulfillment_type: 'topup',
            quantity: body.quantity ?? 1,
            status: 'processing',
            charged_usd: '3.850000',
            delivery_items: [],
            status_history: [{ status: 'processing', at: '2026-11-28T00:00:00Z' }],
            webhook_status: 'none',
            created_at: '2026-11-28T00:00:00Z',
            updated_at: '2026-11-28T00:00:00Z',
          },
          replayed: false,
        },
      })
    }

    if (req.method === 'GET' && url.pathname === '/api/reseller/v1/orders/ord_1') {
      orderPollCount += 1
      const status = orderPollCount >= 2 ? 'completed' : 'processing'
      return sendJson(res, 200, {
        ok: true,
        data: {
          order: {
            id: 'ord_1',
            external_order_id: 'shop-101',
            sku: 'genshin_welkin',
            service_slug: 'genshin-impact',
            service_name: 'Genshin Impact',
            product_name: 'Welkin Moon',
            thumbnail_url: null,
            fulfillment_type: 'topup',
            quantity: 1,
            status,
            charged_usd: '3.850000',
            delivery_items: status === 'completed' ? [{ type: 'code', value: 'CODE-123' }] : [],
            status_history: [],
            webhook_status: 'delivered',
            created_at: '2026-11-28T00:00:00Z',
            updated_at: '2026-11-28T00:00:05Z',
          },
        },
      })
    }

    if (req.method === 'POST' && url.pathname === '/api/reseller/v1/deposits') {
      if (body.action === 'create') {
        return sendJson(res, 201, {
          ok: true,
          data: {
            request_id: 'dep_1',
            coin: 'USDT',
            network: 'BSC',
            wallet_address: '0xabc',
            exact_amount_usdt: '50.012300',
            expires_at: '2026-11-28T01:00:00Z',
          },
        })
      }
      return sendJson(res, 200, {
        ok: true,
        data: { verified: true, status: 'completed', tx_hash: body.tx_hash, credited_usd: 50 },
      })
    }

    if (req.method === 'PUT' && url.pathname === '/api/reseller/v1/webhooks') {
      return sendJson(res, 200, {
        ok: true,
        data: { url: body.url, enabled: body.enabled ?? true, signing_secret: 'whsec_test123' },
      })
    }

    if (req.method === 'POST' && url.pathname === '/api/reseller/v1/market/orders/mkt_1/deliver') {
      return sendJson(res, 200, {
        ok: true,
        data: { order_id: 'mkt_1', order_code: 'MKT-001', delivered_count: body.delivered_secrets.length },
      })
    }

    sendJson(res, 404, { ok: false, error: { code: 'not_found', message: 'Not found', retryable: false } })
  })

  try {
    const client = new ZonelyGClient({
      apiKey: 'zlg_live_test_key_1234567890abcdef123456',
      baseUrl: mock.baseUrl,
    })

    const me = await client.account.get()
    assert.equal(me.username, 'partner_shop')
    assert.equal(client.lastRateLimit?.limit, 60)

    const svcs = await client.services.list({ type: 'topup', search: 'genshin' })
    assert.equal(svcs.items[0]?.slug, 'genshin-impact')

    const detail = await client.services.get('genshin-impact', { locale: 'en-US' })
    assert.equal(detail.products[0]?.sku, 'genshin_welkin')

    const check = await client.services.checkUid({ service_slug: 'genshin-impact', uid: '801234567', server: 'asia' })
    assert.equal(check.valid, true)
    assert.equal(check.player_name, 'Traveler')

    const steamList = await client.steamGifts.list({ featured: true })
    assert.equal(steamList.items[0]?.appid, 2358720)

    const steamDetail = await client.steamGifts.get(2358720)
    assert.equal(steamDetail.packages[0]?.sku, 'steam_gift_2358720_987654')

    const created = await client.orders.create({
      sku: 'genshin_welkin',
      external_order_id: 'shop-101',
      fields: { uid: '801234567', server: 'asia' },
    })
    assert.equal(created.order.id, 'ord_1')
    assert.equal(created.replayed, false)

    const orderReq = seen.find((r) => r.method === 'POST' && r.path === '/api/reseller/v1/orders')
    assert.ok(orderReq?.idempotencyKey && orderReq.idempotencyKey.length >= 16)

    const finalOrder = await client.orders.waitForCompletion('ord_1', {
      pollIntervalMs: 250,
      timeoutMs: 5000,
    })
    assert.equal(finalOrder.status, 'completed')
    assert.equal(finalOrder.delivery_items[0]?.value, 'CODE-123')

    const dep = await client.deposits.create(50)
    assert.equal(dep.request_id, 'dep_1')
    const verified = await client.deposits.verify({ request_id: 'dep_1', tx_hash: '0xhash' })
    assert.equal(verified.verified, true)

    const wh = await client.webhooks.update({ url: 'https://shop.example/webhooks', enabled: true })
    assert.equal(wh.signing_secret, 'whsec_test123')

    const delivered = await client.market.deliverOrder('mkt_1', { delivered_secrets: ['KEY-1', 'KEY-2'] })
    assert.equal(delivered.delivered_count, 2)
  } finally {
    await mock.close()
  }
})

test('retries idempotent POST /orders on 503 reusing the exact same Idempotency-Key', async () => {
  const idemKeys = []
  let attempts = 0

  const mock = await startMockServer((req, res) => {
    attempts += 1
    idemKeys.push(req.headers['idempotency-key'])
    if (attempts === 1) {
      return sendJson(res, 503, {
        ok: false,
        error: { code: 'service_unavailable', message: 'Temporary error', retryable: true },
      })
    }
    return sendJson(res, 201, {
      ok: true,
      data: {
        order: {
          id: 'ord_retry_1',
          external_order_id: null,
          sku: 'psn_us_10',
          service_slug: 'psn-us',
          service_name: 'PSN',
          product_name: 'PSN $10',
          thumbnail_url: null,
          fulfillment_type: 'gift_card',
          quantity: 1,
          status: 'completed',
          charged_usd: '9.450000',
          delivery_items: [{ type: 'code', value: 'PSN-1234' }],
          status_history: [],
          webhook_status: 'none',
          created_at: '2026-11-28T00:00:00Z',
          updated_at: '2026-11-28T00:00:00Z',
        },
        replayed: false,
      },
    })
  })

  try {
    const client = new ZonelyGClient({
      apiKey: 'zlg_live_test_key_1234567890abcdef123456',
      baseUrl: mock.baseUrl,
      maxRetries: 2,
    })
    const res = await client.orders.create({ sku: 'psn_us_10' })
    assert.equal(res.order.id, 'ord_retry_1')
    assert.equal(attempts, 2)
    assert.equal(idemKeys[0], idemKeys[1])
  } finally {
    await mock.close()
  }
})

test('throws structured ZonelyGApiError on non-retryable 402 without retrying', async () => {
  let attempts = 0
  const mock = await startMockServer((_req, res) => {
    attempts += 1
    return sendJson(res, 402, {
      ok: false,
      error: { code: 'insufficient_balance', message: 'Insufficient wallet balance', retryable: false },
    })
  })

  try {
    const client = new ZonelyGClient({
      apiKey: 'zlg_live_test_key_1234567890abcdef123456',
      baseUrl: mock.baseUrl,
      maxRetries: 2,
    })

    await assert.rejects(
      () => client.orders.create({ sku: 'psn_us_10' }),
      (err) => {
        assert.ok(err instanceof ZonelyGApiError)
        assert.equal(err.code, 'insufficient_balance')
        assert.equal(err.httpStatus, 402)
        assert.equal(err.retryable, false)
        return true
      },
    )
    assert.equal(attempts, 1)
  } finally {
    await mock.close()
  }
})

test('webhook signature verification & event parsing', () => {
  const secret = 'whsec_super_secret_12345'
  const rawBody = JSON.stringify({
    event: 'order.status_changed',
    event_id: 'evt_ord_1_completed',
    timestamp: '2026-11-28T00:00:00.000Z',
    data: { id: 'ord_1', order_id: 'ord_1', status: 'completed' },
  })
  const sig = computeWebhookSignature(rawBody, secret)
  assert.ok(sig.startsWith('sha256='))
  assert.equal(verifyWebhookSignature(rawBody, sig, secret), true)
  assert.equal(verifyWebhookSignature(Buffer.from(rawBody), sig.toUpperCase(), secret), true)
  assert.equal(verifyWebhookSignature(`${rawBody} `, sig, secret), false)
  assert.equal(verifyWebhookSignature(rawBody, 'sha256=deadbeef', secret), false)

  const parsed = parseWebhookEvent(rawBody, sig, secret)
  assert.equal(parsed.event, 'order.status_changed')
  assert.equal(parsed.data.order_id, 'ord_1')

  assert.throws(
    () => parseWebhookEvent(rawBody, 'sha256=wrong', secret),
    ZonelyGWebhookSignatureError,
  )
})
