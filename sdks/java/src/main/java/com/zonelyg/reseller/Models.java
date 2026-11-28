package com.zonelyg.reseller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immutable data models returned by the ZonelyG Reseller Java SDK. */
public final class Models {
    private Models() {}

    public static final class RateLimitInfo {
        private final Integer limit;
        private final Integer remaining;
        private final Integer resetEpochSec;
        private final Integer retryAfterSec;

        public RateLimitInfo(Integer limit, Integer remaining, Integer resetEpochSec, Integer retryAfterSec) {
            this.limit = limit;
            this.remaining = remaining;
            this.resetEpochSec = resetEpochSec;
            this.retryAfterSec = retryAfterSec;
        }

        public Integer getLimit() { return limit; }
        public Integer getRemaining() { return remaining; }
        public Integer getResetEpochSec() { return resetEpochSec; }
        public Integer getRetryAfterSec() { return retryAfterSec; }
    }

    public static final class PageResult<T> {
        private final List<T> items;
        private final int page;
        private final int limit;
        private final int total;
        private final int totalPages;

        public PageResult(List<T> items, int page, int limit, int total, int totalPages) {
            this.items = Collections.unmodifiableList(items);
            this.page = page;
            this.limit = limit;
            this.total = total;
            this.totalPages = totalPages;
        }

        public List<T> getItems() { return items; }
        public int getPage() { return page; }
        public int getLimit() { return limit; }
        public int getTotal() { return total; }
        public int getTotalPages() { return totalPages; }
    }

    public static final class AccountProfile {
        private final String id;
        private final String username;
        private final String email;
        private final String tier;
        private final boolean reseller;
        private final boolean steamGiftEnabled;
        private final String subscriptionExpiresAt;
        private final String balanceUsd;
        private final long balanceMicros;
        private final String currency;
        private final String apiKeyPrefix;
        private final Map<String, Object> raw;

        AccountProfile(Map<String, Object> m) {
            this.id = ZonelyGJson.asString(m, "id");
            this.username = ZonelyGJson.asString(m, "username");
            this.email = ZonelyGJson.asString(m, "email");
            this.tier = ZonelyGJson.asString(m, "tier");
            this.reseller = ZonelyGJson.asBool(m, "is_reseller", false);
            this.steamGiftEnabled = ZonelyGJson.asBool(m, "steam_gift_enabled", false);
            this.subscriptionExpiresAt = ZonelyGJson.asString(m, "subscription_expires_at");
            this.balanceUsd = ZonelyGJson.asString(m, "balance_usd");
            this.balanceMicros = ZonelyGJson.asLong(m, "balance_micros", 0L);
            this.currency = ZonelyGJson.asString(m, "currency");
            this.apiKeyPrefix = ZonelyGJson.asString(m, "api_key_prefix");
            this.raw = Collections.unmodifiableMap(m);
        }

        public String getId() { return id; }
        public String getUsername() { return username; }
        public String getEmail() { return email; }
        public String getTier() { return tier; }
        public boolean isReseller() { return reseller; }
        public boolean isSteamGiftEnabled() { return steamGiftEnabled; }
        public String getSubscriptionExpiresAt() { return subscriptionExpiresAt; }
        public String getBalanceUsd() { return balanceUsd; }
        public long getBalanceMicros() { return balanceMicros; }
        public String getCurrency() { return currency; }
        public String getApiKeyPrefix() { return apiKeyPrefix; }
        public Map<String, Object> raw() { return raw; }
    }

    public static final class SubscribeResult {
        private final String tier;
        private final String subscriptionExpiresAt;
        private final String balanceUsd;

        SubscribeResult(Map<String, Object> m) {
            this.tier = ZonelyGJson.asString(m, "tier");
            this.subscriptionExpiresAt = ZonelyGJson.asString(m, "subscription_expires_at");
            this.balanceUsd = ZonelyGJson.asString(m, "balance_usd");
        }

