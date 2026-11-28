"""FastAPI webhook receiver example (requires `fastapi` + `uvicorn` in your own app)."""
import os
from fastapi import FastAPI, HTTPException, Request

from zonelyg_reseller import ZonelyGWebhookSignatureError, parse_webhook_event

app = FastAPI()


@app.post("/webhooks/zonelyg")
async def zonelyg_webhook(request: Request):
    raw_body = await request.body()
    signature = request.headers.get("x-webhook-signature")
    secret = os.environ["ZONELYG_WEBHOOK_SECRET"]

    try:
        event = parse_webhook_event(raw_body, signature, secret)
    except ZonelyGWebhookSignatureError as exc:
        raise HTTPException(status_code=401, detail=str(exc)) from exc

    if event["event"] == "order.status_changed":
        order = event["data"]
        print(f"Order {order['order_id']} -> {order['status']}")
        # TODO: update your database idempotently using event["event_id"]
    elif event["event"] == "webhook.test":
        print("Webhook test ping:", event["data"].get("message"))

    return {"received": True}
