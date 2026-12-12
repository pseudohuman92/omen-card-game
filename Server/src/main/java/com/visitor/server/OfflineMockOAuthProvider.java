package com.visitor.server;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Deterministic offline OAuth provider for local JUnit and backend integration tests (OMEN-AUTH-UI-001).
 *
 * <p>Never enabled by default in production; register explicitly in tests or enable via
 * {@code OMEN_OAUTH_OFFLINE_MOCK=true} in isolated local test environments.</p>
 *
 * <p>Code format:
 * <ul>
 *   <li>{@code mock:<subjectId>:<email>:<displayName>} — explicit deterministic identity</li>
 *   <li>{@code mock:<subjectId>} — deterministic subject with derived display name</li>
 *   <li>{@code invalid} / {@code invalid_code} / blank — rejected with {@link OAuthProviderRegistry.OAuthExchangeException}</li>
 * </ul>
 * </p>
 */
public final class OfflineMockOAuthProvider implements OAuthProviderRegistry.OAuthProvider {

    private final String providerId;
    private final String displayName;

    public OfflineMockOAuthProvider(String providerId, String displayName) {
        this.providerId = OAuthProviderRegistry.normalizeProviderId(providerId);
        this.displayName = (displayName == null || displayName.isBlank()) ? this.providerId : displayName.trim();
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
        return true;
    }

    @Override
    public String statusMessage() {
        return displayName + " Sign-In ready (offline mock).";
    }

    @Override
    public String buildAuthorizationUrl(String state, String redirectUri) {
        return "https://offline-mock.omen.local/oauth/" + providerId
                + "?state=" + URLEncoder.encode(state == null ? "" : state, StandardCharsets.UTF_8)
                + "&redirect_uri=" + URLEncoder.encode(redirectUri == null ? "" : redirectUri, StandardCharsets.UTF_8);
    }

    @Override
    public OAuthProviderRegistry.OAuthIdentity exchangeCode(String authorizationCode, String redirectUri)
            throws OAuthProviderRegistry.OAuthExchangeException {
        if (authorizationCode == null || authorizationCode.isBlank()) {
            throw new OAuthProviderRegistry.OAuthExchangeException("Authorization code is required.");
        }
        String trimmed = authorizationCode.trim();
        if ("invalid".equalsIgnoreCase(trimmed) || "invalid_code".equalsIgnoreCase(trimmed)) {
            throw new OAuthProviderRegistry.OAuthExchangeException("Authorization code was rejected by " + displayName + ".");
        }
        if (trimmed.startsWith("mock:")) {
            String[] parts = trimmed.split(":", 4);
            String subject = parts.length >= 2 && !parts[1].isBlank() ? parts[1].trim() : "sub_" + providerId;
            String email = parts.length >= 3 ? parts[2].trim() : "";
            String name = parts.length >= 4 && !parts[3].isBlank() ? parts[3].trim() : (displayName + "Player");
            return new OAuthProviderRegistry.OAuthIdentity(providerId, subject, email, name);
        }
        return new OAuthProviderRegistry.OAuthIdentity(
                providerId,
                "sub_" + trimmed,
                "",
                displayName + "User");
    }
}