        public String getTier() { return tier; }
        public String getSubscriptionExpiresAt() { return subscriptionExpiresAt; }
        public String getBalanceUsd() { return balanceUsd; }
    }

    public static final class RotateApiKeyResult {
        private final String apiKey;
        private final String prefix;

        RotateApiKeyResult(Map<String, Object> m) {
            this.apiKey = ZonelyGJson.asString(m, "api_key");
            this.prefix = ZonelyGJson.asString(m, "prefix");
        }

        public String getApiKey() { return apiKey; }
        public String getPrefix() { return prefix; }
    }

    public static final class ServerOption {
        private final String code;
        private final String label;

        ServerOption(Map<String, Object> m) {
            this.code = ZonelyGJson.asString(m, "code");
            this.label = ZonelyGJson.asString(m, "label");
        }

        public String getCode() { return code; }
        public String getLabel() { return label; }
    }

    public static final class RequiredField {
        private final String key;
        private final String label;
        private final String type;
        private final boolean required;
        private final List<ServerOption> options;

        RequiredField(Map<String, Object> m) {
            this.key = ZonelyGJson.asString(m, "key");
            this.label = ZonelyGJson.asString(m, "label");
            this.type = ZonelyGJson.asString(m, "type");
            this.required = ZonelyGJson.asBool(m, "required", true);
            List<ServerOption> opts = new ArrayList<>();
            for (Object item : ZonelyGJson.asList(m.get("options"))) {
                opts.add(new ServerOption(ZonelyGJson.asMap(item)));
            }
            this.options = Collections.unmodifiableList(opts);
        }

        public String getKey() { return key; }
        public String getLabel() { return label; }
        public String getType() { return type; }
        public boolean isRequired() { return required; }
        public List<ServerOption> getOptions() { return options; }
    }

    public static final class ResellerService {
        private final String slug;
        private final String name;
        private final String localizedName;
        private final String thumbnailUrl;
        private final boolean supportsUidCheck;
        private final boolean onlySellFromStock;
        private final List<ServerOption> servers;
        private final Map<String, Object> raw;

        ResellerService(Map<String, Object> m) {
            this.slug = ZonelyGJson.asString(m, "slug");
            this.name = ZonelyGJson.asString(m, "name");
            this.localizedName = ZonelyGJson.asString(m, "localized_name");
            this.thumbnailUrl = ZonelyGJson.asString(m, "thumbnail_url");
            this.supportsUidCheck = ZonelyGJson.asBool(m, "supports_uid_check", false);
            this.onlySellFromStock = ZonelyGJson.asBool(m, "only_sell_from_stock", false);
            List<ServerOption> list = new ArrayList<>();
            for (Object item : ZonelyGJson.asList(m.get("servers"))) {
                list.add(new ServerOption(ZonelyGJson.asMap(item)));
            }
            this.servers = Collections.unmodifiableList(list);
            this.raw = Collections.unmodifiableMap(m);
        }

        public String getSlug() { return slug; }
        public String getName() { return name; }
        public String getLocalizedName() { return localizedName; }
        public String getThumbnailUrl() { return thumbnailUrl; }
        public boolean isSupportsUidCheck() { return supportsUidCheck; }
        public boolean isOnlySellFromStock() { return onlySellFromStock; }
        public List<ServerOption> getServers() { return servers; }
        public Map<String, Object> raw() { return raw; }
    }

    public static final class ResellerProduct {
        private final String sku;
        private final String name;
        private final String localizedName;
        private final String fulfillmentType;
        private final String priceUsd;
        private final String retailPriceUsd;
        private final boolean inStock;
        private final int minQuantity;
        private final int maxQuantity;
        private final List<RequiredField> requiredFields;
        private final Map<String, Object> raw;

