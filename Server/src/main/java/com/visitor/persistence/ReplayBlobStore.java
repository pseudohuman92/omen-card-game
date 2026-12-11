package com.visitor.persistence;

import java.util.Optional;
import java.util.UUID;

/**
 * Pluggable replay blob storage seam ({@code D2 Option A}).
 * Defaults to chunked DynamoDB binary items (<= 256 KB per chunk) or in-memory storage,
 * allowing future S3 offload without altering {@link MatchLogRepository} callers.
 */
public interface ReplayBlobStore {
    /** Store compressed replay bytes and return a descriptive pointer (e.g., {@code dynamodb:chunks:2}). */
    String saveReplayBlob(UUID matchId, byte[] gzippedPayload, long expiresAtEpochSec);

    /** Load and reassemble compressed replay bytes for {@code matchId}. */
    Optional<byte[]> loadReplayBlob(UUID matchId);

    /** Delete all stored replay chunks/blobs for {@code matchId}. */
    void deleteReplayBlob(UUID matchId);
}
