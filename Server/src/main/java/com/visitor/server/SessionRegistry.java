package com.visitor.server;

import com.visitor.persistence.SessionRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Session store implementing {@code OMEN-SEC-001 D1 (Option A)} and {@code OMEN-DB-001}:
 * server-issued 256-bit {@link SecureRandom} opaque session tokens keyed by SHA-256 hash so
 * raw tokens are never stored at rest or emitted to logs. Optionally backed by a persistent
 * {@link SessionRepository} (e.g., DynamoDB {@code omen_sessions}) with throttled TTL touches.
 */
public final class SessionRegistry {
    private static final Logger LOG = Logger.getLogger(SessionRegistry.class.getName());
    public static final long DEFAULT_SESSION_TTL_MILLIS = 24L * 60L * 60L * 1000L;
    static final long TOUCH_THROTTLE_MILLIS = 5L * 60L * 1000L;
    private static final int TOKEN_BYTES = 32; // 256 bits
    private static final int MAX_TOKEN_LENGTH = 128;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();

    public static final class SessionRecord {
        public final UUID sessionId;
        public final String tokenHashHex;
        public volatile String displayName;
        public final long createdAtMillis;
        private volatile long lastAccessedMillis;
        private volatile long lastPersistedTouchMillis;

        SessionRecord(UUID sessionId, String tokenHashHex, String displayName, long nowMillis) {
            this(sessionId, tokenHashHex, displayName, nowMillis, nowMillis);
        }

        SessionRecord(UUID sessionId, String tokenHashHex, String displayName,
                      long createdAtMillis, long lastAccessedMillis) {
            this.sessionId = sessionId;
            this.tokenHashHex = tokenHashHex;
            this.displayName = displayName;
            this.createdAtMillis = createdAtMillis;
            this.lastAccessedMillis = lastAccessedMillis;
            this.lastPersistedTouchMillis = lastAccessedMillis;
        }

        public long getLastAccessedMillis() {
            return lastAccessedMillis;
        }

        void touch(long nowMillis) {
            this.lastAccessedMillis = nowMillis;
        }

        boolean shouldPersistTouch(long nowMillis) {
            return (nowMillis - lastPersistedTouchMillis) >= TOUCH_THROTTLE_MILLIS;
        }

