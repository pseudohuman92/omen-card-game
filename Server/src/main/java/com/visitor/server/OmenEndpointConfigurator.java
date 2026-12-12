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
 *   <li>Reads {@code -Domen.allowedOrigins=...} or {@code OMEN_ALLOWED_ORIGINS} (comma-separated;
 *       supports exact origins and subdomain wildcards such as {@code https://*.itch.zone}).</li>
 *   <li>Defaults to production origins {@code https://omen.atalaymertileri.com},
 *       {@code https://pseudohuman92.github.io}, and itch.io HTML5 embed origins
 *       ({@code https://html-classic.itch.zone}, {@code https://html.itch.zone},
 *       {@code https://*.itch.zone}).</li>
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
        defaults.add("https://html-classic.itch.zone");
        defaults.add("https://html.itch.zone");
        defaults.add("https://*.itch.zone");
        DEFAULT_PRODUCTION_ORIGINS = Collections.unmodifiableSet(defaults);
    }

    public static final String CLIENT_IP_PROPERTY = "omen.clientIp";

    @Override
    public void modifyHandshake(ServerEndpointConfig sec,
                                javax.websocket.server.HandshakeRequest request,
                                javax.websocket.HandshakeResponse response) {
        super.modifyHandshake(sec, request, response);
        if (sec == null || request == null) {
            return;
        }
        String ip = extractForwardedIp(request);
        if (ip != null && !ip.isEmpty()) {
            sec.getUserProperties().put(CLIENT_IP_PROPERTY, ip);
        }
    }

    public static String resolveClientIp(javax.websocket.Session session) {
        if (session == null) {
            return "unknown";
        }
        java.util.Map<String, Object> props = session.getUserProperties();
        if (props != null) {
            Object explicit = props.get(CLIENT_IP_PROPERTY);
            if (explicit instanceof String && !((String) explicit).isBlank()) {
                return ((String) explicit).trim();
            }
            Object remote = props.get("javax.websocket.endpoint.remoteAddress");
            if (remote instanceof java.net.InetSocketAddress) {
                java.net.InetSocketAddress addr = (java.net.InetSocketAddress) remote;
                if (addr.getAddress() != null) {
                    return addr.getAddress().getHostAddress();
                }
                return addr.getHostString();
            }
            if (remote != null) {
                return remote.toString();
            }
        }
        return "unknown";
    }

    private static String extractForwardedIp(javax.websocket.server.HandshakeRequest request) {
        boolean trustProxy = "true".equalsIgnoreCase(readConfig("omen.trustProxyHeaders", "OMEN_TRUST_PROXY_HEADERS"));
        if (!trustProxy || request.getHeaders() == null) {
            return null;
        }
        for (java.util.Map.Entry<String, java.util.List<String>> e : request.getHeaders().entrySet()) {
            if ("x-forwarded-for".equalsIgnoreCase(e.getKey()) && e.getValue() != null && !e.getValue().isEmpty()) {
                String first = e.getValue().get(0);
                if (first != null && !first.isBlank()) {
                    int comma = first.indexOf(',');
                    return (comma >= 0 ? first.substring(0, comma) : first).trim();
                }
            }
        }
        return null;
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
        if (matchesAnyAllowedOrigin(normalized, allowed)) {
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
            String normalized = normalizeAllowedEntry(entry.trim());
            if (normalized != null) {
                set.add(normalized);
            }
        }
        return set;
    }

    private static boolean matchesAnyAllowedOrigin(String normalizedOrigin, Set<String> allowedEntries) {
        if (allowedEntries.contains(normalizedOrigin)) {
            return true;
        }
        for (String entry : allowedEntries) {
            if (matchesWildcardOrigin(normalizedOrigin, entry)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesWildcardOrigin(String normalizedOrigin, String allowedEntry) {
        int marker = allowedEntry.indexOf("://*.");
        if (marker <= 0) {
            return false;
        }
        String allowedScheme = allowedEntry.substring(0, marker);
        String remainder = allowedEntry.substring(marker + "://*.".length());
        String allowedPort = "";
        String suffixHost = remainder;
        int colon = remainder.indexOf(':');
        if (colon >= 0) {
            suffixHost = remainder.substring(0, colon);
            allowedPort = remainder.substring(colon);
        }

        int originSep = normalizedOrigin.indexOf("://");
        if (originSep <= 0) {
            return false;
        }
        String originScheme = normalizedOrigin.substring(0, originSep);
        if (!allowedScheme.equals(originScheme)) {
            return false;
        }
        String originAuthority = normalizedOrigin.substring(originSep + 3);
        String originHost = originAuthority;
        String originPort = "";
        int originColon = originAuthority.lastIndexOf(':');
        if (originColon >= 0 && !originAuthority.endsWith("]")) {
            originHost = originAuthority.substring(0, originColon);
            originPort = originAuthority.substring(originColon);
        }
        if (!allowedPort.equals(originPort)) {
            return false;
        }
        String dotSuffix = "." + suffixHost;
        return originHost.length() > dotSuffix.length()
                && originHost.endsWith(dotSuffix)
                && originHost.charAt(originHost.length() - dotSuffix.length() - 1) != '.';
    }

    private static String normalizeAllowedEntry(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        int marker = raw.indexOf("://*.");
        if (marker > 0) {
            String scheme = raw.substring(0, marker).toLowerCase(Locale.ROOT);
            if (!"http".equals(scheme) && !"https".equals(scheme)) {
                return null;
            }
            String rest = raw.substring(marker + "://*.".length());
            // Validate host/port using a synthetic valid subdomain via URI normalization.
            String normalizedSample = normalizeOrigin(scheme + "://sub." + rest);
            if (normalizedSample == null) {
                return null;
            }
            String afterSub = normalizedSample.substring((scheme + "://sub.").length());
            String hostOnly = afterSub.contains(":") ? afterSub.substring(0, afterSub.indexOf(':')) : afterSub;
            // Require at least a two-label registrable suffix (e.g., itch.zone, never *.com).
            if (!hostOnly.contains(".") || hostOnly.startsWith(".") || hostOnly.endsWith(".")) {
                return null;
            }
            return scheme + "://*." + afterSub;
        }
        return normalizeOrigin(raw);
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
