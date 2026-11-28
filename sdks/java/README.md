# ZonelyG Reseller SDK for Java (11+)

Official zero-dependency Java 11+ SDK for the **ZonelyG Reseller API v1**. Built on JDK 11's standard `java.net.http.HttpClient` and `javax.crypto.Mac` — no Jackson, Gson, or OkHttp version conflicts.

## Install

### Maven (`pom.xml`)

Install locally from this repository:
```bash
cd sdks/java
mvn install
```

Then add to your project's `pom.xml`:
```xml
<dependency>
    <groupId>com.zonelyg</groupId>
    <artifactId>zonelyg-reseller-sdk</artifactId>
    <version>1.0.0</version>
</dependency>
```

Or compile directly with `javac` (JDK 11+) with zero build tools required.

## Quickstart

```java
import com.zonelyg.reseller.*;
import java.time.Duration;

public class Main {
    public static void main(String[] args) {
        ZonelyGClient client = new ZonelyGClient(System.getenv("ZONELYG_API_KEY"));

        // 1. Check account & balance
        Models.AccountProfile me = client.account().get();
        System.out.println("User: " + me.getUsername() + " | Balance: $" + me.getBalanceUsd());

        // 2. Browse services & validate player UID
        Models.ServiceDetail detail = client.services().get("genshin-impact");
        System.out.println("First SKU: " + detail.getProducts().get(0).getSku());

        Models.CheckUidResult uid = client.services().checkUid("genshin-impact", "801234567", "asia");
        if (!uid.isValid()) {
            throw new IllegalStateException("Invalid UID");
        }

        // 3. Place an order (Idempotency-Key is generated automatically if omitted)
        try {
            Models.CreateOrderResult created = client.orders().create(
                Models.CreateOrderRequest.builder("genshin_welkin")
                    .quantity(1)
                    .externalOrderId("shop-ord-10041")
                    .field("uid", "801234567")
                    .field("server", "asia")
                    .idempotencyKey("ord-shop-10041") // optional
                    .build()
            );

            // 4. Wait for completion (or receive updates via webhooks)
            Models.ResellerOrder finalOrder = client.orders().waitForCompletion(
                created.getOrder().getId(),
                Duration.ofSeconds(2),
                Duration.ofMinutes(2)
            );
            System.out.println("Final status: " + finalOrder.getStatus());
        } catch (ZonelyGApiException e) {
            System.err.println("API error " + e.getCode() + " (HTTP " + e.getHttpStatus() + "): " + e.getApiMessage());
        }
    }
}
```

## Custom Client Options

```java
ZonelyGClient client = new ZonelyGClient(
    ZonelyGClientOptions.builder(System.getenv("ZONELYG_API_KEY"))
        .baseUrl("https://zonelyg.com/api/reseller/v1")
        .timeout(Duration.ofSeconds(30))
        .maxRetries(2)
        .build()
);
```

## Webhook Verification (Spring Boot / Servlet / Javalin)

```java
import com.zonelyg.reseller.*;

// Always pass the exact raw request body string/bytes
try {
    Models.WebhookEvent event = Webhooks.parseEvent(
        rawBody,
        signatureHeader, // X-Webhook-Signature
        System.getenv("ZONELYG_WEBHOOK_SECRET")
    );
    if ("order.status_changed".equals(event.getEvent())) {
        System.out.println("Order " + event.getData().get("order_id") + " -> " + event.getData().get("status"));
    }
} catch (ZonelyGWebhookSignatureException e) {
    // Return HTTP 401 Unauthorized
}
```

## Compile & Test Locally

```bash
cd sdks/java
mkdir -p out/main out/test
javac --release 11 -d out/main src/main/java/com/zonelyg/reseller/*.java
javac --release 11 -cp out/main -d out/test src/test/java/com/zonelyg/reseller/*.java
java -cp "out/main:out/test" com.zonelyg.reseller.ZonelyGClientTest
```

(On Windows PowerShell, use `;` instead of `:` in `-cp`: `java -cp "out/main;out/test" com.zonelyg.reseller.ZonelyGClientTest`.)
