import com.zonelyg.reseller.*;

/**
 * Quickstart example for the ZonelyG Reseller Java SDK.
 *
 * Compile & run (after building out/main):
 *   javac --release 11 -cp out/main examples/Quickstart.java
 *   ZONELYG_API_KEY=zlg_live_... java -cp "out/main:examples" Quickstart
 */
public class Quickstart {
    public static void main(String[] args) {
        String apiKey = System.getenv("ZONELYG_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            System.err.println("Set ZONELYG_API_KEY first.");
            System.exit(1);
        }

        ZonelyGClient client = new ZonelyGClient(apiKey);
        try {
            Models.AccountProfile me = client.account().get();
            System.out.println("Account: " + me.getUsername()
                    + " | Tier: " + me.getTier()
                    + " | Balance: $" + me.getBalanceUsd());

            Models.PageResult<Models.ResellerService> services = client.services().list(1, 5, null, null, null);
            System.out.println("Available services (" + services.getTotal() + " total):");
            for (Models.ResellerService svc : services.getItems()) {
                System.out.println("  - " + svc.getSlug() + ": " + svc.getName());
            }
        } catch (ZonelyGApiException e) {
            System.err.println("ZonelyG API error [" + e.getCode() + "] HTTP "
                    + e.getHttpStatus() + ": " + e.getApiMessage());
            System.exit(1);
        }
    }
}