        ResellerProduct(Map<String, Object> m) {
            this.sku = ZonelyGJson.asString(m, "sku");
            this.name = ZonelyGJson.asString(m, "name");
            this.localizedName = ZonelyGJson.asString(m, "localized_name");
            this.fulfillmentType = ZonelyGJson.asString(m, "fulfillment_type");
            this.priceUsd = ZonelyGJson.asString(m, "price_usd");
            this.retailPriceUsd = ZonelyGJson.asString(m, "retail_price_usd");
            this.inStock = ZonelyGJson.asBool(m, "in_stock", false);
            this.minQuantity = ZonelyGJson.asInt(m, "min_quantity", 1);
            this.maxQuantity = ZonelyGJson.asInt(m, "max_quantity", 1);
            List<RequiredField> req = new ArrayList<>();
            for (Object item : ZonelyGJson.asList(m.get("required_fields"))) {
                req.add(new RequiredField(ZonelyGJson.asMap(item)));
            }
            this.requiredFields = Collections.unmodifiableList(req);
            this.raw = Collections.unmodifiableMap(m);
        }

        public String getSku() { return sku; }
        public String getName() { return name; }
        public String getLocalizedName() { return localizedName; }
        public String getFulfillmentType() { return fulfillmentType; }
        public String getPriceUsd() { return priceUsd; }
        public String getRetailPriceUsd() { return retailPriceUsd; }
        public boolean isInStock() { return inStock; }
        public int getMinQuantity() { return minQuantity; }
        public int getMaxQuantity() { return maxQuantity; }
        public List<RequiredField> getRequiredFields() { return requiredFields; }
        public Map<String, Object> raw() { return raw; }
    }

    public static final class ServiceDetail {
        private final ResellerService service;
        private final List<ResellerProduct> products;
        private final int page;
        private final int limit;
        private final int total;
        private final int totalPages;
        private final boolean hasNextPage;

        ServiceDetail(Map<String, Object> m) {
            this.service = new ResellerService(ZonelyGJson.asMap(m.get("service")));
            List<ResellerProduct> prods = new ArrayList<>();
            for (Object item : ZonelyGJson.asList(m.get("products"))) {
                prods.add(new ResellerProduct(ZonelyGJson.asMap(item)));
            }
            this.products = Collections.unmodifiableList(prods);
            this.page = ZonelyGJson.asInt(m, "page", 1);
            this.limit = ZonelyGJson.asInt(m, "limit", 20);
            this.total = ZonelyGJson.asInt(m, "total", prods.size());
            this.totalPages = ZonelyGJson.asInt(m, "total_pages", 1);
            this.hasNextPage = ZonelyGJson.asBool(m, "has_next_page", false);
        }

        public ResellerService getService() { return service; }
        public List<ResellerProduct> getProducts() { return products; }
        public int getPage() { return page; }
        public int getLimit() { return limit; }
        public int getTotal() { return total; }
        public int getTotalPages() { return totalPages; }
        public boolean hasNextPage() { return hasNextPage; }
    }

    public static final class CheckUidResult {
        private final boolean valid;
        private final String playerName;

        CheckUidResult(Map<String, Object> m) {
            this.valid = ZonelyGJson.asBool(m, "valid", false);
            this.playerName = ZonelyGJson.asString(m, "player_name");
        }

        public boolean isValid() { return valid; }
        public String getPlayerName() { return playerName; }
    }

    public static final class SteamGiftSummary {
        private final int appId;
        private final String name;
        private final String thumbnailUrl;

        SteamGiftSummary(Map<String, Object> m) {
            this.appId = ZonelyGJson.asInt(m, "appid", 0);
            this.name = ZonelyGJson.asString(m, "name");
            this.thumbnailUrl = ZonelyGJson.asString(m, "thumbnail_url");
        }

        public int getAppId() { return appId; }
        public String getName() { return name; }
        public String getThumbnailUrl() { return thumbnailUrl; }
    }

    public static final class SteamGiftRegionPrice {
        private final String region;
        private final String priceUsd;
        private final String retailPriceUsd;

