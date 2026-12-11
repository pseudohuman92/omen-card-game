package com.visitor.persistence;

import com.visitor.protocol.Types;

import java.util.Objects;

/**
 * Immutable receipt record for a completed cosmetic store purchase persisted on a player profile
 * ({@code OMEN-STORE-001} / {@code OMEN-DB-001}). Used both for purchase audit history and
 * idempotency-key deduplication so duplicate requests return the original receipt without double-charging.
 */
public final class StoreTransactionRecord {
    public static final int MAX_PERSISTED_TRANSACTIONS = 64;

    public final String transactionId;
    public final String idempotencyKey;
    public final String itemId;
    public final String providerId;
    public final int shardsCharged;
    public final int balanceAfter;
    public final long purchasedAtEpochMs;

    public StoreTransactionRecord(String transactionId,
                                  String idempotencyKey,
                                  String itemId,
                                  String providerId,
                                  int shardsCharged,
                                  int balanceAfter,
                                  long purchasedAtEpochMs) {
        this.transactionId = Objects.requireNonNull(transactionId, "transactionId").trim();
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey").trim();
        this.itemId = Objects.requireNonNull(itemId, "itemId").trim();
        this.providerId = providerId == null ? "" : providerId.trim();
        this.shardsCharged = Math.max(0, shardsCharged);
        this.balanceAfter = Math.max(0, balanceAfter);
        this.purchasedAtEpochMs = purchasedAtEpochMs;
    }

    public Types.StorePurchaseReceiptP toProto() {
        return Types.StorePurchaseReceiptP.newBuilder()
                .setTransactionId(transactionId)
                .setIdempotencyKey(idempotencyKey)
                .setItemId(itemId)
                .setProviderId(providerId)
                .setShardsCharged(shardsCharged)
                .setBalanceAfter(balanceAfter)
                .setPurchasedAtEpochMs(purchasedAtEpochMs)
                .build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StoreTransactionRecord)) return false;
        StoreTransactionRecord that = (StoreTransactionRecord) o;
        return shardsCharged == that.shardsCharged
                && balanceAfter == that.balanceAfter
                && purchasedAtEpochMs == that.purchasedAtEpochMs
                && transactionId.equals(that.transactionId)
                && idempotencyKey.equals(that.idempotencyKey)
                && itemId.equals(that.itemId)
                && providerId.equals(that.providerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(transactionId, idempotencyKey, itemId, providerId,
                shardsCharged, balanceAfter, purchasedAtEpochMs);
    }
}
