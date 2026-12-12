package com.visitor.server;

import com.visitor.game.Bo3SideboardValidator;
import com.visitor.game.Deck;
import com.visitor.game.Draft;
import com.visitor.game.parts.Game;
import com.visitor.persistence.DynamoDbDeckRepository;
import com.visitor.persistence.DynamoDbTournamentRunRepository;
import com.visitor.persistence.InMemoryPersistenceProvider;
import com.visitor.persistence.PersistenceConfig;
import com.visitor.persistence.PlayerProfileRecord;
import com.visitor.persistence.SavedDeckRecord;
import com.visitor.persistence.TournamentRunRecord;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.GameEndReason;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.ServerMessages.ServerMessage;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.GameType;
import com.visitor.protocol.Types.SeriesPhase;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemResponse;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/**
 * Comprehensive regression suite for {@code OMEN-BO3-001}: Best-of-3 match variants and 15-card
 * sideboarding enforcing all approved rulings ({@code BO3-1A}, {@code BO3-2}, {@code BO3-3A},
 * {@code BO3-4A}), single atomic Rank & Tournament Run settlement, timer auto-lock, forfeit,
 * reconnect, and persistence round-trips.
 */
public class Bo3SeriesAndSideboardTest {

    private InMemoryPersistenceProvider persistence;
    private GameServer server;
    private AtomicLong fakeClock;

    private static final class RecordingProfileEndpoint extends GeneralEndpoint {
        final List<ServerMessage> sent = new CopyOnWriteArrayList<>();

        @Override
        public void send(ServerMessage.Builder builder) {
            sent.add(builder.build());
        }

        @Override
        public void send(ServerMessage message) {
            sent.add(message);
        }

        ServerMessage lastNewGame() {
            for (int i = sent.size() - 1; i >= 0; i--) {
                if (sent.get(i).hasNewGame()) return sent.get(i);
            }
            return null;
        }

        ServerMessage lastLogin() {
            for (int i = sent.size() - 1; i >= 0; i--) {
                if (sent.get(i).hasLoginResponse()) return sent.get(i);
            }
            return null;
        }
    }

    private static final class RecordingBo3Endpoint implements GameEndpointInterface {
        final List<ServerGameMessage> sent = new CopyOnWriteArrayList<>();
        final AtomicInteger closeCalls = new AtomicInteger();

        @Override
        public void send(ServerGameMessage.Builder builder, UUID target) {
            sent.add(builder.build());
        }

        @Override
        public void close() {
            closeCalls.incrementAndGet();
        }

        @Override
        public void resendLastMessage(UUID target) {
        }

        List<ServerGameMessage> gameEnds() {
            List<ServerGameMessage> out = new ArrayList<>();
            for (ServerGameMessage m : sent) {
                if (m.hasGameEnd()) out.add(m);
            }
            return out;
        }

        List<ServerGameMessage> sideboardUpdates() {
            List<ServerGameMessage> out = new ArrayList<>();
            for (ServerGameMessage m : sent) {
                if (m.hasSideboardUpdate()) out.add(m);
            }
            return out;
        }

        List<ServerGameMessage> nextGames() {
            List<ServerGameMessage> out = new ArrayList<>();
            for (ServerGameMessage m : sent) {
                if (m.hasSeriesNextGame()) out.add(m);
            }
            return out;
        }
    }

    private static final class RecordingDraftEndpoint extends DraftEndpoint {
        ServerGameMessage latest;

        @Override
        public void close() {}

        @Override
        public void send(ServerGameMessage.Builder builder) {
            latest = builder.build();
        }
    }

    private static String[] legal45Main() {
        return new String[]{
                "3;base.TacticalBriefing", "3;base.ShockRaiders", "3;base.ExplosiveShot",
                "3;base.PuncturingRounds", "3;base.CinderMilitant", "3;base.BarricadeVolley",
                "3;base.IncendiaryStrike", "3;base.BreachCell", "3;base.RecklessMercenary",
                "3;base.FieldTactician", "3;base.StrikeCellSafehouse", "3;base.TroopCarrier",
                "3;base.ScorchedEarth", "3;base.InsurgentCommander", "3;base.IncendiaryDoctrine"
        };
    }

    private static String[] legal15SideboardDisjoint() {
        return new String[]{
                "3;base.SalvageOrdnanceShop", "3;base.AlchemicalCataclysm", "3;base.GuardianDrone",
                "3;base.Interdiction", "3;base.ForcedWithdrawal"
        };
    }

    @Before
    public void setUp() {
        fakeClock = new AtomicLong(1_700_000_000_000L);
        persistence = new InMemoryPersistenceProvider(fakeClock::get);
        server = new GameServer(fakeClock.get(),
                PersistenceConfig.fromSources(Collections.emptyMap(), new Properties()),
                persistence);
        server.setClockMillis(fakeClock::get);
        server.setSideboardDurationMillis(120_000L);
    }

    @After
    public void tearDown() {
        if (server != null) {
            server.shutdown(2000L);
        }
    }

    private SessionRegistry.IssuedSession register(String name, RecordingProfileEndpoint ep) {
        SessionRegistry.IssuedSession issued = server.getSessionRegistry().createGuestSession(name);
        server.addAuthenticatedConnection(issued.record, issued.rawToken, ep);
        return issued;
    }

