# ZonelyG Reseller SDK for Python

Official zero-dependency Python 3.9+ SDK for the **ZonelyG Reseller API v1**. Uses only the Python standard library (`urllib`, `hmac`, `hashlib`, `json`) and ships full `TypedDict` type hints (`py.typed`).

## Install

Directly from GitHub:
```bash
pip install "git+https://github.com/CaoTrongThang/zonelyg-reseller-sdk.git#subdirectory=sdks/python"
```

Or locally from this repository:
```bash
pip install ./sdks/python
```

Once published to PyPI:
```bash
pip install zonelyg-reseller
```

## Quickstart

```python
import os
from zonelyg_reseller import ZonelyGClient, ZonelyGApiError

client = ZonelyGClient(
    api_key=os.environ["ZONELYG_API_KEY"],
    # Optional overrides:
    # base_url="https://zonelyg.com/api/reseller/v1",
    # timeout=30.0,
    # max_retries=2,
)

# 1. Check account & balance
me = client.account.get()
print(f"Logged in as {me['username']} — Balance: ${me['balance_usd']}")

# 2. Browse services & check a player UID
services = client.services.list(type="topup", search="genshin")
detail = client.services.get(services["items"][0]["slug"], locale="en-US")
print("First SKU:", detail["products"][0]["sku"], detail["products"][0]["price_usd"])

uid = client.services.check_uid("genshin-impact", "801234567", server="asia")
if not uid["valid"]:
    raise ValueError("Invalid player UID")

# 3. Place an order (Idempotency-Key is generated automatically if omitted)
try:
    result = client.orders.create(
        sku="genshin_welkin",
        quantity=1,
        external_order_id="shop-ord-10041",
        fields={"uid": "801234567", "server": "asia"},
        idempotency_key="ord-shop-10041",  # optional but recommended in production
    )
    order = result["order"]
    print("Created order:", order["id"], "status:", order["status"])

    # 4. Wait for completion (or handle updates via webhooks)
    final_order = client.orders.wait_for_completion(order["id"])
    print("Done:", final_order["status"], final_order["delivery_items"])
except ZonelyGApiError as err:
    print(f"API error {err.code} (HTTP {err.http_status}, retryable={err.retryable}): {err.api_message}")
```

## Steam Gifts

```python
catalog = client.steam_gifts.list(q="wukong")
game = client.steam_gifts.get(catalog["items"][0]["appid"])
sku = game["packages"][0]["sku"]

result = client.orders.create(
    sku=sku,
    external_order_id="shop-steam-1",
    fields={
        "invite_url": "https://s.team/p/abcd-efgh/JKLMNPQR",
        "steam_region": "VN",
    },
)
print(result["order"]["id"])
```

## Deposits (USDT on BSC)

```python
invoice = client.deposits.create(50)
print(f"Send EXACTLY {invoice['exact_amount_usdt']} USDT (BSC) to {invoice['wallet_address']}")

check = client.deposits.verify(request_id=invoice["request_id"], tx_hash="0x...")
print(check["status"], check.get("credited_usd"))
```

## Webhook Verification (FastAPI / Flask / Django)

```python
import os
from zonelyg_reseller import parse_webhook_event, ZonelyGWebhookSignatureError

# Always pass the raw request body bytes (not request.json())
try:
    event = parse_webhook_event(
        raw_body,
        request.headers.get("x-webhook-signature"),
        os.environ["ZONELYG_WEBHOOK_SECRET"],
    )
except ZonelyGWebhookSignatureError:
    # Return HTTP 401
    ...

if event["event"] == "order.status_changed":
    order_data = event["data"]
    print("Order update:", order_data["order_id"], order_data["status"])
```

## Examples & Tests

See [`examples/`](./examples):
- [`examples/quickstart.py`](./examples/quickstart.py)
- [`examples/webhook_fastapi.py`](./examples/webhook_fastapi.py)

Run unit tests:
```bash
cd sdks/python
python -m unittest discover -s tests -v
```
