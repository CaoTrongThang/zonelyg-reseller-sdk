# ZonelyG Reseller SDK

Official client libraries and OpenAPI 3.1 contract for the **ZonelyG Reseller API v1** (`https://zonelyg.com/api/reseller/v1`).

Use these SDKs to integrate ZonelyG direct top-ups, gift cards, Steam Gifts, USDT deposits, webhooks, and P2P Market seller delivery into your shop, bot, or backend in minutes.

---

## What is inside this repository?

| Folder | Language / Runtime | Runtime Dependencies | Guide |
| --- | --- | --- | --- |
| [`sdks/typescript`](./sdks/typescript) | **TypeScript & JavaScript** (Node 18+, Bun, Deno, Workers — ESM & CJS) | **0** | [TS / JS README](./sdks/typescript/README.md) |
| [`sdks/python`](./sdks/python) | **Python 3.9+** (typed with `TypedDict` + `py.typed`) | **0** | [Python README](./sdks/python/README.md) |
| [`sdks/java`](./sdks/java) | **Java 11+** (Maven / Gradle / JitPack) | **0** | [Java README](./sdks/java/README.md) |
| [`openapi/reseller-v1.yaml`](./openapi/reseller-v1.yaml) | **OpenAPI 3.1 Spec** (Postman, Insomnia, Swagger, or codegen for PHP / Go / C# / Ruby) | — | Import directly |

Every SDK follows the **same simple design**:

1. **One client entry point** (`ZonelyGClient`) with clear groups: `account`, `services`, `steamGifts`, `orders`, `deposits`, `webhooks`, and `market`.
2. **Automatic idempotency**: `orders.create()` automatically generates a UUID `Idempotency-Key` if you don't pass one, and reuses the exact same key when retrying — so network hiccups never double-charge your balance.
3. **Safe automatic retries**: Retries `429 Too Many Requests` (respecting `Retry-After`) and temporary `5xx` / network errors automatically on safe requests.
4. **Clean responses & errors**: You get the response `data` directly (no manual `{ ok, data, error }` unwrapping). API errors throw a structured `ZonelyGApiError` with `code`, `httpStatus`, `retryable`, and `rateLimit`.
5. **Built-in webhook verification**: One function verifies `X-Webhook-Signature` using constant-time HMAC-SHA256 and parses the event safely.

---

## Prerequisites

1. Create a ZonelyG account and activate a reseller plan (**Zrone**, **Zold**, or **Zatinum**) in the Reseller Panel.
2. Generate your API key (`zlg_live_...`) from the Developer tab.
3. Keep your API key in an environment variable (`ZONELYG_API_KEY`) — **never commit it to Git or expose it in frontend browser code**.

Full interactive API docs: https://zonelyg.com/reseller-panel/docs

---

## Quickstart (5 lines)

### TypeScript / JavaScript

```ts
import { ZonelyGClient } from '@zonelyg/reseller-sdk'

const client = new ZonelyGClient({ apiKey: process.env.ZONELYG_API_KEY! })

// 1. Check wallet balance
const me = await client.account.get()
console.log(`Balance: $${me.balance_usd} (${me.tier})`)

// 2. Place a gift card order (Idempotency-Key is handled automatically)
const { order } = await client.orders.create({
  sku: 'psn_us_10',
  quantity: 1,
  external_order_id: 'shop-ord-10042',
})

// 3. Wait for completion (or receive updates via webhooks)
const done = await client.orders.waitForCompletion(order.id)
console.log(done.status, done.delivery_items)
```

### Python

```python
import os
from zonelyg_reseller import ZonelyGClient

client = ZonelyGClient(api_key=os.environ["ZONELYG_API_KEY"])

# 1. Check wallet balance
me = client.account.get()
print(f"Balance: ${me['balance_usd']} ({me['tier']})")

# 2. Place a gift card order (Idempotency-Key is handled automatically)
result = client.orders.create(
    sku="psn_us_10",
    quantity=1,
    external_order_id="shop-ord-10042",
)

# 3. Wait for completion (or receive updates via webhooks)
done = client.orders.wait_for_completion(result["order"]["id"])
print(done["status"], done["delivery_items"])
```

### Java 11+

```java
import com.zonelyg.reseller.*;
import java.time.Duration;

ZonelyGClient client = new ZonelyGClient(System.getenv("ZONELYG_API_KEY"));

// 1. Check wallet balance
Models.AccountProfile me = client.account().get();
System.out.println("Balance: $" + me.getBalanceUsd() + " (" + me.getTier() + ")");

// 2. Place a gift card order (Idempotency-Key is handled automatically)
Models.CreateOrderResult result = client.orders().create(
    Models.CreateOrderRequest.builder("psn_us_10")
        .quantity(1)
        .externalOrderId("shop-ord-10042")
        .build()
);

// 3. Wait for completion (or receive updates via webhooks)
Models.ResellerOrder done = client.orders().waitForCompletion(
    result.getOrder().getId(),
    Duration.ofSeconds(2),
    Duration.ofMinutes(2)
);
System.out.println(done.getStatus() + " " + done.getDeliveryItems().size());
```

---

## Feature Map (Same Across Every Language)

| Group | What it does | Endpoint |
| --- | --- | --- |
| **Account** (`account`) | Check balance/tier/stats (`get`), buy/extend plan (`subscribe`), rotate key (`rotateApiKey` / `rotate_api_key`) | `GET/POST /me` |
| **Services** (`services`) | Browse services (`list`), fetch SKU prices & required fields (`get`), validate player UID (`checkUid` / `check_uid`) | `GET /services`, `GET /services/:slug`, `POST /check-uid` |
| **Steam Gifts** (`steamGifts` / `steam_gifts`) | Search catalog (`list`), fetch live regional prices & SKUs (`get`) | `GET /steam-gifts`, `GET /steam-gifts/:appid` |
| **Orders** (`orders`) | Place order (`create`), list orders (`list`), get order (`get`), find by your order ID (`findByExternalId`), poll until done (`waitForCompletion`) | `POST/GET /orders`, `GET /orders/:id` |
| **Deposits** (`deposits`) | View USDT (BSC) wallet & history (`list`), create deposit invoice (`create`), verify transaction (`verify`) | `GET/POST /deposits` |
| **Webhooks** (`webhooks`) | View config (`get`), set URL (`update`), send test ping (`sendTest`), rotate signing secret (`rotateSecret`) | `GET/PUT/POST /webhooks` |
| **Market** (`market`) | Deliver codes/credentials for P2P Market seller orders (`deliverOrder` / `deliver_order`) | `POST /market/orders/:id/deliver` |

---

## Verifying Webhooks

Whenever an order changes status, ZonelyG sends a signed `POST` request with header `X-Webhook-Signature: sha256=<hex>`.

> **Important:** Always pass the **raw request body** (exact bytes/text before JSON parsing) to the verifier. Re-encoding parsed JSON can change spacing/key order and break the signature check.

**TypeScript / JavaScript:**
```ts
import { parseWebhookEvent } from '@zonelyg/reseller-sdk'

const event = parseWebhookEvent(rawBody, req.headers['x-webhook-signature'], process.env.ZONELYG_WEBHOOK_SECRET!)
if (event.event === 'order.status_changed') {
  console.log('Order update:', event.data.order_id, event.data.status)
}
```

**Python:**
```python
from zonelyg_reseller import parse_webhook_event

event = parse_webhook_event(raw_body, request.headers.get("x-webhook-signature"), os.environ["ZONELYG_WEBHOOK_SECRET"])
if event["event"] == "order.status_changed":
    print("Order update:", event["data"]["order_id"], event["data"]["status"])
```

**Java:**
```java
import com.zonelyg.reseller.*;

Models.WebhookEvent event = Webhooks.parseEvent(rawBody, signatureHeader, System.getenv("ZONELYG_WEBHOOK_SECRET"));
if ("order.status_changed".equals(event.getEvent())) {
    System.out.println("Order update: " + event.getData().get("order_id") + " -> " + event.getData().get("status"));
}
```

---

## Error Handling

Every failed API call throws a structured exception (`ZonelyGApiError` in JS/TS/Python, `ZonelyGApiException` in Java):

- `code` — machine-readable code such as `insufficient_balance`, `out_of_stock`, `invalid_server`, `rate_limited`, `sku_not_found`, `idempotency_conflict`.
- `httpStatus` / `http_status` — HTTP status code (e.g. `400`, `401`, `402`, `409`, `429`, `503`).
- `retryable` — `true` if retrying with the same `Idempotency-Key` is safe.
- `rateLimit` / `rate_limit` — parsed `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `X-RateLimit-Reset`, and `Retry-After`.

---

## Using Another Language (PHP, Go, C#, Ruby, Rust)?

Import [`openapi/reseller-v1.yaml`](./openapi/reseller-v1.yaml) directly into:

- **Postman / Insomnia** to test every endpoint immediately
- **OpenAPI Generator** (`openapi-generator-cli generate -i openapi/reseller-v1.yaml -g php|go|csharp|ruby`) to generate a typed client for any language

---

## Running Tests Locally

Each SDK includes its own mock-HTTP integration tests (no live API key or internet required):

```bash
# TypeScript / JavaScript
cd sdks/typescript && npm install && npm run build && npm test

# Python
cd sdks/python && python -m unittest discover -s tests -v

# Java (PowerShell / Bash)
cd sdks/java
mkdir -p out/main out/test
javac --release 11 -d out/main src/main/java/com/zonelyg/reseller/*.java
javac --release 11 -cp out/main -d out/test src/test/java/com/zonelyg/reseller/*.java
java -cp "out/main:out/test" com.zonelyg.reseller.ZonelyGClientTest
# On Windows PowerShell use ";" instead of ":" in -cp:
# java -cp "out/main;out/test" com.zonelyg.reseller.ZonelyGClientTest
```

---

## For Maintainers: Uploading to GitHub & Publishing Packages

### 1. Upload this project to GitHub

1. Create a new empty repository on GitHub (for example `zonelyg-reseller-sdk`).
2. From the root of this folder, push it to GitHub:
   ```bash
   git init
   git add .
   git commit -m "feat: initial TypeScript, Python, and Java reseller SDKs"
   git branch -M main
   git remote add origin https://github.com/CaoTrongThang/zonelyg-reseller-sdk.git
   git push -u origin main
   ```
3. GitHub Actions (`.github/workflows/ci.yml`) will automatically build and test all 3 SDKs on every push.

### 2. How developers can install right away (even before publishing to npm/PyPI)

- **Python**: `pip install "git+https://github.com/CaoTrongThang/zonelyg-reseller-sdk.git#subdirectory=sdks/python"`
- **JavaScript / TypeScript**: Clone or install from npm once published (`npm publish --access public` inside `sdks/typescript`).
- **Java**: Copy `sdks/java` into a Maven module, install locally with `mvn install`, or publish via Maven Central / GitHub Packages.

### 3. Publishing to official registries (optional, when ready)

- **npm (`@zonelyg/reseller-sdk`)**:
  ```bash
  cd sdks/typescript
  npm login
  npm run build
  npm publish --access public
  ```
- **PyPI (`zonelyg-reseller`)**:
  ```bash
  cd sdks/python
  pip install build twine
  python -m build
  twine upload dist/*
  ```
- **Java (Maven Central / GitHub Packages)**: Configure your `<distributionManagement>` in `sdks/java/pom.xml` and run `mvn deploy`.

---

## License

MIT — see [LICENSE](./LICENSE).
