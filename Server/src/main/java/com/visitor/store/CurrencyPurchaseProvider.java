package com.visitor.store;

import com.visitor.protocol.Types;

/**
 * Default {@link PurchaseProvider} using earned in-game Omen Shards ({@code STORE-1A}).
 * Uses strictly server-side {@link CosmeticItem#shardPrice}; never accepts client prices.
 */
public final class CurrencyPurchaseProvider implements PurchaseProvider {
    public static final String PROVIDER_ID = "omen_shards";

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

    @Override
    public boolean debitsInGameCurrency() {
        return true;
    }

    @Override
    public AuthorizationResult authorize(PurchaseContext context) {
        int price = context.item.shardPrice;
        if (price <= 0) {
            return AuthorizationResult.reject(
                    Types.PurchaseStatusP.PURCHASE_STATUS_ALREADY_OWNED,
                    "Starter cosmetics are already unlocked for free.");
        }
        int balance = context.profile.cosmeticCurrencyBalance;
        if (balance < price) {
            return AuthorizationResult.reject(
                    Types.PurchaseStatusP.PURCHASE_STATUS_INSUFFICIENT_BALANCE,
                    "Insufficient " + CosmeticCatalog.CURRENCY_NAME + " (" + balance + " / " + price + ").");
        }
        return AuthorizationResult.approve(price);
    }
}
