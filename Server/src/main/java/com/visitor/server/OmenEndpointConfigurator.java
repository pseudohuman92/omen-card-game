package com.visitor.server;

import javax.websocket.server.ServerEndpointConfig;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Shared JSR-356 {@link ServerEndpointConfig.Configurator} enforcing WebSocket
 * {@code Origin} validation ({@code D4 / SEC-06}) to prevent Cross-Site WebSocket Hijacking (CSWSH).
 *
 * <p>Policy:
 * <ul>
 *   <li>Reads {@code -Domen.allowedOrigins=...} or {@code OMEN_ALLOWED_ORIGINS} (comma-separated).</li>
 *   <li>Defaults to production origins {@code https://omen.atalaymertileri.com} and
 *       {@code https://pseudohuman92.github.io}.</li>
 *   <li>Allows loopback origins ({@code http/https://localhost[:port]} and
 *       {@code http/https://127.0.0.1[:port]}) unless {@code OMEN_ALLOW_LOCALHOST_ORIGINS=false}
 *       or {@code -Domen.allowLocalhostOrigins=false}.</li>
 *   <li>Allows absent/empty {@code Origin} (native Godot desktop clients and CLI tests) unless
 *       {@code OMEN_REQUIRE_ORIGIN=true} or {@code -Domen.requireOrigin=true}.</li>
 *   <li>Always rejects {@code "null"} string origins and unlisted browser origins.</li>
 * </ul>
 */
public class OmenEndpointConfigurator extends ServerEndpointConfig.Configurator {
    private static final Logger LOG = Logger.getLogger(OmenEndpointConfigurator.class.getName());

    private static final Set<String> DEFAULT_PRODUCTION_ORIGINS;
    static {
        Set<String> defaults = new HashSet<>();
        defaults.add("https://omen.atalaymertileri.com");
        defaults.add("https://pseudohuman92.github.io");
        DEFAULT_PRODUCTION_ORIGINS = Collections.unmodifiableSet(defaults);
    }

    @Override
    public boolean checkOrigin(String originHeaderValue) {
        boolean allowed = isOriginAllowed(originHeaderValue);
        if (!allowed) {
            LOG.warning(() -> "Rejected WebSocket handshake from disallowed Origin="
                    + EndpointSecuritySupport.sanitizeForLog(originHeaderValue));
        }
        return allowed;
    }

    public static boolean isOriginAllowed(String originHeaderValue) {
        String configured = readConfig("omen.allowedOrigins", "OMEN_ALLOWED_ORIGINS");
        boolean allowLocalhost = !"false".equalsIgnoreCase(
                readConfig("omen.allowLocalhostOrigins", "OMEN_ALLOW_LOCALHOST_ORIGINS"));
        boolean requireOrigin = "true".equalsIgnoreCase(
                readConfig("omen.requireOrigin", "OMEN_REQUIRE_ORIGIN"));
        return isOriginAllowed(originHeaderValue, configured, allowLocalhost, requireOrigin);
    }

    static boolean isOriginAllowed(String originHeaderValue,
                                   String configuredOriginsCsv,
                                   boolean allowLocalhost,
                                   boolean requireOrigin) {
        if (originHeaderValue == null || originHeaderValue.trim().isEmpty()) {
            return !requireOrigin;
        }
        String trimmed = originHeaderValue.trim();
        if ("null".equalsIgnoreCase(trimmed)) {
            return false;
        }
        String normalized = normalizeOrigin(trimmed);
        if (normalized == null) {
            return false;
        }
        Set<String> allowed = parseAllowedOrigins(configuredOriginsCsv);
        if (allowed.contains(normalized)) {
            return true;
        }
        return allowLocalhost && isLoopbackOrigin(trimmed);
    }

    private static String readConfig(String sysProp, String envVar) {
        String prop = System.getProperty(sysProp);
        if (prop != null) {
            return prop;
        }
        return System.getenv(envVar);
    }

    private static Set<String> parseAllowedOrigins(String csv) {
        if (csv == null || csv.trim().isEmpty()) {
            return DEFAULT_PRODUCTION_ORIGINS;
        }
        Set<String> set = new HashSet<>();
        for (String entry : csv.split(",")) {
            String normalized = normalizeOrigin(entry.trim());
            if (normalized != null) {
                set.add(normalized);
            }
        }
        return set;
    }

    private static String normalizeOrigin(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            URI uri = new URI(raw);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                return null;
            }
            String lowerScheme = scheme.toLowerCase(Locale.ROOT);
            if (!"http".equals(lowerScheme) && !"https".equals(lowerScheme)) {
                return null;
            }
            String lowerHost = host.toLowerCase(Locale.ROOT);
            int port = uri.getPort();
            boolean defaultPort = (port == -1)
                    || ("http".equals(lowerScheme) && port == 80)
                    || ("https".equals(lowerScheme) && port == 443);
            return defaultPort
                    ? lowerScheme + "://" + lowerHost
                    : lowerScheme + "://" + lowerHost + ":" + port;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private static boolean isLoopbackOrigin(String raw) {
        try {
            URI uri = new URI(raw);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                return false;
            }
            String lowerScheme = scheme.toLowerCase(Locale.ROOT);
            if (!"http".equals(lowerScheme) && !"https".equals(lowerScheme)) {
                return false;
            }
            String lowerHost = host.toLowerCase(Locale.ROOT);
            return "localhost".equals(lowerHost)
                    || "127.0.0.1".equals(lowerHost)
                    || "[::1]".equals(lowerHost)
                    || "::1".equals(lowerHost);
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
