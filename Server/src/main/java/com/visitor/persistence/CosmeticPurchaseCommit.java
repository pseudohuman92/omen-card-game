package com.visitor.persistence;

import java.util.Objects;

/**
 * Atomic outcome of {@link ProfileRepository#commitCosmeticPurchase}.
 */
public final class CosmeticPurchaseCommit {
    public enum Outcome {
        COMMITTED,
        IDEMPOTENT_REPLAY,
        IDEMPOTENCY_CONFLICT,
        ALREADY_OWNED,
        INSUFFICIENT_BALANCE
    }

    public final Outcome outcome;
    public final PlayerProfileRecord profile;
    public final StoreTransactionRecord transaction;

    public CosmeticPurchaseCommit(Outcome outcome,
                                  PlayerProfileRecord profile,
                                  StoreTransactionRecord transaction) {
        this.outcome = Objects.requireNonNull(outcome, "outcome");
        this.profile = Objects.requireNonNull(profile, "profile");
        this.transaction = transaction;
    }

    public boolean isSuccess() {
        return outcome == Outcome.COMMITTED || outcome == Outcome.IDEMPOTENT_REPLAY;
    }
}
