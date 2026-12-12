package com.visitor;

import com.visitor.persistence.AsyncMatchLogWriter;
import com.visitor.persistence.DeckRepository;
import com.visitor.persistence.DynamoDbPersistenceProvider;
import com.visitor.persistence.DynamoDbReplayBlobStore;
import com.visitor.persistence.InMemoryPersistenceProvider;
import com.visitor.persistence.MatchLogRepository;
import com.visitor.persistence.MatchSummaryRecord;
import com.visitor.persistence.PersistenceConfig;
import com.visitor.persistence.PersistenceFactory;
import com.visitor.persistence.PersistenceProvider;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.persistence.ProfileRepository;
import com.visitor.persistence.ReplayCodec;
import com.visitor.persistence.SavedDeckRecord;
import com.visitor.persistence.SessionRecord;
import com.visitor.persistence.SessionRepository;
import com.visitor.server.GameServer;
import com.visitor.server.HealthHandler;
import com.visitor.server.SessionRegistry;
import org.junit.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemResponse;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TableDescription;
import software.amazon.awssdk.services.dynamodb.model.TableStatus;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/**
 * Consolidated offline regression suite for {@code OMEN-DB-001} covering both
 * {@code InMemory} default persistence and AWS SDK v2 {@code DynamoDB} persistence
 * (4 separate domain tables, >400 KB multi-chunk Gzip binary replays, TTLs,
 * {@link AsyncMatchLogWriter} SIGTERM drain, {@link SessionRegistry} restart hydration,
 * and cached {@code /health} readiness) with zero live AWS dependencies.
 */
public class DynamoDbPersistenceTest {

    // ── Configuration & Factory Tests ────────────────────────────────────────

    @Test
    public void configDefaultsToOfflineMemoryAndParsesEnvAndSystemProperties() {
        PersistenceConfig defaults = PersistenceConfig.fromSources(Collections.emptyMap(), new Properties());
        assertEquals("memory", defaults.backend);
        assertFalse(defaults.isDynamoDb());
        assertEquals("us-east-1", defaults.region);
        assertEquals("omen_", defaults.tablePrefix);
        assertEquals(256, defaults.matchQueueCapacity);
        assertEquals(30, defaults.replayTtlDays);
        assertEquals(180, defaults.summaryTtlDays);
        assertNull(defaults.endpointOverride);

        Map<String, String> env = new HashMap<>();
        env.put("OMEN_DB_BACKEND", "dynamodb");
        env.put("OMEN_DYNAMODB_ENDPOINT", "http://127.0.0.1:8000");
        env.put("OMEN_DYNAMODB_REGION", "us-west-2");
        env.put("OMEN_DYNAMODB_TABLE_PREFIX", "staging_omen_");
        env.put("OMEN_DB_MATCH_QUEUE_CAPACITY", "128");
        env.put("OMEN_DB_REPLAY_TTL_DAYS", "14");
        PersistenceConfig fromEnv = PersistenceConfig.fromSources(env, new Properties());
        assertTrue(fromEnv.isDynamoDb());
        assertEquals(URI.create("http://127.0.0.1:8000"), fromEnv.endpointOverride);
        assertEquals("us-west-2", fromEnv.region);
        assertEquals("staging_omen_", fromEnv.tablePrefix);
        assertEquals(128, fromEnv.matchQueueCapacity);
        assertEquals(14, fromEnv.replayTtlDays);

        Properties props = new Properties();
        props.setProperty("omen.db.backend", "memory");
        PersistenceConfig override = PersistenceConfig.fromSources(env, props);
        assertFalse("System property should override env var", override.isDynamoDb());
    }

    @Test
    public void configTablePrefixGeneratesFourDomainTableNames() {
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("prod_omen_", null);
        assertEquals("prod_omen_profiles", cfg.profilesTable());
        assertEquals("prod_omen_decks", cfg.decksTable());
        assertEquals("prod_omen_matches", cfg.matchesTable());
        assertEquals("prod_omen_sessions", cfg.sessionsTable());
    }

    @Test
    public void configLoopbackEndpointDetectionAllowsOnlyLocalhost() {
        assertTrue(PersistenceConfig.dynamoDb("omen_", URI.create("http://localhost:8000")).isLoopbackEndpoint());
        assertTrue(PersistenceConfig.dynamoDb("omen_", URI.create("http://127.0.0.1:8000")).isLoopbackEndpoint());
        assertFalse(PersistenceConfig.dynamoDb("omen_", URI.create("https://dynamodb.us-east-1.amazonaws.com")).isLoopbackEndpoint());
        assertFalse(PersistenceConfig.dynamoDb("omen_", null).isLoopbackEndpoint());
    }

    @Test(expected = IllegalArgumentException.class)
    public void configRejectsUnknownBackend() {
        new PersistenceConfig("postgres", null, "us-east-1", "omen_", 256, 30, 180, 30_000L);
    }

    @Test
    public void factoryDefaultsToHealthyInMemoryProvider() {
        try (PersistenceProvider provider = PersistenceFactory.create(PersistenceConfig.inMemoryDefaults())) {
            assertEquals("memory", provider.backendName());
            assertTrue(provider.isHealthy());
            assertNotNull(provider.profiles());
            assertNotNull(provider.decks());
            assertNotNull(provider.matchLogs());
            assertNotNull(provider.sessions());
        }
    }

    // ── InMemory Backend Regressions ─────────────────────────────────────────

