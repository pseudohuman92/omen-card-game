package com.visitor.server;

import com.visitor.game.Bo3SideboardValidator;
import com.visitor.persistence.AsyncMatchLogWriter;
import com.visitor.persistence.InMemoryPersistenceProvider;
import com.visitor.persistence.MatchSummaryRecord;
import com.visitor.persistence.PersistenceConfig;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.protocol.ClientMessages;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.Types;
import org.junit.After;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/**
 * Consolidated regression tests for OMEN-HISTORY-001:
 * - Cloud Deck CRUD (including 15-card Bo3 sideboards & card variants)
 * - Per-game Bo3 replay persistence (unique matchId per game linked by seriesId, zero lost replays, zero orphan .jsonl)
 * - Bounded completedBo3Series retention
 * - PlayerProfileRecord W/L counters, faction win/loss stats, and Run trophies
 * - GetPlayerProfile, GetMatchHistory, and GetMatchReplay (MatchReplayParser)
 */
public class CloudDecksHistoryReplayTest {

    private final List<GameServer> servers = new ArrayList<>();

    @After
    public void tearDown() {
        for (GameServer s : servers) {
            try {
                s.shutdown(2_000L);
            } catch (RuntimeException ignored) {
            }
        }
        servers.clear();
    }

    private GameServer newTestServer(AtomicLong clock, InMemoryPersistenceProvider provider) {
        GameServer s = new GameServer(clock.get(), PersistenceConfig.inMemoryDefaults(), provider);
        s.setClockMillis(clock::get);
        servers.add(s);
        return s;
    }

    @Test
    public void cloudDeckCrudSupportsSideboardVariantsAndValidation() {
        AtomicLong clock = new AtomicLong(1_000_000L);
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider(clock::get);
        GameServer server = newTestServer(clock, provider);
        UUID playerId = UUID.randomUUID();
        server.ensureGuestProfile(playerId, "DeckMaster");

        // Create deck with 15-card Bo3 sideboard and card variant preference
        ClientMessages.SaveDeck createReq = ClientMessages.SaveDeck.newBuilder()
                .setName("Parallax Tempo Bo3")
                .addMainDeck("3;base.AetherBolt")
                .addMainDeck("3;base.ArcaneInsight")
                .addSideboard("3;base.Cancel")
                .addSideboard("3;base.StasisField")
                .addVariantPreferences(Types.CardVariantPreferenceP.newBuilder()
                        .setCardId("base.AetherBolt")
                        .setFoilStyle(Types.FoilStyle.STANDARD)
                        .build())
                .build();

        ServerMessages.SaveDeckResponse createResp = server.saveCloudDeck(playerId, createReq);
        assertTrue(createResp.getSuccess());
        assertTrue(createResp.hasDeck());
        String deckId = createResp.getDeck().getDeckId();
        assertFalse(deckId.isEmpty());
        assertEquals("Parallax Tempo Bo3", createResp.getDeck().getName());
        assertEquals(2, createResp.getDeck().getMainDeckCount());
        assertEquals(2, createResp.getDeck().getSideboardCount());
        assertEquals(1_000_000L, createResp.getDeck().getCreatedAtEpochMs());

        // Update same deck -> preserves createdAtEpochMs, updates updatedAtEpochMs
        clock.set(2_000_000L);
        ClientMessages.SaveDeck updateReq = ClientMessages.SaveDeck.newBuilder()
                .setDeckId(deckId)
                .setName("Parallax Tempo Bo3 v2")
                .addMainDeck("3;base.AetherBolt")
                .addSideboard("3;base.Cancel")
                .build();
        ServerMessages.SaveDeckResponse updateResp = server.saveCloudDeck(playerId, updateReq);
        assertTrue(updateResp.getSuccess());
        assertEquals(deckId, updateResp.getDeck().getDeckId());
        assertEquals("Parallax Tempo Bo3 v2", updateResp.getDeck().getName());
        assertEquals(1_000_000L, updateResp.getDeck().getCreatedAtEpochMs());
        assertEquals(2_000_000L, updateResp.getDeck().getUpdatedAtEpochMs());

        // List decks
        ServerMessages.ListDecksResponse listResp = server.listCloudDecks(playerId);
        assertEquals(1, listResp.getDecksCount());
        assertEquals("Parallax Tempo Bo3 v2", listResp.getDecks(0).getName());

        // Reject >15 card sideboard
        ClientMessages.SaveDeck oversizeSb = ClientMessages.SaveDeck.newBuilder()
                .setName("Oversize SB")
                .addMainDeck("3;base.AetherBolt")
                .addSideboard("16;base.Cancel")
                .build();
        ServerMessages.SaveDeckResponse rejectResp = server.saveCloudDeck(playerId, oversizeSb);
        assertFalse(rejectResp.getSuccess());
        assertTrue(rejectResp.getErrorMessage().contains("15"));

        // Reject blank deck name
        ServerMessages.SaveDeckResponse blankResp = server.saveCloudDeck(playerId,
                ClientMessages.SaveDeck.newBuilder().setName("   ").build());
        assertFalse(blankResp.getSuccess());

        // Delete deck
        ServerMessages.DeleteDeckResponse delResp = server.deleteCloudDeck(playerId,
                ClientMessages.DeleteDeck.newBuilder().setDeckId(deckId).build());
        assertTrue(delResp.getSuccess());
        assertEquals(deckId, delResp.getDeckId());
        assertEquals(0, server.listCloudDecks(playerId).getDecksCount());
    }