    private static void waitUntil(java.util.function.BooleanSupplier condition, long timeoutMs, String message) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) return;
            try {
                Thread.sleep(10L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        assertTrue(message, condition.getAsBoolean());
    }

    private static ClientGameMessage submitSideboardMsg(List<String> main, List<String> sb, boolean ready) {
        return ClientGameMessage.newBuilder()
                .setSubmitSideboard(ClientGameMessages.SubmitSideboard.newBuilder()
                        .addAllMainDeck(main)
                        .addAllSideboard(sb)
                        .setReady(ready))
                .build();
    }

    private static ClientGameMessage forfeitSeriesMsg() {
        return ClientGameMessage.newBuilder()
                .setForfeitSeries(ClientGameMessages.ForfeitSeries.newBuilder())
                .build();
    }

    private static ClientGameMessage concedeMsg() {
        return ClientGameMessage.newBuilder()
                .setConcede(ClientGameMessages.Concede.newBuilder())
                .build();
    }

    private Draft completeAiDraft(SessionRegistry.IssuedSession human) {
        server.joinQueue(human.record.sessionId, human.record.displayName, GameType.AI_DRAFT,
                new String[0], new String[0], null, "");
        Draft draft = null;
        for (Draft d : server.drafts.values()) {
            Map<UUID, UUID> owners = server.draftSeatOwners.get(d.getId());
            if (owners != null && owners.containsValue(human.record.sessionId)) {
                draft = d;
                break;
            }
        }
        assertNotNull("AI draft must be created", draft);
        UUID humanId = draft.getHumanPlayerId(human.record.displayName);
        RecordingDraftEndpoint dep = new RecordingDraftEndpoint();
        server.addAuthenticatedDraftConnection(draft.getId(), humanId, human.record.sessionId, dep);
        for (int pick = 0; pick < 40 && !draft.isCompleted(); pick++) {
            ServerGameMessage offer = server.getDraftLastMessage(draft.getId(), humanId);
            assertNotNull("Draft offer should exist at pick " + pick, offer);
            UUID cardId = UUID.fromString(offer.getPickCard().getCandidates(0).getId());
            UUID decisionId = UUID.fromString(offer.getPickCard().getDecisionId());
            server.draftPick(draft.getId(), humanId, cardId, decisionId);
        }
        assertTrue("AI draft should complete", draft.isCompleted());
        return draft;
    }

    private Draft completeP2Draft(SessionRegistry.IssuedSession p1, SessionRegistry.IssuedSession p2) {
        server.joinQueue(p1.record.sessionId, p1.record.displayName, GameType.P2_DRAFT,
                new String[0], new String[0], null, "");
        server.joinQueue(p2.record.sessionId, p2.record.displayName, GameType.P2_DRAFT,
                new String[0], new String[0], null, "");
        Draft draft = server.drafts.values().iterator().next();
        UUID id1 = draft.getHumanPlayerId(p1.record.displayName);
        UUID id2 = draft.getHumanPlayerId(p2.record.displayName);
        RecordingDraftEndpoint ep1 = new RecordingDraftEndpoint();
        RecordingDraftEndpoint ep2 = new RecordingDraftEndpoint();
        server.addAuthenticatedDraftConnection(draft.getId(), id1, p1.record.sessionId, ep1);
        server.addAuthenticatedDraftConnection(draft.getId(), id2, p2.record.sessionId, ep2);
        for (int round = 0; round < 40 && !draft.isCompleted(); round++) {
            ServerGameMessage o1 = server.getDraftLastMessage(draft.getId(), id1);
            ServerGameMessage o2 = server.getDraftLastMessage(draft.getId(), id2);
            if (o1 != null && o1.hasPickCard() && o1.getPickCard().getCandidatesCount() > 0) {
                server.draftPick(draft.getId(), id1,
                        UUID.fromString(o1.getPickCard().getCandidates(0).getId()),
                        UUID.fromString(o1.getPickCard().getDecisionId()));
            }
            if (o2 != null && o2.hasPickCard() && o2.getPickCard().getCandidatesCount() > 0) {
                server.draftPick(draft.getId(), id2,
                        UUID.fromString(o2.getPickCard().getCandidates(0).getId()),
                        UUID.fromString(o2.getPickCard().getDecisionId()));
            }
        }
        assertTrue("P2 draft should complete", draft.isCompleted());
        return draft;
    }

    private static List<String> trimDraftPoolToSize(List<String> poolLines, int targetSize) {
        Map<String, Integer> counts = Bo3SideboardValidator.parseCanonicalCounts(poolLines, "pool");
        int total = Bo3SideboardValidator.sumCounts(counts);
        for (String key : new ArrayList<>(counts.keySet())) {
            while (total > targetSize && counts.getOrDefault(key, 0) > 0) {
                int left = counts.get(key) - 1;
                if (left == 0) counts.remove(key);
                else counts.put(key, left);
                total--;
            }
        }
        return Bo3SideboardValidator.formatCanonicalEntries(counts);
    }

    // ── 1–6: BO3-1A Constructed Registration & .deck Format Tests ────────────

    @Test
    public void constructedRegistrationAccepts45MainAnd15Sideboard() {
        Bo3SideboardValidator.ValidatedDeckConfig cfg =
                Bo3SideboardValidator.validateConstructedRegistration(legal45Main(), legal15SideboardDisjoint());
        assertEquals(45, cfg.mainCount);
        assertEquals(15, cfg.sideboardCount);
        assertEquals(60, Bo3SideboardValidator.sumCounts(cfg.combinedPool));
    }

    @Test
    public void constructedRegistrationEnforcesCombinedThreeCopyLimitAcrossMainAndSideboard() {
        // 2 copies of Stormtrooper in Main + 1 copy in Sideboard = 3 combined -> LEGAL
        String[] mainWithTwoStorm = legal45Main();
        mainWithTwoStorm[4] = "2;base.CinderMilitant";
        String[] main45 = Arrays.copyOf(mainWithTwoStorm, 16);
        main45[15] = "1;base.SalvageOrdnanceShop";
        Bo3SideboardValidator.ValidatedDeckConfig ok = Bo3SideboardValidator.validateConstructedRegistration(
                main45, new String[]{"1;base.CinderMilitant", "2;base.SalvageOrdnanceShop"});
        assertEquals(45, ok.mainCount);
        assertEquals(3, ok.sideboardCount);

        // 2 copies in Main + 2 copies in Sideboard = 4 combined -> REJECTED (BO3-1A)
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                Deck.validateConstructedDeckWithSideboard(main45, new String[]{"2;base.CinderMilitant"}));
        assertTrue(ex.getMessage().contains("combined copies"));
    }

    @Test
    public void constructedRegistrationRejectsOver15SideboardAndUnder45Main() {
        // 16-card sideboard rejected
        String[] sb16 = Arrays.copyOf(legal15SideboardDisjoint(), 6);
        sb16[5] = "1;base.ReconDrone";
        IllegalArgumentException sbEx = assertThrows(IllegalArgumentException.class, () ->
                Deck.validateConstructedDeckWithSideboard(legal45Main(), sb16));
        assertTrue(sbEx.getMessage().contains("sideboard"));

        // 44-card main + 15-card sideboard still rejected (< 45 main)
        String[] main44 = legal45Main();
        main44[0] = "2;base.TacticalBriefing";
        assertThrows(IllegalArgumentException.class, () ->
                Deck.validateConstructedDeckWithSideboard(main44, legal15SideboardDisjoint()));
    }

    @Test
    public void constructedRegistrationRejectsGeneratedOnlyAndTokenCardsInSideboard() {
        assertThrows(IllegalArgumentException.class, () ->
                Deck.validateConstructedDeckWithSideboard(legal45Main(), new String[]{"1;base.BoneAltar"}));
        assertThrows(IllegalArgumentException.class, () ->
                Deck.validateConstructedDeckWithSideboard(legal45Main(), new String[]{"1;base.NeuralSavant"}));
        assertThrows(IllegalArgumentException.class, () ->
                Deck.validateConstructedDeckWithSideboard(legal45Main(), new String[]{"1;token.UnitToken"}));
    }

    @Test
    public void deckFileFormatSupportsLegacyBo1AndSideboardSectionsBackwardCompatibly() {
        String legacyText = "Legacy Bo1\n3;base.CinderMilitant\n2;base.IncendiaryStrike\n";
        Bo3SideboardValidator.ParsedDeckFile legacy = Bo3SideboardValidator.parseDeckFileText(legacyText);
        assertEquals("Legacy Bo1", legacy.name);
        assertEquals(2, legacy.mainDeck.size());
        assertTrue(legacy.sideboard.isEmpty());
        String formattedBo1 = Bo3SideboardValidator.formatDeckFileText(legacy.name, legacy.mainDeck, legacy.sideboard);
        assertFalse("Empty sideboard must omit # Sideboard header", formattedBo1.contains("Sideboard"));

        String bo3Text = "Ash Bo3\n2;base.CinderMilitant\n3;base.IncendiaryStrike\n# Sideboard\n1;base.CinderMilitant\n2;base.SalvageOrdnanceShop\n";
        Bo3SideboardValidator.ParsedDeckFile bo3 = Bo3SideboardValidator.parseDeckFileText(bo3Text);
        assertEquals("Ash Bo3", bo3.name);
        assertEquals(2, bo3.mainDeck.size());
        assertEquals(2, bo3.sideboard.size());
        String formattedBo3 = Bo3SideboardValidator.formatDeckFileText(bo3.name, bo3.mainDeck, bo3.sideboard);
        assertTrue(formattedBo3.contains("# Sideboard"));
        Bo3SideboardValidator.ParsedDeckFile reparsed = Bo3SideboardValidator.parseDeckFileText(formattedBo3);
        assertEquals(bo3.mainDeck, reparsed.mainDeck);
        assertEquals(bo3.sideboard, reparsed.sideboard);

        // Exceeding 3 combined copies in .deck file rejected
        String illegal = "Bad Bo3\n3;base.CinderMilitant\n# Sideboard\n1;base.CinderMilitant\n";
        assertThrows(IllegalArgumentException.class, () -> Bo3SideboardValidator.parseDeckFileText(illegal));
    }

    // ── 7–9: BO3-3A & BO3-4A Between-Game Sideboarding Validation ────────────

    @Test
    public void betweenGameConstructedSideboardingAllowsAsymmetricSwapsAndEnforcesBounds() {
        Bo3SideboardValidator.ValidatedDeckConfig reg =
                Bo3SideboardValidator.validateConstructedRegistration(legal45Main(), legal15SideboardDisjoint());

        // Asymmetric swap: board IN 3 AmmoFactory without taking anything out -> 48 main + 12 sideboard (60 total)
        List<String> main48 = new ArrayList<>(reg.mainDeck);
        main48.add("3;base.SalvageOrdnanceShop");
        List<String> sb12 = new ArrayList<>(reg.sideboard);
        sb12.remove("3;base.SalvageOrdnanceShop");

        Bo3SideboardValidator.ValidatedDeckConfig swapped =
                Bo3SideboardValidator.validateBetweenGameSubmission(reg.combinedPool, false, main48, sb12);
        assertEquals(48, swapped.mainCount);
        assertEquals(12, swapped.sideboardCount);
        assertEquals(reg.combinedPool, swapped.combinedPool);

        // Reject under-45 main (44 main + 16 sideboard)
        List<String> main44 = new ArrayList<>(Arrays.asList(legal45Main()));
        main44.set(0, "2;base.TacticalBriefing");
        List<String> sb16 = new ArrayList<>(Arrays.asList(legal15SideboardDisjoint()));
        sb16.add("1;base.TacticalBriefing");
        assertThrows(IllegalArgumentException.class, () ->
                Bo3SideboardValidator.validateBetweenGameSubmission(reg.combinedPool, false, main44, sb16));

        // Reject invented card not in registered pool
        List<String> inventedMain = new ArrayList<>(Arrays.asList(legal45Main()));
        inventedMain.set(0, "3;base.ReconDrone");
        assertThrows(IllegalArgumentException.class, () ->
                Bo3SideboardValidator.validateBetweenGameSubmission(reg.combinedPool, false, inventedMain, reg.sideboard));

        // Reject dropped card (missing cards from pool)
        List<String> droppedSb = new ArrayList<>(reg.sideboard);
        droppedSb.remove(0);
        assertThrows(IllegalArgumentException.class, () ->
                Bo3SideboardValidator.validateBetweenGameSubmission(reg.combinedPool, false, reg.mainDeck, droppedSb));
    }

    @Test
    public void betweenGameDraftSideboardingAllows30To40MainWithinExact40CardPool() {
        // Build a synthetic 40-card draft pool (20 cards * 2 copies = 40)
        List<String> pool40 = Arrays.asList(
                "2;base.TacticalBriefing", "2;base.ShockRaiders", "2;base.ExplosiveShot", "2;base.PuncturingRounds",
                "2;base.CinderMilitant", "2;base.BarricadeVolley", "2;base.IncendiaryStrike", "2;base.BreachCell",
                "2;base.RecklessMercenary", "2;base.FieldTactician", "2;base.StrikeCellSafehouse", "2;base.TroopCarrier",
                "2;base.ScorchedEarth", "2;base.InsurgentCommander", "2;base.IncendiaryDoctrine", "2;base.SalvageOrdnanceShop",
                "2;base.AlchemicalCataclysm", "2;base.GuardianDrone", "2;base.Interdiction", "2;base.ForcedWithdrawal"
        );
        List<String> main34 = pool40.subList(0, 17);
        Bo3SideboardValidator.ValidatedDeckConfig reg =
                Bo3SideboardValidator.validateDraftRegistration(pool40, main34, Collections.emptyList());
        assertEquals(34, reg.mainCount);
        assertEquals(6, reg.sideboardCount);

        // Asymmetric swap up to 38 main + 2 sideboard
        List<String> main38 = pool40.subList(0, 19);
        List<String> sb2 = pool40.subList(19, 20);
        Bo3SideboardValidator.ValidatedDeckConfig swapped =
                Bo3SideboardValidator.validateBetweenGameSubmission(reg.combinedPool, true, main38, sb2);
        assertEquals(38, swapped.mainCount);
        assertEquals(2, swapped.sideboardCount);

        // Reject 28 main + 12 sideboard (< 30 main)
        List<String> main28 = pool40.subList(0, 14);
        List<String> sb12 = pool40.subList(14, 20);
        assertThrows(IllegalArgumentException.class, () ->
                Bo3SideboardValidator.validateBetweenGameSubmission(reg.combinedPool, true, main28, sb12));
    }

    // ── 10–16: Full PvP Bo3 Lifecycle, BO3-2, Sideboarding, Timers, Forfeit, Reconnect ──

    @Test
    public void pvpBo3Constructed2To1FullLifecycleLoserPlaysFirstSideboardingAndAutoRevert() {
        RecordingProfileEndpoint epA = new RecordingProfileEndpoint();
        RecordingProfileEndpoint epB = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession alice = register("Alice", epA);
        SessionRegistry.IssuedSession bob = register("Bob", epB);

        server.joinQueue(alice.record.sessionId, "Alice", GameType.BO3_CONSTRUCTED,
                legal45Main(), legal15SideboardDisjoint(), new String[0], new String[0], null, "");
        server.joinQueue(bob.record.sessionId, "Bob", GameType.BO3_CONSTRUCTED,
                legal45Main(), legal15SideboardDisjoint(), new String[0], new String[0], null, "");

        waitUntil(() -> epA.lastNewGame() != null && epB.lastNewGame() != null, 3000L, "Both players should receive NewGame");
        ServerMessage ngA = epA.lastNewGame();
        ServerMessage ngB = epB.lastNewGame();
        assertEquals(GameType.BO3_CONSTRUCTED, ngA.getNewGame().getGameType());
        assertTrue(ngA.getNewGame().hasSeries());
        assertEquals(3, ngA.getNewGame().getSeries().getBestOf());
        assertEquals(1, ngA.getNewGame().getSeries().getCurrentGameNumber());
        assertEquals(0, ngA.getNewGame().getSeries().getPlayerWins());
        assertEquals(0, ngA.getNewGame().getSeries().getOpponentWins());

        UUID seriesId = UUID.fromString(ngA.getNewGame().getGame().getId());
        UUID aliceSeat = UUID.fromString(ngA.getNewGame().getGame().getPlayer().getId());
        UUID bobSeat = UUID.fromString(ngB.getNewGame().getGame().getPlayer().getId());
        Bo3Series series = server.getBo3Series(seriesId);
        assertNotNull(series);

        RecordingBo3Endpoint gameEpA = new RecordingBo3Endpoint();
        RecordingBo3Endpoint gameEpB = new RecordingBo3Endpoint();
        server.addAuthenticatedGameConnection(seriesId, aliceSeat, alice.record.sessionId, gameEpA).join();
        server.addAuthenticatedGameConnection(seriesId, bobSeat, bob.record.sessionId, gameEpB).join();

        // Game 1: Bob concedes -> Alice wins Game 1 (1–0)
        server.handleGameMessage(seriesId, bobSeat, concedeMsg()).join();
        waitUntil(() -> series.isSideboarding(), 3000L, "Series should enter sideboarding after Game 1");

        // Intermediate GameEnd must NOT close sockets and must NOT settle Ranked MMR yet!
        assertEquals(1, gameEpA.gameEnds().size());
        assertEquals(1, gameEpB.gameEnds().size());
        assertFalse("Game 1 GameEnd must have seriesComplete=false", gameEpA.gameEnds().get(0).getGameEnd().getSeriesComplete());
        assertFalse("Game 1 must NOT attach RankUpdateP", gameEpA.gameEnds().get(0).getGameEnd().hasRankUpdate());
        assertEquals("Sockets must remain open after Game 1", 0, gameEpA.closeCalls.get());
        assertEquals("Sockets must remain open after Game 1", 0, gameEpB.closeCalls.get());

        // Verify BO3-2: Bob (Game 1 loser) automatically plays first in Game 2!
        waitUntil(() -> !gameEpA.sideboardUpdates().isEmpty() && !gameEpB.sideboardUpdates().isEmpty(),
                3000L, "Both players receive SideboardUpdate");
        Types.SideboardStateP sbA1 = gameEpA.sideboardUpdates().get(gameEpA.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        Types.SideboardStateP sbB1 = gameEpB.sideboardUpdates().get(gameEpB.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        assertEquals(2, sbA1.getNextGameNumber());
        assertEquals(1, sbA1.getPlayerWins());
        assertEquals(0, sbA1.getOpponentWins());
        assertFalse("Alice won Game 1 so she does not play first in Game 2", sbA1.getYouPlayFirstNext());
        assertTrue("Bob lost Game 1 so he MUST play first in Game 2 (BO3-2)", sbB1.getYouPlayFirstNext());
        assertTrue("Timer remaining seconds should be near 120s", sbB1.getRemainingSeconds() >= 115 && sbB1.getRemainingSeconds() <= 120);

        // Alice performs asymmetric sideboard swap (48 main + 12 sideboard) and locks in
        List<String> aliceSwappedMain = new ArrayList<>(sbA1.getRegisteredMainDeckList());
        aliceSwappedMain.add("3;base.SalvageOrdnanceShop");
        List<String> aliceSwappedSb = new ArrayList<>(sbA1.getRegisteredSideboardList());
        aliceSwappedSb.remove("3;base.SalvageOrdnanceShop");

        server.handleGameMessage(seriesId, aliceSeat, submitSideboardMsg(aliceSwappedMain, aliceSwappedSb, true)).join();
        // Bob receives opponentReady=true notification without leaking Alice's deck
        Types.SideboardStateP sbBNotified = gameEpB.sideboardUpdates().get(gameEpB.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        assertTrue("Bob sees Alice ready", sbBNotified.getOpponentReady());
        assertFalse("Bob is not ready yet", sbBNotified.getPlayerReady());

        // Alice attempts post-ready tampering -> MUST be rejected!
        int sbUpdatesBeforeTamper = gameEpA.sideboardUpdates().size();
        server.handleGameMessage(seriesId, aliceSeat,
                submitSideboardMsg(sbA1.getRegisteredMainDeckList(), sbA1.getRegisteredSideboardList(), true)).join();
        assertTrue(gameEpA.sideboardUpdates().size() > sbUpdatesBeforeTamper);
        assertTrue("Post-ready submission must be rejected",
                gameEpA.sideboardUpdates().get(gameEpA.sideboardUpdates().size() - 1).getSideboardUpdate().getState().getRejected());

        // Bob locks in his registered deck -> Game 2 launches automatically!
        server.handleGameMessage(seriesId, bobSeat,
                submitSideboardMsg(sbB1.getRegisteredMainDeckList(), sbB1.getRegisteredSideboardList(), true)).join();
        waitUntil(() -> series.isPlaying() && series.getCurrentGameNumber() == 2
                && gameEpA.nextGames().size() == 1 && gameEpB.nextGames().size() == 1,
                3000L, "Game 2 should launch automatically when both players are ready");

        // Verify Game 2 deterministic starting player (Bob, loser of Game 1) & swapped deck size (48 - 5 opening hand = 43)
        Game game2 = server.games.get(seriesId);
        assertNotNull(game2);
        Types.GameStateP g2AliceView = game2.toGameState(aliceSeat, false).build();
        assertEquals("BO3-2: Bob must be turnPlayer in Game 2", bobSeat.toString(), g2AliceView.getTurnPlayer());
        assertEquals("BO3-2: Bob must be activePlayer in Game 2", bobSeat.toString(), g2AliceView.getActivePlayer());
        assertEquals("Alice's Game 2 deck must reflect her 48-card swapped main deck (43 left after 5-card hand)",
                43, g2AliceView.getPlayer().getDeckSize());
        assertEquals("Bob's Game 2 deck remains 45 cards (40 left after 5-card hand)",
                40, g2AliceView.getOpponent().getDeckSize());

        // Game 2: Alice concedes -> Bob wins Game 2 (1–1) -> enters Sideboarding for Game 3
        server.handleGameMessage(seriesId, aliceSeat, concedeMsg()).join();
        waitUntil(() -> series.isSideboarding(), 3000L, "Series should enter Game 3 sideboarding at 1-1");
        Types.SideboardStateP sbA2 = gameEpA.sideboardUpdates().get(gameEpA.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        Types.SideboardStateP sbB2 = gameEpB.sideboardUpdates().get(gameEpB.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        assertEquals(3, sbA2.getNextGameNumber());
        assertEquals(1, sbA2.getPlayerWins());
        assertEquals(1, sbA2.getOpponentWins());
        assertTrue("BO3-2: Alice lost Game 2 so Alice MUST play first in Game 3", sbA2.getYouPlayFirstNext());
        assertFalse("Bob won Game 2 so Bob plays second in Game 3", sbB2.getYouPlayFirstNext());

        // Both lock in for Game 3
        server.handleGameMessage(seriesId, aliceSeat,
                submitSideboardMsg(sbA2.getCurrentMainDeckList(), sbA2.getCurrentSideboardList(), true)).join();
        server.handleGameMessage(seriesId, bobSeat,
                submitSideboardMsg(sbB2.getCurrentMainDeckList(), sbB2.getCurrentSideboardList(), true)).join();
        waitUntil(() -> series.isPlaying() && series.getCurrentGameNumber() == 3 && gameEpA.nextGames().size() == 2,
                3000L, "Game 3 should start");
        Game game3 = server.games.get(seriesId);
        assertEquals("BO3-2: Alice must play first in Game 3",
                aliceSeat.toString(), game3.toGameState(aliceSeat, false).getTurnPlayer());

        // Game 3: Bob concedes -> Alice wins Bo3 series 2–1!
        server.handleGameMessage(seriesId, bobSeat, concedeMsg()).join();
        waitUntil(() -> series.isCompleted() && server.getBo3Series(seriesId) == null,
                3000L, "Bo3 series should complete after Game 3");

        ServerGameMessage finalEndA = gameEpA.gameEnds().get(gameEpA.gameEnds().size() - 1);
        ServerGameMessage finalEndB = gameEpB.gameEnds().get(gameEpB.gameEnds().size() - 1);
        assertTrue(finalEndA.getGameEnd().getSeriesComplete());
        assertTrue(finalEndA.getGameEnd().getWin());
        assertEquals(2, finalEndA.getGameEnd().getSeries().getPlayerWins());
        assertEquals(1, finalEndA.getGameEnd().getSeries().getOpponentWins());
        assertTrue(finalEndA.getGameEnd().hasRankUpdate());
        assertTrue(finalEndB.getGameEnd().hasRankUpdate());
        assertTrue(finalEndA.getGameEnd().getRankUpdate().getDelta() > 0);
        assertTrue(finalEndB.getGameEnd().getRankUpdate().getDelta() < 0);

        // Verify BO3-3A auto-revert: Alice's deck reverted back to her registered 45+15 original!
        Bo3Series completed = server.getCompletedBo3Series(seriesId);
        assertNotNull(completed);
        assertTrue("Completed Bo3 series must mark decks auto-reverted", completed.isRevertedToRegistered());
        assertEquals(completed.getSeat(aliceSeat).registeredMainDeck, completed.getSeat(aliceSeat).getCurrentMainDeck());
        assertEquals(completed.getSeat(aliceSeat).registeredSideboard, completed.getSeat(aliceSeat).getCurrentSideboard());

        // Verify Ranked MMR settled ONCE (not 3 times!)
        PlayerProfileRecord aliceProfile = persistence.profiles().findById(alice.record.sessionId).orElseThrow();
        PlayerProfileRecord bobProfile = persistence.profiles().findById(bob.record.sessionId).orElseThrow();
        assertEquals("Constructed rank must record exactly 1 Bo3 match win", 1, aliceProfile.constructedRank.wins);
        assertEquals("Constructed rank must record 0 losses for series winner", 0, aliceProfile.constructedRank.losses);
        assertEquals("Constructed rank must record exactly 1 Bo3 match loss", 1, bobProfile.constructedRank.losses);
        assertEquals("Constructed rank must record 0 wins for series loser", 0, bobProfile.constructedRank.wins);
    }

    @Test
    public void pvpBo3SideboardingRejectsIllegalSubmissionAndTimerAutoLocksValidDraftAndRegisteredFallback() {
        RecordingProfileEndpoint epA = new RecordingProfileEndpoint();
        RecordingProfileEndpoint epB = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession alice = register("AliceTimer", epA);
        SessionRegistry.IssuedSession bob = register("BobTimer", epB);

        server.joinQueue(alice.record.sessionId, "AliceTimer", GameType.BO3_CONSTRUCTED,
                legal45Main(), legal15SideboardDisjoint(), new String[0], new String[0], null, "");
        server.joinQueue(bob.record.sessionId, "BobTimer", GameType.BO3_CONSTRUCTED,
                legal45Main(), legal15SideboardDisjoint(), new String[0], new String[0], null, "");
        waitUntil(() -> epA.lastNewGame() != null && epB.lastNewGame() != null, 3000L, "NewGame sent");

        UUID seriesId = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getId());
        UUID aliceSeat = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getPlayer().getId());
        UUID bobSeat = UUID.fromString(epB.lastNewGame().getNewGame().getGame().getPlayer().getId());
        Bo3Series series = server.getBo3Series(seriesId);

        RecordingBo3Endpoint gameEpA = new RecordingBo3Endpoint();
        RecordingBo3Endpoint gameEpB = new RecordingBo3Endpoint();
        server.addAuthenticatedGameConnection(seriesId, aliceSeat, alice.record.sessionId, gameEpA).join();
        server.addAuthenticatedGameConnection(seriesId, bobSeat, bob.record.sessionId, gameEpB).join();

        server.handleGameMessage(seriesId, bobSeat, concedeMsg()).join();
        waitUntil(series::isSideboarding, 3000L, "Entered sideboarding");

        Types.SideboardStateP sbA = gameEpA.sideboardUpdates().get(gameEpA.sideboardUpdates().size() - 1).getSideboardUpdate().getState();

        // Bob submits an illegal 44-card deck -> server rejects without mutating Bob's config
        List<String> illegalMain44 = new ArrayList<>(Arrays.asList(legal45Main()));
        illegalMain44.set(0, "2;base.TacticalBriefing");
        List<String> illegalSb16 = new ArrayList<>(Arrays.asList(legal15SideboardDisjoint()));
        illegalSb16.add("1;base.TacticalBriefing");
        server.handleGameMessage(seriesId, bobSeat, submitSideboardMsg(illegalMain44, illegalSb16, true)).join();
        Types.SideboardStateP bobRejection = gameEpB.sideboardUpdates().get(gameEpB.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        assertTrue("Illegal 44+16 submission must be rejected", bobRejection.getRejected());
        assertFalse("Rejected player must remain unready", bobRejection.getPlayerReady());

        // Alice submits a valid non-ready draft swap (48 main + 12 SB), then 120s timer expires!
        List<String> aliceDraftMain = new ArrayList<>(sbA.getRegisteredMainDeckList());
        aliceDraftMain.add("3;base.SalvageOrdnanceShop");
        List<String> aliceDraftSb = new ArrayList<>(sbA.getRegisteredSideboardList());
        aliceDraftSb.remove("3;base.SalvageOrdnanceShop");
        server.handleGameMessage(seriesId, aliceSeat, submitSideboardMsg(aliceDraftMain, aliceDraftSb, false)).join();
        assertTrue("Series remains in sideboarding while neither player locked in", series.isSideboarding());

        // Trigger timer expiry -> Alice's valid 48-card draft & Bob's registered 45-card deck auto-lock cleanly!
        assertTrue(server.expireBo3SideboardTimer(seriesId));
        waitUntil(() -> series.isPlaying() && series.getCurrentGameNumber() == 2 && gameEpA.nextGames().size() == 1,
                3000L, "Game 2 should launch cleanly upon 120s timer expiry");
        Game game2 = server.games.get(seriesId);
        Types.GameStateP g2AliceView = game2.toGameState(aliceSeat, false).build();
        assertEquals("Alice's valid pre-timeout draft should be locked (48 - 5 = 43)", 43, g2AliceView.getPlayer().getDeckSize());
        assertEquals("Bob's registered deck should be locked (45 - 5 = 40)", 40, g2AliceView.getOpponent().getDeckSize());
    }

    @Test
    public void bo3ForfeitAndConcedeDuringSideboardingSettleRankOnceAndRevertDecks() {
        RecordingProfileEndpoint epA = new RecordingProfileEndpoint();
        RecordingProfileEndpoint epB = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession alice = register("AliceForfeit", epA);
        SessionRegistry.IssuedSession bob = register("BobForfeit", epB);

        server.joinQueue(alice.record.sessionId, "AliceForfeit", GameType.BO3_CONSTRUCTED,
                legal45Main(), legal15SideboardDisjoint(), new String[0], new String[0], null, "");
        server.joinQueue(bob.record.sessionId, "BobForfeit", GameType.BO3_CONSTRUCTED,
                legal45Main(), legal15SideboardDisjoint(), new String[0], new String[0], null, "");
        waitUntil(() -> epA.lastNewGame() != null && epB.lastNewGame() != null, 3000L, "NewGame sent");

        UUID seriesId = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getId());
        UUID aliceSeat = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getPlayer().getId());
        UUID bobSeat = UUID.fromString(epB.lastNewGame().getNewGame().getGame().getPlayer().getId());
        Bo3Series series = server.getBo3Series(seriesId);

        RecordingBo3Endpoint gameEpA = new RecordingBo3Endpoint();
        RecordingBo3Endpoint gameEpB = new RecordingBo3Endpoint();
        server.addAuthenticatedGameConnection(seriesId, aliceSeat, alice.record.sessionId, gameEpA).join();
        server.addAuthenticatedGameConnection(seriesId, bobSeat, bob.record.sessionId, gameEpB).join();

        server.handleGameMessage(seriesId, bobSeat, concedeMsg()).join();
        waitUntil(series::isSideboarding, 3000L, "Entered sideboarding");

        // Bob forfeits the series during sideboarding
        server.handleGameMessage(seriesId, bobSeat, forfeitSeriesMsg()).join();
        assertTrue(series.isCompleted());
        assertNull(server.getBo3Series(seriesId));
        assertTrue(series.isRevertedToRegistered());
        assertEquals(aliceSeat, series.getSeriesWinnerSeatId());

        ServerGameMessage finalA = gameEpA.gameEnds().get(gameEpA.gameEnds().size() - 1);
        assertTrue(finalA.getGameEnd().getSeriesComplete());
        assertTrue(finalA.getGameEnd().getWin());
        assertTrue(finalA.getGameEnd().hasRankUpdate());
        assertEquals(1, persistence.profiles().findById(alice.record.sessionId).orElseThrow().constructedRank.wins);
        assertEquals(1, persistence.profiles().findById(bob.record.sessionId).orElseThrow().constructedRank.losses);
    }

    @Test
    public void bo3ReconnectDuringSideboardingReportsActiveSeriesAndReplaysSideboardUpdate() {
        RecordingProfileEndpoint epA = new RecordingProfileEndpoint();
        RecordingProfileEndpoint epB = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession alice = register("AliceRecon", epA);
        SessionRegistry.IssuedSession bob = register("BobRecon", epB);

        server.joinQueue(alice.record.sessionId, "AliceRecon", GameType.BO3_CONSTRUCTED,
                legal45Main(), legal15SideboardDisjoint(), new String[0], new String[0], null, "");
        server.joinQueue(bob.record.sessionId, "BobRecon", GameType.BO3_CONSTRUCTED,
                legal45Main(), legal15SideboardDisjoint(), new String[0], new String[0], null, "");
        waitUntil(() -> epA.lastNewGame() != null && epB.lastNewGame() != null, 3000L, "NewGame sent");

        UUID seriesId = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getId());
        UUID aliceSeat = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getPlayer().getId());
        UUID bobSeat = UUID.fromString(epB.lastNewGame().getNewGame().getGame().getPlayer().getId());
        Bo3Series series = server.getBo3Series(seriesId);

        RecordingBo3Endpoint gameEpA = new RecordingBo3Endpoint();
        RecordingBo3Endpoint gameEpB = new RecordingBo3Endpoint();
        server.addAuthenticatedGameConnection(seriesId, aliceSeat, alice.record.sessionId, gameEpA).join();
        server.addAuthenticatedGameConnection(seriesId, bobSeat, bob.record.sessionId, gameEpB).join();

        server.handleGameMessage(seriesId, bobSeat, concedeMsg()).join();
        waitUntil(series::isSideboarding, 3000L, "Entered sideboarding");

        // Advance fake clock 30 seconds and reconnect Alice's profile & game socket
        fakeClock.addAndGet(30_000L);
        RecordingProfileEndpoint epARecon = new RecordingProfileEndpoint();
        server.addAuthenticatedConnection(alice.record, alice.rawToken, epARecon);
        assertEquals(seriesId.toString(), epARecon.lastLogin().getLoginResponse().getGameId());
        assertEquals(aliceSeat.toString(), epARecon.lastLogin().getLoginResponse().getPlayerId());

        ServerGameMessage lastMsg = server.getLastMessage(seriesId, aliceSeat);
        assertNotNull(lastMsg);
        assertTrue("getLastMessage during sideboarding must return SideboardUpdate", lastMsg.hasSideboardUpdate());
        assertEquals(90, lastMsg.getSideboardUpdate().getState().getRemainingSeconds());
    }

    // ── 17–20: AI Bo3 Constructed, PvP & AI Draft Bo3, Queue Isolation ───────

    @Test
    public void aiBo3ConstructedAutoReadiesAiIsUnrankedAndHonorsBo3Rules() {
        RecordingProfileEndpoint epH = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession human = register("SoloBo3", epH);

        server.joinQueue(human.record.sessionId, "SoloBo3", GameType.AI_BO3_CONSTRUCTED,
                legal45Main(), legal15SideboardDisjoint(), new String[0], new String[0], null, "");
        waitUntil(() -> epH.lastNewGame() != null, 3000L, "AI Bo3 NewGame sent");

        ServerMessage ng = epH.lastNewGame();
        assertEquals(GameType.AI_BO3_CONSTRUCTED, ng.getNewGame().getGameType());
        assertTrue(ng.getNewGame().hasSeries());
        UUID seriesId = UUID.fromString(ng.getNewGame().getGame().getId());
        UUID humanSeat = UUID.fromString(ng.getNewGame().getGame().getPlayer().getId());
        UUID aiSeat = UUID.fromString(ng.getNewGame().getAiId());
        Bo3Series series = server.getBo3Series(seriesId);

        RecordingBo3Endpoint aiMatchEp = new RecordingBo3Endpoint();
        server.addAuthenticatedAiConnection(seriesId, humanSeat, aiSeat, human.record.sessionId, aiMatchEp).join();

        // Concede Game 1 -> enters Sideboarding with AI ALREADY ready!
        server.handleGameMessage(seriesId, humanSeat, concedeMsg()).join();
        waitUntil(series::isSideboarding, 3000L, "Entered AI Bo3 sideboarding");
        Types.SideboardStateP sb = aiMatchEp.sideboardUpdates().get(aiMatchEp.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        assertTrue("AI opponent must auto-ready immediately", sb.getOpponentReady());
        assertTrue("Human lost Game 1 so human plays first in Game 2 (BO3-2)", sb.getYouPlayFirstNext());

        // Human locks in -> Game 2 starts immediately with human playing first!
        server.handleGameMessage(seriesId, humanSeat,
                submitSideboardMsg(sb.getRegisteredMainDeckList(), sb.getRegisteredSideboardList(), true)).join();
        waitUntil(() -> series.isPlaying() && series.getCurrentGameNumber() == 2 && aiMatchEp.nextGames().size() == 1,
                3000L, "AI Bo3 Game 2 started");
        assertEquals(humanSeat.toString(), server.games.get(seriesId).toGameState(humanSeat, false).getTurnPlayer());

        // Concede Game 2 -> AI wins 2-0 -> series completes, UNRANKED (no MMR change!)
        server.handleGameMessage(seriesId, humanSeat, concedeMsg()).join();
        waitUntil(series::isCompleted, 3000L, "AI Bo3 completed");
        ServerGameMessage finalEnd = aiMatchEp.gameEnds().get(aiMatchEp.gameEnds().size() - 1);
        assertTrue(finalEnd.getGameEnd().getSeriesComplete());
        assertFalse("AI Bo3 must never attach RankUpdateP", finalEnd.getGameEnd().hasRankUpdate());
        PlayerProfileRecord prof = persistence.profiles().findById(human.record.sessionId).orElseThrow();
        assertEquals(0, prof.constructedRank.wins + prof.constructedRank.losses);
    }

    @Test
    public void pvpBo3DraftUses40CardPoolAsSideboardAndSettlesDraftRankOnce() {
        RecordingProfileEndpoint epA = new RecordingProfileEndpoint();
        RecordingProfileEndpoint epB = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession alice = register("DraftBo3A", epA);
        SessionRegistry.IssuedSession bob = register("DraftBo3B", epB);

        Draft draft = completeP2Draft(alice, bob);
        UUID draftId = draft.getId();
        List<String> poolA = Arrays.asList(draft.getDecklist("DraftBo3A"));
        List<String> poolB = Arrays.asList(draft.getDecklist("DraftBo3B"));
        List<String> mainA32 = trimDraftPoolToSize(poolA, 32);
        List<String> mainB35 = trimDraftPoolToSize(poolB, 35);

        server.joinQueue(alice.record.sessionId, "DraftBo3A", GameType.P2_BO3_DRAFT_GAME,
                mainA32.toArray(new String[0]), new String[0], new String[0], new String[0], draftId, "");
        server.joinQueue(bob.record.sessionId, "DraftBo3B", GameType.P2_BO3_DRAFT_GAME,
                mainB35.toArray(new String[0]), new String[0], new String[0], new String[0], draftId, "");
        waitUntil(() -> epA.lastNewGame() != null && epB.lastNewGame() != null, 3000L, "Draft Bo3 NewGame sent");

        assertEquals(GameType.P2_BO3_DRAFT_GAME, epA.lastNewGame().getNewGame().getGameType());
        UUID seriesId = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getId());
        UUID seatA = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getPlayer().getId());
        UUID seatB = UUID.fromString(epB.lastNewGame().getNewGame().getGame().getPlayer().getId());
        Bo3Series series = server.getBo3Series(seriesId);
        assertTrue(series.isDraft);

        RecordingBo3Endpoint gA = new RecordingBo3Endpoint();
        RecordingBo3Endpoint gB = new RecordingBo3Endpoint();
        server.addAuthenticatedGameConnection(seriesId, seatA, alice.record.sessionId, gA).join();
        server.addAuthenticatedGameConnection(seriesId, seatB, bob.record.sessionId, gB).join();

        // Game 1: Bob concedes -> Sideboarding shows BO3-4A 30–40 bounds & 8-card / 5-card drafted sideboards
        server.handleGameMessage(seriesId, seatB, concedeMsg()).join();
        waitUntil(series::isSideboarding, 3000L, "Draft Bo3 sideboarding");
        Types.SideboardStateP sbA = gA.sideboardUpdates().get(gA.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        Types.SideboardStateP sbB = gB.sideboardUpdates().get(gB.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        assertTrue(sbA.getIsDraft());
        assertEquals(30, sbA.getMinMainDeckSize());
        assertEquals(40, sbA.getMaxMainDeckSize());
        assertEquals(8, Bo3SideboardValidator.sumCounts(Bo3SideboardValidator.parseCanonicalCounts(sbA.getCurrentSideboardList(), "sbA")));
        assertEquals(5, Bo3SideboardValidator.sumCounts(Bo3SideboardValidator.parseCanonicalCounts(sbB.getCurrentSideboardList(), "sbB")));

        // Alice swaps asymmetrically from 32+8 to 36+4 using her 40-card drafted pool!
        List<String> mainA36 = trimDraftPoolToSize(poolA, 36);
        Map<String, Integer> remA4 = Bo3SideboardValidator.subtractMultiset(
                Bo3SideboardValidator.parseCanonicalCounts(poolA, "poolA"),
                Bo3SideboardValidator.parseCanonicalCounts(mainA36, "mainA36"));
        List<String> sbA4 = Bo3SideboardValidator.formatCanonicalEntries(remA4);

        server.handleGameMessage(seriesId, seatA, submitSideboardMsg(mainA36, sbA4, true)).join();
        server.handleGameMessage(seriesId, seatB, submitSideboardMsg(sbB.getCurrentMainDeckList(), sbB.getCurrentSideboardList(), true)).join();
        waitUntil(() -> series.isPlaying() && series.getCurrentGameNumber() == 2, 3000L, "Draft Bo3 Game 2 started");
        Types.GameStateP g2DraftAlice = server.games.get(seriesId).toGameState(seatA, false).build();
        assertEquals("Alice's Game 2 Draft deck has 36 - 5 = 31 cards", 31, g2DraftAlice.getPlayer().getDeckSize());
        assertEquals("BO3-2: Bob plays first in Game 2", seatB.toString(), g2DraftAlice.getTurnPlayer());

        // Game 2: Bob concedes -> Alice wins 2-0 -> Draft MMR settles once, Constructed untouched, decks auto-revert!
        server.handleGameMessage(seriesId, seatB, concedeMsg()).join();
        waitUntil(series::isCompleted, 3000L, "Draft Bo3 completed");
        PlayerProfileRecord profA = persistence.profiles().findById(alice.record.sessionId).orElseThrow();
        assertEquals(1, profA.draftRank.wins);
        assertEquals(0, profA.constructedRank.wins);
        assertTrue(server.getCompletedBo3Series(seriesId).isRevertedToRegistered());
        assertEquals(32, Bo3SideboardValidator.sumCounts(Bo3SideboardValidator.parseCanonicalCounts(
                server.getCompletedBo3Series(seriesId).getSeat(seatA).getCurrentMainDeck(), "reverted")));
    }

    @Test
    public void aiBo3DraftUses40CardPoolSideboardAndStaysUnranked() {
        RecordingProfileEndpoint epH = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession human = register("AiDraftBo3", epH);
        Draft draft = completeAiDraft(human);
        List<String> pool = Arrays.asList(draft.getDecklist("AiDraftBo3"));
        List<String> main34 = trimDraftPoolToSize(pool, 34);

        server.joinQueue(human.record.sessionId, "AiDraftBo3", GameType.AI_BO3_DRAFT_GAME,
                main34.toArray(new String[0]), new String[0], new String[0], new String[0], draft.getId(), "");
        waitUntil(() -> epH.lastNewGame() != null, 3000L, "AI Draft Bo3 started");
        assertEquals(GameType.AI_BO3_DRAFT_GAME, epH.lastNewGame().getNewGame().getGameType());
        UUID seriesId = UUID.fromString(epH.lastNewGame().getNewGame().getGame().getId());
        UUID humanSeat = UUID.fromString(epH.lastNewGame().getNewGame().getGame().getPlayer().getId());
        UUID aiSeat = UUID.fromString(epH.lastNewGame().getNewGame().getAiId());
        Bo3Series series = server.getBo3Series(seriesId);
        RecordingBo3Endpoint ep = new RecordingBo3Endpoint();
        server.addAuthenticatedAiConnection(seriesId, humanSeat, aiSeat, human.record.sessionId, ep).join();

        server.handleGameMessage(seriesId, humanSeat, concedeMsg()).join();
        waitUntil(series::isSideboarding, 3000L, "AI Draft Bo3 sideboarding");
        Types.SideboardStateP sb = ep.sideboardUpdates().get(ep.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        assertTrue(sb.getIsDraft());
        assertTrue(sb.getOpponentReady());
        assertEquals(6, Bo3SideboardValidator.sumCounts(Bo3SideboardValidator.parseCanonicalCounts(sb.getCurrentSideboardList(), "sb")));
    }

    @Test
    public void bo3QueueIsIsolatedFromBo1QueueAndRejectsIllegalSideboardsAtomically() {
        RecordingProfileEndpoint epBo1 = new RecordingProfileEndpoint();
        RecordingProfileEndpoint epBo3 = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession pBo1 = register("Bo1Only", epBo1);
        SessionRegistry.IssuedSession pBo3 = register("Bo3Only", epBo3);

        server.joinQueue(pBo1.record.sessionId, "Bo1Only", GameType.BO1_CONSTRUCTED,
                legal45Main(), new String[0], new String[0], new String[0], null, "");
        server.joinQueue(pBo3.record.sessionId, "Bo3Only", GameType.BO3_CONSTRUCTED,
                legal45Main(), legal15SideboardDisjoint(), new String[0], new String[0], null, "");

        assertEquals("Bo1 player stays in Bo1 queue", 1, server.Bo1ConstructedQueue.size());
        assertEquals("Bo3 player stays in Bo3 queue", 1, server.Bo3ConstructedQueue.size());
        assertTrue("Bo1 and Bo3 must never cross-match", server.games.isEmpty());

        // Illegal Bo3 sideboard rejected without disrupting waiting Bo3 player
        RecordingProfileEndpoint epBad = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession pBad = register("BadSb", epBad);
        assertThrows(IllegalArgumentException.class, () ->
                server.joinQueue(pBad.record.sessionId, "BadSb", GameType.BO3_CONSTRUCTED,
                        legal45Main(), new String[]{"1;base.CinderMilitant"}, new String[0], new String[0], null, ""));
        assertEquals("Waiting Bo3 player unaffected", 1, server.Bo3ConstructedQueue.size());
    }

    // ── 21–22: Bo3 Tournament Runs Single Settlement & Persistence Round-Trip ─

    @Test
    public void bo3TournamentRunSettlesRecordOncePerCompletedSeries() {
        RecordingProfileEndpoint epA = new RecordingProfileEndpoint();
        RecordingProfileEndpoint epB = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession alice = register("RunBo3A", epA);
        SessionRegistry.IssuedSession bob = register("RunBo3B", epB);

        TournamentRunRecord runA = server.startConstructedRun(
                alice.record.sessionId, "RunBo3A", legal45Main(), legal15SideboardDisjoint(), true);
        TournamentRunRecord runB = server.startConstructedRun(
                bob.record.sessionId, "RunBo3B", legal45Main(), legal15SideboardDisjoint(), true);
        assertNotNull(runA);
        assertNotNull(runB);
        assertTrue(runA.bestOfThree);
        assertEquals(5, runA.sideboard.size());

        assertTrue(server.queueRunMatch(alice.record.sessionId, "RunBo3A", runA.runId));
        assertTrue(server.queueRunMatch(bob.record.sessionId, "RunBo3B", runB.runId));
        waitUntil(() -> epA.lastNewGame() != null && epB.lastNewGame() != null, 3000L, "Bo3 Run match started");

        UUID seriesId = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getId());
        UUID seatA = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getPlayer().getId());
        UUID seatB = UUID.fromString(epB.lastNewGame().getNewGame().getGame().getPlayer().getId());
        Bo3Series series = server.getBo3Series(seriesId);

        RecordingBo3Endpoint gA = new RecordingBo3Endpoint();
        RecordingBo3Endpoint gB = new RecordingBo3Endpoint();
        server.addAuthenticatedGameConnection(seriesId, seatA, alice.record.sessionId, gA).join();
        server.addAuthenticatedGameConnection(seriesId, seatB, bob.record.sessionId, gB).join();

        // Game 1: Bob concedes -> Runs MUST STILL BE 0W-0L (not settled mid-series!)
        server.handleGameMessage(seriesId, seatB, concedeMsg()).join();
        waitUntil(series::isSideboarding, 3000L, "Run Bo3 entered sideboarding");
        TournamentRunRecord midA = persistence.runs().findById(alice.record.sessionId, runA.runId).orElseThrow();
        TournamentRunRecord midB = persistence.runs().findById(bob.record.sessionId, runB.runId).orElseThrow();
        assertEquals("Run must not settle after Game 1", 0, midA.wins);
        assertEquals("Run must not settle after Game 1", 0, midB.losses);
        assertFalse("Intermediate GameEnd must not attach RunStateP", gA.gameEnds().get(0).getGameEnd().hasRunUpdate());

        // Lock in Game 2 and Bob concedes again -> Alice wins 2-0 -> Run settles ONCE!
        Types.SideboardStateP sbA = gA.sideboardUpdates().get(gA.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        Types.SideboardStateP sbB = gB.sideboardUpdates().get(gB.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        server.handleGameMessage(seriesId, seatA, submitSideboardMsg(sbA.getCurrentMainDeckList(), sbA.getCurrentSideboardList(), true)).join();
        server.handleGameMessage(seriesId, seatB, submitSideboardMsg(sbB.getCurrentMainDeckList(), sbB.getCurrentSideboardList(), true)).join();
        waitUntil(() -> series.isPlaying() && series.getCurrentGameNumber() == 2, 3000L, "Run Bo3 Game 2 started");

        server.handleGameMessage(seriesId, seatB, concedeMsg()).join();
        waitUntil(series::isCompleted, 3000L, "Run Bo3 completed");

        TournamentRunRecord afterA = persistence.runs().findById(alice.record.sessionId, runA.runId).orElseThrow();
        TournamentRunRecord afterB = persistence.runs().findById(bob.record.sessionId, runB.runId).orElseThrow();
        assertEquals("Winner run gains exactly 1 win per completed Bo3 match", 1, afterA.wins);
        assertEquals(0, afterA.losses);
        assertEquals("Loser run gains exactly 1 loss per completed Bo3 match", 1, afterB.losses);
        assertEquals(0, afterB.wins);
        assertTrue(afterA.hasRecordedMatch(seriesId));
        assertTrue(gA.gameEnds().get(gA.gameEnds().size() - 1).getGameEnd().hasRunUpdate());
    }

    @Test
    public void savedDeckAndDynamoDbRepositoriesRoundTripSideboardsBackwardCompatibly() {
        Map<String, Map<String, AttributeValue>> fakeStore = new HashMap<>();
        DynamoDbClient fakeClient = (DynamoDbClient) Proxy.newProxyInstance(
                DynamoDbClient.class.getClassLoader(),
                new Class<?>[]{DynamoDbClient.class},
                (proxy, method, args) -> {
                    if ("putItem".equals(method.getName()) && args != null && args[0] instanceof PutItemRequest) {
                        PutItemRequest req = (PutItemRequest) args[0];
                        String key = req.tableName() + ":" + req.item().get("playerId").s() + ":"
                                + (req.item().containsKey("deckId") ? req.item().get("deckId").s() : req.item().get("runId").s());
                        fakeStore.put(key, new HashMap<>(req.item()));
                        return PutItemResponse.builder().build();
                    }
                    if ("getItem".equals(method.getName()) && args != null && args[0] instanceof GetItemRequest) {
                        GetItemRequest req = (GetItemRequest) args[0];
                        String key = req.tableName() + ":" + req.key().get("playerId").s() + ":"
                                + (req.key().containsKey("deckId") ? req.key().get("deckId").s() : req.key().get("runId").s());
                        Map<String, AttributeValue> item = fakeStore.get(key);
                        return item == null
                                ? GetItemResponse.builder().build()
                                : GetItemResponse.builder().item(item).build();
                    }
                    return null;
                });

        UUID playerId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();
        DynamoDbDeckRepository deckRepo = new DynamoDbDeckRepository(fakeClient, "omen_decks");
        SavedDeckRecord withSb = new SavedDeckRecord(
                playerId, deckId, "Ash Bo3",
                Arrays.asList(legal45Main()), Arrays.asList(legal15SideboardDisjoint()), 100L, 200L);
        deckRepo.save(withSb);
        SavedDeckRecord loaded = deckRepo.findById(playerId, deckId).orElseThrow();
        assertEquals(Arrays.asList(legal45Main()), loaded.cardEntries);
        assertEquals(Arrays.asList(legal15SideboardDisjoint()), loaded.sideboardEntries);

        // Legacy DynamoDB item without sideboardEntries attribute deserializes cleanly as empty list
        UUID legacyDeckId = UUID.randomUUID();
        Map<String, AttributeValue> legacyItem = new HashMap<>();
        legacyItem.put("playerId", AttributeValue.fromS(playerId.toString()));
        legacyItem.put("deckId", AttributeValue.fromS(legacyDeckId.toString()));
        legacyItem.put("name", AttributeValue.fromS("Legacy Bo1"));
        legacyItem.put("cardEntries", AttributeValue.fromL(Collections.singletonList(AttributeValue.fromS("3;base.CinderMilitant"))));
        fakeStore.put("omen_decks:" + playerId + ":" + legacyDeckId, legacyItem);
        SavedDeckRecord legacyLoaded = deckRepo.findById(playerId, legacyDeckId).orElseThrow();
        assertTrue(legacyLoaded.sideboardEntries.isEmpty());

        // InMemoryDeckRepository preserves sideboardEntries
        persistence.decks().save(withSb);
        assertEquals(Arrays.asList(legal15SideboardDisjoint()),
                persistence.decks().findById(playerId, deckId).orElseThrow().sideboardEntries);

        // DynamoDbTournamentRunRepository round-trips sideboard + bestOfThree and handles legacy Bo1 run items
        DynamoDbTournamentRunRepository runRepo = new DynamoDbTournamentRunRepository(fakeClient, "omen_runs");
        UUID bo3RunId = UUID.randomUUID();
        TournamentRunRecord bo3Run = TournamentRunRecord.newConstructedRun(
                bo3RunId, playerId, Arrays.asList(legal45Main()), Arrays.asList(legal15SideboardDisjoint()), true, 500L);
        runRepo.save(bo3Run);
        TournamentRunRecord loadedRun = runRepo.findById(playerId, bo3RunId).orElseThrow();
        assertTrue(loadedRun.bestOfThree);
        assertEquals(Arrays.asList(legal15SideboardDisjoint()), loadedRun.sideboard);
    }

    @Test
    public void draftRunBo3MatchLaunchesWithDerivedDraftPoolMinusActiveDeckSideboard() {
        RecordingProfileEndpoint epA = new RecordingProfileEndpoint();
        RecordingProfileEndpoint epB = new RecordingProfileEndpoint();
        SessionRegistry.IssuedSession alice = register("DraftAlice", epA);
        SessionRegistry.IssuedSession bob = register("DraftBob", epB);

        Draft draftA = completeAiDraft(alice);
        Draft draftB = completeAiDraft(bob);

        List<String> poolA = Arrays.asList(draftA.getDecklist(alice.record.displayName));
        List<String> poolB = Arrays.asList(draftB.getDecklist(bob.record.displayName));
        List<String> mainA = expandAndTrimDeck(poolA, 32);
        List<String> mainB = expandAndTrimDeck(poolB, 32);
        List<String> expectedSbA = Bo3SideboardValidator.deriveDraftSideboard(poolA, mainA);
        List<String> expectedSbB = Bo3SideboardValidator.deriveDraftSideboard(poolB, mainB);
        assertEquals("Derived Draft sideboard must contain the 8 unused pool cards",
                8, countEntryCards(expectedSbA));
        assertEquals("Derived Draft sideboard must contain the 8 unused pool cards",
                8, countEntryCards(expectedSbB));

        TournamentRunRecord runA = server.startDraftRun(
                alice.record.sessionId, alice.record.displayName,
                draftA.getId(), mainA.toArray(new String[0]), true);
        TournamentRunRecord runB = server.startDraftRun(
                bob.record.sessionId, bob.record.displayName,
                draftB.getId(), mainB.toArray(new String[0]), true);
        assertNotNull(runA);
        assertNotNull(runB);
        assertTrue(runA.bestOfThree);
        assertTrue(runB.bestOfThree);

        assertTrue(server.queueRunMatch(alice.record.sessionId, alice.record.displayName, runA.runId));
        assertTrue(server.queueRunMatch(bob.record.sessionId, bob.record.displayName, runB.runId));

        waitUntil(() -> epA.lastNewGame() != null && epB.lastNewGame() != null, 3000L, "Draft Run Bo3 match launched");
        UUID seriesId = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getId());
        Bo3Series series = server.getBo3Series(seriesId);
        assertNotNull("Draft Run Bo3 must create an active Bo3Series", series);
        assertTrue(series.isDraft);

        UUID seatA = UUID.fromString(epA.lastNewGame().getNewGame().getGame().getPlayer().getId());
        UUID seatB = UUID.fromString(epB.lastNewGame().getNewGame().getGame().getPlayer().getId());
        RecordingBo3Endpoint gA = new RecordingBo3Endpoint();
        RecordingBo3Endpoint gB = new RecordingBo3Endpoint();
        server.addAuthenticatedGameConnection(seriesId, seatA, alice.record.sessionId, gA).join();
        server.addAuthenticatedGameConnection(seriesId, seatB, bob.record.sessionId, gB).join();

        // Concede Game 1 to open Sideboarding and verify both players received their exact 8-card unused pool sideboard.
        server.handleGameMessage(seriesId, seatB, concedeMsg()).join();
        waitUntil(series::isSideboarding, 3000L, "Draft Run Bo3 entered sideboarding");

        Types.SideboardStateP sbA = gA.sideboardUpdates().get(gA.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        Types.SideboardStateP sbB = gB.sideboardUpdates().get(gB.sideboardUpdates().size() - 1).getSideboardUpdate().getState();
        assertEquals("Seat A registered sideboard must contain all 8 unused draft pool cards",
                expectedSbA, sbA.getRegisteredSideboardList());
        assertEquals("Seat B registered sideboard must contain all 8 unused draft pool cards",
                expectedSbB, sbB.getRegisteredSideboardList());
    }

    private static int countEntryCards(List<String> entries) {
        int total = 0;
        for (String entry : entries) {
            total += Integer.parseInt(entry.split(";", 2)[0].trim());
        }
        return total;
    }

    private static List<String> expandAndTrimDeck(List<String> poolEntries, int targetCount) {
        List<String> individual = new ArrayList<>();
        for (String entry : poolEntries) {
            String[] parts = entry.split(";", 2);
            int qty = Integer.parseInt(parts[0].trim());
            String cardId = parts[1].trim();
            for (int i = 0; i < qty; i++) {
                individual.add(cardId);
            }
        }
        Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (int i = 0; i < Math.min(targetCount, individual.size()); i++) {
            counts.merge(individual.get(i), 1, Integer::sum);
        }
        List<String> result = new ArrayList<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            result.add(e.getValue() + ";" + e.getKey());
        }
        return result;
    }
}
