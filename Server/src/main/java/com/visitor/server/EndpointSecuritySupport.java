package com.visitor.server;

import javax.websocket.CloseReason;
import javax.websocket.Session;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared transport security constants and fail-closed helpers for all OMEN WebSocket endpoints
 * ({@code D2}, {@code D3}, {@code D5} / {@code SEC-07}, {@code SEC-08}, {@code SEC-09}).
 */
public final class EndpointSecuritySupport {
    private static final Logger LOG = Logger.getLogger(EndpointSecuritySupport.class.getName());

    /** Inbound binary frame cap for gameplay, draft, and tutorial sockets (64 KiB). */
    public static final int MAX_GAME_FRAME_BYTES = 64 * 1024;
    /** Inbound binary frame cap for profile sockets (256 KiB). */
    public static final int MAX_PROFILE_FRAME_BYTES = 256 * 1024;
    /** Maximum decklist entries accepted in a single JoinQueue payload. */
    public static final int MAX_DECKLIST_ENTRIES = 120;
    /** Maximum sanitized display name length. */
    public static final int MAX_DISPLAY_NAME_LENGTH = 32;
    /** Custom WebSocket close code when an authenticated reconnect supersedes a prior socket. */
    public static final int CLOSE_CODE_REPLACED = 4001;

    /** Default periodic WebSocket Ping keepalive interval (20s, below nginx/ALB 60s idle timeouts). */
    public static final long DEFAULT_KEEPALIVE_INTERVAL_MILLIS = 20_000L;

    private static final long DEFAULT_AUTH_TIMEOUT_MILLIS = 5_000L;
    private static final long DEFAULT_PROFILE_IDLE_TIMEOUT_MILLIS = 60L * 60L * 1000L;
    private static final long DEFAULT_GAME_IDLE_TIMEOUT_MILLIS = 60L * 60L * 1000L;

    private static final ScheduledExecutorService AUTH_TIMEOUT_SCHEDULER =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "omen-auth-timeout");
                t.setDaemon(true);
                return t;
            });

    private static final ScheduledExecutorService KEEPALIVE_SCHEDULER =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "omen-ws-keepalive");
                t.setDaemon(true);
                return t;
            });

    private EndpointSecuritySupport() {
    }

    public static long authTimeoutMillis() {
        return Math.max(100L, Long.getLong("omen.authTimeoutMillis", DEFAULT_AUTH_TIMEOUT_MILLIS));
    }

    public static long profileIdleTimeoutMillis() {
        return Math.max(1_000L, Long.getLong("omen.profileIdleTimeoutMillis", DEFAULT_PROFILE_IDLE_TIMEOUT_MILLIS));
    }

    public static long gameIdleTimeoutMillis() {
        return Math.max(1_000L, Long.getLong("omen.gameIdleTimeoutMillis", DEFAULT_GAME_IDLE_TIMEOUT_MILLIS));
    }

    /**
     * Periodic server-side WebSocket Ping interval in milliseconds ({@code 0} disables keepalive).
     * Configurable via {@code -Domen.keepaliveIntervalMillis} or {@code OMEN_KEEPALIVE_INTERVAL_MILLIS}.
     */
    public static long keepaliveIntervalMillis() {
        String raw = System.getProperty("omen.keepaliveIntervalMillis");
        if (raw == null || raw.trim().isEmpty()) {
            raw = System.getenv("OMEN_KEEPALIVE_INTERVAL_MILLIS");
        }
        if (raw != null && !raw.trim().isEmpty()) {
            try {
                long parsed = Long.parseLong(raw.trim());
                if (parsed <= 0L) {
                    return 0L;
                }
                return Math.max(25L, parsed);
            } catch (NumberFormatException ignored) {
                // Fall back to default.
            }
        }
        return DEFAULT_KEEPALIVE_INTERVAL_MILLIS;
    }

    public static ScheduledExecutorService keepaliveScheduler() {
        return KEEPALIVE_SCHEDULER;
    }

    public static ScheduledFuture<?> scheduleAuthTimeout(Session session, BooleanSupplier isAuthenticated) {
        return AUTH_TIMEOUT_SCHEDULER.schedule(() -> {
            if (!isAuthenticated.getAsBoolean()) {
                closePolicyViolation(session, "Authentication timeout");
            }
        }, authTimeoutMillis(), TimeUnit.MILLISECONDS);
    }

    public static void cancelFuture(ScheduledFuture<?> future) {
        if (future != null) {
            future.cancel(false);
        }
    }

    public static UUID parseUuidOrClose(Session session, String raw, String fieldName) {
        if (raw == null || raw.isEmpty()) {
            closePolicyViolation(session, "Invalid " + fieldName);
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            closePolicyViolation(session, "Invalid " + fieldName);
            return null;
        }
    }

    public static void closePolicyViolation(Session session, String reason) {
        closeWithReason(session, CloseReason.CloseCodes.VIOLATED_POLICY, reason);
    }

    public static void closeReplaced(Session session) {
        closeWithReason(session, CloseReason.CloseCodes.getCloseCode(CLOSE_CODE_REPLACED),
                "Replaced by newer session");
    }

    public static void closeWithReason(Session session, CloseReason.CloseCode code, String reason) {
        if (session == null) {
            return;
        }
        String safeReason = sanitizeCloseReason(reason);
        try {
            if (session.isOpen()) {
                session.close(new CloseReason(code, safeReason));
            }
        } catch (IOException e) {
            LOG.log(Level.FINE, "Could not close WebSocket session cleanly", e);
        }
    }

    /** Strip control characters and bound length to prevent log injection ({@code SEC-08}). */
    public static String sanitizeForLog(String value) {
        if (value == null) {
            return "<null>";
        }
        StringBuilder sb = new StringBuilder(Math.min(value.length(), 64));
        for (int i = 0; i < value.length() && sb.length() < 64; i++) {
            char c = value.charAt(i);
            if (!Character.isISOControl(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Sanitize display names to 1..32 printable characters ({@code SEC-08}). */
    public static String sanitizeDisplayName(String raw, UUID fallbackId) {
        StringBuilder sb = new StringBuilder();
        if (raw != null) {
            for (int i = 0; i < raw.length() && sb.length() < MAX_DISPLAY_NAME_LENGTH; i++) {
                char c = raw.charAt(i);
                if (!Character.isISOControl(c)) {
                    sb.append(c);
                }
            }
        }
        String cleaned = sb.toString().trim();
        if (cleaned.isEmpty()) {
            String suffix = fallbackId == null ? "000000" : fallbackId.toString().substring(0, 6);
            return "Guest-" + suffix;
        }
        return cleaned;
    }

    private static String sanitizeCloseReason(String reason) {
        if (reason == null || reason.isEmpty()) {
            return "Policy violation";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < reason.length() && sb.length() < 110; i++) {
            char c = reason.charAt(i);
            if (!Character.isISOControl(c)) {
                sb.append(c);
            }
        }
        return sb.length() == 0 ? "Policy violation" : sb.toString();
    }
}
