package com.visitor.server;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Server-authoritative per-(match, player) rate limiter for in-match emotes ({@code OMEN-EMOTES-001}).
 *
 * <p>Enforces both a minimum per-emote cooldown (default 1.5s) and a rolling burst window cap
 * (default 4 emotes per 10s). Rejections are non-fatal and must never disconnect the match socket.
 * Uses an injectable {@link LongSupplier} clock for deterministic unit testing.
 */
public final class EmoteRateLimiter {

    public static final long DEFAULT_MIN_COOLDOWN_MS = 1_500L;
    public static final long DEFAULT_BURST_WINDOW_MS = 10_000L;
    public static final int DEFAULT_MAX_BURST_COUNT = 4;

    public enum RejectReason {
        NONE,
        INVALID_PARTICIPANT,
        COOLDOWN,
        BURST_CAP
    }

    public static final class Decision {
        public final boolean allowed;
        public final long sentAtMs;
        public final long retryAfterMs;
        public final RejectReason reason;

        private Decision(boolean allowed, long sentAtMs, long retryAfterMs, RejectReason reason) {
            this.allowed = allowed;
            this.sentAtMs = sentAtMs;
            this.retryAfterMs = retryAfterMs;
            this.reason = reason;
        }

        static Decision allow(long sentAtMs) {
            return new Decision(true, sentAtMs, 0L, RejectReason.NONE);
        }

        static Decision reject(long nowMs, long retryAfterMs, RejectReason reason) {
            return new Decision(false, nowMs, Math.max(0L, retryAfterMs), reason);
        }
    }

    private static final class PlayerWindow {
        private long lastAcceptedMs = Long.MIN_VALUE;
        private final Deque<Long> acceptedTimestamps = new ArrayDeque<>();
    }

    private final long minCooldownMs;
    private final long burstWindowMs;
    private final int maxBurstCount;
    private final LongSupplier clockMillis;
    private final ConcurrentHashMap<UUID, ConcurrentHashMap<UUID, PlayerWindow>> matchWindows = new ConcurrentHashMap<>();

    public EmoteRateLimiter(LongSupplier clockMillis) {
        this(DEFAULT_MIN_COOLDOWN_MS, DEFAULT_BURST_WINDOW_MS, DEFAULT_MAX_BURST_COUNT, clockMillis);
    }

    public EmoteRateLimiter(long minCooldownMs, long burstWindowMs, int maxBurstCount, LongSupplier clockMillis) {
        if (minCooldownMs < 0L) {
            throw new IllegalArgumentException("minCooldownMs must be >= 0");
        }
        if (burstWindowMs <= 0L) {
            throw new IllegalArgumentException("burstWindowMs must be > 0");
        }
        if (maxBurstCount <= 0) {
            throw new IllegalArgumentException("maxBurstCount must be > 0");
        }
        this.minCooldownMs = minCooldownMs;
        this.burstWindowMs = burstWindowMs;
        this.maxBurstCount = maxBurstCount;
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    public long getMinCooldownMs() {
        return minCooldownMs;
    }

    public long getBurstWindowMs() {
        return burstWindowMs;
    }

    public int getMaxBurstCount() {
        return maxBurstCount;
    }

    public Decision tryAcquire(UUID matchId, UUID playerId) {
        long now = clockMillis.getAsLong();
        if (matchId == null || playerId == null) {
            return Decision.reject(now, 0L, RejectReason.INVALID_PARTICIPANT);
        }
        Map<UUID, PlayerWindow> players = matchWindows.computeIfAbsent(matchId, id -> new ConcurrentHashMap<>());
        PlayerWindow window = players.computeIfAbsent(playerId, id -> new PlayerWindow());
        synchronized (window) {
            // Evict timestamps outside the rolling burst window.
            while (!window.acceptedTimestamps.isEmpty()) {
                long oldest = window.acceptedTimestamps.peekFirst();
                if (now - oldest >= burstWindowMs) {
                    window.acceptedTimestamps.removeFirst();
                } else {
                    break;
                }
            }
            if (window.lastAcceptedMs != Long.MIN_VALUE) {
                long elapsed = now - window.lastAcceptedMs;
                if (elapsed < minCooldownMs) {
                    return Decision.reject(now, minCooldownMs - elapsed, RejectReason.COOLDOWN);
                }
            }
            if (window.acceptedTimestamps.size() >= maxBurstCount) {
                long oldest = window.acceptedTimestamps.peekFirst();
                long retryAfter = Math.max(1L, burstWindowMs - (now - oldest));
                return Decision.reject(now, retryAfter, RejectReason.BURST_CAP);
            }
            window.acceptedTimestamps.addLast(now);
            window.lastAcceptedMs = now;
            return Decision.allow(now);
        }
    }

    public void clearMatch(UUID matchId) {
        if (matchId != null) {
            matchWindows.remove(matchId);
        }
    }

    public int trackedMatchCount() {
        return matchWindows.size();
    }
}
