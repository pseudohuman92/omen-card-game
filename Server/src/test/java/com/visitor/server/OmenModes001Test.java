package com.visitor.server;

import com.visitor.card.Card;
import com.visitor.game.AiDeckCatalog;
import com.visitor.game.AiSideboarder;
import com.visitor.game.AiStrategy;
import com.visitor.game.Bo3SideboardValidator;
import com.visitor.game.CardFormatRules;
import com.visitor.game.Deck;
import com.visitor.game.Draft;
import com.visitor.game.DraftAi;
import com.visitor.game.SealedPoolGenerator;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.HelperFunctions;
import com.visitor.persistence.TournamentRunRecord;
import com.visitor.protocol.ServerMessages;
import com.visitor.protocol.Types;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.*;

/**
 * Consolidated regression suite for {@code OMEN-MODES-001}:
 * 1. Runtime Format Selection ({@code EXPANDED_ALL} default vs {@code SET1_STANDARD} toggle)
 * 2. 6-Pack Sealed Mode (6x10 seeded collation, 30-40 deck + 20-30 sideboard, Sealed Run)
 * 3. Universal {@code CancelQueue} across Bo1, Bo3, Draft, and Sealed
 * 4. Upgraded AI (3 tiers, 15 canonical decks, Set 2 keyword/hybrid scoring, real Bo3 sideboarding, AI Gauntlet)
 */
public class OmenModes001Test {

    // ── 1. Runtime Format Selection ──────────────────────────────────────────

    @Test
    public void cardFormatRulesDefaultsToExpandedAndSupportsSet1StandardToggle() {
        assertEquals(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                CardFormatRules.normalize(Types.CardFormat.CARD_FORMAT_UNSPECIFIED));
        assertEquals(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, CardFormatRules.normalize(null));
        assertEquals(Types.CardFormat.CARD_FORMAT_SET1_STANDARD,
                CardFormatRules.normalize(Types.CardFormat.CARD_FORMAT_SET1_STANDARD));

        assertEquals(List.of("base", "set2"),
                CardFormatRules.legalSetsFor(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL));
        assertEquals(List.of("base"),
                CardFormatRules.legalSetsFor(Types.CardFormat.CARD_FORMAT_SET1_STANDARD));
        assertTrue(CardFormatRules.isSet2Allowed(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL));
        assertFalse(CardFormatRules.isSet2Allowed(Types.CardFormat.CARD_FORMAT_SET1_STANDARD));
    }

