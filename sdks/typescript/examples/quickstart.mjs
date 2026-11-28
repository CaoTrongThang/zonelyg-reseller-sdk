/**
 * Quickstart example (plain JavaScript ESM).
 *
 * Run:
 *   ZONELYG_API_KEY=zlg_live_... node examples/quickstart.mjs
 */
import { ZonelyGClient, ZonelyGApiError } from '../dist/esm/index.js'

const apiKey = process.env.ZONELYG_API_KEY
if (!apiKey) {
  console.error('Set ZONELYG_API_KEY first, e.g. ZONELYG_API_KEY=zlg_live_... node examples/quickstart.mjs')
  process.exit(1)
}

const client = new ZonelyGClient({ apiKey })

try {
  const me = await client.account.get()
  console.log(`Account: ${me.username} | Tier: ${me.tier} | Balance: $${me.balance_usd}`)

  const services = await client.services.list({ limit: 5 })
  console.log(`Available services (${services.total} total):`)
  for (const svc of services.items) {
    console.log(`  - ${svc.slug}: ${svc.name} (uidCheck=${svc.supports_uid_check})`)
  }
} catch (err) {
  if (err instanceof ZonelyGApiError) {
    console.error(`ZonelyG API error [${err.code}] HTTP ${err.httpStatus}: ${err.message}`)
  } else {
    console.error(err)
  }
  process.exit(1)
}
