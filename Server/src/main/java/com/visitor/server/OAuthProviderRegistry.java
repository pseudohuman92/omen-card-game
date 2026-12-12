package com.visitor.server;

import com.visitor.protocol.ServerMessages;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;
import java.util.function.LongSupplier;

/**
 * Server-authoritative pluggable OAuth / OIDC provider registry (OMEN-AUTH-UI-001).
 *
 * <p>All production provider credentials are sourced strictly from environment variables
 * ({@code OMEN_OAUTH_GOOGLE_CLIENT_ID}, {@code OMEN_OAUTH_DISCORD_CLIENT_ID},
 * {@code OMEN_OAUTH_GITHUB_CLIENT_ID}, {@code OMEN_OAUTH_ITCH_CLIENT_ID}) with zero hardcoded
 * secrets. Unconfigured providers remain advertised with {@code enabled = false} and a clear
 * status message so clients can display setup state without crashing.</p>
 */
public final class OAuthProviderRegistry {

    public static final String ENV_GOOGLE_CLIENT_ID = "OMEN_OAUTH_GOOGLE_CLIENT_ID";
    public static final String ENV_DISCORD_CLIENT_ID = "OMEN_OAUTH_DISCORD_CLIENT_ID";
    public static final String ENV_GITHUB_CLIENT_ID = "OMEN_OAUTH_GITHUB_CLIENT_ID";
    public static final String ENV_ITCH_CLIENT_ID = "OMEN_OAUTH_ITCH_CLIENT_ID";
    public static final String ENV_REDIRECT_URI = "OMEN_OAUTH_REDIRECT_URI";
    public static final String ENV_OFFLINE_MOCK = "OMEN_OAUTH_OFFLINE_MOCK";

    public static final String PROVIDER_GOOGLE = "google";
    public static final String PROVIDER_DISCORD = "discord";
    public static final String PROVIDER_GITHUB = "github";
    public static final String PROVIDER_ITCH = "itch";

    public static final long DEFAULT_STATE_TTL_MILLIS = 10L * 60L * 1000L; // 10 minutes
    private static final int MAX_PENDING_STATES = 4096;
    private static final String DEFAULT_REDIRECT_URI = "https://omen.atalaymertileri.com/auth/callback";

    /** Verified identity returned by an {@link OAuthProvider} after authorization-code exchange. */
    public static final class OAuthIdentity {
        public final String providerId;
        public final String subjectId;
        public final String email;
        public final String displayName;

        public OAuthIdentity(String providerId, String subjectId, String email, String displayName) {
            this.providerId = normalizeProviderId(Objects.requireNonNull(providerId, "providerId"));
            this.subjectId = Objects.requireNonNull(subjectId, "subjectId").trim();
            this.email = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
            this.displayName = displayName == null ? "" : displayName.trim();
            if (this.providerId.isEmpty() || this.subjectId.isEmpty()) {
                throw new IllegalArgumentException("OAuthIdentity requires non-empty providerId and subjectId");
            }
        }
    }

    /** Pluggable OAuth / OIDC provider contract. */
    public interface OAuthProvider {
        String providerId();

        String displayName();

        boolean isEnabled();

        String statusMessage();

        String buildAuthorizationUrl(String state, String redirectUri);

        /**
         * Exchanges an authorization code for a verified {@link OAuthIdentity}.
         *
         * @throws OAuthExchangeException if the code is invalid, rejected, or the provider is unavailable.
         */
        OAuthIdentity exchangeCode(String authorizationCode, String redirectUri) throws OAuthExchangeException;
    }

    /** Checked exception raised when an OAuth code exchange or validation fails. */
    public static final class OAuthExchangeException extends Exception {
        public OAuthExchangeException(String message) {
            super(message);
        }

        public OAuthExchangeException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private static final class StateEntry {
        final String providerId;
        final long expiresAtEpochMs;

        StateEntry(String providerId, long expiresAtEpochMs) {
            this.providerId = providerId;
            this.expiresAtEpochMs = expiresAtEpochMs;
        }
    }

    /** Environment-configured OAuth provider metadata (zero hardcoded credentials). */
    public static final class EnvOAuthProvider implements OAuthProvider {
        private final String providerId;
        private final String displayName;
        private final String envVarName;
        private final String authorizeEndpoint;
        private final String scope;
        private final String clientId;
        private final String defaultRedirectUri;