    @Test
    public void constructedValidationEnforcesRuntimeCardFormatServerSide() {
        AiDeckCatalog.ArchetypeDeck monoRed = AiDeckCatalog.allDecks().get(0);
        AiDeckCatalog.ArchetypeDeck hybridRY = AiDeckCatalog.allDecks().get(5);

        // Mono Set 1 deck is valid in both formats
        Deck.validateConstructedDecklist(monoRed.mainDeckArray(), Types.CardFormat.CARD_FORMAT_SET1_STANDARD);
        Deck.validateConstructedDecklist(monoRed.mainDeckArray(), Types.CardFormat.CARD_FORMAT_EXPANDED_ALL);

        // Set 2 hybrid deck is valid in EXPANDED_ALL (and default)
        Deck.validateConstructedDecklist(hybridRY.mainDeckArray());
        Deck.validateConstructedDecklist(hybridRY.mainDeckArray(), Types.CardFormat.CARD_FORMAT_EXPANDED_ALL);

        // Set 2 hybrid deck is rejected in SET1_STANDARD
        try {
            Deck.validateConstructedDecklist(hybridRY.mainDeckArray(), Types.CardFormat.CARD_FORMAT_SET1_STANDARD);
            fail("Expected Set 2 deck to be rejected under CARD_FORMAT_SET1_STANDARD");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().toLowerCase().contains("set")
                    || expected.getMessage().toLowerCase().contains("legal")
                    || expected.getMessage().toLowerCase().contains("set2"));
        }
    }

    @Test
    public void matchmakingSegregatesExpandedAndSet1StandardQueues() {
        Arraylist<QueuePlayer> backing = new Arraylist<>();
        RankedMatchmakingQueue q = new RankedMatchmakingQueue(backing, () -> 1_000_000L);
        String[] deck = AiDeckCatalog.allDecks().get(0).mainDeckArray();

        QueuePlayer exp = new QueuePlayer("ExpPlayer", deck, new String[0], UUID.randomUUID(), 1200,
                1_000_000L, Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, null);
        QueuePlayer std = new QueuePlayer("StdPlayer", deck, new String[0], UUID.randomUUID(), 1200,
                1_000_000L, Types.CardFormat.CARD_FORMAT_SET1_STANDARD, null);

        assertNull(q.enqueueAndTryMatch(exp));
        assertNull("Different CardFormats must never pair", q.enqueueAndTryMatch(std));
        assertEquals(2, backing.size());

        QueuePlayer std2 = new QueuePlayer("StdPlayer2", deck, new String[0], UUID.randomUUID(), 1200,
                1_000_000L, Types.CardFormat.CARD_FORMAT_SET1_STANDARD, null);
        RankedMatchmakingQueue.MatchedPair matched = q.enqueueAndTryMatch(std2);
        assertNotNull("Same CardFormat players should pair", matched);
        assertEquals("StdPlayer", matched.first.username);
        assertEquals("StdPlayer2", matched.second.username);
    }

    @Test
    public void draftRespectsRuntimeCardFormat() {
        Draft stdDraft = new Draft("P1", "AI", true, Types.CardFormat.CARD_FORMAT_SET1_STANDARD, 42L);
        assertEquals(Types.CardFormat.CARD_FORMAT_SET1_STANDARD, stdDraft.getCardFormat());
        assertTrue(stdDraft.getDraftPool().stream().noneMatch(id -> id.startsWith("set2.")));
        assertEquals(Types.CardFormat.CARD_FORMAT_SET1_STANDARD,
                stdDraft.toDraftState("P1", false).getCardFormat());
        stdDraft.close();

        Draft expDraft = new Draft("P1", "AI", true, Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, 42L);
        assertEquals(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, expDraft.getCardFormat());
        assertTrue(expDraft.getDraftPool().stream().anyMatch(id -> id.startsWith("set2.")));
        expDraft.close();
    }

    // ── 2. 6-Pack Sealed Mode ────────────────────────────────────────────────

    @Test
    public void sealedPoolGeneratorProducesDeterministic6x10CollatedPool() {
        SealedPoolGenerator.GeneratedPool p1 = SealedPoolGenerator.generate(
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, 123456789L);
        SealedPoolGenerator.GeneratedPool p2 = SealedPoolGenerator.generate(
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, 123456789L);

        assertEquals(6, p1.packs.size());
        assertEquals(60, p1.totalCards);
        assertEquals(p1.canonicalEntries, p2.canonicalEntries);

        Game dummy = new Game();
        UUID owner = UUID.randomUUID();
        for (List<String> pack : p1.packs) {
            assertEquals("Each pack must have 10 cards", 10, pack.size());
            Set<Types.Knowledge> colorsSeen = new HashSet<>();
            boolean hasTome = false;
            for (String cardId : pack) {
                Card c = HelperFunctions.createCard(dummy, owner, cardId);
                assertNotNull(c);
                if (c.types.contains(Card.CardType.Tome)) hasTome = true;
                for (var e : c.knowledge.entrySet()) {
                    if (e.getKey() != Types.Knowledge.NONE && e.getValue() != null && e.getValue() > 0) {
                        colorsSeen.add(e.getKey());
                    }
                }
            }
            assertEquals("Each Sealed pack must guarantee all 5 Knowledge colors", 5, colorsSeen.size());
            assertTrue("Each Sealed pack must guarantee at least 1 Tome", hasTome);
        }

        // SET1_STANDARD sealed pool contains zero set2 cards
        SealedPoolGenerator.GeneratedPool stdPool = SealedPoolGenerator.generate(
                Types.CardFormat.CARD_FORMAT_SET1_STANDARD, 99L);
        assertEquals(60, stdPool.totalCards);
        assertTrue(stdPool.canonicalEntries.stream().noneMatch(e -> e.contains("set2.")));
    }

    @Test
    public void sealedValidationAndBetweenGameSideboardingEnforcePoolConservation() {
        SealedPoolGenerator.GeneratedPool gen = SealedPoolGenerator.generate(
                Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, 777L);
        String[] aiMain = DraftAi.buildSealedDeck(gen.canonicalEntries);
        Bo3SideboardValidator.ValidatedDeckConfig cfg = Bo3SideboardValidator.validateSealedRegistration(
                gen.canonicalEntries, Arrays.asList(aiMain), Collections.emptyList());

        assertTrue(cfg.mainCount >= 30 && cfg.mainCount <= 40);
        assertEquals(60, cfg.mainCount + cfg.sideboardCount);

        // Between-game swap preserving exact 60-card multiset succeeds
        Bo3SideboardValidator.ValidatedDeckConfig next = Bo3SideboardValidator.validateBetweenGameSubmission(
                cfg.combinedPool, true, cfg.mainDeck, cfg.sideboard);
        assertEquals(60, next.mainCount + next.sideboardCount);
    }

    @Test
    public void sealedRunLifecycleAndBetweenMatchDeckEditWorkEndToEnd() {
        GameServer server = new GameServer();
        try {
            UUID sessionId = UUID.randomUUID();
            GameServer.SealedPoolRecord pool = server.openSealedPool(
                    sessionId, "SealedTester", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL);
            assertNotNull(pool);
            assertEquals(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, pool.cardFormat);

            String[] initialMain = DraftAi.buildSealedDeck(pool.poolCards);
            TournamentRunRecord run = server.startSealedRun(
                    sessionId, "SealedTester", pool.poolId, initialMain, true,
                    Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, Types.AiDifficulty.AI_DIFFICULTY_TACTICAL, true);
            assertNotNull(run);
            assertEquals(TournamentRunRecord.Status.ACTIVE, run.status);

            // Editing active deck from the 60-card pool between matches succeeds
            TournamentRunRecord edited = server.updateDraftRunDeck(sessionId, "SealedTester", run.runId, initialMain);
            assertNotNull(edited);
        } finally {
            server.shutdown();
        }
    }

    // ── 3. Universal CancelQueue ─────────────────────────────────────────────

    @Test
    public void universalCancelQueueRemovesPlayerFromAllQueuesWithoutDroppingSession() {
        GameServer server = new GameServer();
        try {
            String[] monoDeck = AiDeckCatalog.allDecks().get(0).mainDeckArray();
            String[] monoSb = AiDeckCatalog.allDecks().get(0).sideboardArray();
            UUID s1 = UUID.randomUUID();

            // BO1_CONSTRUCTED
            server.joinQueue(s1, "Alice", Types.GameType.BO1_CONSTRUCTED, monoDeck, new String[0],
                    new String[0], new String[0], null, "", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                    Types.AiDifficulty.AI_DIFFICULTY_STANDARD, null);
            assertEquals(1, server.getBo1ConstructedQueueDepth());
            ServerMessages.CancelQueueResponse r1 = server.cancelQueue(s1, "Alice", Types.GameType.BO1_CONSTRUCTED);
            assertTrue(r1.getCancelled());
            assertEquals(0, server.getBo1ConstructedQueueDepth());

            // BO3_CONSTRUCTED
            server.joinQueue(s1, "Alice", Types.GameType.BO3_CONSTRUCTED, monoDeck, monoSb,
                    new String[0], new String[0], null, "", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                    Types.AiDifficulty.AI_DIFFICULTY_STANDARD, null);
            assertEquals(1, server.getBo3ConstructedQueueDepth());
            ServerMessages.CancelQueueResponse r2 = server.cancelQueue(s1, "Alice", Types.GameType.BO3_CONSTRUCTED);
            assertTrue(r2.getCancelled());
            assertEquals(0, server.getBo3ConstructedQueueDepth());

            // P2_DRAFT
            server.joinQueue(s1, "Alice", Types.GameType.P2_DRAFT, new String[0], new String[0],
                    new String[0], new String[0], null, "", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                    Types.AiDifficulty.AI_DIFFICULTY_STANDARD, null);
            assertEquals(1, server.getP2DraftQueueDepth());
            ServerMessages.CancelQueueResponse r3 = server.cancelQueue(s1, "Alice", Types.GameType.NOGAME);
            assertTrue(r3.getCancelled());
            assertEquals(0, server.getP2DraftQueueDepth());

            // SEALED_BO1
            GameServer.SealedPoolRecord pool = server.openSealedPool(s1, "Alice", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL);
            String[] sealedMain = DraftAi.buildSealedDeck(pool.poolCards);
            server.joinQueue(s1, "Alice", Types.GameType.SEALED_BO1, sealedMain, new String[0],
                    new String[0], new String[0], null, "", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                    Types.AiDifficulty.AI_DIFFICULTY_STANDARD, pool.poolId);
            assertEquals(1, server.SealedBo1Queue.size());
            ServerMessages.CancelQueueResponse r4 = server.cancelQueue(s1, "Alice", Types.GameType.SEALED_BO1);
            assertTrue(r4.getCancelled());
            assertEquals(0, server.SealedBo1Queue.size());
        } finally {
            server.shutdown();
        }
    }

    // ── 4. Upgraded AI, 15 Archetypes, Bo3 Sideboarding & Gauntlet ──────────

    @Test
    public void all15AiArchetypeDecksAreCanonicalAndLegal() {
        List<AiDeckCatalog.ArchetypeDeck> all = AiDeckCatalog.allDecks();
        assertEquals("Must provide 15 mono + Set 2 hybrid AI archetype decks", 15, all.size());
        assertEquals("SET1_STANDARD must expose the 5 mono-faction decks",
                5, AiDeckCatalog.decksForFormat(Types.CardFormat.CARD_FORMAT_SET1_STANDARD).size());
        assertEquals("EXPANDED_ALL must expose all 15 decks",
                15, AiDeckCatalog.decksForFormat(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL).size());

        for (AiDeckCatalog.ArchetypeDeck deck : all) {
            Bo3SideboardValidator.ValidatedDeckConfig cfg = Bo3SideboardValidator.validateConstructedRegistration(
                    deck.mainDeckArray(), deck.sideboardArray(), deck.minimumFormat);
            assertEquals("Deck " + deck.id + " main deck should be 45 cards", 45, cfg.mainCount);
            assertEquals("Deck " + deck.id + " sideboard should be 15 cards", 15, cfg.sideboardCount);
        }
    }

    @Test
    public void aiDifficultyTiersAndNewKeywordValuationWork() {
        assertEquals(AiStrategy.StrategyProfile.BASELINE,
                CardFormatRules.toStrategyProfile(Types.AiDifficulty.AI_DIFFICULTY_NOVICE));
        assertEquals(AiStrategy.StrategyProfile.IMPROVED,
                CardFormatRules.toStrategyProfile(Types.AiDifficulty.AI_DIFFICULTY_STANDARD));
        assertEquals(AiStrategy.StrategyProfile.TACTICAL,
                CardFormatRules.toStrategyProfile(Types.AiDifficulty.AI_DIFFICULTY_TACTICAL));

        double baseScore = AiStrategy.effectScore("Plain text.");
        assertTrue(AiStrategy.effectScore("Shrapnel 2: deals damage.") > baseScore);
        assertTrue(AiStrategy.effectScore("Apply Lien to target opponent.") > baseScore);
        assertTrue(AiStrategy.effectScore("Lockdown target enemy unit.") > baseScore);
        assertTrue(AiStrategy.effectScore("Displace target unit.") > baseScore);
    }

    @Test
    public void bo3SeriesDoesNotAutoReadyAiAndAiSideboarderPerformsLegalSwaps() {
        AiDeckCatalog.ArchetypeDeck ash = AiDeckCatalog.allDecks().get(0);
        Bo3SideboardValidator.ValidatedDeckConfig cfg = Bo3SideboardValidator.validateConstructedRegistration(
                ash.mainDeckArray(), ash.sideboardArray(), Types.CardFormat.CARD_FORMAT_EXPANDED_ALL);

        UUID seriesId = UUID.randomUUID();
        UUID aiSeat = UUID.randomUUID();
        UUID humanSeat = UUID.randomUUID();
        Bo3Series series = new Bo3Series(
                seriesId, Types.GameType.AI_BO3_CONSTRUCTED, false,
                new Bo3Series.SeatState(aiSeat, null, "AI", true, null, cfg),
                new Bo3Series.SeatState(humanSeat, UUID.randomUUID(), "Human", false, null, cfg),
                120_000L);

        assertFalse(series.recordGameOutcome(humanSeat));
        assertEquals(Types.SeriesPhase.SERIES_PHASE_SIDEBOARDING, series.getPhase());
        assertFalse("AI seat must NOT be auto-readied before real sideboarding", series.seat1.isReady());

        // Build an aggro opponent snapshot to trigger real sideboarding
        Types.GameStateP aggroSnap = Types.GameStateP.newBuilder()
                .setOpponent(Types.Player.newBuilder()
                        .addPlay(Types.CardP.newBuilder().addTypes("Unit")
                                .setPlayable(Types.PlayableP.newBuilder().setCost("1"))
                                .setDamagable(Types.DamagableP.newBuilder()
                                        .setCombat(Types.Combat.newBuilder().setAttack(2).setHealth(1))))
                        .addPlay(Types.CardP.newBuilder().addTypes("Unit")
                                .setPlayable(Types.PlayableP.newBuilder().setCost("2"))
                                .setDamagable(Types.DamagableP.newBuilder()
                                        .setCombat(Types.Combat.newBuilder().setAttack(3).setHealth(2)))))
                .build();

        AiSideboarder.SideboardPlan plan = AiSideboarder.chooseSideboard(
                cfg.mainDeck, cfg.sideboard, aggroSnap, false);
        Bo3Series.SubmissionResult res = series.submitSideboard(aiSeat, plan.mainDeck, plan.sideboard, true);
        assertTrue("AI sideboard submission must pass strict Bo3 validation: " + res.errorMessage, res.accepted);
        assertTrue(series.seat1.isReady());
    }

    @Test
    public void aiGauntletRunStartsImmediateAiMatchWithoutPvpQueueWait() {
        GameServer server = new GameServer();
        try {
            UUID sessionId = UUID.randomUUID();
            AiDeckCatalog.ArchetypeDeck deck = AiDeckCatalog.allDecks().get(5);
            TournamentRunRecord run = server.startConstructedRun(
                    sessionId, "GauntletHero", deck.mainDeckArray(), deck.sideboardArray(), false,
                    Types.CardFormat.CARD_FORMAT_EXPANDED_ALL, Types.AiDifficulty.AI_DIFFICULTY_TACTICAL, true);
            assertNotNull(run);

            boolean started = server.queueRunMatch(sessionId, "GauntletHero", run.runId);
            assertTrue("AI Gauntlet run must start match immediately", started);
            assertEquals("Gauntlet match should be active immediately", 1, server.games.size());
            assertEquals("Gauntlet must not sit in PvP run queue", 0, server.getRunQueueTotalDepth());
        } finally {
            server.shutdown();
        }
    }
}
