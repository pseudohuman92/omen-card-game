package com.visitor.server;

import com.visitor.persistence.InMemoryPersistenceProvider;
import com.visitor.persistence.PersistenceConfig;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.persistence.PlayerRankRecord;
import com.visitor.protocol.ServerMessages;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/**
 * Consolidated JUnit regressions for OMEN-AUTH-UI-001:
 * env-configured OAuthProviderRegistry, CSRF state verification, OfflineMockOAuthProvider exchange,
 * provider-to-playerId linking, guest upgrade preservation, email/password auth, and logout revocation.
 */
public class AuthLoginAndOAuthTest {

    private AtomicLong clock;
    private InMemoryPersistenceProvider persistence;
    private GameServer server;

    @Before
    public void setUp() {
        clock = new AtomicLong(1_700_000_000_000L);
        persistence = new InMemoryPersistenceProvider();
        server = new GameServer(clock.get(), PersistenceConfig.fromEnvironment(), persistence);
        server.setClockMillis(clock::get);
    }

    @After
    public void tearDown() {
        if (server != null) {
            server.shutdown();
        }
    }

    @Test
    public void envConfiguredProvidersHaveZeroHardcodedSecretsAndAdvertiseStatus() {
        Map<String, String> emptyEnv = new HashMap<>();
        OAuthProviderRegistry unconfigured = new OAuthProviderRegistry(emptyEnv::get, clock::get, 60_000L);
        ServerMessages.AuthProvidersResponse respEmpty = unconfigured.buildProvidersResponse();

        assertTrue(respEmpty.getGuestEnabled());
        assertTrue(respEmpty.getEmailPasswordEnabled());
        assertEquals(4, respEmpty.getProvidersCount());
        for (ServerMessages.AuthProviderInfoP p : respEmpty.getProvidersList()) {
            assertFalse("Unconfigured provider must not be enabled: " + p.getProviderId(), p.getEnabled());
            assertTrue("Unconfigured provider must not emit auth URL", p.getAuthorizationUrl().isEmpty());
            assertTrue("Unconfigured provider must not emit CSRF state", p.getState().isEmpty());
            assertTrue("Status must explain missing env var", p.getStatusMessage().contains("OMEN_OAUTH_"));
        }

        Map<String, String> partialEnv = new HashMap<>();
        partialEnv.put(OAuthProviderRegistry.ENV_GOOGLE_CLIENT_ID, "google-test-client-id");
        partialEnv.put(OAuthProviderRegistry.ENV_DISCORD_CLIENT_ID, "discord-test-client-id");
        partialEnv.put(OAuthProviderRegistry.ENV_REDIRECT_URI, "https://example.test/cb");

        OAuthProviderRegistry configured = new OAuthProviderRegistry(partialEnv::get, clock::get, 60_000L);
        ServerMessages.AuthProvidersResponse respConfigured = configured.buildProvidersResponse();

        Map<String, ServerMessages.AuthProviderInfoP> byId = new HashMap<>();
        for (ServerMessages.AuthProviderInfoP p : respConfigured.getProvidersList()) {
            byId.put(p.getProviderId(), p);
        }
        assertTrue(byId.get("google").getEnabled());
        assertTrue(byId.get("google").getAuthorizationUrl().contains("google-test-client-id"));
        assertTrue(byId.get("google").getAuthorizationUrl().contains("https%3A%2F%2Fexample.test%2Fcb"));
        assertFalse(byId.get("google").getState().isEmpty());

        assertTrue(byId.get("discord").getEnabled());
        assertFalse(byId.get("github").getEnabled());
        assertFalse(byId.get("itch").getEnabled());
    }

    @Test
    public void csrfStateValidationRejectsMissingReplayMismatchAndExpiry() {
        OAuthProviderRegistry registry = new OAuthProviderRegistry(k -> null, clock::get, 5_000L);

        String state = registry.issueState("google");
        assertNotNull(state);
        assertTrue(state.length() >= 32);

        // Wrong provider must fail (and consumes/does not validate under wrong provider)
        String state2 = registry.issueState("google");
        assertFalse(registry.consumeAndValidateState("discord", state2));
        // Valid single-use succeeds once, replay fails
        assertTrue(registry.consumeAndValidateState("google", state));
        assertFalse(registry.consumeAndValidateState("google", state));

        // Blank / unknown states fail
        assertFalse(registry.consumeAndValidateState("google", ""));
        assertFalse(registry.consumeAndValidateState("google", "unknown-state"));

        // Expired state fails
        String expiring = registry.issueState("github");
        clock.addAndGet(10_000L);
        assertFalse(registry.consumeAndValidateState("github", expiring));
    }