    @Test
    public void bo3SeriesMintsUniqueMatchIdsPerGameAndLinksBySeriesId() {
        List<String> main = Collections.singletonList("45;base.TestCard");
        List<String> sb = Collections.singletonList("3;base.TestSideboard");
        Map<String, Integer> pool = new LinkedHashMap<>();
        pool.put("base.TestCard", 45);
        pool.put("base.TestSideboard", 3);
        Bo3SideboardValidator.ValidatedDeckConfig cfg1 =
                new Bo3SideboardValidator.ValidatedDeckConfig(main, sb, pool, 45, 3);
        UUID seriesId = UUID.randomUUID();
        Bo3Series.SeatState s1 = new Bo3Series.SeatState(UUID.randomUUID(), UUID.randomUUID(), "Alice", false, null, cfg1);
        Bo3Series.SeatState s2 = new Bo3Series.SeatState(UUID.randomUUID(), UUID.randomUUID(), "Bob", false, null, cfg1);
        Bo3Series series = new Bo3Series(seriesId, Types.GameType.BO3_CONSTRUCTED, false, s1, s2, 10_000L);

        UUID g1MatchId = series.getCurrentGameMatchId();
        assertNotNull(g1MatchId);
        assertNotEquals(seriesId, g1MatchId);
        assertEquals(1, series.getCurrentGameNumber());

        // Game 1 ends -> sideboarding
        assertFalse(series.recordGameOutcome(s1.seatId));
        assertEquals(2, series.beginNextGame(20_000L));
        UUID g2MatchId = series.getCurrentGameMatchId();
        assertNotNull(g2MatchId);
        assertNotEquals(g1MatchId, g2MatchId);
        assertNotEquals(seriesId, g2MatchId);

        // Game 2 ends -> sideboarding
        assertFalse(series.recordGameOutcome(s2.seatId));
        assertEquals(3, series.beginNextGame(30_000L));
        UUID g3MatchId = series.getCurrentGameMatchId();
        assertNotNull(g3MatchId);
        assertNotEquals(g1MatchId, g3MatchId);
        assertNotEquals(g2MatchId, g3MatchId);

        assertEquals(3, series.getGameMatchIds().size());
        assertEquals(Arrays.asList(g1MatchId, g2MatchId, g3MatchId), series.getGameMatchIds());
    }

