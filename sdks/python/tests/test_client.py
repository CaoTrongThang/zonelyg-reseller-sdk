from __future__ import annotations

import json
import threading
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from typing import Any, Callable, Dict, List, Tuple
from urllib.parse import urlparse

from zonelyg_reseller import (
    ZonelyGApiError,
    ZonelyGClient,
    ZonelyGWebhookSignatureError,
    compute_webhook_signature,
    parse_webhook_event,
    verify_webhook_signature,
)


def _start_mock_server(
    handler_fn: Callable[[str, str, Dict[str, str], Any], Tuple[int, Dict[str, Any], Dict[str, str]]]
) -> Tuple[ThreadingHTTPServer, str]:
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, format: str, *args: Any) -> None:
            return None

        def _dispatch(self) -> None:
            length = int(self.headers.get("Content-Length", "0") or "0")
            raw = self.rfile.read(length).decode("utf-8") if length > 0 else ""
            body = json.loads(raw) if raw else None
            parsed = urlparse(self.path)
            status, payload, extra_headers = handler_fn(
                self.command,
                parsed.path + (f"?{parsed.query}" if parsed.query else ""),
                {k.lower(): v for k, v in self.headers.items()},
                body,
            )
            encoded = json.dumps(payload).encode("utf-8")
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(encoded)))
            self.send_header("X-RateLimit-Limit", "60")
            self.send_header("X-RateLimit-Remaining", "58")
            self.send_header("X-RateLimit-Reset", "1763466180")
            for k, v in extra_headers.items():
                self.send_header(k, v)
            self.end_headers()
            self.wfile.write(encoded)

        do_GET = _dispatch
        do_POST = _dispatch
        do_PUT = _dispatch

    server = ThreadingHTTPServer(("127.0.0.1", 0), Handler)
    port = server.server_address[1]
    thread = threading.Thread(target=server.serve_forever, daemon=True)
    thread.start()
    return server, f"http://127.0.0.1:{port}/api/reseller/v1"