    @Test
    public void inMemoryProfileRepositoryUpsertMatchOutcomesAndTutorialChapters() {
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider();
        ProfileRepository profiles = provider.profiles();
        UUID pid = UUID.randomUUID();
        assertFalse(profiles.findById(pid).isPresent());

        profiles.upsert(PlayerProfileRecord.newProfile(pid, "Rhea", 1_000L));
        profiles.recordMatchOutcome(pid, true, 2_000L);
        profiles.recordMatchOutcome(pid, false, 3_000L);
        profiles.markTutorialChapterCompleted(pid, "basics_1", false, 4_000L);
        profiles.markTutorialChapterCompleted(pid, "combat_2", true, 5_000L);

        PlayerProfileRecord loaded = profiles.findById(pid).orElseThrow(AssertionError::new);
        assertEquals("Rhea", loaded.displayName);
        assertEquals(2, loaded.matchesPlayed);
        assertEquals(1, loaded.matchesWon);
        assertEquals(1, loaded.matchesLost);
        assertTrue(loaded.tutorialComplete);
        assertEquals(new LinkedHashSet<>(Arrays.asList("basics_1", "combat_2")), loaded.tutorialCompletedChapters);
    }

    @Test
    public void inMemoryDeckRepositoryCrudAndOrdering() {
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider();
        DeckRepository decks = provider.decks();
        UUID playerId = UUID.randomUUID();
        UUID d1 = UUID.randomUUID();
        UUID d2 = UUID.randomUUID();

        decks.save(new SavedDeckRecord(playerId, d1, "Ash Aggro", Arrays.asList("3;base.CinderMilitant"), 100L, 100L));
        decks.save(new SavedDeckRecord(playerId, d2, "Aegis Control", Arrays.asList("3;base.StrikeCellSafehouse"), 200L, 300L));

        List<SavedDeckRecord> list = decks.listByPlayer(playerId);
        assertEquals(2, list.size());
        assertEquals(d2, list.get(0).deckId);
        assertEquals(d1, list.get(1).deckId);
        assertTrue(decks.findById(playerId, d1).isPresent());
        assertTrue(decks.delete(playerId, d1));
        assertFalse(decks.delete(playerId, d1));
        assertEquals(1, decks.listByPlayer(playerId).size());
    }

    @Test
    public void inMemoryMatchLogRepositorySummariesPlayerHistoryAndTtlExpiry() throws Exception {
        AtomicLong clock = new AtomicLong(1_700_000_000_000L);
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider(clock::get);
        MatchLogRepository logs = provider.matchLogs();
        UUID playerId = UUID.randomUUID();
        UUID m1 = UUID.randomUUID();
        UUID m2 = UUID.randomUUID();

        long exp = (clock.get() / 1000L) + 3600L;
        logs.saveMatchSummary(new MatchSummaryRecord(
                m1, "BO1_CONSTRUCTED", 11L, 1_000L, 2_000L, 5, playerId, "HP_ZERO",
                Collections.singletonList(playerId), Collections.singletonMap("p1", "Rhea"), null, exp));
        logs.saveMatchSummary(new MatchSummaryRecord(
                m2, "AI_BO1_CONSTRUCTED", 22L, 3_000L, 5_000L, 8, playerId, "CONCEDE",
                Collections.singletonList(playerId), Collections.singletonMap("p1", "Rhea"), null, exp));

        byte[] raw = "{\"type\":\"start\"}\n{\"type\":\"terminal\"}\n".getBytes(StandardCharsets.UTF_8);
        String ptr = logs.saveReplay(m1, ReplayCodec.gzip(raw), exp);
        assertNotNull(ptr);
        assertArrayEquals(raw, ReplayCodec.gunzip(logs.loadReplay(m1).orElseThrow(AssertionError::new)));

        List<MatchSummaryRecord> recent = logs.listRecentMatchesForPlayer(playerId, 1);
        assertEquals(1, recent.size());
        assertEquals(m2, recent.get(0).matchId);

        clock.addAndGet(4_000_000L);
        assertFalse(logs.findMatchSummary(m1).isPresent());
        assertFalse(logs.loadReplay(m1).isPresent());
    }

    @Test
    public void inMemorySessionRepositorySaveTouchRevokeAndTtlExpiry() {
        AtomicLong clock = new AtomicLong(1_700_000_000_000L);
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider(clock::get);
        SessionRepository sessions = provider.sessions();
        UUID sid = UUID.randomUUID();
        String hash = "abc123def456";
        long exp = (clock.get() / 1000L) + 60L;

        sessions.save(new SessionRecord(hash, sid, "Guest", clock.get(), clock.get(), exp));
        assertTrue(sessions.findByTokenHash(hash).isPresent());

        sessions.touchExpiration(hash, clock.get() + 10_000L, exp + 60L);
        assertEquals(exp + 60L, sessions.findByTokenHash(hash).get().expiresAtEpochSec);

        clock.addAndGet(125_000L);
        assertFalse("Expired session must not be returned", sessions.findByTokenHash(hash).isPresent());

        sessions.save(new SessionRecord(hash, sid, "Guest", clock.get(), clock.get(), (clock.get() / 1000L) + 600L));
        sessions.revokeByTokenHash(hash);
        assertFalse(sessions.findByTokenHash(hash).isPresent());
    }

    // ── DynamoDB Backend Regressions (Injectable Fake DynamoDbClient) ────────