    @Test
    public void offlineMockOAuthExchangeLoginAndRepeatLoginResolvesSamePlayerId() {
        server.getOAuthProviderRegistry().registerProvider(new OfflineMockOAuthProvider("google", "Google"));

        ServerMessages.AuthProvidersResponse providers = server.handleGetAuthProviders(null);
        String googleState = providers.getProvidersList().stream()
                .filter(p -> "google".equals(p.getProviderId()))
                .findFirst()
                .orElseThrow()
                .getState();
        assertFalse(googleState.isEmpty());

        SessionRegistry.IssuedSession first = server.authenticateOAuth(
                null, "google", "mock:g-sub-100:alice@omen.test:AliceGoogle", googleState, "", "", null);
        assertNotNull(first);
        assertEquals("AliceGoogle", first.record.displayName);

        Optional<PlayerProfileRecord> saved = persistence.profiles().findByOAuthProvider("google", "g-sub-100");
        assertTrue(saved.isPresent());
        assertEquals(first.record.sessionId, saved.get().playerId);
        assertTrue(saved.get().isRegistered());
        assertEquals("alice@omen.test", saved.get().email);

        // Replaying the same CSRF state must be rejected
        SessionRegistry.IssuedSession replay = server.authenticateOAuth(
                null, "google", "mock:g-sub-100:alice@omen.test:AliceGoogle", googleState, "", "", null);
        assertNull("Replayed CSRF state must be rejected", replay);

        // Fresh CSRF state with invalid code must be rejected
        String badCodeState = server.getOAuthProviderRegistry().issueState("google");
        SessionRegistry.IssuedSession badCode = server.authenticateOAuth(
                null, "google", "invalid_code", badCodeState, "", "", null);
        assertNull("Invalid authorization code must be rejected", badCode);

        // Repeat login with fresh CSRF state resolves to the exact same playerId
        String secondState = server.getOAuthProviderRegistry().issueState("google");
        SessionRegistry.IssuedSession second = server.authenticateOAuth(
                null, "google", "mock:g-sub-100:alice@omen.test:AliceGoogle", secondState, "", "", null);
        assertNotNull(second);
        assertEquals(first.record.sessionId, second.record.sessionId);
    }

    @Test
    public void guestAccountLinksOAuthAndPreservesRankShardsAndCosmetics() {
        server.getOAuthProviderRegistry().registerProvider(new OfflineMockOAuthProvider("discord", "Discord"));

        SessionRegistry.IssuedSession guest = server.getSessionRegistry().createGuestSession("WandererGuest");
        UUID guestId = guest.record.sessionId;
        PlayerProfileRecord seeded = PlayerProfileRecord.newProfile(guestId, "WandererGuest", clock.get(), 750)
                .withConstructedRank(new PlayerRankRecord(1650, 90, "Vanguard", "II", 8, 4), clock.get())
                .withOwnedCardVariant("foil_etched_gold", clock.get());
        persistence.profiles().upsert(seeded);

        String state = server.getOAuthProviderRegistry().issueState("discord");
        SessionRegistry.IssuedSession linked = server.authenticateOAuth(
                guestId, "discord", "mock:disc-777:wanderer@omen.test:WandererPrime", state, "", "", null);
        assertNotNull(linked);
        assertEquals("Linking OAuth must preserve guest playerId", guestId, linked.record.sessionId);

        PlayerProfileRecord after = persistence.profiles().findById(guestId).orElseThrow();
        assertEquals(750, after.cosmeticCurrencyBalance);
        assertEquals(1650, after.constructedRank.rating);
        assertTrue(after.ownedCardVariants.contains("foil_etched_gold"));
        assertEquals("disc-777", after.linkedOAuthAccounts.get("discord"));
        assertTrue(after.isRegistered());

        // Subsequent mutations preserve linkedOAuthAccounts
        PlayerProfileRecord afterMatch = after.withMatchOutcome(true, clock.get() + 1000L);
        assertEquals("disc-777", afterMatch.linkedOAuthAccounts.get("discord"));

        // Another player cannot steal the same Discord subject
        SessionRegistry.IssuedSession otherGuest = server.getSessionRegistry().createGuestSession("OtherPlayer");
        String state2 = server.getOAuthProviderRegistry().issueState("discord");
        // Since discord:disc-777 already exists, authenticateOAuth signs into existing owner rather than stealing
        SessionRegistry.IssuedSession resolved = server.authenticateOAuth(
                otherGuest.record.sessionId, "discord", "mock:disc-777:wanderer@omen.test:WandererPrime", state2, "", "", null);
        assertNotNull(resolved);
        assertEquals(guestId, resolved.record.sessionId);
    }

