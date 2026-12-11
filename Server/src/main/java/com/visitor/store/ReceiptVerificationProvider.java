package com.visitor.store;

import com.visitor.protocol.Types;

/**
 * Abstract external-checkout receipt verification seam ({@code STORE-1A}).
 *
 * <p>External checkout integrations (e.g., Web/Stripe, Steam, Apple App Store, Google Play)
 * implement {@link #verifyReceipt(PurchaseContext)} using runtime-injected credentials (never
 * hardcoded in source) and grant cosmetics without debiting in-game Omen Shards.
 */
public abstract class ReceiptVerificationProvider implements PurchaseProvider {

    @Override
    public final boolean debitsInGameCurrency() {
        return false;
    }

    @Override
    public final AuthorizationResult authorize(PurchaseContext context) {
        if (context.externalReceipt.isEmpty()) {
            return AuthorizationResult.reject(
                    Types.PurchaseStatusP.PURCHASE_STATUS_RECEIPT_INVALID,
                    "External purchase receipt is required.");
        }
        if (context.item.starterFree) {
            return AuthorizationResult.reject(
                    Types.PurchaseStatusP.PURCHASE_STATUS_ALREADY_OWNED,
                    "Starter cosmetics are already unlocked for free.");
        }
        return verifyReceipt(context);
    }

    /** Verifies a platform-signed external checkout receipt against the requested player and item. */
    protected abstract AuthorizationResult verifyReceipt(PurchaseContext context);
}