    @Test
    public void dynamoDbProfileRepositoryPutGetAtomicCountersAndTutorialChapters() {
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("test_", null);
        try (PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), System::currentTimeMillis)) {
            ProfileRepository profiles = provider.profiles();
            UUID pid = UUID.randomUUID();

            profiles.upsert(PlayerProfileRecord.newProfile(pid, "Kael", 1_000L));
            profiles.recordMatchOutcome(pid, true, 2_000L);
            profiles.recordMatchOutcome(pid, true, 3_000L);
            profiles.recordMatchOutcome(pid, false, 4_000L);
            profiles.markTutorialChapterCompleted(pid, "ch_intro", false, 5_000L);
            profiles.markTutorialChapterCompleted(pid, "ch_combat", true, 6_000L);

            assertTrue("Expected item in test_profiles table", fake.tableCount("test_profiles") == 1);
            PlayerProfileRecord loaded = profiles.findById(pid).orElseThrow(AssertionError::new);
            assertEquals("Kael", loaded.displayName);
            assertEquals(3, loaded.matchesPlayed);
            assertEquals(2, loaded.matchesWon);
            assertEquals(1, loaded.matchesLost);
            assertEquals(6_000L, loaded.updatedAtEpochMs);
            assertTrue(loaded.tutorialComplete);
            assertEquals(new LinkedHashSet<>(Arrays.asList("ch_intro", "ch_combat")), loaded.tutorialCompletedChapters);
        }
    }

    @Test
    public void dynamoDbDeckRepositoryPutGetQueryAndDeleteWithReturnValues() {
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("test_", null);
        try (PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), System::currentTimeMillis)) {
            DeckRepository decks = provider.decks();
            UUID p1 = UUID.randomUUID();
            UUID p2 = UUID.randomUUID();
            UUID d1 = UUID.randomUUID();
            UUID d2 = UUID.randomUUID();
            UUID dOther = UUID.randomUUID();

            decks.save(new SavedDeckRecord(p1, d1, "Deck One", Arrays.asList("3;base.CinderMilitant", "3;base.StrikeCellSafehouse"), 100L, 150L));
            decks.save(new SavedDeckRecord(p1, d2, "Deck Two", Arrays.asList("3;base.IncendiaryStrike"), 200L, 250L));
            decks.save(new SavedDeckRecord(p2, dOther, "Other Player Deck", Arrays.asList("3;base.IncendiaryDoctrine"), 300L, 300L));

            assertEquals(3, fake.tableCount("test_decks"));
            List<SavedDeckRecord> p1Decks = decks.listByPlayer(p1);
            assertEquals(2, p1Decks.size());
            assertEquals(d2, p1Decks.get(0).deckId);
            assertEquals("Deck One", decks.findById(p1, d1).orElseThrow(AssertionError::new).name);
            assertEquals(2, decks.findById(p1, d1).get().cardEntries.size());

            assertTrue(decks.delete(p1, d1));
            assertFalse(decks.delete(p1, d1));
            assertEquals(1, decks.listByPlayer(p1).size());
        }
    }

    @Test
    public void dynamoDbMatchLogRepositorySummaryAndPlayerHistoryDescendingLimit() {
        AtomicLong clock = new AtomicLong(1_700_000_000_000L);
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("test_", null);
        try (PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), clock::get)) {
            MatchLogRepository logs = provider.matchLogs();
            UUID playerA = UUID.randomUUID();
            UUID playerB = UUID.randomUUID();
            UUID m1 = UUID.randomUUID();
            UUID m2 = UUID.randomUUID();
            UUID m3 = UUID.randomUUID();
            long exp = cfg.computeSummaryExpiryEpochSec(clock.get());

            logs.saveMatchSummary(new MatchSummaryRecord(
                    m1, "BO1_CONSTRUCTED", 101L, 10_000L, 20_000L, 6, playerA, "HP_ZERO",
                    Arrays.asList(playerA, playerB), Collections.singletonMap("a", "Alice"), "dynamodb:chunks:1", exp));
            logs.saveMatchSummary(new MatchSummaryRecord(
                    m2, "BO1_CONSTRUCTED", 102L, 30_000L, 40_000L, 9, playerB, "HP_ZERO",
                    Arrays.asList(playerA, playerB), Collections.singletonMap("a", "Alice"), "dynamodb:chunks:2", exp));
            logs.saveMatchSummary(new MatchSummaryRecord(
                    m3, "AI_BO1_CONSTRUCTED", 103L, 50_000L, 60_000L, 4, playerA, "CONCEDE",
                    Collections.singletonList(playerA), Collections.singletonMap("a", "Alice"), null, exp));

            MatchSummaryRecord loaded = logs.findMatchSummary(m2).orElseThrow(AssertionError::new);
            assertEquals("BO1_CONSTRUCTED", loaded.gameType);
            assertEquals(102L, loaded.matchSeed);
            assertEquals(9, loaded.turnCount);
            assertEquals(playerB, loaded.winnerPlayerId);
            assertEquals("dynamodb:chunks:2", loaded.replayPointer);
            assertEquals(exp, loaded.expiresAtEpochSec);

            List<MatchSummaryRecord> recent = logs.listRecentMatchesForPlayer(playerA, 2);
            assertEquals(2, recent.size());
            assertEquals(m3, recent.get(0).matchId);
            assertEquals(m2, recent.get(1).matchId);
        }
    }

    @Test
    public void dynamoDbReplayBlobStoreMultiChunkOver400KbGzipRoundTripAndDelete() throws Exception {
        AtomicLong clock = new AtomicLong(1_700_000_000_000L);
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("test_", null);
        try (PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), clock::get)) {
            UUID matchId = UUID.randomUUID();
            // Create >600 KB of high-entropy data so the Gzipped payload itself exceeds 400 KB (3 x <=256 KB chunks).
            byte[] rawPayload = new byte[620 * 1024];
            new Random(42L).nextBytes(rawPayload);
            byte[] gzipped = ReplayCodec.gzip(rawPayload);
            assertTrue("Compressed payload should exceed 400 KB DynamoDB item limit", gzipped.length > 400 * 1024);

            long ttlSec = cfg.computeReplayExpiryEpochSec(clock.get());
            assertEquals((clock.get() / 1000L) + 30L * 86_400L, ttlSec);

            String pointer = provider.matchLogs().saveReplay(matchId, gzipped, ttlSec);
            assertNotNull(pointer);
            assertTrue("Expected multi-chunk pointer, got " + pointer, pointer.startsWith("dynamodb:chunks:"));
            int chunkCount = Integer.parseInt(pointer.substring("dynamodb:chunks:".length()));
            assertTrue("Expected at least 3 chunks for >600 KB payload", chunkCount >= 3);

            // Verify every stored DynamoDB chunk item is <= 256 KB binary and carries TTL.
            List<Map<String, AttributeValue>> storedChunks = fake.itemsInTable("test_matches");
            assertEquals(chunkCount, storedChunks.size());
            for (Map<String, AttributeValue> item : storedChunks) {
                assertTrue(item.get("recordType").s().startsWith("REPLAY#"));
                byte[] chunkBytes = item.get("payload").b().asByteArray();
                assertTrue("Each chunk must be <= 256 KB", chunkBytes.length <= DynamoDbReplayBlobStore.CHUNK_SIZE_BYTES);
                assertEquals(Long.toString(ttlSec), item.get("expiresAtEpochSec").n());
            }

            byte[] loadedGzip = provider.matchLogs().loadReplay(matchId).orElseThrow(AssertionError::new);
            assertArrayEquals(gzipped, loadedGzip);
            assertArrayEquals(rawPayload, ReplayCodec.gunzip(loadedGzip));

            provider.replayBlobStore().deleteReplayBlob(matchId);
            assertFalse(provider.matchLogs().loadReplay(matchId).isPresent());
            assertEquals(0, fake.tableCount("test_matches"));
        }
    }

    @Test
    public void dynamoDbReplayBlobStoreRejectsOversizedBeyondMaxChunks() {
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("test_", null);
        try (PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), System::currentTimeMillis)) {
            byte[] oversized = new byte[(DynamoDbReplayBlobStore.MAX_CHUNKS + 1) * DynamoDbReplayBlobStore.CHUNK_SIZE_BYTES];
            String pointer = provider.replayBlobStore().saveReplayBlob(UUID.randomUUID(), oversized, 9_999_999_999L);
            assertNull("Payloads exceeding MAX_CHUNKS must be skipped cleanly", pointer);
            assertEquals(0, fake.tableCount("test_matches"));
        }
    }

    @Test
    public void dynamoDbReplayBlobStoreRespectsTtlExpiration() {
        AtomicLong clock = new AtomicLong(1_700_000_000_000L);
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("test_", null);
        try (PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), clock::get)) {
            UUID matchId = UUID.randomUUID();
            long ttlSec = (clock.get() / 1000L) + 100L;
            provider.replayBlobStore().saveReplayBlob(matchId, new byte[]{1, 2, 3, 4}, ttlSec);
            assertTrue(provider.replayBlobStore().loadReplayBlob(matchId).isPresent());
            clock.addAndGet(101_000L);
            assertFalse(provider.replayBlobStore().loadReplayBlob(matchId).isPresent());
        }
    }

    @Test
    public void dynamoDbSessionRepositoryStoresOnlySha256HashNeverRawTokenAndEnforcesTtl() {
        AtomicLong clock = new AtomicLong(1_700_000_000_000L);
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("test_", null);
        try (PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), clock::get)) {
            SessionRepository sessions = provider.sessions();
            UUID sid = UUID.randomUUID();
            String tokenHash = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
            long exp = (clock.get() / 1000L) + 86_400L;

            sessions.save(new SessionRecord(tokenHash, sid, "Vanguard", clock.get(), clock.get(), exp));
            assertEquals(1, fake.tableCount("test_sessions"));
            SessionRecord loaded = sessions.findByTokenHash(tokenHash).orElseThrow(AssertionError::new);
            assertEquals(sid, loaded.sessionId);
            assertEquals("Vanguard", loaded.displayName);
            assertEquals(exp, loaded.expiresAtEpochSec);

            sessions.touchExpiration(tokenHash, clock.get() + 600_000L, exp + 600L);
            assertEquals(exp + 600L, sessions.findByTokenHash(tokenHash).get().expiresAtEpochSec);

            clock.addAndGet(90_000_000L);
            assertFalse("Expired DynamoDB session must be rejected even before TTL sweep",
                    sessions.findByTokenHash(tokenHash).isPresent());

            sessions.revokeByTokenHash(tokenHash);
            assertEquals(0, fake.tableCount("test_sessions"));
        }
    }

    @Test
    public void dynamoDbHealthReadinessCheckIsCachedAndReflectsTableFailure() {
        AtomicLong clock = new AtomicLong(1_700_000_000_000L);
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = new PersistenceConfig("dynamodb", null, "us-east-1", "test_", 256, 30, 180, 30_000L);
        try (PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), clock::get)) {
            assertTrue(provider.isHealthy());
            assertTrue(provider.isHealthy());
            assertEquals("Health probe must be cached within TTL window", 1, fake.describeTableCalls.get());

            clock.addAndGet(31_000L);
            fake.failDescribeTable.set(true);
            assertFalse("Health probe must refresh after TTL and reflect DB outage", provider.isHealthy());
            assertEquals(2, fake.describeTableCalls.get());

            fake.failDescribeTable.set(false);
            clock.addAndGet(31_000L);
            assertTrue("Health probe must recover when DynamoDB becomes reachable again", provider.isHealthy());
            assertEquals(3, fake.describeTableCalls.get());
        }
    }

    // ── SessionRegistry + AsyncMatchLogWriter + GameServer Integration ───────

    @Test
    public void sessionRegistryHydratesAcrossSimulatedRestartAndThrottlesTouchWrites() {
        AtomicLong clock = new AtomicLong(1_700_000_000_000L);
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("test_", null);
        try (PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), clock::get)) {
            SessionRegistry registry = new SessionRegistry(clock::get, SessionRegistry.DEFAULT_SESSION_TTL_MILLIS, provider.sessions());
            SessionRegistry.IssuedSession issued = registry.createGuestSession("Solstice");
            assertNotNull(issued.rawToken);

            // Ensure raw token is never persisted in DynamoDB.
            for (Map<String, AttributeValue> item : fake.itemsInTable("test_sessions")) {
                for (AttributeValue val : item.values()) {
                    assertNotEquals(issued.rawToken, val.s());
                }
            }

            // Simulate server restart by clearing local in-memory cache only.
            registry.clear();
            assertEquals(0, registry.size());

            SessionRegistry.SessionRecord hydrated = registry.authenticateToken(issued.rawToken);
            assertNotNull("Token must hydrate from DynamoDB after restart", hydrated);
            assertEquals(issued.record.sessionId, hydrated.sessionId);
            assertEquals("Solstice", hydrated.displayName);

            // Repeated auth within 5-minute throttle window must not issue UpdateItem.
            int updatesBefore = fake.updateItemCalls.get();
            clock.addAndGet(60_000L);
            assertNotNull(registry.authenticateToken(issued.rawToken));
            assertEquals("Touch write must be throttled within 5 minutes", updatesBefore, fake.updateItemCalls.get());

            // Auth after 5-minute throttle window must persist sliding TTL update.
            clock.addAndGet(5L * 60_000L);
            assertNotNull(registry.authenticateToken(issued.rawToken));
            assertEquals("Touch write must persist after throttle window", updatesBefore + 1, fake.updateItemCalls.get());
        }
    }

    @Test
    public void asyncMatchLogWriterPersistsReplaySummaryAndWinLossAndFlushesCleanlyOnShutdown() throws Exception {
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = PersistenceConfig.dynamoDb("test_", null);
        try (PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), System::currentTimeMillis)) {
            UUID winnerId = UUID.randomUUID();
            UUID loserId = UUID.randomUUID();
            UUID matchId = UUID.randomUUID();
            provider.profiles().upsert(PlayerProfileRecord.newProfile(winnerId, "Winner", 1_000L));
            provider.profiles().upsert(PlayerProfileRecord.newProfile(loserId, "Loser", 1_000L));

            Path tempReplay = Files.createTempFile("omen-replay-", ".jsonl");
            String jsonl = "{\"type\":\"start\",\"matchId\":\"" + matchId + "\"}\n{\"type\":\"terminal\"}\n";
            Files.write(tempReplay, jsonl.getBytes(StandardCharsets.UTF_8));
            try {
                AsyncMatchLogWriter writer = new AsyncMatchLogWriter(provider.matchLogs(), provider.profiles(), 16);
                Map<UUID, Boolean> outcomes = new LinkedHashMap<>();
                outcomes.put(winnerId, Boolean.TRUE);
                outcomes.put(loserId, Boolean.FALSE);

                MatchSummaryRecord summary = new MatchSummaryRecord(
                        matchId, "BO1_CONSTRUCTED", 999L, 1_000L, 9_000L, 7, winnerId, "HP_ZERO",
                        Arrays.asList(winnerId, loserId), Collections.singletonMap("w", "Winner"), null,
                        cfg.computeSummaryExpiryEpochSec(System.currentTimeMillis()));

                assertTrue(writer.enqueue(new AsyncMatchLogWriter.PendingMatchWrite(
                        summary, tempReplay, null, cfg.computeReplayExpiryEpochSec(System.currentTimeMillis()), outcomes)));

                AsyncMatchLogWriter.FlushReport report = writer.shutdownAndFlush(TimeUnit.SECONDS.toNanos(5));
                assertTrue(report.completedCleanly);
                assertEquals(1, report.flushedCount);
                assertEquals(0, report.pendingCount);
                assertEquals(0, report.failedCount);

                MatchSummaryRecord savedSummary = provider.matchLogs().findMatchSummary(matchId).orElseThrow(AssertionError::new);
                assertEquals("dynamodb:chunks:1", savedSummary.replayPointer);
                byte[] savedReplay = ReplayCodec.gunzip(provider.matchLogs().loadReplay(matchId).orElseThrow(AssertionError::new));
                assertEquals(jsonl, new String(savedReplay, StandardCharsets.UTF_8));

                PlayerProfileRecord wProfile = provider.profiles().findById(winnerId).orElseThrow(AssertionError::new);
                PlayerProfileRecord lProfile = provider.profiles().findById(loserId).orElseThrow(AssertionError::new);
                assertEquals(1, wProfile.matchesPlayed);
                assertEquals(1, wProfile.matchesWon);
                assertEquals(0, wProfile.matchesLost);
                assertEquals(1, lProfile.matchesPlayed);
                assertEquals(0, lProfile.matchesWon);
                assertEquals(1, lProfile.matchesLost);
            } finally {
                Files.deleteIfExists(tempReplay);
            }
        }
    }

    @Test
    public void asyncMatchLogWriterDropsGracefullyWhenQueueFullWithoutBlocking() throws Exception {
        CountDownLatch blockWorker = new CountDownLatch(1);
        CountDownLatch workerEntered = new CountDownLatch(1);
        InMemoryPersistenceProvider backing = new InMemoryPersistenceProvider();
        MatchLogRepository blockingRepo = new MatchLogRepository() {
            @Override
            public void saveMatchSummary(MatchSummaryRecord summary) {
                workerEntered.countDown();
                try {
                    blockWorker.await(2, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                backing.matchLogs().saveMatchSummary(summary);
            }

            @Override public Optional<MatchSummaryRecord> findMatchSummary(UUID matchId) { return backing.matchLogs().findMatchSummary(matchId); }
            @Override public List<MatchSummaryRecord> listRecentMatchesForPlayer(UUID playerId, int limit) { return backing.matchLogs().listRecentMatchesForPlayer(playerId, limit); }
            @Override public String saveReplay(UUID matchId, byte[] gzippedJsonl, long expiresAtEpochSec) { return backing.matchLogs().saveReplay(matchId, gzippedJsonl, expiresAtEpochSec); }
            @Override public Optional<byte[]> loadReplay(UUID matchId) { return backing.matchLogs().loadReplay(matchId); }
        };

        AsyncMatchLogWriter writer = new AsyncMatchLogWriter(blockingRepo, backing.profiles(), 1);
        MatchSummaryRecord s1 = new MatchSummaryRecord(UUID.randomUUID(), "AI_BO1_CONSTRUCTED", 1L, 1L, 2L, 1, null, "", Collections.emptyList(), Collections.emptyMap(), null, 0L);
        MatchSummaryRecord s2 = new MatchSummaryRecord(UUID.randomUUID(), "AI_BO1_CONSTRUCTED", 2L, 1L, 2L, 1, null, "", Collections.emptyList(), Collections.emptyMap(), null, 0L);
        MatchSummaryRecord s3 = new MatchSummaryRecord(UUID.randomUUID(), "AI_BO1_CONSTRUCTED", 3L, 1L, 2L, 1, null, "", Collections.emptyList(), Collections.emptyMap(), null, 0L);

        assertTrue(writer.enqueue(new AsyncMatchLogWriter.PendingMatchWrite(s1, null, null, 0L, Collections.emptyMap())));
        assertTrue(workerEntered.await(2, TimeUnit.SECONDS));
        assertTrue(writer.enqueue(new AsyncMatchLogWriter.PendingMatchWrite(s2, null, null, 0L, Collections.emptyMap())));
        assertFalse("Third enqueue must drop non-blockingly when capacity=1 is saturated",
                writer.enqueue(new AsyncMatchLogWriter.PendingMatchWrite(s3, null, null, 0L, Collections.emptyMap())));
        assertEquals(1, writer.droppedCount());

        blockWorker.countDown();
        AsyncMatchLogWriter.FlushReport report = writer.shutdownAndFlush(TimeUnit.SECONDS.toNanos(5));
        assertTrue(report.completedCleanly);
        assertEquals(2, report.flushedCount);
    }

    @Test
    public void gameServerHealthEndpointExposesNonSensitivePersistenceReadinessAndDegradesOnDbFailure() throws Exception {
        AtomicLong clock = new AtomicLong(1_700_000_000_000L);
        FakeDynamoDbClient fake = new FakeDynamoDbClient();
        PersistenceConfig cfg = new PersistenceConfig("dynamodb", URI.create("http://127.0.0.1:8000"),
                "us-east-1", "secret_prefix_", 64, 30, 180, 1_000L);
        PersistenceProvider provider = PersistenceFactory.createDynamoDb(cfg, fake.proxy(), clock::get);
        GameServer server = new GameServer(clock.get(), cfg, provider);
        try {
            ResponseCapture ok = invokeHealth(server, clock.get() + 5_000L);
            assertEquals(HttpServletResponse.SC_OK, ok.status);
            assertTrue(ok.body.contains("\"status\":\"ok\""));
            assertTrue(ok.body.contains("\"ready\":true"));
            assertTrue(ok.body.contains("\"persistenceBackend\":\"dynamodb\""));
            assertTrue(ok.body.contains("\"persistenceReady\":true"));
            assertFalse("Must never leak table prefix or endpoint", ok.body.contains("secret_prefix_"));
            assertFalse("Must never leak endpoint URL", ok.body.contains("127.0.0.1"));

            fake.failDescribeTable.set(true);
            clock.addAndGet(2_000L);
            ResponseCapture degraded = invokeHealth(server, clock.get() + 5_000L);
            assertEquals(HttpServletResponse.SC_SERVICE_UNAVAILABLE, degraded.status);
            assertTrue(degraded.body.contains("\"status\":\"degraded\""));
            assertTrue(degraded.body.contains("\"ready\":false"));
            assertTrue(degraded.body.contains("\"persistenceReady\":false"));
        } finally {
            server.shutdown(2_000L);
        }
    }

    @Test
    public void gameServerShutdownFlushesPendingMatchLogsAndReportsCounts() {
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider();
        PersistenceConfig cfg = PersistenceConfig.inMemoryDefaults();
        GameServer server = new GameServer(System.currentTimeMillis(), cfg, provider);

        UUID matchId = UUID.randomUUID();
        MatchSummaryRecord summary = new MatchSummaryRecord(
                matchId, "BO1_CONSTRUCTED", 77L, 1_000L, 5_000L, 4, null, "DRAW",
                Collections.emptyList(), Collections.emptyMap(), null, 0L);
        server.getAsyncMatchLogWriter().enqueue(new AsyncMatchLogWriter.PendingMatchWrite(
                summary, null, "{\"type\":\"terminal\"}\n".getBytes(StandardCharsets.UTF_8), 0L, Collections.emptyMap()));

        GameServer.ShutdownReport report = server.shutdown(3_000L);
        assertFalse(report.alreadyShutDown);
        assertEquals(1, report.flushedMatchLogs);
        assertEquals(0, report.pendingMatchLogs);
        assertTrue(provider.matchLogs().findMatchSummary(matchId).isPresent());
        assertTrue(provider.matchLogs().loadReplay(matchId).isPresent());
    }

    // ── Test Helpers ─────────────────────────────────────────────────────────

    private static final class ResponseCapture {
        int status;
        String body;
    }

    private static ResponseCapture invokeHealth(GameServer server, long nowEpochMs) throws Exception {
        ResponseCapture capture = new ResponseCapture();
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        HttpServletResponse resp = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setStatus":
                            capture.status = (Integer) args[0];
                            return null;
                        case "getWriter":
                            return pw;
                        default:
                            return null;
                    }
                });
        HealthHandler.writeHealthResponse(server, nowEpochMs, resp);
        pw.flush();
        capture.body = sw.toString();
        return capture;
    }

    /**
     * In-memory fake implementing AWS SDK v2 {@link DynamoDbClient} via dynamic proxy for 100%
     * offline deterministic testing of PutItem, GetItem, UpdateItem, DeleteItem, Query, and DescribeTable.
     */
    private static final class FakeDynamoDbClient {
        final Map<String, Map<String, Map<String, AttributeValue>>> tables = new ConcurrentHashMap<>();
        final AtomicInteger describeTableCalls = new AtomicInteger(0);
        final AtomicInteger updateItemCalls = new AtomicInteger(0);
        final AtomicBoolean failDescribeTable = new AtomicBoolean(false);

        DynamoDbClient proxy() {
            return (DynamoDbClient) Proxy.newProxyInstance(
                    DynamoDbClient.class.getClassLoader(),
                    new Class<?>[]{DynamoDbClient.class},
                    (p, method, args) -> {
                        switch (method.getName()) {
                            case "putItem":
                                return handlePutItem((PutItemRequest) args[0]);
                            case "getItem":
                                return handleGetItem((GetItemRequest) args[0]);
                            case "updateItem":
                                return handleUpdateItem((UpdateItemRequest) args[0]);
                            case "deleteItem":
                                return handleDeleteItem((DeleteItemRequest) args[0]);
                            case "query":
                                return handleQuery((QueryRequest) args[0]);
                            case "describeTable":
                                return handleDescribeTable((DescribeTableRequest) args[0]);
                            case "close":
                                return null;
                            case "serviceName":
                                return "dynamodb";
                            default:
                                throw new UnsupportedOperationException("Unexpected DynamoDbClient call: " + method.getName());
                        }
                    });
        }

        int tableCount(String tableName) {
            return tables.getOrDefault(tableName, Collections.emptyMap()).size();
        }

        List<Map<String, AttributeValue>> itemsInTable(String tableName) {
            return new ArrayList<>(tables.getOrDefault(tableName, Collections.emptyMap()).values());
        }

        private PutItemResponse handlePutItem(PutItemRequest req) {
            Map<String, Map<String, AttributeValue>> table = tables.computeIfAbsent(req.tableName(), k -> new ConcurrentHashMap<>());
            table.put(compositeKey(req.item()), new HashMap<>(req.item()));
            return PutItemResponse.builder().build();
        }

        private GetItemResponse handleGetItem(GetItemRequest req) {
            Map<String, Map<String, AttributeValue>> table = tables.getOrDefault(req.tableName(), Collections.emptyMap());
            Map<String, AttributeValue> found = table.get(compositeKey(req.key()));
            if (found == null) {
                return GetItemResponse.builder().build();
            }
            return GetItemResponse.builder().item(new HashMap<>(found)).build();
        }

        private UpdateItemResponse handleUpdateItem(UpdateItemRequest req) {
            updateItemCalls.incrementAndGet();
            Map<String, Map<String, AttributeValue>> table = tables.computeIfAbsent(req.tableName(), k -> new ConcurrentHashMap<>());
            String ck = compositeKey(req.key());
            Map<String, AttributeValue> item = table.computeIfAbsent(ck, k -> new HashMap<>(req.key()));
            Map<String, AttributeValue> vals = req.expressionAttributeValues();
            String expr = req.updateExpression();

            if (expr.contains("ADD matchesPlayed :one")) {
                addNum(item, "matchesPlayed", vals.get(":one"));
                addNum(item, "matchesWon", vals.get(":winInc"));
                addNum(item, "matchesLost", vals.get(":lossInc"));
                item.put("updatedAtEpochMs", vals.get(":now"));
                item.putIfAbsent("createdAtEpochMs", vals.get(":now"));
            } else if (expr.contains("tutorialComplete")) {
                item.put("updatedAtEpochMs", vals.get(":now"));
                item.putIfAbsent("createdAtEpochMs", vals.get(":now"));
                if (Boolean.TRUE.equals(vals.get(":complete").bool()) || !item.containsKey("tutorialComplete")) {
                    item.put("tutorialComplete", vals.get(":complete"));
                }
                if (vals.containsKey(":chapter")) {
                    Set<String> existing = new LinkedHashSet<>();
                    if (item.containsKey("tutorialCompletedChapters") && item.get("tutorialCompletedChapters").hasSs()) {
                        existing.addAll(item.get("tutorialCompletedChapters").ss());
                    }
                    existing.addAll(vals.get(":chapter").ss());
                    item.put("tutorialCompletedChapters", AttributeValue.fromSs(new ArrayList<>(existing)));
                }
            } else if (expr.contains("SET lastActivityEpochMs = :last, expiresAtEpochSec = :exp")) {
                item.put("lastActivityEpochMs", vals.get(":last"));
                item.put("expiresAtEpochSec", vals.get(":exp"));
            }
            return UpdateItemResponse.builder().build();
        }

        private DeleteItemResponse handleDeleteItem(DeleteItemRequest req) {
            Map<String, Map<String, AttributeValue>> table = tables.getOrDefault(req.tableName(), Collections.emptyMap());
            Map<String, AttributeValue> removed = table.remove(compositeKey(req.key()));
            if (removed != null && req.returnValues() == ReturnValue.ALL_OLD) {
                return DeleteItemResponse.builder().attributes(removed).build();
            }
            return DeleteItemResponse.builder().build();
        }

        private QueryResponse handleQuery(QueryRequest req) {
            Map<String, Map<String, AttributeValue>> table = tables.getOrDefault(req.tableName(), Collections.emptyMap());
            String cond = req.keyConditionExpression();
            Map<String, AttributeValue> vals = req.expressionAttributeValues();
            List<Map<String, AttributeValue>> matched = new ArrayList<>();

            if (cond.startsWith("playerId = :pid")) {
                String pid = vals.get(":pid").s();
                for (Map<String, AttributeValue> item : table.values()) {
                    if (item.containsKey("playerId") && pid.equals(item.get("playerId").s())) {
                        matched.add(new HashMap<>(item));
                    }
                }
                matched.sort(Comparator.comparing(it -> it.get("deckId").s()));
            } else if (cond.startsWith("matchId = ")) {
                String pk = vals.containsKey(":mid") ? vals.get(":mid").s() : vals.get(":pk").s();
                String prefix = vals.containsKey(":prefix") ? vals.get(":prefix").s() : "";
                for (Map<String, AttributeValue> item : table.values()) {
                    if (item.containsKey("matchId") && pk.equals(item.get("matchId").s())
                            && item.containsKey("recordType") && item.get("recordType").s().startsWith(prefix)) {
                        matched.add(new HashMap<>(item));
                    }
                }
                Comparator<Map<String, AttributeValue>> cmp = Comparator.comparing(it -> it.get("recordType").s());
                if (Boolean.FALSE.equals(req.scanIndexForward())) {
                    cmp = cmp.reversed();
                }
                matched.sort(cmp);
            }
            if (req.limit() != null && matched.size() > req.limit()) {
                matched = new ArrayList<>(matched.subList(0, req.limit()));
            }
            return QueryResponse.builder().items(matched).build();
        }

        private DescribeTableResponse handleDescribeTable(DescribeTableRequest req) {
            describeTableCalls.incrementAndGet();
            if (failDescribeTable.get()) {
                throw new RuntimeException("Simulated DynamoDB outage");
            }
            return DescribeTableResponse.builder()
                    .table(TableDescription.builder()
                            .tableName(req.tableName())
                            .tableStatus(TableStatus.ACTIVE)
                            .build())
                    .build();
        }

        private static void addNum(Map<String, AttributeValue> item, String attr, AttributeValue delta) {
            long current = item.containsKey(attr) && item.get(attr).n() != null ? Long.parseLong(item.get(attr).n()) : 0L;
            long inc = delta != null && delta.n() != null ? Long.parseLong(delta.n()) : 0L;
            item.put(attr, AttributeValue.fromN(Long.toString(current + inc)));
        }

        private static String compositeKey(Map<String, AttributeValue> item) {
            if (item.containsKey("playerId") && item.containsKey("deckId")) {
                return "DECK|" + item.get("playerId").s() + "|" + item.get("deckId").s();
            }
            if (item.containsKey("playerId")) {
                return "PROF|" + item.get("playerId").s();
            }
            if (item.containsKey("matchId") && item.containsKey("recordType")) {
                return "MATCH|" + item.get("matchId").s() + "|" + item.get("recordType").s();
            }
            if (item.containsKey("tokenHash")) {
                return "SESS|" + item.get("tokenHash").s();
            }
            throw new IllegalArgumentException("Unknown key shape: " + item.keySet());
        }
    }
}
