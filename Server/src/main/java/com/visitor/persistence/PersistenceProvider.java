package com.visitor.persistence;

/**
 * Lifecycle-managed bundle of OMEN persistence repositories and health readiness probe.
 */
public interface PersistenceProvider extends AutoCloseable {
    String backendName();

    ProfileRepository profiles();

    DeckRepository decks();

    MatchLogRepository matchLogs();

    SessionRepository sessions();

    TournamentRunRepository runs();

    ReplayBlobStore replayBlobStore();

    /**
     * Lightweight, non-blocking (or TTL-cached) readiness probe consumed by {@code GET /health}.
     * Must never expose credentials, endpoints, or table ARNs.
     */
    boolean isHealthy();

    @Override
    void close();
}