        void markTouchPersisted(long nowMillis) {
            this.lastPersistedTouchMillis = nowMillis;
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
    private final ConcurrentMap<UUID, java.util.Set<SessionRecord>> bySessionId = new ConcurrentHashMap<>();
    private final LongSupplier clockMillis;
    private final SessionRepository repository;
    private volatile long sessionTtlMillis;

    public SessionRegistry() {
        this(System::currentTimeMillis,
                Long.getLong("omen.sessionTtlMillis", DEFAULT_SESSION_TTL_MILLIS),
                null);
    }

    public SessionRegistry(SessionRepository repository) {
        this(System::currentTimeMillis,
                Long.getLong("omen.sessionTtlMillis", DEFAULT_SESSION_TTL_MILLIS),
                repository);
    }

    SessionRegistry(LongSupplier clockMillis, long sessionTtlMillis) {
        this(clockMillis, sessionTtlMillis, null);
    }

    public SessionRegistry(LongSupplier clockMillis, long sessionTtlMillis, SessionRepository repository) {
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
        this.sessionTtlMillis = Math.max(1_000L, sessionTtlMillis);
        this.repository = repository;
    }

    public void setSessionTtlMillis(long ttlMillis) {
        if (ttlMillis <= 0L) {
            throw new IllegalArgumentException("Session TTL must be positive");
        }
        this.sessionTtlMillis = ttlMillis;
    }

    /** Issue a fresh 256-bit opaque guest session with a sanitized display name. */
    public IssuedSession createGuestSession(String requestedDisplayName) {
        return createSessionForPlayer(UUID.randomUUID(), requestedDisplayName);
    }

    /** Issue a fresh 256-bit opaque session token bound to an existing player/account UUID (multi-device). */
    public IssuedSession createSessionForPlayer(UUID playerId, String requestedDisplayName) {
        long now = clockMillis.getAsLong();
        UUID sessionId = playerId == null ? UUID.randomUUID() : playerId;
        String sanitizedName = EndpointSecuritySupport.sanitizeDisplayName(requestedDisplayName, sessionId);
        byte[] rawBytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(rawBytes);
        String rawToken = URL_ENCODER.encodeToString(rawBytes);
        String tokenHash = sha256Hex(rawToken);
        SessionRecord record = new SessionRecord(sessionId, tokenHash, sanitizedName, now);
        indexSession(record);
        if (repository != null) {
            long expiresAtEpochSec = computeExpiresAtEpochSec(now);
            try {
                repository.save(new com.visitor.persistence.SessionRecord(
                        tokenHash, sessionId, sanitizedName, now, now, expiresAtEpochSec));
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Failed to persist new session sessionId=" + sessionId, e);
            }
        }
        return new IssuedSession(record, rawToken);
    }

    private void indexSession(SessionRecord record) {
        byTokenHash.put(record.tokenHashHex, record);
        bySessionId.computeIfAbsent(record.sessionId, k -> ConcurrentHashMap.newKeySet()).add(record);
    }

    /**
     * Validate a raw bearer token and refresh its sliding TTL.
     * Hydrates from {@link SessionRepository} on cache miss so sessions survive restarts.
     * Returns {@code null} if the token is missing, malformed, unknown, or expired.
     */
    public SessionRecord authenticateToken(String rawToken) {
        if (rawToken == null || rawToken.isEmpty() || rawToken.length() > MAX_TOKEN_LENGTH) {
            return null;
        }
        String tokenHash = sha256Hex(rawToken);
        long now = clockMillis.getAsLong();
        SessionRecord record = byTokenHash.get(tokenHash);
        if (record == null && repository != null) {
            try {
                Optional<com.visitor.persistence.SessionRecord> persisted = repository.findByTokenHash(tokenHash);
                if (persisted.isPresent()) {
                    com.visitor.persistence.SessionRecord p = persisted.get();
                    if ((p.expiresAtEpochSec <= 0L || (now / 1000L) < p.expiresAtEpochSec)
                            && (now - p.lastActivityEpochMs) < sessionTtlMillis) {
                        record = new SessionRecord(
                                p.sessionId, p.tokenHashHex, p.displayName,
                                p.createdAtEpochMs, p.lastActivityEpochMs);
                        indexSession(record);
                    }
                }
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Failed to hydrate session from repository", e);
            }
        }
        if (record == null) {
            return null;
        }
        if (now - record.getLastAccessedMillis() >= sessionTtlMillis) {
            revokeTokenHash(record.tokenHashHex);
            return null;
        }
        record.touch(now);
        if (repository != null && record.shouldPersistTouch(now)) {
            long expiresAtEpochSec = computeExpiresAtEpochSec(now);
            try {
                repository.touchExpiration(tokenHash, now, expiresAtEpochSec);
                record.markTouchPersisted(now);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Failed to touch persisted session sessionId=" + record.sessionId, e);
            }
        }
        return record;
    }

    public SessionRecord getBySessionId(UUID sessionId) {
        if (sessionId == null) return null;
        java.util.Set<SessionRecord> set = bySessionId.get(sessionId);
        if (set == null || set.isEmpty()) return null;
        return set.iterator().next();
    }

    /** Updates the cached display name across all active sessions belonging to {@code sessionId}. */
    public void updateDisplayName(UUID sessionId, String newDisplayName) {
        if (sessionId == null || newDisplayName == null || newDisplayName.isBlank()) return;
        java.util.Set<SessionRecord> set = bySessionId.get(sessionId);
        if (set == null) return;
        for (SessionRecord rec : set) {
            rec.displayName = newDisplayName;
        }
    }

    /** Revokes a single raw bearer token without affecting other devices on the same account. */
    public boolean revokeToken(String rawToken) {
        if (rawToken == null || rawToken.isEmpty() || rawToken.length() > MAX_TOKEN_LENGTH) {
            return false;
        }
        return revokeTokenHash(sha256Hex(rawToken));
    }

    /** Revokes a single session token by its SHA-256 hash. */
    public boolean revokeTokenHash(String tokenHashHex) {
        if (tokenHashHex == null || tokenHashHex.isEmpty()) return false;
        SessionRecord removed = byTokenHash.remove(tokenHashHex);
        if (removed != null) {
            java.util.Set<SessionRecord> set = bySessionId.get(removed.sessionId);
            if (set != null) {
                set.remove(removed);
                if (set.isEmpty()) {
                    bySessionId.remove(removed.sessionId, set);
                }
            }
        }
        if (repository != null) {
            try {
                repository.revokeByTokenHash(tokenHashHex);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Failed to revoke persisted session token", e);
            }
        }
        return removed != null;
    }

    /** Revokes ALL active sessions/tokens for a given player/account UUID. */
    public void invalidate(UUID sessionId) {
        if (sessionId == null) return;
        java.util.Set<SessionRecord> removedSet = bySessionId.remove(sessionId);
        if (removedSet != null) {
            for (SessionRecord removed : removedSet) {
                byTokenHash.remove(removed.tokenHashHex, removed);
                if (repository != null) {
                    try {
                        repository.revokeByTokenHash(removed.tokenHashHex);
                    } catch (RuntimeException e) {
                        LOG.log(Level.WARNING, "Failed to revoke persisted session sessionId=" + sessionId, e);
                    }
                }
            }
        }
    }

    public int evictExpired() {
        long now = clockMillis.getAsLong();
        int evicted = 0;
        for (SessionRecord record : byTokenHash.values()) {
            if (now - record.getLastAccessedMillis() >= sessionTtlMillis) {
                if (revokeTokenHash(record.tokenHashHex)) {
                    evicted++;
                }
            }
        }
        return evicted;
    }

    public int size() {
        return byTokenHash.size();
    }

    /** Clears process-local session cache without revoking durable repository records. */
    public void clear() {
        byTokenHash.clear();
        bySessionId.clear();
    }

    private long computeExpiresAtEpochSec(long nowMillis) {
        return Math.max(1L, (nowMillis + sessionTtlMillis + 999L) / 1000L);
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
