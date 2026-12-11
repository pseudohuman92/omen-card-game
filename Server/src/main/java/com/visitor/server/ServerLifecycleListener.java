package com.visitor.server;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import java.util.logging.Logger;

/**
 * Configures structured logging on Jetty startup and ensures graceful draining of active
 * {@link com.visitor.game.MatchExecutor} threads and WebSocket sessions on container shutdown or
 * {@code SIGTERM}.
 */
@WebListener
public class ServerLifecycleListener implements ServletContextListener {
    private static final Logger LOG = Logger.getLogger(ServerLifecycleListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServerLogging.configure();
        GameServer server = GeneralEndpoint.getGameServer();
        server.installShutdownHook();
        LOG.info(() -> "OMEN server initialized startedAtEpochMs=" + server.getStartedAtEpochMs());
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        GameServer server = GeneralEndpoint.gameServer;
        if (server != null) {
            server.uninstallShutdownHook();
            GameServer.ShutdownReport report = server.shutdown();
            LOG.info(() -> "OMEN server context destroyed " + report);
        }
    }
}
