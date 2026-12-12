package com.visitor.server;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;

/**
 * Per-IP WebSocket connection rate and concurrency limiter.
 * Enforces both a sliding-window connection rate cap and a concurrent open-socket cap per IP.
 */
public final class IpConnectionLimiter {
    public static final int DEFAULT_MAX_CONNECTIONS_PER_WINDOW =
            Math.max(5, Integer.getInteger("omen.ipMaxConnectionsPerMinute", 60));
    public static final long DEFAULT_WINDOW_MILLIS =
            Math.max(1_000L, Long.getLong("omen.ipRateWindowMillis", 60_000L));
    public static final int DEFAULT_MAX_CONCURRENT_PER_IP =
            Math.max(2, Integer.getInteger("omen.ipMaxConcurrentConnections", 32));

    private static final class IpBucket {
        final Deque<Long> connectTimestamps = new ArrayDeque<>();
        int activeConnections = 0;
        long lastActivityMs = 0L;
    }

    private final int maxConnectionsPerWindow;
    private final long windowMillis;
    private final int maxConcurrentPerIp;
    private final LongSupplier clockMillis;
    private final ConcurrentMap<String, IpBucket> buckets = new ConcurrentHashMap<>();

    public IpConnectionLimiter() {
        this(DEFAULT_MAX_CONNECTIONS_PER_WINDOW, DEFAULT_WINDOW_MILLIS,
                DEFAULT_MAX_CONCURRENT_PER_IP, System::currentTimeMillis);
    }

    public IpConnectionLimiter(int maxConnectionsPerWindow,
                               long windowMillis,
                               int maxConcurrentPerIp,
                               LongSupplier clockMillis) {
        this.maxConnectionsPerWindow = Math.max(1, maxConnectionsPerWindow);
        this.windowMillis = Math.max(100L, windowMillis);
        this.maxConcurrentPerIp = Math.max(1, maxConcurrentPerIp);
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
    }

    /** Attempts to acquire a connection slot for {@code rawIp}. Returns {@code false} when throttled. */
    public boolean tryAcquire(String rawIp) {
        String ip = normalizeIp(rawIp);
        long now = clockMillis.getAsLong();
        IpBucket bucket = buckets.computeIfAbsent(ip, k -> new IpBucket());
        synchronized (bucket) {
            pruneOld(bucket, now);
            if (bucket.activeConnections >= maxConcurrentPerIp) {
                return false;
            }
            if (bucket.connectTimestamps.size() >= maxConnectionsPerWindow) {
                return false;
            }
            bucket.connectTimestamps.addLast(now);
            bucket.activeConnections++;
            bucket.lastActivityMs = now;
            return true;
        }
    }

    /** Releases a previously acquired connection slot for {@code rawIp}. */
    public void release(String rawIp) {
        String ip = normalizeIp(rawIp);
        IpBucket bucket = buckets.get(ip);
        if (bucket == null) {
            return;
        }
        long now = clockMillis.getAsLong();
        synchronized (bucket) {
            if (bucket.activeConnections > 0) {
                bucket.activeConnections--;
            }
            bucket.lastActivityMs = now;
        }
    }

    /** Evicts idle IP buckets whose rate windows have expired and have zero active connections. */
    public int evictIdle() {
        long now = clockMillis.getAsLong();
        int evicted = 0;
        for (java.util.Map.Entry<String, IpBucket> entry : buckets.entrySet()) {
            IpBucket bucket = entry.getValue();
            synchronized (bucket) {
                pruneOld(bucket, now);
                if (bucket.activeConnections == 0 && bucket.connectTimestamps.isEmpty()
                        && (now - bucket.lastActivityMs) >= windowMillis) {
                    if (buckets.remove(entry.getKey(), bucket)) {
                        evicted++;
                    }
                }
            }
        }
        return evicted;
    }

    public int activeConnectionsFor(String rawIp) {
        IpBucket bucket = buckets.get(normalizeIp(rawIp));
        if (bucket == null) return 0;
        synchronized (bucket) {
            return bucket.activeConnections;
        }
    }

    public int trackedIpCount() {
        return buckets.size();
    }

    private void pruneOld(IpBucket bucket, long now) {
        long cutoff = now - windowMillis;
        while (!bucket.connectTimestamps.isEmpty() && bucket.connectTimestamps.peekFirst() <= cutoff) {
            bucket.connectTimestamps.pollFirst();
        }
    }

    static String normalizeIp(String rawIp) {
        if (rawIp == null) {
            return "unknown";
        }
        String trimmed = rawIp.trim();
        if (trimmed.isEmpty()) {
            return "unknown";
        }
        return trimmed.length() > 64 ? trimmed.substring(0, 64) : trimmed;
    }
}
