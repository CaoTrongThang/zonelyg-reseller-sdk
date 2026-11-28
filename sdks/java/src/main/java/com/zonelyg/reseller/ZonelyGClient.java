package com.zonelyg.reseller;

/**
 * Official Java 11+ client for the ZonelyG Reseller API v1.
 *
 * <pre>{@code
 * ZonelyGClient client = new ZonelyGClient("zlg_live_...");
 * Models.AccountProfile me = client.account().get();
 * System.out.println("Balance: $" + me.getBalanceUsd());
 * }</pre>
 */
public final class ZonelyGClient {
    private final ZonelyGHttpClient http;
    private final AccountResource account;
    private final ServicesResource services;
    private final SteamGiftsResource steamGifts;
    private final OrdersResource orders;
    private final DepositsResource deposits;
    private final WebhooksResource webhooks;
    private final MarketResource market;

    public ZonelyGClient(String apiKey) {
        this(ZonelyGClientOptions.builder(apiKey).build());
    }

    public ZonelyGClient(ZonelyGClientOptions options) {
        if (options == null) {
            throw new ZonelyGException("options must not be null");
        }
        this.http = new ZonelyGHttpClient(options);
        this.account = new AccountResource(http);
        this.services = new ServicesResource(http);
        this.steamGifts = new SteamGiftsResource(http);
        this.orders = new OrdersResource(http);
        this.deposits = new DepositsResource(http);
        this.webhooks = new WebhooksResource(http);
        this.market = new MarketResource(http);
    }

    public AccountResource account() { return account; }
    public ServicesResource services() { return services; }
    public SteamGiftsResource steamGifts() { return steamGifts; }
    public OrdersResource orders() { return orders; }
    public DepositsResource deposits() { return deposits; }
    public WebhooksResource webhooks() { return webhooks; }
    public MarketResource market() { return market; }

    /** Returns rate-limit headers from the most recent HTTP response, or {@code null}. */
    public Models.RateLimitInfo getLastRateLimit() {
        return http.getLastRateLimit();
    }
}
