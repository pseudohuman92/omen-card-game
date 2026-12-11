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
        long startedAtEpochMs = server == null ? nowEpochMs : server.getStartedAtEpochMs();
        long uptimeSeconds = server == null ? 0L : server.getUptimeSeconds(nowEpochMs);

        return "{"
                + "\"status\":\"" + status + "\","
                + "\"ready\":" + ready + ","
                + "\"persistenceBackend\":\"" + persistenceBackend + "\","
                + "\"persistenceReady\":" + persistenceReady + ","
                + "\"activeMatches\":" + activeMatches + ","
                + "\"activeDrafts\":" + activeDrafts + ","
                + "\"activeConnections\":" + activeConnections + ","
                + "\"uptimeSeconds\":" + uptimeSeconds + ","
                + "\"startedAtEpochMs\":" + startedAtEpochMs
                + "}";
    }
}
