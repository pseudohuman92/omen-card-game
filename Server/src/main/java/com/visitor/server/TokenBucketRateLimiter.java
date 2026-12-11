package com.visitor.server;

import java.util.function.LongSupplier;

/**
 * Lightweight per-connection token-bucket rate limiter ({@code D5 / SEC-07}).
 * Uses monotonic nanoseconds with zero background threads.
 */
public final class TokenBucketRateLimiter {
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    private final double refillPerSecond;
    private final double capacity;
    private final LongSupplier nanoClock;
    private double tokens;
    private long lastRefillNanos;

    public TokenBucketRateLimiter(double refillPerSecond, double capacity) {
        this(refillPerSecond, capacity, System::nanoTime);
    }

    TokenBucketRateLimiter(double refillPerSecond, double capacity, LongSupplier nanoClock) {
        if (refillPerSecond <= 0.0 || capacity < 1.0) {
            throw new IllegalArgumentException("Rate limiter parameters must be positive");
        }
        this.refillPerSecond = refillPerSecond;
        this.capacity = capacity;
        this.nanoClock = nanoClock;
        this.tokens = capacity;
        this.lastRefillNanos = nanoClock.getAsLong();
    }

    public static TokenBucketRateLimiter forGameplay() {
        double perSec = Math.max(1.0, Integer.getInteger("omen.rateLimit.game.perSec", 20));
        double burst = Math.max(1.0, Integer.getInteger("omen.rateLimit.game.burst", 40));
        return new TokenBucketRateLimiter(perSec, burst);
    }

    public static TokenBucketRateLimiter forProfile() {
        double perSec = Math.max(1.0, Integer.getInteger("omen.rateLimit.profile.perSec", 5));
        double burst = Math.max(1.0, Integer.getInteger("omen.rateLimit.profile.burst", 10));
        return new TokenBucketRateLimiter(perSec, burst);
    }

    public synchronized boolean tryConsume() {
        long now = nanoClock.getAsLong();
        long elapsedNanos = Math.max(0L, now - lastRefillNanos);
        if (elapsedNanos > 0L) {
            double added = (elapsedNanos / NANOS_PER_SECOND) * refillPerSecond;
            tokens = Math.min(capacity, tokens + added);
            lastRefillNanos = now;
        }
        if (tokens >= 1.0) {
            tokens -= 1.0;
            return true;
        }
        return false;
    }
}