        public EnvOAuthProvider(String providerId,
                                String displayName,
                                String envVarName,
                                String authorizeEndpoint,
                                String scope,
                                String clientId,
                                String defaultRedirectUri) {
            this.providerId = normalizeProviderId(providerId);
            this.displayName = displayName;
            this.envVarName = envVarName;
            this.authorizeEndpoint = authorizeEndpoint;
            this.scope = scope;
            this.clientId = clientId == null ? "" : clientId.trim();
            this.defaultRedirectUri = (defaultRedirectUri == null || defaultRedirectUri.isBlank())
                    ? DEFAULT_REDIRECT_URI : defaultRedirectUri.trim();
        }

        @Override
        public String providerId() {
            return providerId;
        }

        @Override
        public String displayName() {
            return displayName;
        }

        @Override
        public boolean isEnabled() {
            return !clientId.isEmpty();
        }

        @Override
        public String statusMessage() {
            if (isEnabled()) {
                return displayName + " Sign-In ready.";
            }
            return displayName + " Sign-In is not configured on this server (set " + envVarName + ").";
        }

        @Override
        public String buildAuthorizationUrl(String state, String redirectUri) {
            if (!isEnabled()) {
                return "";
            }
            String effectiveRedirect = (redirectUri == null || redirectUri.isBlank())
                    ? defaultRedirectUri : redirectUri.trim();
            return authorizeEndpoint
                    + "?response_type=code"
                    + "&client_id=" + urlEncode(clientId)
                    + "&redirect_uri=" + urlEncode(effectiveRedirect)
                    + "&scope=" + urlEncode(scope)
                    + "&state=" + urlEncode(state == null ? "" : state);
        }

        @Override
        public OAuthIdentity exchangeCode(String authorizationCode, String redirectUri) throws OAuthExchangeException {
            if (!isEnabled()) {
                throw new OAuthExchangeException(statusMessage());
            }
            if (authorizationCode == null || authorizationCode.isBlank()) {
                throw new OAuthExchangeException("Authorization code is required.");
            }
            throw new OAuthExchangeException(
                    displayName + " token exchange requires a configured backend token-exchange adapter.");
        }
    }

    private final SecureRandom secureRandom = new SecureRandom();
    private final LongSupplier clockMillis;
    private final long stateTtlMillis;
    private final Map<String, OAuthProvider> providers = new LinkedHashMap<>();
    private final ConcurrentMap<String, StateEntry> pendingStates = new ConcurrentHashMap<>();
    private final String defaultRedirectUri;

    public OAuthProviderRegistry(Function<String, String> envLookup,
                                 LongSupplier clockMillis,
                                 long stateTtlMillis) {
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
        this.stateTtlMillis = stateTtlMillis > 0L ? stateTtlMillis : DEFAULT_STATE_TTL_MILLIS;
        Function<String, String> env = envLookup == null ? System::getenv : envLookup;
        String redirect = safeEnv(env, ENV_REDIRECT_URI);
        this.defaultRedirectUri = redirect.isEmpty() ? DEFAULT_REDIRECT_URI : redirect;

        registerDefaults(env);
    }

    public static OAuthProviderRegistry fromEnvironment() {
        return new OAuthProviderRegistry(System::getenv, System::currentTimeMillis, DEFAULT_STATE_TTL_MILLIS);
    }

    public static OAuthProviderRegistry fromEnvironment(LongSupplier clockMillis) {
        return new OAuthProviderRegistry(System::getenv, clockMillis, DEFAULT_STATE_TTL_MILLIS);
    }