        SteamGiftRegionPrice(Map<String, Object> m) {
            this.region = ZonelyGJson.asString(m, "region");
            this.priceUsd = ZonelyGJson.asString(m, "price_usd");
            this.retailPriceUsd = ZonelyGJson.asString(m, "retail_price_usd");
        }

        public String getRegion() { return region; }
        public String getPriceUsd() { return priceUsd; }
        public String getRetailPriceUsd() { return retailPriceUsd; }
    }

    public static final class SteamGiftPackage {
        private final String sku;
        private final String packageId;
        private final Integer subId;
        private final String name;
        private final List<SteamGiftRegionPrice> regions;

        SteamGiftPackage(Map<String, Object> m) {
            this.sku = ZonelyGJson.asString(m, "sku");
            this.packageId = ZonelyGJson.asString(m, "package_id");
            this.subId = ZonelyGJson.asNullableInt(m, "sub_id");
            this.name = ZonelyGJson.asString(m, "name");
            List<SteamGiftRegionPrice> regs = new ArrayList<>();
            for (Object item : ZonelyGJson.asList(m.get("regions"))) {
                regs.add(new SteamGiftRegionPrice(ZonelyGJson.asMap(item)));
            }
            this.regions = Collections.unmodifiableList(regs);
        }

        public String getSku() { return sku; }
        public String getPackageId() { return packageId; }
        public Integer getSubId() { return subId; }
        public String getName() { return name; }
        public List<SteamGiftRegionPrice> getRegions() { return regions; }
    }

    public static final class SteamGiftDetail {
        private final int appId;
        private final String name;
        private final String thumbnailUrl;
        private final String storeUrl;
        private final List<RequiredField> requiredFields;
        private final List<SteamGiftPackage> packages;

        SteamGiftDetail(Map<String, Object> m) {
            this.appId = ZonelyGJson.asInt(m, "appid", 0);
            this.name = ZonelyGJson.asString(m, "name");
            this.thumbnailUrl = ZonelyGJson.asString(m, "thumbnail_url");
            this.storeUrl = ZonelyGJson.asString(m, "store_url");
            List<RequiredField> req = new ArrayList<>();
            for (Object item : ZonelyGJson.asList(m.get("required_fields"))) {
                req.add(new RequiredField(ZonelyGJson.asMap(item)));
            }
            this.requiredFields = Collections.unmodifiableList(req);
            List<SteamGiftPackage> pkgs = new ArrayList<>();
            for (Object item : ZonelyGJson.asList(m.get("packages"))) {
                pkgs.add(new SteamGiftPackage(ZonelyGJson.asMap(item)));
            }
            this.packages = Collections.unmodifiableList(pkgs);
        }

        public int getAppId() { return appId; }
        public String getName() { return name; }
        public String getThumbnailUrl() { return thumbnailUrl; }
        public String getStoreUrl() { return storeUrl; }
        public List<RequiredField> getRequiredFields() { return requiredFields; }
        public List<SteamGiftPackage> getPackages() { return packages; }
    }

    public static final class DeliveryItem {
        private final String type;
        private final String value;

        DeliveryItem(Map<String, Object> m) {
            this.type = ZonelyGJson.asString(m, "type");
            this.value = ZonelyGJson.asString(m, "value");
        }

        public String getType() { return type; }
        public String getValue() { return value; }
    }

    public static final class StatusHistoryEntry {
        private final String status;
        private final String at;

        StatusHistoryEntry(Map<String, Object> m) {
            this.status = ZonelyGJson.asString(m, "status");
            this.at = ZonelyGJson.asString(m, "at");
        }

        public String getStatus() { return status; }
        public String getAt() { return at; }
    }

    public static final class ResellerOrder {
        private final String id;
        private final String externalOrderId;
        private final String sku;
        private final String serviceSlug;
        private final String serviceName;
        private final String productName;
        private final String thumbnailUrl;
        private final String fulfillmentType;
        private final Integer steamAppId;
        private final int quantity;
        private final String status;
        private final String chargedUsd;
        private final List<DeliveryItem> deliveryItems;
        private final List<StatusHistoryEntry> statusHistory;
        private final String webhookStatus;
        private final String createdAt;
        private final String updatedAt;
        private final Map<String, Object> raw;