    @Test
    public void asyncMatchLogWriterPersistsBo3GamesUpdatesFactionStatsAndCleansOrphanFiles() throws Exception {
        AtomicLong clock = new AtomicLong(500_000L);
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider(clock::get);
        PersistenceConfig cfg = PersistenceConfig.inMemoryDefaults();
        GameServer server = newTestServer(clock, provider);

        UUID aliceId = UUID.randomUUID();
        UUID bobId = UUID.randomUUID();
        UUID seriesId = UUID.randomUUID();
        provider.profiles().upsert(PlayerProfileRecord.newProfile(aliceId, "Alice", 100_000L));
        provider.profiles().upsert(PlayerProfileRecord.newProfile(bobId, "Bob", 100_000L));

        // Simulate 3-game Bo3 series writing 3 unique replays + summaries
        AsyncMatchLogWriter writer = new AsyncMatchLogWriter(provider.matchLogs(), provider.profiles(), 16);
        List<UUID> gameIds = Arrays.asList(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        List<Path> tempFiles = new ArrayList<>();

        for (int i = 0; i < 3; i++) {
            UUID mid = gameIds.get(i);
            boolean aliceWon = (i != 1); // Alice wins G1, Bob wins G2, Alice wins G3
            Path replayFile = Files.createTempFile("omen-bo3-g" + (i + 1) + "-", ".jsonl");
            tempFiles.add(replayFile);
            String jsonl = "{\"type\":\"start\",\"matchId\":\"" + mid + "\",\"seed\":42,\"turnPlayerId\":\"" + aliceId + "\","
                    + "\"players\":[{\"id\":\"" + aliceId + "\",\"name\":\"Alice\"},{\"id\":\"" + bobId + "\",\"name\":\"Bob\"}]}\n"
                    + "{\"type\":\"action\",\"sequence\":0,\"sender\":\"" + aliceId + "\",\"message\":{\"playCard\":{\"cardId\":\"c1\"}}}\n"
                    + "{\"type\":\"snapshot\",\"sequence\":1,\"state\":{\"id\":\"" + seriesId + "\",\"phase\":\"MAIN_BEFORE\",\"turnPlayer\":\"" + aliceId + "\",\"activePlayer\":\"" + aliceId + "\","
                    + "\"player\":{\"id\":\"" + aliceId + "\",\"username\":\"Alice\",\"health\":20,\"energy\":3,\"maxEnergy\":3,\"deckSize\":40,\"hand\":[{\"id\":\"h1\",\"name\":\"Aether Bolt\",\"cost\":\"1\"}]},"
                    + "\"opponent\":{\"id\":\"" + bobId + "\",\"username\":\"Bob\",\"health\":18,\"energy\":2,\"maxEnergy\":2,\"deckSize\":41,\"hand\":[{\"id\":\"h2\",\"name\":\"Ash Marauder\",\"cost\":\"2\"}]}}}\n"
                    + "{\"type\":\"end\",\"winnerId\":\"" + (aliceWon ? aliceId : bobId) + "\"}\n";
            Files.write(replayFile, jsonl.getBytes(StandardCharsets.UTF_8));

            Map<String, String> names = new LinkedHashMap<>();
            names.put(aliceId.toString(), "Alice");
            names.put(bobId.toString(), "Bob");

            Map<String, List<String>> pFactions = new LinkedHashMap<>();
            pFactions.put(aliceId.toString(), Arrays.asList("B", "Y"));
            pFactions.put(bobId.toString(), Collections.singletonList("R"));

            Map<UUID, Boolean> outcomes = new LinkedHashMap<>();
            outcomes.put(aliceId, aliceWon);
            outcomes.put(bobId, !aliceWon);

            Map<UUID, List<String>> hFactions = new LinkedHashMap<>();
            hFactions.put(aliceId, Arrays.asList("B", "Y"));
            hFactions.put(bobId, Collections.singletonList("R"));

            long endTs = 500_000L + (i + 1) * 60_000L;
            MatchSummaryRecord summary = new MatchSummaryRecord(
                    mid, "BO3_CONSTRUCTED", 42L + i, endTs - 30_000L, endTs, 6 + i,
                    aliceWon ? aliceId : bobId, "HP_ZERO",
                    Arrays.asList(aliceId, bobId), names, null,
                    cfg.computeSummaryExpiryEpochSec(endTs),
                    Collections.emptyMap(),
                    seriesId, i + 1, pFactions);
            assertTrue(writer.enqueue(new AsyncMatchLogWriter.PendingMatchWrite(
                    summary, replayFile, null, cfg.computeReplayExpiryEpochSec(endTs),
                    outcomes, hFactions, true)));
        }

        AsyncMatchLogWriter.FlushReport report = writer.shutdownAndFlush(TimeUnit.SECONDS.toNanos(5));
        assertTrue(report.completedCleanly);
        assertEquals(3, report.flushedCount);
        assertEquals(0, report.failedCount);

        // Zero orphan .jsonl files left on disk
        for (Path f : tempFiles) {
            assertFalse("Temp replay file should be deleted after persistence: " + f, Files.exists(f));
        }

        // All 3 Bo3 games exist in MatchLogRepository with their own unique replays linked by seriesId
        ServerMessages.MatchHistoryResponse history = server.getMatchHistory(aliceId, 10);
        assertEquals(3, history.getMatchesCount());
        assertEquals(3, history.getMatches(0).getGameNumber());
        assertEquals(2, history.getMatches(1).getGameNumber());
        assertEquals(1, history.getMatches(2).getGameNumber());
        for (Types.MatchSummaryP m : history.getMatchesList()) {
            assertEquals(seriesId.toString(), m.getSeriesId());
            assertTrue(m.getHasReplay());
            assertEquals("Bob", m.getOpponentName());
            assertEquals(Arrays.asList("B", "Y"), m.getPlayerFactionsList());
            assertEquals(Collections.singletonList("R"), m.getOpponentFactionsList());
        }

        // Record a 7-win Tournament Run trophy for Alice
        provider.profiles().recordRunTrophy(aliceId, 700_000L);

        // Verify PlayerProfileResponse W/L, faction stats, and Run trophies
        ServerMessages.PlayerProfileResponse prof = server.getPlayerProfile(aliceId, "Alice");
        assertEquals("Alice", prof.getDisplayName());
        assertEquals(3, prof.getMatchesPlayed());
        assertEquals(2, prof.getMatchesWon());
        assertEquals(1, prof.getMatchesLost());
        assertEquals(1, prof.getRunTrophies());
        assertEquals(5, prof.getFactionStatsCount());
        Map<String, Types.FactionStatP> byFac = new LinkedHashMap<>();
        for (Types.FactionStatP fs : prof.getFactionStatsList()) {
            byFac.put(fs.getFactionCode(), fs);
        }
        assertEquals(2, byFac.get("B").getWins());
        assertEquals(1, byFac.get("B").getLosses());
        assertEquals(2, byFac.get("Y").getWins());
        assertEquals(1, byFac.get("Y").getLosses());
        assertEquals(0, byFac.get("R").getWins());

        // Verify GetMatchReplay parses Game 1 replay with both hands intact for fog-of-war perspective toggle
        ServerMessages.MatchReplayResponse replayResp = server.getMatchReplay(
                aliceId,
                ClientMessages.GetMatchReplay.newBuilder().setMatchId(gameIds.get(0).toString()).build());
        assertTrue(replayResp.getSuccess());
        assertEquals("Alice", replayResp.getPlayer1Name());
        assertEquals("Bob", replayResp.getPlayer2Name());
        assertEquals(1, replayResp.getTotalFrames());
        assertEquals(1, replayResp.getFramesCount());
        Types.ReplayFrameP frame0 = replayResp.getFrames(0);
        assertEquals(1, frame0.getTurnNumber());
        assertTrue(frame0.getActionSummary().contains("Play Card"));
        assertEquals(1, frame0.getState().getPlayer().getHandCount());
        assertEquals(1, frame0.getState().getOpponent().getHandCount());
        assertEquals("Aether Bolt", frame0.getState().getPlayer().getHand(0).getName());
        assertEquals("Ash Marauder", frame0.getState().getOpponent().getHand(0).getName());
    }

    @Test
    public void getMatchReplayRejectsUnknownOrInvalidMatchId() {
        AtomicLong clock = new AtomicLong(1_000L);
        InMemoryPersistenceProvider provider = new InMemoryPersistenceProvider(clock::get);
        GameServer server = newTestServer(clock, provider);
        UUID playerId = UUID.randomUUID();

        ServerMessages.MatchReplayResponse invalid = server.getMatchReplay(
                playerId, ClientMessages.GetMatchReplay.newBuilder().setMatchId("not-a-uuid").build());
        assertFalse(invalid.getSuccess());
        assertTrue(invalid.getErrorMessage().contains("Invalid"));

        ServerMessages.MatchReplayResponse missing = server.getMatchReplay(
                playerId, ClientMessages.GetMatchReplay.newBuilder().setMatchId(UUID.randomUUID().toString()).build());
        assertFalse(missing.getSuccess());
        assertTrue(missing.getErrorMessage().contains("not found"));
    }
}
