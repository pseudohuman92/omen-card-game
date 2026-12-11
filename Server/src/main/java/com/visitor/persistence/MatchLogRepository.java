package com.visitor.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Repository abstraction for post-match summaries and Gzipped replay payloads. */
public interface MatchLogRepository {
    void saveMatchSummary(MatchSummaryRecord summary);

    Optional<MatchSummaryRecord> findMatchSummary(UUID matchId);

    List<MatchSummaryRecord> listRecentMatchesForPlayer(UUID playerId, int limit);

    /** Persist a Gzipped JSONL replay payload and return its storage pointer (or null if skipped). */
    String saveReplay(UUID matchId, byte[] gzippedJsonl, long expiresAtEpochSec);

    /** Load a previously stored Gzipped JSONL replay payload. */
    Optional<byte[]> loadReplay(UUID matchId);
}