        ResellerOrder(Map<String, Object> m) {
            this.id = ZonelyGJson.asString(m, "id");
            this.externalOrderId = ZonelyGJson.asString(m, "external_order_id");
            this.sku = ZonelyGJson.asString(m, "sku");
            this.serviceSlug = ZonelyGJson.asString(m, "service_slug");
            this.serviceName = ZonelyGJson.asString(m, "service_name");
            this.productName = ZonelyGJson.asString(m, "product_name");
            this.thumbnailUrl = ZonelyGJson.asString(m, "thumbnail_url");
            this.fulfillmentType = ZonelyGJson.asString(m, "fulfillment_type");
            this.steamAppId = ZonelyGJson.asNullableInt(m, "steam_appid");
            this.quantity = ZonelyGJson.asInt(m, "quantity", 1);
            this.status = ZonelyGJson.asString(m, "status");
            this.chargedUsd = ZonelyGJson.asString(m, "charged_usd");
            List<DeliveryItem> items = new ArrayList<>();
            for (Object item : ZonelyGJson.asList(m.get("delivery_items"))) {
                items.add(new DeliveryItem(ZonelyGJson.asMap(item)));
            }
            this.deliveryItems = Collections.unmodifiableList(items);
            List<StatusHistoryEntry> hist = new ArrayList<>();
            for (Object item : ZonelyGJson.asList(m.get("status_history"))) {
                hist.add(new StatusHistoryEntry(ZonelyGJson.asMap(item)));
            }
            this.statusHistory = Collections.unmodifiableList(hist);
            this.webhookStatus = ZonelyGJson.asString(m, "webhook_status");
            this.createdAt = ZonelyGJson.asString(m, "created_at");
            this.updatedAt = ZonelyGJson.asString(m, "updated_at");
            this.raw = Collections.unmodifiableMap(m);
        }

        public String getId() { return id; }
        public String getExternalOrderId() { return externalOrderId; }
        public String getSku() { return sku; }
        public String getServiceSlug() { return serviceSlug; }
        public String getServiceName() { return serviceName; }
        public String getProductName() { return productName; }
        public String getThumbnailUrl() { return thumbnailUrl; }
        public String getFulfillmentType() { return fulfillmentType; }
        public Integer getSteamAppId() { return steamAppId; }
        public int getQuantity() { return quantity; }
        public String getStatus() { return status; }
        public String getChargedUsd() { return chargedUsd; }
        public List<DeliveryItem> getDeliveryItems() { return deliveryItems; }
        public List<StatusHistoryEntry> getStatusHistory() { return statusHistory; }
        public String getWebhookStatus() { return webhookStatus; }
        public String getCreatedAt() { return createdAt; }
        public String getUpdatedAt() { return updatedAt; }
        public Map<String, Object> raw() { return raw; }
    }

    public static final class CreateOrderRequest {
        private final String sku;
        private final Integer quantity;
        private final String externalOrderId;
        private final Map<String, Object> fields;
        private final String idempotencyKey;

        private CreateOrderRequest(Builder b) {
            this.sku = b.sku;
            this.quantity = b.quantity;
            this.externalOrderId = b.externalOrderId;
            this.fields = Collections.unmodifiableMap(new LinkedHashMap<>(b.fields));
            this.idempotencyKey = b.idempotencyKey;
        }

        public static Builder builder(String sku) {
            return new Builder(sku);
        }

        public String getSku() { return sku; }
        public Integer getQuantity() { return quantity; }
        public String getExternalOrderId() { return externalOrderId; }
        public Map<String, Object> getFields() { return fields; }
        public String getIdempotencyKey() { return idempotencyKey; }

        public static final class Builder {
            private final String sku;
            private Integer quantity;
            private String externalOrderId;
            private final Map<String, Object> fields = new LinkedHashMap<>();
            private String idempotencyKey;