    @Test
    public void guestEmailUpgradeLoginAndLogoutRevocationFlow() {
        SessionRegistry.IssuedSession guest = server.getSessionRegistry().createGuestSession("ArchivistGuest");
        UUID playerId = guest.record.sessionId;
        persistence.profiles().upsert(PlayerProfileRecord.newProfile(playerId, "ArchivistGuest", clock.get(), 420));

        // Upgrade guest to registered email/password account
        ServerMessages.AccountResponse upgraded = server.upgradeGuestAccount(
                playerId, "ArchivistGuest", "Archivist@Omen.Test", "StrongPass!2026", "Archivist", null);
        assertTrue(upgraded.getSuccess());
        assertTrue(upgraded.getIsRegistered());
        assertEquals("archivist@omen.test", upgraded.getEmail());
        assertEquals(420, persistence.profiles().findById(playerId).orElseThrow().cosmeticCurrencyBalance);

        // Login with wrong password fails
        assertNull(server.authenticateRegisteredAccount("archivist@omen.test", "WrongPass!", null));

        // Login with valid credentials on two devices
        SessionRegistry.IssuedSession deviceA = server.authenticateRegisteredAccount(
                "archivist@omen.test", "StrongPass!2026", null);
        SessionRegistry.IssuedSession deviceB = server.authenticateRegisteredAccount(
                "archivist@omen.test", "StrongPass!2026", null);
        assertNotNull(deviceA);
        assertNotNull(deviceB);
        assertEquals(playerId, deviceA.record.sessionId);
        assertEquals(playerId, deviceB.record.sessionId);
        assertNotEquals(deviceA.rawToken, deviceB.rawToken);

        // Single-device logout revokes deviceA only
        server.handleLogout(playerId, deviceA.record.tokenHashHex, false, null);
        assertNull("Device A token must be revoked", server.getSessionRegistry().authenticateToken(deviceA.rawToken));
        assertNotNull("Device B token must remain active", server.getSessionRegistry().authenticateToken(deviceB.rawToken));

        // All-devices logout revokes deviceB as well
        server.handleLogout(playerId, deviceB.record.tokenHashHex, true, null);
        assertNull("Device B token must be revoked on allDevices logout",
                server.getSessionRegistry().authenticateToken(deviceB.rawToken));
    }

    @Test
    public void oauthLoginMatchesExistingEmailAccountAndLinksProvider() {
        server.getOAuthProviderRegistry().registerProvider(new OfflineMockOAuthProvider("github", "GitHub"));

        SessionRegistry.IssuedSession guest = server.getSessionRegistry().createGuestSession("EmailOwner");
        UUID ownerId = guest.record.sessionId;
        ServerMessages.AccountResponse reg = server.upgradeGuestAccount(
                ownerId, "EmailOwner", "shared@omen.test", "SecurePass123!", "EmailOwner", null);
        assertTrue(reg.getSuccess());

        // Pre-auth OAuth sign-in with matching email links GitHub to existing ownerId
        String state = server.getOAuthProviderRegistry().issueState("github");
        SessionRegistry.IssuedSession linked = server.authenticateOAuth(
                null, "github", "mock:gh-9001:shared@omen.test:GitHubAlias", state, "", "", null);
        assertNotNull(linked);
        assertEquals(ownerId, linked.record.sessionId);

        PlayerProfileRecord profile = persistence.profiles().findById(ownerId).orElseThrow();
        assertEquals("gh-9001", profile.linkedOAuthAccounts.get("github"));
        assertTrue(profile.isRegistered());
    }
}