    private void registerDefaults(Function<String, String> env) {
        boolean offlineMock = "true".equalsIgnoreCase(safeEnv(env, ENV_OFFLINE_MOCK));
        registerProvider(offlineMock
                ? new OfflineMockOAuthProvider(PROVIDER_GOOGLE, "Google")
                : new EnvOAuthProvider(
                        PROVIDER_GOOGLE, "Google", ENV_GOOGLE_CLIENT_ID,
                        "https://accounts.google.com/o/oauth2/v2/auth", "openid email profile",
                        safeEnv(env, ENV_GOOGLE_CLIENT_ID), defaultRedirectUri));
        registerProvider(offlineMock
                ? new OfflineMockOAuthProvider(PROVIDER_DISCORD, "Discord")
                : new EnvOAuthProvider(
                        PROVIDER_DISCORD, "Discord", ENV_DISCORD_CLIENT_ID,
                        "https://discord.com/oauth2/authorize", "identify email",
                        safeEnv(env, ENV_DISCORD_CLIENT_ID), defaultRedirectUri));
        registerProvider(offlineMock
                ? new OfflineMockOAuthProvider(PROVIDER_GITHUB, "GitHub")
                : new EnvOAuthProvider(
                        PROVIDER_GITHUB, "GitHub", ENV_GITHUB_CLIENT_ID,
                        "https://github.com/login/oauth/authorize", "read:user user:email",
                        safeEnv(env, ENV_GITHUB_CLIENT_ID), defaultRedirectUri));
        registerProvider(offlineMock
                ? new OfflineMockOAuthProvider(PROVIDER_ITCH, "itch.io")
                : new EnvOAuthProvider(
                        PROVIDER_ITCH, "itch.io", ENV_ITCH_CLIENT_ID,
                        "https://itch.io/user/oauth", "profile:me",
                        safeEnv(env, ENV_ITCH_CLIENT_ID), defaultRedirectUri));
    }

    public synchronized void registerProvider(OAuthProvider provider) {
        Objects.requireNonNull(provider, "provider");
        providers.put(normalizeProviderId(provider.providerId()), provider);
    }

    public synchronized Optional<OAuthProvider> getProvider(String providerId) {
        if (providerId == null || providerId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(providers.get(normalizeProviderId(providerId)));
    }

    public synchronized List<OAuthProvider> listProviders() {
        return Collections.unmodifiableList(new java.util.ArrayList<>(providers.values()));
    }

    /** Generates and records a single-use cryptographic CSRF {@code state} token bound to {@code providerId}. */
    public String issueState(String providerId) {
        String normProvider = normalizeProviderId(providerId);
        if (normProvider.isEmpty()) {
            throw new IllegalArgumentException("providerId is required");
        }
        long now = clockMillis.getAsLong();
        pruneExpiredStates(now);
        if (pendingStates.size() >= MAX_PENDING_STATES) {
            // Bounded capacity: clear oldest entries if saturated.
            pendingStates.clear();
        }
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        pendingStates.put(state, new StateEntry(normProvider, now + stateTtlMillis));
        return state;
    }

    /**
     * Atomically consumes and validates a CSRF {@code state} token against {@code providerId} and TTL.
     * Replayed, missing, expired, or provider-mismatched tokens return {@code false}.
     */
    public boolean consumeAndValidateState(String providerId, String state) {
        if (providerId == null || providerId.isBlank() || state == null || state.isBlank()) {
            return false;
        }
        String normProvider = normalizeProviderId(providerId);
        StateEntry entry = pendingStates.remove(state.trim());
        if (entry == null) {
            return false;
        }
        long now = clockMillis.getAsLong();
        return normProvider.equals(entry.providerId) && now <= entry.expiresAtEpochMs;
    }

    /** Builds the server-authoritative {@link ServerMessages.AuthProvidersResponse} with fresh CSRF states. */
    public synchronized ServerMessages.AuthProvidersResponse buildProvidersResponse() {
        ServerMessages.AuthProvidersResponse.Builder builder = ServerMessages.AuthProvidersResponse.newBuilder()
                .setGuestEnabled(true)
                .setEmailPasswordEnabled(true);
        for (OAuthProvider provider : providers.values()) {
            ServerMessages.AuthProviderInfoP.Builder info = ServerMessages.AuthProviderInfoP.newBuilder()
                    .setProviderId(provider.providerId())
                    .setDisplayName(provider.displayName())
                    .setEnabled(provider.isEnabled())
                    .setStatusMessage(provider.statusMessage());
            if (provider.isEnabled()) {
                String state = issueState(provider.providerId());
                info.setState(state);
                info.setAuthorizationUrl(provider.buildAuthorizationUrl(state, defaultRedirectUri));
            }
            builder.addProviders(info);
        }
        return builder.build();
    }

    private void pruneExpiredStates(long nowEpochMs) {
        pendingStates.entrySet().removeIf(e -> nowEpochMs > e.getValue().expiresAtEpochMs);
    }

    public static String normalizeProviderId(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    private static String safeEnv(Function<String, String> env, String key) {
        String value = env.apply(key);
        return value == null ? "" : value.trim();
    }

    private static String urlEncode(String raw) {
        return URLEncoder.encode(raw == null ? "" : raw, StandardCharsets.UTF_8);
    }
}
