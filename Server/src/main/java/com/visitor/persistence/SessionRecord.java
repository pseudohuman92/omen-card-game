package com.visitor.persistence;

import java.util.Objects;
import java.util.UUID;

/**
 * Persistent authentication session record keyed strictly by SHA-256 hex digest of the
 * opaque bearer token; raw tokens are never stored at rest.
 */
public final class SessionRecord {
    public final String tokenHashHex;
    public final UUID sessionId;
    public final String displayName;
    public final long createdAtEpochMs;
    public final long lastActivityEpochMs;
    public final long expiresAtEpochSec;

    public SessionRecord(String tokenHashHex,
                         UUID sessionId,
                         String displayName,
                         long createdAtEpochMs,
                         long lastActivityEpochMs,
                         long expiresAtEpochSec) {
        this.tokenHashHex = Objects.requireNonNull(tokenHashHex, "tokenHashHex");
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId");
        this.displayName = displayName == null ? "" : displayName;
        this.createdAtEpochMs = createdAtEpochMs;
        this.lastActivityEpochMs = lastActivityEpochMs;
        this.expiresAtEpochSec = expiresAtEpochSec;
    }

    public SessionRecord withTouchedExpiration(long newLastActivityEpochMs, long newExpiresAtEpochSec) {
        return new SessionRecord(
                tokenHashHex,
                sessionId,
                displayName,
                createdAtEpochMs,
                newLastActivityEpochMs,
                newExpiresAtEpochSec);
    }
}
