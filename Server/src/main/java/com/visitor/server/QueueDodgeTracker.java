package com.visitor.server;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;

/**
 * Tracks repeated PvP queue dodges / disconnect forfeits per player session and applies
 * escalating matchmaking cooldowns to deter queue-sniping and griefing.
 */
public final class QueueDodgeTracker {
    public static final long DEFAULT_ROLLING_WINDOW_MILLIS =
            Math.max(10_000L, Long.getLong("omen.queueDodgeWindowMillis", 5L * 60L * 1000L));
    public static final int DEFAULT_GRACE_DODGES =
            Math.max(1, Integer.getInteger("omen.queueDodgeGraceCount", 2));
    public static final long DEFAULT_BASE_COOLDOWN_MILLIS =
            Math.max(1_000L, Long.getLong("omen.queueDodgeBaseCooldownMillis", 15_000L));
    public static final long DEFAULT_MAX_COOLDOWN_MILLIS =
            Math.max(DEFAULT_BASE_COOLDOWN_MILLIS, Long.getLong("omen.queueDodgeMaxCooldownMillis", 120_000L));

    private static final class DodgeState {
        final Deque<Long> recentDodges = new ArrayDeque<>();
        long cooldownUntilMs = 0L;
    }

    private final long rollingWindowMillis;
    private final int graceDodges;
    private final long baseCooldownMillis;
    private final long maxCooldownMillis;
    private final LongSupplier clockMillis;
    private final ConcurrentMap<UUID, DodgeState> states = new ConcurrentHashMap<>();

    public QueueDodgeTracker(LongSupplier clockMillis) {
        this(DEFAULT_ROLLING_WINDOW_MILLIS, DEFAULT_GRACE_DODGES,
                DEFAULT_BASE_COOLDOWN_MILLIS, DEFAULT_MAX_COOLDOWN_MILLIS, clockMillis);
    }

    public QueueDodgeTracker(long rollingWindowMillis,
                             int graceDodges,
                             long baseCooldownMillis,
                             long maxCooldownMillis,
                             LongSupplier clockMillis) {
        this.rollingWindowMillis = Math.max(1_000L, rollingWindowMillis);
        this.graceDodges = Math.max(1, graceDodges);
        this.baseCooldownMillis = Math.max(100L, baseCooldownMillis);
        this.maxCooldownMillis = Math.max(this.baseCooldownMillis, maxCooldownMillis);
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    /** Records a queue dodge (disconnecting/cancelling while queued). Escalates cooldown past grace threshold. */
    public long recordQueueDodge(UUID sessionId) {
        if (sessionId == null) return 0L;
        long now = clockMillis.getAsLong();
        DodgeState state = states.computeIfAbsent(sessionId, k -> new DodgeState());
        synchronized (state) {
            pruneOld(state, now);
            state.recentDodges.addLast(now);
            int count = state.recentDodges.size();
            if (count >= graceDodges) {
                int penaltyTier = count - graceDodges;
                long duration = Math.min(maxCooldownMillis, baseCooldownMillis << Math.min(penaltyTier, 4));
                state.cooldownUntilMs = Math.max(state.cooldownUntilMs, now + duration);
                return Math.max(0L, state.cooldownUntilMs - now);
            }
            return Math.max(0L, state.cooldownUntilMs - now);
        }
    }

    /** Records an immediate disconnect-forfeit penalty (no grace count). */
    public long recordDisconnectForfeit(UUID sessionId) {
        if (sessionId == null) return 0L;
        long now = clockMillis.getAsLong();
        DodgeState state = states.computeIfAbsent(sessionId, k -> new DodgeState());
        synchronized (state) {
            pruneOld(state, now);
            state.recentDodges.addLast(now);
            int penaltyTier = Math.max(0, state.recentDodges.size() - 1);
            long duration = Math.min(maxCooldownMillis, baseCooldownMillis << Math.min(penaltyTier, 4));
            state.cooldownUntilMs = Math.max(state.cooldownUntilMs, now + duration);
            return Math.max(0L, state.cooldownUntilMs - now);
        }
    }

    /** Returns remaining cooldown in milliseconds, or 0 if eligible to queue. */
    public long remainingCooldownMillis(UUID sessionId) {
        if (sessionId == null) return 0L;
        DodgeState state = states.get(sessionId);
        if (state == null) return 0L;
        long now = clockMillis.getAsLong();
        synchronized (state) {
            return Math.max(0L, state.cooldownUntilMs - now);
        }
    }

    public int evictExpired() {
        long now = clockMillis.getAsLong();
        int evicted = 0;
        for (java.util.Map.Entry<UUID, DodgeState> entry : states.entrySet()) {
            DodgeState state = entry.getValue();
            synchronized (state) {
                pruneOld(state, now);
                if (state.recentDodges.isEmpty() && state.cooldownUntilMs <= now) {
                    if (states.remove(entry.getKey(), state)) {
                        evicted++;
                    }
                }
            }
        }
        return evicted;
    }

    private void pruneOld(DodgeState state, long now) {
        long cutoff = now - rollingWindowMillis;
        while (!state.recentDodges.isEmpty() && state.recentDodges.peekFirst() <= cutoff) {
            state.recentDodges.pollFirst();
        }
    }
}