            private Builder(String sku) {
                this.sku = sku;
            }

            public Builder quantity(int quantity) {
                this.quantity = quantity;
                return this;
            }

            public Builder externalOrderId(String externalOrderId) {
                this.externalOrderId = externalOrderId;
                return this;
            }

            public Builder field(String key, Object value) {
                if (key != null && value != null) {
                    this.fields.put(key, value);
                }
                return this;
            }

            public Builder fields(Map<String, ?> map) {
                if (map != null) {
                    this.fields.putAll(map);
                }
                return this;
            }

            public Builder idempotencyKey(String idempotencyKey) {
                this.idempotencyKey = idempotencyKey;
                return this;
            }

            public CreateOrderRequest build() {
                return new CreateOrderRequest(this);
            }
        }
    }

    public static final class CreateOrderResult {
        private final ResellerOrder order;
        private final boolean replayed;

        CreateOrderResult(Map<String, Object> m) {
            this.order = new ResellerOrder(ZonelyGJson.asMap(m.get("order")));
            this.replayed = ZonelyGJson.asBool(m, "replayed", false);
        }

        public ResellerOrder getOrder() { return order; }
        public boolean isReplayed() { return replayed; }
    }

    public static final class CreatedDeposit {
        private final String requestId;
        private final String coin;
        private final String network;
        private final String walletAddress;
        private final String exactAmountUsdt;
        private final String expiresAt;

        CreatedDeposit(Map<String, Object> m) {
            this.requestId = ZonelyGJson.asString(m, "request_id");
            this.coin = ZonelyGJson.asString(m, "coin");
            this.network = ZonelyGJson.asString(m, "network");
            this.walletAddress = ZonelyGJson.asString(m, "wallet_address");
            this.exactAmountUsdt = ZonelyGJson.asString(m, "exact_amount_usdt");
            this.expiresAt = ZonelyGJson.asString(m, "expires_at");
        }

        public String getRequestId() { return requestId; }
        public String getCoin() { return coin; }
        public String getNetwork() { return network; }
        public String getWalletAddress() { return walletAddress; }
        public String getExactAmountUsdt() { return exactAmountUsdt; }
        public String getExpiresAt() { return expiresAt; }
    }

    public static final class VerifyDepositResult {
        private final boolean verified;
        private final String status;
        private final String txHash;
        private final Double creditedUsd;
        private final String code;

        VerifyDepositResult(Map<String, Object> m) {
            this.verified = ZonelyGJson.asBool(m, "verified", false);
            this.status = ZonelyGJson.asString(m, "status");
            this.txHash = ZonelyGJson.asString(m, "tx_hash");
            this.creditedUsd = ZonelyGJson.asNullableDouble(m, "credited_usd");
            this.code = ZonelyGJson.asString(m, "code");
        }

        public boolean isVerified() { return verified; }
        public String getStatus() { return status; }
        public String getTxHash() { return txHash; }
        public Double getCreditedUsd() { return creditedUsd; }
        public String getCode() { return code; }
    }

    public static final class DepositsOverview {
        private final String coin;
        private final String network;
        private final String walletAddress;
        private final double minAmountUsd;
        private final int page;
        private final int total;
        private final int totalPages;
        private final Map<String, Object> raw;

        DepositsOverview(Map<String, Object> m) {
            this.coin = ZonelyGJson.asString(m, "coin");
            this.network = ZonelyGJson.asString(m, "network");
            this.walletAddress = ZonelyGJson.asString(m, "wallet_address");
            this.minAmountUsd = ZonelyGJson.asDouble(m, "min_amount_usd", 0.0);
            this.page = ZonelyGJson.asInt(m, "page", 1);
            this.total = ZonelyGJson.asInt(m, "total", 0);
            this.totalPages = ZonelyGJson.asInt(m, "total_pages", 1);
            this.raw = Collections.unmodifiableMap(m);
        }

