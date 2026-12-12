package com.visitor.server;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Pure read-only health JSON builder and HTTP response writer used by {@link HealthServlet}.
 * Kept separate from {@link javax.servlet.http.HttpServlet} so unit tests can exercise it under
 * the provided JavaEE API stub JAR without triggering {@code GenericServlet.<clinit>}.
 */
public final class HealthHandler {

    private HealthHandler() {
    }

    public static void writeHealthResponse(GameServer server, long nowEpochMs, HttpServletResponse resp) throws IOException {
        boolean ready = server != null && server.isReady();
        String body = buildHealthJson(server, nowEpochMs);

        resp.setStatus(ready ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        resp.setContentType("application/json");
        resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resp.setHeader("Cache-Control", "no-store");
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.getWriter().write(body);
        resp.getWriter().flush();
    }

    public static String buildHealthJson(GameServer server, long nowEpochMs) {
        boolean shuttingDown = server == null || server.isShuttingDown();
        boolean persistenceReady = server != null && server.isPersistenceHealthy();
        boolean ready = !shuttingDown && persistenceReady;
        String status = ready ? "ok" : (shuttingDown ? "shutting_down" : "degraded");
        String persistenceBackend = server == null ? "none" : server.getPersistenceBackendName();
        int activeMatches = server == null ? 0 : server.getActiveMatchCount();
        int activeDrafts = server == null ? 0 : server.getActiveDraftCount();
        int activeConnections = server == null ? 0 : server.getActiveConnectionCount();
        int activeBo3Series = server == null ? 0 : server.getActiveBo3SeriesCount();
        int completedBo3Series = server == null ? 0 : server.getCompletedBo3SeriesCount();
        int activeSessions = server == null ? 0 : server.getSessionRegistry().size();
        long startedAtEpochMs = server == null ? nowEpochMs : server.getStartedAtEpochMs();
        long uptimeSeconds = server == null ? 0L : server.getUptimeSeconds(nowEpochMs);

        int bo1ConstructedQ = server == null ? 0 : server.getBo1ConstructedQueueDepth();
        int bo3ConstructedQ = server == null ? 0 : server.getBo3ConstructedQueueDepth();
        int p2DraftQ = server == null ? 0 : server.getP2DraftQueueDepth();
        int p2DraftGameQ = server == null ? 0 : server.getP2DraftGameQueueDepth();
        int p2Bo3DraftGameQ = server == null ? 0 : server.getP2Bo3DraftGameQueueDepth();
        int runQueuesTotal = server == null ? 0 : server.getRunQueueTotalDepth();
        int privateLobbies = server == null ? 0 : server.getActivePrivateLobbyCount();

        int logPending = server == null ? 0 : server.getMatchLogPendingCount();
        int logFlushed = server == null ? 0 : server.getMatchLogFlushedCount();
        int logDropped = server == null ? 0 : server.getMatchLogDroppedCount();
        int logFailed = server == null ? 0 : server.getMatchLogFailedCount();

        Runtime rt = Runtime.getRuntime();
        long heapUsedBytes = Math.max(0L, rt.totalMemory() - rt.freeMemory());
        long heapMaxBytes = rt.maxMemory();
        int threadCount = Thread.activeCount();

        return "{"
                + "\"status\":\"" + status + "\","
                + "\"ready\":" + ready + ","
                + "\"persistenceBackend\":\"" + persistenceBackend + "\","
                + "\"persistenceReady\":" + persistenceReady + ","
                + "\"activeMatches\":" + activeMatches + ","
                + "\"activeDrafts\":" + activeDrafts + ","
                + "\"activeConnections\":" + activeConnections + ","
                + "\"bo3Series\":" + activeBo3Series + ","
                + "\"completedBo3Series\":" + completedBo3Series + ","
                + "\"activeSessions\":" + activeSessions + ","
                + "\"queues\":{"
                + "\"bo1Constructed\":" + bo1ConstructedQ + ","
                + "\"bo3Constructed\":" + bo3ConstructedQ + ","
                + "\"p2Draft\":" + p2DraftQ + ","
                + "\"p2DraftGame\":" + p2DraftGameQ + ","
                + "\"p2Bo3DraftGame\":" + p2Bo3DraftGameQ + ","
                + "\"tournamentRuns\":" + runQueuesTotal + ","
                + "\"privateLobbies\":" + privateLobbies
                + "},"
                + "\"matchLogWriter\":{"
                + "\"pending\":" + logPending + ","
                + "\"flushed\":" + logFlushed + ","
                + "\"dropped\":" + logDropped + ","
                + "\"failed\":" + logFailed
                + "},"
                + "\"jvm\":{"
                + "\"heapUsedBytes\":" + heapUsedBytes + ","
                + "\"heapMaxBytes\":" + heapMaxBytes + ","
                + "\"threadCount\":" + threadCount
                + "},"
                + "\"uptimeSeconds\":" + uptimeSeconds + ","
                + "\"startedAtEpochMs\":" + startedAtEpochMs
                + "}";
    }
}
