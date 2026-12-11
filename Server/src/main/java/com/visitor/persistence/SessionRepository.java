package com.visitor.persistence;

import java.util.Optional;

/** Repository abstraction for opaque authentication sessions keyed by SHA-256 token hash. */
public interface SessionRepository {
    Optional<SessionRecord> findByTokenHash(String sha256HexToken);

    void save(SessionRecord record);

    void touchExpiration(String sha256HexToken, long lastActivityEpochMs, long expiresAtEpochSec);

    void revokeByTokenHash(String sha256HexToken);
}
