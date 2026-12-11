package com.visitor.store;

import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.protocol.Types;

import java.util.Objects;
import java.util.UUID;

/**
 * Pluggable purchase authorization seam ({@code OMEN-STORE-001} / {@code STORE-1A}).
 *
 * <p>Implementations include earned in-game Omen Shards ({@link CurrencyPurchaseProvider})
 * and external checkout receipt verification ({@link ReceiptVerificationProvider}).
 * Server catalog pricing is always authoritative; client-supplied price fields are never trusted.
 */
public interface PurchaseProvider {
    String providerId();

    boolean debitsInGameCurrency();

    AuthorizationResult authorize(PurchaseContext context);

    final class PurchaseContext {
        public final UUID playerId;
        public final CosmeticItem item;
        public final String idempotencyKey;
        public final String externalReceipt;
        public final PlayerProfileRecord profile;

        public PurchaseContext(UUID playerId,
                               CosmeticItem item,
                               String idempotencyKey,
                               String externalReceipt,
                               PlayerProfileRecord profile) {
            this.playerId = Objects.requireNonNull(playerId, "playerId");
            this.item = Objects.requireNonNull(item, "item");
            this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
            this.externalReceipt = externalReceipt == null ? "" : externalReceipt.trim();
            this.profile = Objects.requireNonNull(profile, "profile");
        }
    }

    final class AuthorizationResult {
        public final boolean approved;
        public final int shardsToDebit;
        public final Types.PurchaseStatusP failureStatus;
        public final String errorMessage;

        private AuthorizationResult(boolean approved,
                                    int shardsToDebit,
                                    Types.PurchaseStatusP failureStatus,
                                    String errorMessage) {
            this.approved = approved;
            this.shardsToDebit = Math.max(0, shardsToDebit);
            this.failureStatus = failureStatus;
            this.errorMessage = errorMessage == null ? "" : errorMessage;
        }

        public static AuthorizationResult approve(int shardsToDebit) {
            return new AuthorizationResult(true, shardsToDebit, Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED, "");
        }

        public static AuthorizationResult reject(Types.PurchaseStatusP status, String errorMessage) {
            Types.PurchaseStatusP effective = (status == null || status == Types.PurchaseStatusP.PURCHASE_STATUS_SUCCEEDED)
                    ? Types.PurchaseStatusP.PURCHASE_STATUS_REJECTED
                    : status;
            return new AuthorizationResult(false, 0, effective, errorMessage);
        }
    }
}