        public String getCoin() { return coin; }
        public String getNetwork() { return network; }
        public String getWalletAddress() { return walletAddress; }
        public double getMinAmountUsd() { return minAmountUsd; }
        public int getPage() { return page; }
        public int getTotal() { return total; }
        public int getTotalPages() { return totalPages; }
        public Map<String, Object> raw() { return raw; }
    }

    public static final class WebhookConfig {
        private final String url;
        private final boolean enabled;
        private final boolean hasSecret;

        WebhookConfig(Map<String, Object> m) {
            this.url = ZonelyGJson.asString(m, "url");
            this.enabled = ZonelyGJson.asBool(m, "enabled", false);
            this.hasSecret = ZonelyGJson.asBool(m, "has_secret", false);
        }

        public String getUrl() { return url; }
        public boolean isEnabled() { return enabled; }
        public boolean hasSecret() { return hasSecret; }
    }

    public static final class UpdateWebhookResult {
        private final String url;
        private final boolean enabled;
        private final String signingSecret;
        private final String note;

        UpdateWebhookResult(Map<String, Object> m) {
            this.url = ZonelyGJson.asString(m, "url");
            this.enabled = ZonelyGJson.asBool(m, "enabled", false);
            this.signingSecret = ZonelyGJson.asString(m, "signing_secret");
            this.note = ZonelyGJson.asString(m, "note");
        }

        public String getUrl() { return url; }
        public boolean isEnabled() { return enabled; }
        public String getSigningSecret() { return signingSecret; }
        public String getNote() { return note; }
    }

    public static final class WebhookTestResult {
        private final boolean delivered;
        private final Integer httpStatus;
        private final int durationMs;
        private final String error;

        WebhookTestResult(Map<String, Object> m) {
            this.delivered = ZonelyGJson.asBool(m, "delivered", false);
            this.httpStatus = ZonelyGJson.asNullableInt(m, "http_status");
            this.durationMs = ZonelyGJson.asInt(m, "duration_ms", 0);
            this.error = ZonelyGJson.asString(m, "error");
        }

        public boolean isDelivered() { return delivered; }
        public Integer getHttpStatus() { return httpStatus; }
        public int getDurationMs() { return durationMs; }
        public String getError() { return error; }
    }

    public static final class RotateWebhookSecretResult {
        private final String signingSecret;
        private final String note;

        RotateWebhookSecretResult(Map<String, Object> m) {
            this.signingSecret = ZonelyGJson.asString(m, "signing_secret");
            this.note = ZonelyGJson.asString(m, "note");
        }

        public String getSigningSecret() { return signingSecret; }
        public String getNote() { return note; }
    }

    public static final class WebhookEvent {
        private final String event;
        private final String eventId;
        private final String timestamp;
        private final Map<String, Object> data;
        private final Map<String, Object> raw;

        WebhookEvent(String event, String eventId, String timestamp, Map<String, Object> data, Map<String, Object> raw) {
            this.event = event;
            this.eventId = eventId;
            this.timestamp = timestamp;
            this.data = Collections.unmodifiableMap(data);
            this.raw = Collections.unmodifiableMap(raw);
        }

        public String getEvent() { return event; }
        public String getEventId() { return eventId; }
        public String getTimestamp() { return timestamp; }
        public Map<String, Object> getData() { return data; }
        public Map<String, Object> raw() { return raw; }
    }

    public static final class DeliverMarketOrderResult {
        private final String orderId;
        private final String orderCode;
        private final int deliveredCount;

        DeliverMarketOrderResult(Map<String, Object> m) {
            this.orderId = ZonelyGJson.asString(m, "order_id");
            this.orderCode = ZonelyGJson.asString(m, "order_code");
            this.deliveredCount = ZonelyGJson.asInt(m, "delivered_count", 0);
        }

        public String getOrderId() { return orderId; }
        public String getOrderCode() { return orderCode; }
        public int getDeliveredCount() { return deliveredCount; }
    }
}