class ZonelyGClientTests(unittest.TestCase):
    def test_full_endpoints_and_wait_for_completion(self) -> None:
        polls = 0
        seen_idem: List[str] = []

        def handle(method: str, path_with_q: str, headers: Dict[str, str], body: Any):
            nonlocal polls
            path = path_with_q.split("?", 1)[0]

            if method == "GET" and path == "/api/reseller/v1/me":
                return 200, {"ok": True, "data": {"id": "u1", "username": "partner_py", "tier": "gold", "balance_usd": "88.500000"}}, {}

            if method == "GET" and path == "/api/reseller/v1/services":
                return 200, {"ok": True, "data": {"items": [{"slug": "genshin-impact", "name": "Genshin Impact"}], "page": 1, "limit": 20, "total": 1, "total_pages": 1}}, {}

            if method == "GET" and path == "/api/reseller/v1/services/genshin-impact":
                return 200, {"ok": True, "data": {"service": {"slug": "genshin-impact"}, "products": [{"sku": "genshin_welkin", "price_usd": "3.85"}], "page": 1, "limit": 20, "total": 1, "total_pages": 1, "has_next_page": False}}, {}

            if method == "POST" and path == "/api/reseller/v1/check-uid":
                return 200, {"ok": True, "data": {"valid": True, "player_name": "Traveler"}}, {}

            if method == "GET" and path == "/api/reseller/v1/steam-gifts":
                return 200, {"ok": True, "data": {"items": [{"appid": 2358720, "name": "Black Myth: Wukong"}], "page": 1, "limit": 24, "total": 1, "total_pages": 1, "featured": True}}, {}

            if method == "GET" and path == "/api/reseller/v1/steam-gifts/2358720":
                return 200, {"ok": True, "data": {"appid": 2358720, "name": "Black Myth: Wukong", "packages": [{"sku": "steam_gift_2358720_987654", "regions": []}]}}, {}

            if method == "POST" and path == "/api/reseller/v1/orders":
                seen_idem.append(headers.get("idempotency-key", ""))
                return 201, {"ok": True, "data": {"order": {"id": "ord_py_1", "sku": body["sku"], "status": "processing", "delivery_items": []}, "replayed": False}}, {}

            if method == "GET" and path == "/api/reseller/v1/orders/ord_py_1":
                polls += 1
                status = "completed" if polls >= 2 else "processing"
                return 200, {"ok": True, "data": {"order": {"id": "ord_py_1", "status": status, "delivery_items": [{"type": "code", "value": "PY-CODE-1"}] if status == "completed" else []}}}, {}

            if method == "POST" and path == "/api/reseller/v1/deposits":
                if body["action"] == "create":
                    return 201, {"ok": True, "data": {"request_id": "dep_py_1", "exact_amount_usdt": "25.001200"}}, {}
                return 200, {"ok": True, "data": {"verified": True, "status": "completed", "credited_usd": 25}}, {}

            if method == "PUT" and path == "/api/reseller/v1/webhooks":
                return 200, {"ok": True, "data": {"url": body["url"], "enabled": body["enabled"], "signing_secret": "whsec_py_1"}}, {}

            if method == "POST" and path == "/api/reseller/v1/market/orders/mkt_py_1/deliver":
                return 200, {"ok": True, "data": {"order_id": "mkt_py_1", "order_code": "MKT-9", "delivered_count": len(body["delivered_secrets"])}}, {}

            return 404, {"ok": False, "error": {"code": "not_found", "message": "Not found", "retryable": False}}, {}

        server, base_url = _start_mock_server(handle)
        try:
            with ZonelyGClient("zlg_live_test_key_1234567890abcdef123456", base_url=base_url) as client:
                me = client.account.get()
                self.assertEqual(me["username"], "partner_py")
                self.assertIsNotNone(client.last_rate_limit)
                self.assertEqual(client.last_rate_limit.limit, 60)

                svcs = client.services.list(type="topup")
                self.assertEqual(svcs["items"][0]["slug"], "genshin-impact")

                detail = client.services.get("genshin-impact", locale="en-US")
                self.assertEqual(detail["products"][0]["sku"], "genshin_welkin")

                uid = client.services.check_uid("genshin-impact", "801234567", server="asia")
                self.assertTrue(uid["valid"])

                steam_list = client.steam_gifts.list(featured=True)
                self.assertEqual(steam_list["items"][0]["appid"], 2358720)

                steam_detail = client.steam_gifts.get(2358720)
                self.assertEqual(steam_detail["packages"][0]["sku"], "steam_gift_2358720_987654")

                created = client.orders.create(
                    "genshin_welkin",
                    external_order_id="py-101",
                    fields={"uid": "801234567", "server": "asia"},
                )
                self.assertEqual(created["order"]["id"], "ord_py_1")
                self.assertTrue(len(seen_idem[0]) >= 16)

                final_order = client.orders.wait_for_completion("ord_py_1", poll_interval=0.25, timeout=5.0)
                self.assertEqual(final_order["status"], "completed")
                self.assertEqual(final_order["delivery_items"][0]["value"], "PY-CODE-1")

                dep = client.deposits.create(25)
                self.assertEqual(dep["request_id"], "dep_py_1")
                ver = client.deposits.verify(request_id="dep_py_1", tx_hash="0x123")
                self.assertTrue(ver["verified"])

                wh = client.webhooks.update("https://shop.example/webhooks", enabled=True)
                self.assertEqual(wh["signing_secret"], "whsec_py_1")

                mkt = client.market.deliver_order("mkt_py_1", ["KEY-A"])
                self.assertEqual(mkt["delivered_count"], 1)
        finally:
            server.shutdown()
            server.server_close()

    def test_retries_idempotent_order_on_503_with_same_key(self) -> None:
        attempts = 0
        keys: List[str] = []

        def handle(method: str, path_with_q: str, headers: Dict[str, str], body: Any):
            nonlocal attempts
            attempts += 1
            keys.append(headers.get("idempotency-key", ""))
            if attempts == 1:
                return 503, {"ok": False, "error": {"code": "service_unavailable", "message": "Busy", "retryable": True}}, {}
            return 201, {"ok": True, "data": {"order": {"id": "ord_ok", "status": "completed"}, "replayed": False}}, {}

        server, base_url = _start_mock_server(handle)
        try:
            client = ZonelyGClient("zlg_live_test_key_1234567890abcdef123456", base_url=base_url, max_retries=2)
            res = client.orders.create("psn_us_10")
            self.assertEqual(res["order"]["id"], "ord_ok")
            self.assertEqual(attempts, 2)
            self.assertEqual(keys[0], keys[1])
        finally:
            server.shutdown()
            server.server_close()

    def test_non_retryable_api_error(self) -> None:
        attempts = 0

        def handle(method: str, path_with_q: str, headers: Dict[str, str], body: Any):
            nonlocal attempts
            attempts += 1
            return 402, {"ok": False, "error": {"code": "insufficient_balance", "message": "No funds", "retryable": False}}, {}

        server, base_url = _start_mock_server(handle)
        try:
            client = ZonelyGClient("zlg_live_test_key_1234567890abcdef123456", base_url=base_url, max_retries=2)
            with self.assertRaises(ZonelyGApiError) as ctx:
                client.orders.create("psn_us_10")
            self.assertEqual(ctx.exception.code, "insufficient_balance")
            self.assertEqual(ctx.exception.http_status, 402)
            self.assertFalse(ctx.exception.retryable)
            self.assertEqual(attempts, 1)
        finally:
            server.shutdown()
            server.server_close()

    def test_webhook_verification(self) -> None:
        secret = "whsec_python_secret_123"
        raw = json.dumps({
            "event": "order.status_changed",
            "event_id": "evt_1",
            "timestamp": "2026-11-28T00:00:00Z",
            "data": {"order_id": "ord_1", "status": "completed"},
        })
        sig = compute_webhook_signature(raw, secret)
        self.assertTrue(sig.startswith("sha256="))
        self.assertTrue(verify_webhook_signature(raw, sig, secret))
        self.assertTrue(verify_webhook_signature(raw.encode("utf-8"), sig.upper(), secret))
        self.assertFalse(verify_webhook_signature(raw + " ", sig, secret))

        event = parse_webhook_event(raw, sig, secret)
        self.assertEqual(event["event"], "order.status_changed")
        self.assertEqual(event["data"]["order_id"], "ord_1")

        with self.assertRaises(ZonelyGWebhookSignatureError):
            parse_webhook_event(raw, "sha256=invalid", secret)


if __name__ == "__main__":
    unittest.main()
