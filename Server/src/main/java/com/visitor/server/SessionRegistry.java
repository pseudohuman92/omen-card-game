package com.visitor.server;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;

/**
 * In-memory ephemeral session store implementing {@code D1 (Option A)}:
 * server-issued 256-bit {@link SecureRandom} opaque session tokens keyed by
 * SHA-256 hash so raw tokens are never stored in maps or emitted to logs.
 *
 * <p>Designed for seamless future plug-in of a persistent {@code SessionRepository}
 * ({@code OMEN-DB-001}) without changing endpoint authentication semantics.
 */
public final class SessionRegistry {
    public static final long DEFAULT_SESSION_TTL_MILLIS = 24L * 60L * 60L * 1000L;
    private static final int TOKEN_BYTES = 32; // 256 bits
    private static final int MAX_TOKEN_LENGTH = 128;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();

    public static final class SessionRecord {
        public final UUID sessionId;
        public final String tokenHashHex;
        public final String displayName;
        public final long createdAtMillis;
        private volatile long lastAccessedMillis;

        SessionRecord(UUID sessionId, String tokenHashHex, String displayName, long nowMillis) {
            this.sessionId = sessionId;
            this.tokenHashHex = tokenHashHex;
            this.displayName = displayName;
            this.createdAtMillis = nowMillis;
            this.lastAccessedMillis = nowMillis;
        }

        public long getLastAccessedMillis() {
            return lastAccessedMillis;
        }

        void touch(long nowMillis) {
            this.lastAccessedMillis = nowMillis;
        }
    }

    public static final class IssuedSession {
        public final SessionRecord record;
        public final String rawToken;

        IssuedSession(SessionRecord record, String rawToken) {
            this.record = record;
            this.rawToken = rawToken;
        }
    }

    private final ConcurrentMap<String, SessionRecord> byTokenHash = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, SessionRecord> bySessionId = new ConcurrentHashMap<>();
    private final LongSupplier clockMillis;
    private volatile long sessionTtlMillis;

    public SessionRegistry() {
        this(System::currentTimeMillis,
                Long.getLong("omen.sessionTtlMillis", DEFAULT_SESSION_TTL_MILLIS));
    }

    SessionRegistry(LongSupplier clockMillis, long sessionTtlMillis) {
        this.clockMillis = clockMillis;
        this.sessionTtlMillis = Math.max(1_000L, sessionTtlMillis);
    }

    public void setSessionTtlMillis(long ttlMillis) {
        if (ttlMillis <= 0L) {
            throw new IllegalArgumentException("Session TTL must be positive");
        }
        this.sessionTtlMillis = ttlMillis;
    }

    /** Issue a fresh 256-bit opaque guest session with a sanitized display name. */
    public IssuedSession createGuestSession(String requestedDisplayName) {
        long now = clockMillis.getAsLong();
        UUID sessionId = UUID.randomUUID();
        String sanitizedName = EndpointSecuritySupport.sanitizeDisplayName(requestedDisplayName, sessionId);
        byte[] rawBytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(rawBytes);
        String rawToken = URL_ENCODER.encodeToString(rawBytes);
        String tokenHash = sha256Hex(rawToken);
        SessionRecord record = new SessionRecord(sessionId, tokenHash, sanitizedName, now);
        byTokenHash.put(tokenHash, record);
        bySessionId.put(sessionId, record);
        return new IssuedSession(record, rawToken);
    }

    /**
     * Validate a raw bearer token and refresh its sliding TTL.
     * Returns {@code null} if the token is missing, malformed, unknown, or expired.
     */
    public SessionRecord authenticateToken(String rawToken) {
        if (rawToken == null || rawToken.isEmpty() || rawToken.length() > MAX_TOKEN_LENGTH) {
            return null;
        }
        String tokenHash = sha256Hex(rawToken);
        SessionRecord record = byTokenHash.get(tokenHash);
        if (record == null) {
            return null;
        }
        long now = clockMillis.getAsLong();
        if (now - record.getLastAccessedMillis() >= sessionTtlMillis) {
            invalidate(record.sessionId);
            return null;
        }
        record.touch(now);
        return record;
    }

    public SessionRecord getBySessionId(UUID sessionId) {
        return sessionId == null ? null : bySessionId.get(sessionId);
    }

    public void invalidate(UUID sessionId) {
        if (sessionId == null) return;
        SessionRecord removed = bySessionId.remove(sessionId);
        if (removed != null) {
            byTokenHash.remove(removed.tokenHashHex, removed);
        }
    }

    public int evictExpired() {
        long now = clockMillis.getAsLong();
        int evicted = 0;
        for (SessionRecord record : bySessionId.values()) {
            if (now - record.getLastAccessedMillis() >= sessionTtlMillis) {
                invalidate(record.sessionId);
                evicted++;
            }
        }
        return evicted;
    }

    public int size() {
        return bySessionId.size();
    }

    public void clear() {
        byTokenHash.clear();
        bySessionId.clear();
    }

    static String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(Character.forDigit((b >>> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
