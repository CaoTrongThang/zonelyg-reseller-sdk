package com.zonelyg.reseller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Self-contained integration test suite running against a real local HttpServer.
 * Run with:
 *   javac --release 11 -d out/main src/main/java/com/zonelyg/reseller/*.java
 *   javac --release 11 -cp out/main -d out/test src/test/java/com/zonelyg/reseller/*.java
 *   java -cp out/main:out/test com.zonelyg.reseller.ZonelyGClientTest
 */
public final class ZonelyGClientTest {
    public static void main(String[] args) throws Exception {
        testFullEndpointsAndPolling();
        testIdempotentRetryOn503();
        testNonRetryableApiError();
        testWebhookVerification();
        System.out.println("ALL JAVA SDK TESTS PASSED (4/4)");
    }

    private static void testFullEndpointsAndPolling() throws Exception {
        AtomicInteger polls = new AtomicInteger();
        List<String> seenIdem = new ArrayList<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/reseller/v1", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            String rawBody = readBody(exchange);
            Map<String, Object> body = rawBody.isEmpty() ? Map.of() : ZonelyGJson.parseObject(rawBody);

            if ("GET".equals(method) && "/api/reseller/v1/me".equals(path)) {
                sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"id\":\"u1\",\"username\":\"partner_java\",\"tier\":\"gold\",\"is_reseller\":true,\"balance_usd\":\"120.000000\",\"balance_micros\":120000000,\"currency\":\"USD\"}}");
                return;
            }
            if ("GET".equals(method) && "/api/reseller/v1/services".equals(path)) {
                sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"items\":[{\"slug\":\"genshin-impact\",\"name\":\"Genshin Impact\",\"localized_name\":\"Genshin Impact\",\"supports_uid_check\":true,\"only_sell_from_stock\":false,\"servers\":[{\"code\":\"asia\",\"label\":\"Asia\"}]}],\"page\":1,\"limit\":20,\"total\":1,\"total_pages\":1}}");
                return;
            }
            if ("GET".equals(method) && "/api/reseller/v1/services/genshin-impact".equals(path)) {
                sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"service\":{\"slug\":\"genshin-impact\",\"name\":\"Genshin Impact\"},\"products\":[{\"sku\":\"genshin_welkin\",\"name\":\"Welkin\",\"price_usd\":\"3.85\",\"retail_price_usd\":\"4.29\",\"in_stock\":true,\"min_quantity\":1,\"max_quantity\":1,\"required_fields\":[]}],\"page\":1,\"limit\":20,\"total\":1,\"total_pages\":1,\"has_next_page\":false}}");
                return;
            }
            if ("POST".equals(method) && "/api/reseller/v1/check-uid".equals(path)) {
                sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"valid\":true,\"player_name\":\"Traveler\"}}");
                return;
            }
            if ("GET".equals(method) && "/api/reseller/v1/steam-gifts".equals(path)) {
                sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"items\":[{\"appid\":2358720,\"name\":\"Black Myth: Wukong\",\"thumbnail_url\":\"https://img/1.jpg\"}],\"page\":1,\"limit\":24,\"total\":1,\"total_pages\":1,\"featured\":true}}");
                return;
            }
            if ("GET".equals(method) && "/api/reseller/v1/steam-gifts/2358720".equals(path)) {
                sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"appid\":2358720,\"name\":\"Black Myth: Wukong\",\"thumbnail_url\":\"https://img/1.jpg\",\"store_url\":\"https://store.steampowered.com/app/2358720/\",\"required_fields\":[],\"packages\":[{\"sku\":\"steam_gift_2358720_987654\",\"sub_id\":987654,\"name\":\"Standard\",\"regions\":[{\"region\":\"VN\",\"price_usd\":\"44.90\",\"retail_price_usd\":\"46.50\"}]}]}}");
                return;
            }
            if ("POST".equals(method) && "/api/reseller/v1/orders".equals(path)) {
                seenIdem.add(exchange.getRequestHeaders().getFirst("Idempotency-Key"));
                sendJson(exchange, 201, "{\"ok\":true,\"data\":{\"order\":{\"id\":\"ord_java_1\",\"sku\":\"genshin_welkin\",\"status\":\"processing\",\"quantity\":1,\"charged_usd\":\"3.850000\",\"delivery_items\":[],\"status_history\":[]},\"replayed\":false}}");
                return;
            }
            if ("GET".equals(method) && "/api/reseller/v1/orders/ord_java_1".equals(path)) {
                int c = polls.incrementAndGet();
                if (c >= 2) {
                    sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"order\":{\"id\":\"ord_java_1\",\"status\":\"completed\",\"delivery_items\":[{\"type\":\"code\",\"value\":\"JAVA-CODE-1\"}]}}}");
                } else {
                    sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"order\":{\"id\":\"ord_java_1\",\"status\":\"processing\",\"delivery_items\":[]}}}");
                }
                return;
            }
            if ("POST".equals(method) && "/api/reseller/v1/deposits".equals(path)) {
                if ("create".equals(body.get("action"))) {
                    sendJson(exchange, 201, "{\"ok\":true,\"data\":{\"request_id\":\"dep_j_1\",\"coin\":\"USDT\",\"network\":\"BSC\",\"wallet_address\":\"0xabc\",\"exact_amount_usdt\":\"50.001200\",\"expires_at\":\"2026-11-28T01:00:00Z\"}}");
                } else {
                    sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"verified\":true,\"status\":\"completed\",\"tx_hash\":\"0xhash\",\"credited_usd\":50}}");
                }
                return;
            }
            if ("PUT".equals(method) && "/api/reseller/v1/webhooks".equals(path)) {
                sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"url\":\"https://shop.example/webhooks\",\"enabled\":true,\"signing_secret\":\"whsec_java_1\"}}");
                return;
            }
            if ("POST".equals(method) && "/api/reseller/v1/market/orders/mkt_j_1/deliver".equals(path)) {
                sendJson(exchange, 200, "{\"ok\":true,\"data\":{\"order_id\":\"mkt_j_1\",\"order_code\":\"MKT-J1\",\"delivered_count\":2}}");
                return;
            }
            sendJson(exchange, 404, "{\"ok\":false,\"error\":{\"code\":\"not_found\",\"message\":\"Not found\",\"retryable\":false}}");
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/reseller/v1";
            ZonelyGClient client = new ZonelyGClient(
                    ZonelyGClientOptions.builder("zlg_live_test_key_1234567890abcdef123456")
                            .baseUrl(baseUrl)
                            .build()
            );

            Models.AccountProfile me = client.account().get();
            assertEq("partner_java", me.getUsername(), "username");
            assertEq(60, client.getLastRateLimit().getLimit(), "rateLimit.limit");

            Models.PageResult<Models.ResellerService> svcs = client.services().list();
            assertEq("genshin-impact", svcs.getItems().get(0).getSlug(), "service slug");

            Models.ServiceDetail detail = client.services().get("genshin-impact");
            assertEq("genshin_welkin", detail.getProducts().get(0).getSku(), "product sku");

            Models.CheckUidResult uid = client.services().checkUid("genshin-impact", "801234567", "asia");
            assertTrue(uid.isValid(), "uid valid");
            assertEq("Traveler", uid.getPlayerName(), "playerName");

            Models.PageResult<Models.SteamGiftSummary> steam = client.steamGifts().list(null, 1, 24, true);
            assertEq(2358720, steam.getItems().get(0).getAppId(), "steam appid");

            Models.SteamGiftDetail steamDetail = client.steamGifts().get(2358720);
            assertEq("steam_gift_2358720_987654", steamDetail.getPackages().get(0).getSku(), "steam sku");

            Models.CreateOrderResult created = client.orders().create(
                    Models.CreateOrderRequest.builder("genshin_welkin")
                            .externalOrderId("java-101")
                            .field("uid", "801234567")
                            .field("server", "asia")
                            .build()
            );
            assertEq("ord_java_1", created.getOrder().getId(), "order id");
            assertTrue(seenIdem.get(0) != null && seenIdem.get(0).length() >= 16, "auto idempotency key");

            Models.ResellerOrder completed = client.orders().waitForCompletion(
                    "ord_java_1", Duration.ofMillis(250), Duration.ofSeconds(5)
            );
            assertEq("completed", completed.getStatus(), "completed status");
            assertEq("JAVA-CODE-1", completed.getDeliveryItems().get(0).getValue(), "delivery item");

            Models.CreatedDeposit dep = client.deposits().create(50.0);
            assertEq("dep_j_1", dep.getRequestId(), "deposit requestId");
            Models.VerifyDepositResult ver = client.deposits().verify("dep_j_1", "0xhash");
            assertTrue(ver.isVerified(), "deposit verified");

            Models.UpdateWebhookResult wh = client.webhooks().update("https://shop.example/webhooks", true);
            assertEq("whsec_java_1", wh.getSigningSecret(), "webhook secret");

            Models.DeliverMarketOrderResult mkt = client.market().deliverOrder("mkt_j_1", List.of("K1", "K2"), "Done");
            assertEq(2, mkt.getDeliveredCount(), "market delivered count");
        } finally {
            server.stop(0);
        }
    }

    private static void testIdempotentRetryOn503() throws Exception {
        AtomicInteger attempts = new AtomicInteger();
        List<String> keys = new ArrayList<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/reseller/v1/orders", exchange -> {
            keys.add(exchange.getRequestHeaders().getFirst("Idempotency-Key"));
            if (attempts.incrementAndGet() == 1) {
                sendJson(exchange, 503, "{\"ok\":false,\"error\":{\"code\":\"service_unavailable\",\"message\":\"Busy\",\"retryable\":true}}");
                return;
            }
            sendJson(exchange, 201, "{\"ok\":true,\"data\":{\"order\":{\"id\":\"ord_retry_ok\",\"status\":\"completed\"},\"replayed\":false}}");
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/reseller/v1";
            ZonelyGClient client = new ZonelyGClient(
                    ZonelyGClientOptions.builder("zlg_live_test_key_1234567890abcdef123456")
                            .baseUrl(baseUrl)
                            .maxRetries(2)
                            .build()
            );
            Models.CreateOrderResult res = client.orders().create(Models.CreateOrderRequest.builder("psn_us_10").build());
            assertEq("ord_retry_ok", res.getOrder().getId(), "retried order id");
            assertEq(2, attempts.get(), "retry attempt count");
            assertEq(keys.get(0), keys.get(1), "reused idempotency key");
        } finally {
            server.stop(0);
        }
    }

    private static void testNonRetryableApiError() throws Exception {
        AtomicInteger attempts = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/reseller/v1/orders", exchange -> {
            attempts.incrementAndGet();
            sendJson(exchange, 402, "{\"ok\":false,\"error\":{\"code\":\"insufficient_balance\",\"message\":\"No funds\",\"retryable\":false}}");
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/reseller/v1";
            ZonelyGClient client = new ZonelyGClient(
                    ZonelyGClientOptions.builder("zlg_live_test_key_1234567890abcdef123456")
                            .baseUrl(baseUrl)
                            .maxRetries(2)
                            .build()
            );
            boolean threw = false;
            try {
                client.orders().create(Models.CreateOrderRequest.builder("psn_us_10").build());
            } catch (ZonelyGApiException e) {
                threw = true;
                assertEq("insufficient_balance", e.getCode(), "error code");
                assertEq(402, e.getHttpStatus(), "http status");
                assertTrue(!e.isRetryable(), "not retryable");
            }
            assertTrue(threw, "expected ZonelyGApiException");
            assertEq(1, attempts.get(), "no retry on 402");
        } finally {
            server.stop(0);
        }
    }

    private static void testWebhookVerification() {
        String secret = "whsec_java_secret_123";
        String raw = "{\"event\":\"order.status_changed\",\"event_id\":\"evt_1\",\"timestamp\":\"2026-11-28T00:00:00Z\",\"data\":{\"order_id\":\"ord_1\",\"status\":\"completed\"}}";
        String sig = Webhooks.computeSignature(raw, secret);
        assertTrue(sig.startsWith("sha256="), "sig prefix");
        assertTrue(Webhooks.verifySignature(raw, sig, secret), "valid sig");
        assertTrue(Webhooks.verifySignature(raw, sig.toUpperCase(), secret), "case-insensitive sig");
        assertTrue(!Webhooks.verifySignature(raw + " ", sig, secret), "tampered body");

        Models.WebhookEvent event = Webhooks.parseEvent(raw, sig, secret);
        assertEq("order.status_changed", event.getEvent(), "event type");
        assertEq("ord_1", event.getData().get("order_id"), "event order_id");

        boolean threw = false;
        try {
            Webhooks.parseEvent(raw, "sha256=bad", secret);
        } catch (ZonelyGWebhookSignatureException e) {
            threw = true;
        }
        assertTrue(threw, "expected ZonelyGWebhookSignatureException");
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.getResponseHeaders().set("X-RateLimit-Limit", "60");
        exchange.getResponseHeaders().set("X-RateLimit-Remaining", "58");
        exchange.getResponseHeaders().set("X-RateLimit-Reset", "1763466180");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void assertTrue(boolean cond, String label) {
        if (!cond) throw new AssertionError("Assertion failed: " + label);
    }

    private static void assertEq(Object expected, Object actual, String label) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("Assertion failed (" + label + "): expected=" + expected + " actual=" + actual);
        }
    }
}
