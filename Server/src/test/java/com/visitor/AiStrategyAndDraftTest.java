package com.visitor;

import com.visitor.ai.AiMatchSimulator;
import com.visitor.ai.AiStrategyBenchmark;
import com.visitor.ai.MatchSimulationResult;
import com.visitor.ai.SimulationConfig;
import com.visitor.ai.SimulationDeck;
import com.visitor.card.Card;
import com.visitor.game.AiStrategy;
import com.visitor.game.Draft;
import com.visitor.game.DraftAi;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.Types;
import com.visitor.sets.base.ArtofWar;
import com.visitor.sets.set2.CrimsonWarmonger;
import com.visitor.sets.base.ExplosiveShot;
import com.visitor.sets.base.BreachCell;
import com.visitor.sets.base.NeuralAnalyst;
import com.visitor.sets.base.PatientZero;
import com.visitor.sets.base.CinderMilitant;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.*;

/**
 * Consolidated fast regression suite for OMEN-AI-002 covering:
 * - Server-authoritative legality & zero-stall invariants
 * - Hidden-information boundary enforcement (viewer-visible snapshot only)
 * - Deterministic identical-seed reproducibility
 * - Tactical unit tests (lethal alpha-strike, anti-lethal block, Shield vs Deadly,
 *   Trample, Evasive, Retaliate, smart Study & Tome Knowledge, lethal burn,
 *   no-self-harm targeting, Killer evaluation, Trample damage split)
 * - Draft AI faction commitment, removal/curve valuation, and 30-card deck construction
 * - Paired-seed IMPROVED vs BASELINE benchmark sanity check
 */
public class AiStrategyAndDraftTest {

    private static final UUID SELF_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OPP_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    // =========================================================================
    // Tactical Combat & Mechanics Unit Tests
    // =========================================================================

    @Test
    public void tacticalLethalAlphaStrikeOvercomesSingleBlocker() {
        Types.CardP a1 = unit("10000000-0000-0000-0000-000000000001", "Attacker 1", SELF_ID, 3, 3, 0, true, false);
        Types.CardP a2 = unit("10000000-0000-0000-0000-000000000002", "Attacker 2", SELF_ID, 3, 3, 0, true, false);
        Types.CardP a3 = unit("10000000-0000-0000-0000-000000000003", "Attacker 3", SELF_ID, 3, 3, 0, true, false);
        Types.CardP blocker = unit("20000000-0000-0000-0000-000000000001", "Big Wall", OPP_ID, 4, 4, 0, false, false);

        Types.GameStateP state = baseState(Types.Phase.ATTACK, 20, 6)
                .setPlayer(playerBuilder(SELF_ID, 20).addPlay(a1).addPlay(a2).addPlay(a3))
                .setOpponent(playerBuilder(OPP_ID, 6).addPlay(blocker))
                .build();

        ClientGameMessages.ClientGameMessage reply = AiStrategy.respond(wrapState(state), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertTrue(reply.hasSelectAttackers());
        assertEquals("Alpha strike should send all 3 attackers for guaranteed 6 lethal damage",
                3, reply.getSelectAttackers().getAttackersCount());
    }

    @Test
    public void tacticalAntiLethalBlockingSavesLife() {
        String atk1Id = "20000000-0000-0000-0000-000000000011";
        String atk2Id = "20000000-0000-0000-0000-000000000012";
        Types.CardP atk1 = unit(atk1Id, "Heavy 1", OPP_ID, 4, 4, 0, false, false);
        Types.CardP atk2 = unit(atk2Id, "Heavy 2", OPP_ID, 4, 4, 0, false, false);
        Types.CardP chump = unitWithBlockTargets("10000000-0000-0000-0000-000000000011",
                "Small Chump", SELF_ID, 1, 1, 0, Arrays.asList(atk1Id, atk2Id));

        Types.GameStateP state = baseState(Types.Phase.BLOCK, 6, 20)
                .addAttackers(atk1Id)
                .addAttackers(atk2Id)
                .setPlayer(playerBuilder(SELF_ID, 6).addPlay(chump))
                .setOpponent(playerBuilder(OPP_ID, 20).addPlay(atk1).addPlay(atk2))
                .build();

        ClientGameMessages.ClientGameMessage reply = AiStrategy.respond(wrapState(state), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertTrue(reply.hasSelectBlockers());
        assertEquals("Must chump-block one 4/4 at 6 life to survive 8 incoming damage",
                1, reply.getSelectBlockers().getBlockersCount());
    }

    @Test
    public void tacticalShieldNegatesDeadlyUntilPenetrated() {
        Types.CardP deadly2 = unitWithKeywords("20000000-0000-0000-0000-000000000021",
                "Deadly 2/2", OPP_ID, 2, 2, 0, true, false, Collections.singletonList("Deadly"));
        Types.CardP deadly3 = unitWithKeywords("20000000-0000-0000-0000-000000000022",
                "Deadly 3/2", OPP_ID, 3, 2, 0, true, false, Collections.singletonList("Deadly"));
        Types.CardP shielded = unit("10000000-0000-0000-0000-000000000021",
                "Shielded 3/3", SELF_ID, 3, 3, 2, true, false);

        // Shield 2 absorbs all 2 damage from deadly2 -> damageAfterShield == 0 -> survives!
        Types.GameStateP stateSurvive = baseState(Types.Phase.ATTACK, 20, 20)
                .setPlayer(playerBuilder(SELF_ID, 20).addPlay(shielded))
                .setOpponent(playerBuilder(OPP_ID, 20).addPlay(deadly2))
                .build();
        ClientGameMessages.ClientGameMessage atkMsg = AiStrategy.respond(wrapState(stateSurvive), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertEquals("Shield 2 absorbs Deadly 2/2 cleanly so 3/3 Shield 2 should attack profitably",
                1, atkMsg.getSelectAttackers().getAttackersCount());

        // Shield 2 does NOT absorb all 3 damage from deadly3 -> 1 damage penetrates -> Deadly kills!
        Types.CardP smallBlocker = unit("10000000-0000-0000-0000-000000000022",
                "Shielded 1/5", SELF_ID, 1, 5, 2, true, false);
        Types.GameStateP stateDies = baseState(Types.Phase.ATTACK, 20, 20)
                .setPlayer(playerBuilder(SELF_ID, 20).addPlay(smallBlocker))
                .setOpponent(playerBuilder(OPP_ID, 20).addPlay(deadly3))
                .build();
        ClientGameMessages.ClientGameMessage atkDiesMsg = AiStrategy.respond(wrapState(stateDies), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertEquals("1/5 Shield 2 dies to Deadly 3/2 without killing it, so it should not attack",
                0, atkDiesMsg.getSelectAttackers().getAttackersCount());
    }

    @Test
    public void tacticalEvasiveAttacksFreelyAndTramplePrefersLargerBlocker() {
        Types.CardP evasive = unitWithKeywords("10000000-0000-0000-0000-000000000031",
                "Sky Scout", SELF_ID, 2, 1, 0, true, false, Collections.singletonList("Evasive"));
        Types.CardP groundWall = unit("20000000-0000-0000-0000-000000000031",
                "Ground Giant", OPP_ID, 6, 6, 0, false, false);

        Types.GameStateP atkState = baseState(Types.Phase.ATTACK, 20, 20)
                .setPlayer(playerBuilder(SELF_ID, 20).addPlay(evasive))
                .setOpponent(playerBuilder(OPP_ID, 20).addPlay(groundWall))
                .build();
        ClientGameMessages.ClientGameMessage atkReply = AiStrategy.respond(wrapState(atkState), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertEquals("Evasive unit cannot be blocked by ground Giant and must attack",
                1, atkReply.getSelectAttackers().getAttackersCount());

        // Trample blocking: 6/6 Trample attacking player at 4 life; player has 1/1 and 1/5 blockers.
        // Blocking with 1/5 leaves 1 trample damage (survives at 3 life); blocking with 1/1 leaves 5 (dies!).
        String tramplerId = "20000000-0000-0000-0000-000000000032";
        Types.CardP trampler = unitWithKeywords(tramplerId, "Crusher", OPP_ID, 6, 6, 0,
                false, false, Collections.singletonList("Trample"));
        String tinyId = "10000000-0000-0000-0000-000000000032";
        String sturdyId = "10000000-0000-0000-0000-000000000033";
        Types.CardP tiny = unitWithBlockTargets(tinyId, "Tiny 1/1", SELF_ID, 1, 1, 0, Collections.singletonList(tramplerId));
        Types.CardP sturdy = unitWithBlockTargets(sturdyId, "Sturdy 1/5", SELF_ID, 1, 5, 0, Collections.singletonList(tramplerId));

        Types.GameStateP blockState = baseState(Types.Phase.BLOCK, 4, 20)
                .addAttackers(tramplerId)
                .setPlayer(playerBuilder(SELF_ID, 4).addPlay(tiny).addPlay(sturdy))
                .setOpponent(playerBuilder(OPP_ID, 20).addPlay(trampler))
                .build();
        ClientGameMessages.ClientGameMessage blockReply = AiStrategy.respond(wrapState(blockState), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertEquals(1, blockReply.getSelectBlockers().getBlockersCount());
        assertEquals("Must block 6/6 Trample with 1/5 (not 1/1) to absorb lethal overflow",
                sturdyId, blockReply.getSelectBlockers().getBlockers(0).getBlockerId());
    }

    @Test
    public void tacticalSmartStudyProtectsOnlyTurnOnePlayAndUnlocksKnowledge() {
        // Card 0 (index 0): 1-cost playable Red 2/2 unit (our ONLY Turn-1 play!)
        // Card 1 (index 1): 6-cost expensive Red/Blue card (far off curve, grants Red knowledge)
        String turn1UnitId = "10000000-0000-0000-0000-000000000041";
        String expensiveId = "10000000-0000-0000-0000-000000000042";

        Types.CardP turn1Unit = handUnit(turn1UnitId, "Early Raider", SELF_ID, 1, Types.Knowledge.RED, 1, 2, 2, false, true);
        Types.CardP expensive = handUnit(expensiveId, "Late Behemoth", SELF_ID, 6, Types.Knowledge.RED, 1, 6, 6, false, true);

        Types.GameStateP state = baseState(Types.Phase.MAIN_BEFORE, 20, 20)
                .setPlayer(playerBuilder(SELF_ID, 20)
                        .setEnergy(0).setMaxEnergy(0).setStudiesLeft(1)
                        .addHand(turn1Unit).addHand(expensive))
                .setOpponent(playerBuilder(OPP_ID, 20))
                .build();

        // Baseline blindly studies index 0 (throwing away its Turn-1 play!).
        ClientGameMessages.ClientGameMessage baseReply = AiStrategy.respond(wrapState(state), SELF_ID, AiStrategy.StrategyProfile.BASELINE);
        assertTrue(baseReply.hasStudyCard());
        assertEquals(turn1UnitId, baseReply.getStudyCard().getCardId());

        // Improved protects its Turn-1 play and studies the 6-cost card for Red Knowledge!
        ClientGameMessages.ClientGameMessage impReply = AiStrategy.respond(wrapState(state), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertTrue(impReply.hasStudyCard());
        assertEquals("Improved AI should study the off-curve 6-drop instead of its only Turn-1 unit",
                expensiveId, impReply.getStudyCard().getCardId());
        assertEquals(Types.Knowledge.RED, impReply.getStudyCard().getSelectedKnowledge());
    }

    @Test
    public void tacticalTomeStudySubmitsLegalKnowledgeFromDescription() {
        String tomeId = "10000000-0000-0000-0000-000000000051";
        String redCardId = "10000000-0000-0000-0000-000000000052";
        Types.CardP tome = Types.CardP.newBuilder()
                .setId(tomeId)
                .setName("Art of War")
                .setDescription("Study: Gain {B}{R}.")
                .addTypes("Tome")
                .setController(SELF_ID.toString())
                .setStudiable(Types.StudiableP.newBuilder().setCanStudy(true).setStudied(false))
                .build();
        Types.CardP redUnit = handUnit(redCardId, "Ash Trooper", SELF_ID, 1, Types.Knowledge.RED, 1, 2, 1, false, true);

        Types.GameStateP state = baseState(Types.Phase.MAIN_BEFORE, 20, 20)
                .setPlayer(playerBuilder(SELF_ID, 20)
                        .setEnergy(0).setMaxEnergy(0).setStudiesLeft(1)
                        .addHand(tome).addHand(redUnit))
                .setOpponent(playerBuilder(OPP_ID, 20))
                .build();

        ClientGameMessages.ClientGameMessage reply = AiStrategy.respond(wrapState(state), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertTrue(reply.hasStudyCard());
        assertEquals(tomeId, reply.getStudyCard().getCardId());
        assertEquals("Studying a Tome must submit Knowledge.NONE (Tome grants its study knowledge via its study effect)",
                Types.Knowledge.NONE, reply.getStudyCard().getSelectedKnowledge());
    }

    @Test
    public void tacticalLethalBurnTargetsOpponentAndHostileSpellNeverSelfHarms() {
        String burnId = "10000000-0000-0000-0000-000000000061";
        String oppUnitId = "20000000-0000-0000-0000-000000000061";
        String ownUnitId = "10000000-0000-0000-0000-000000000062";
        String groupId = "30000000-0000-0000-0000-000000000061";

        Types.CardP oppUnit = unit(oppUnitId, "Enemy 4/4", OPP_ID, 4, 4, 0, false, false);
        Types.CardP lethalBurn = Types.CardP.newBuilder()
                .setId(burnId)
                .setName("Explosive Shot")
                .setDescription("Deal 3 damage to target unit or player.")
                .addTypes("Spell")
                .setController(SELF_ID.toString())
                .setPlayable(Types.PlayableP.newBuilder()
                        .setCost("2").setCanPlay(true)
                        .addPlayTargets(Types.Targeting.newBuilder()
                                .setId(groupId).setMinTargets(1).setMaxTargets(1)
                                .addPossibleTargets(oppUnitId)
                                .addPossibleTargets(OPP_ID.toString())))
                .build();

        Types.GameStateP lethalState = baseState(Types.Phase.MAIN_BEFORE, 20, 3)
                .setPlayer(playerBuilder(SELF_ID, 20).setEnergy(3).setMaxEnergy(3).setStudiesLeft(0).addHand(lethalBurn))
                .setOpponent(playerBuilder(OPP_ID, 3).addPlay(oppUnit))
                .build();

        ClientGameMessages.ClientGameMessage lethalReply = AiStrategy.respond(wrapState(lethalState), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertTrue(lethalReply.hasPlayCard());
        assertEquals("Lethal 3-damage burn must target opponent at 3 life",
                OPP_ID.toString(), lethalReply.getPlayCard().getTargets(0).getTargets(0));

        // Self-harm check: only own unit is a legal target for a destroy spell -> must PASS!
        Types.CardP ownUnit = unit(ownUnitId, "Own 4/4", SELF_ID, 4, 4, 0, false, false);
        Types.CardP destroySpell = Types.CardP.newBuilder()
                .setId("10000000-0000-0000-0000-000000000063")
                .setName("Single Removal")
                .setDescription("Destroy target unit.")
                .addTypes("Spell")
                .setController(SELF_ID.toString())
                .setPlayable(Types.PlayableP.newBuilder()
                        .setCost("2").setCanPlay(true)
                        .addPlayTargets(Types.Targeting.newBuilder()
                                .setId(groupId).setMinTargets(1).setMaxTargets(1)
                                .addPossibleTargets(ownUnitId)))
                .build();

        Types.GameStateP selfHarmState = baseState(Types.Phase.MAIN_BEFORE, 20, 20)
                .setPlayer(playerBuilder(SELF_ID, 20).setEnergy(3).setMaxEnergy(3).setStudiesLeft(0)
                        .addHand(destroySpell).addPlay(ownUnit))
                .setOpponent(playerBuilder(OPP_ID, 20))
                .build();

        ClientGameMessages.ClientGameMessage safeReply = AiStrategy.respond(wrapState(selfHarmState), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertTrue("AI must pass instead of casting hostile removal on its own unit", safeReply.hasPass());
    }

    @Test
    public void tacticalAssignDamageSplitsForTrampleOverflow() {
        String blockerId = "20000000-0000-0000-0000-000000000071";
        Types.CardP blocker = unit(blockerId, "Blocker 2/2", OPP_ID, 2, 2, 1, false, false); // effective HP = 3

        Types.GameStateP state = baseState(Types.Phase.BLOCK_PLAY, 20, 20)
                .setPlayer(playerBuilder(SELF_ID, 20))
                .setOpponent(playerBuilder(OPP_ID, 20).addPlay(blocker))
                .build();

        ServerGameMessages.ServerGameMessage assignPrompt = ServerGameMessages.ServerGameMessage.newBuilder()
                .setAssignDamage(ServerGameMessages.AssignDamage.newBuilder()
                        .setDecisionId("40000000-0000-0000-0000-000000000071")
                        .setTotalDamage(6)
                        .setTrample(true)
                        .addPossibleTargets(blockerId)
                        .addPossibleTargets(OPP_ID.toString())
                        .setGame(state))
                .build();

        ClientGameMessages.ClientGameMessage reply = AiStrategy.respond(assignPrompt, SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertTrue(reply.hasAssignDamageResponse());
        List<Types.DamageAssignment> assignments = reply.getAssignDamageResponse().getDamageAssignmentsList();
        int total = 0;
        int toBlocker = 0;
        int toOpp = 0;
        for (Types.DamageAssignment da : assignments) {
            total += da.getDamage();
            if (da.getTargetId().equals(blockerId)) toBlocker += da.getDamage();
            if (da.getTargetId().equals(OPP_ID.toString())) toOpp += da.getDamage();
        }
        assertEquals("Total assigned damage must equal 6", 6, total);
        assertEquals("Should assign exact lethal (3 = 2 HP + 1 Shield) to blocker", 3, toBlocker);
        assertEquals("Should route remaining 3 Trample damage to opponent", 3, toOpp);
    }

    @Test
    public void hiddenInformationBoundaryDependsStrictlyOnViewerVisibleSnapshot() {
        // Two identical viewer-visible snapshots (opponent handSize = 5, 0 revealed cards)
        // must produce byte-for-byte identical deterministic ClientGameMessage responses.
        Types.CardP unit1 = handUnit("10000000-0000-0000-0000-000000000081",
                "Stormtrooper", SELF_ID, 2, Types.Knowledge.RED, 1, 2, 2, true, true);
        Types.GameStateP snap1 = baseState(Types.Phase.MAIN_BEFORE, 20, 20)
                .setPlayer(playerBuilder(SELF_ID, 20).setEnergy(2).setMaxEnergy(2).setStudiesLeft(0).addHand(unit1))
                .setOpponent(playerBuilder(OPP_ID, 20).setHandSize(5))
                .build();
        Types.GameStateP snap2 = Types.GameStateP.newBuilder(snap1).build();

        ClientGameMessages.ClientGameMessage r1 = AiStrategy.respond(wrapState(snap1), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        ClientGameMessages.ClientGameMessage r2 = AiStrategy.respond(wrapState(snap2), SELF_ID, AiStrategy.StrategyProfile.IMPROVED);
        assertEquals(r1, r2);
        assertTrue(r1.hasPlayCard());
    }

    // =========================================================================
    // Draft AI Unit & Deck Construction Tests
    // =========================================================================

    @Test
    public void draftAiBuildsFocusedThirtyCardDeckAndPrefersOnColorRemoval() {
        Game game = new Game(12345L);
        Player drafter = new Player(game, "drafter", new String[0]);
        Player other = new Player(game, "other", new String[0]);
        game.addPlayers(drafter, other);
        game.stopActiveClock();
        drafter.clock.interrupt();
        other.clock.interrupt();
        UUID owner = drafter.getId();

        try {
            DraftAi ai = new DraftAi(DraftAi.StrategyProfile.IMPROVED);
            List<Card> pool = new ArrayList<>();
            // 18 Red cards, 14 Blue cards, 8 off-color Purple cards = 40 drafted cards total.
            for (int i = 0; i < 6; i++) pool.add(new CinderMilitant(game, owner));
            for (int i = 0; i < 6; i++) pool.add(new ExplosiveShot(game, owner));
            for (int i = 0; i < 6; i++) pool.add(new BreachCell(game, owner));
            for (int i = 0; i < 10; i++) pool.add(new NeuralAnalyst(game, owner));
            for (int i = 0; i < 4; i++) pool.add(new ArtofWar(game, owner));
            for (int i = 0; i < 8; i++) pool.add(new PatientZero(game, owner));
            assertEquals(40, pool.size());

            List<Card> built = ai.buildDeck(pool);
            assertEquals("Improved DraftAi should construct a focused 30-card deck", 30, built.size());

            long offColorCount = built.stream()
                    .filter(c -> DraftAi.colors(c).contains(Types.Knowledge.PURPLE))
                    .count();
            assertEquals("All 8 off-color Purple cards should be cut when 32 Red/Blue cards are available",
                    0L, offColorCount);

            String[] decklist = ai.buildDecklist(pool);
            int totalListed = Arrays.stream(decklist)
                    .mapToInt(line -> Integer.parseInt(line.split(";", 2)[0]))
                    .sum();
            assertEquals(30, totalListed);

            // Determinism check: building twice from the same pool produces identical decklists.
            assertArrayEquals(decklist, ai.buildDecklist(pool));

            // Baseline DraftAi returns full 40-card pool.
            DraftAi baseAi = new DraftAi(DraftAi.StrategyProfile.BASELINE);
            assertEquals(40, baseAi.buildDeck(pool).size());
        } finally {
            game.close();
        }
    }

    // =========================================================================
    // Determinism, Legality & Paired-Seed Integration Tests
    // =========================================================================

    @Test
    public void identicalSeedProducesIdenticalImprovedVsBaselineMatchWithZeroIllegalActions() throws Exception {
        List<SimulationDeck> decks = SimulationDeck.loadDefaultFactionDecks();
        SimulationDeck green = decks.stream().filter(d -> d.faction.equals("Green")).findFirst().orElseThrow();
        SimulationDeck blue = decks.stream().filter(d -> d.faction.equals("Blue")).findFirst().orElseThrow();

        SimulationConfig configRun1 = SimulationConfig.builder()
                .maxTurns(80)
                .maxCommands(1500)
                .validateInvariantsEachStep(true)
                .pauseClocks(true)
                .build();
        SimulationConfig configRun2 = SimulationConfig.builder()
                .maxTurns(80)
                .maxCommands(1500)
                .validateInvariantsEachStep(false)
                .pauseClocks(true)
                .build();

        long seed = 20261211L;
        MatchSimulationResult run1 = AiMatchSimulator.runMatch(
                green, blue, seed, configRun1,
                AiStrategy.StrategyProfile.IMPROVED, AiStrategy.StrategyProfile.BASELINE);
        MatchSimulationResult run2 = AiMatchSimulator.runMatch(
                green, blue, seed, configRun2,
                AiStrategy.StrategyProfile.IMPROVED, AiStrategy.StrategyProfile.BASELINE);

        assertFalse("Run 1 failed: " + run1.failureReason, run1.isFailure());
        assertFalse("Run 2 failed: " + run2.failureReason, run2.isFailure());
        assertEquals(run1.outcome, run2.outcome);
        assertEquals(run1.winnerId, run2.winnerId);
        assertEquals(run1.turns, run2.turns);
        assertEquals(run1.commands, run2.commands);
        assertEquals(run1.cardPlayCounts, run2.cardPlayCounts);
        assertEquals(run1.cardStudyCounts, run2.cardStudyCounts);
    }

    @Test
    public void pairedSeedMiniBenchmarkRunsCleanlyWithZeroSafetyFailures() throws Exception {
        List<SimulationDeck> decks = SimulationDeck.loadDefaultFactionDecks();
        List<SimulationDeck> subset = Arrays.asList(decks.get(0), decks.get(1)); // Blue vs Green paired seats
        AiStrategyBenchmark.PairedMatchSummary summary =
                AiStrategyBenchmark.runPairedMatchBenchmark(subset, 20261211L, 1, false, false);

        assertEquals(2, summary.totalMatches);
        assertEquals("Zero illegal actions expected", 0, summary.illegalActions);
        assertEquals("Zero invariant violations expected", 0, summary.invariantViolations);
        assertEquals("Zero stalls expected", 0, summary.stalls);
        assertEquals("Zero uncaught exceptions expected", 0, summary.exceptions);
        assertTrue("IMPROVED should win at least half of paired matches: " + summary.toReportString(),
                summary.improvedWins >= summary.baselineWins);
    }

    // =========================================================================
    // Protobuf Test Fixture Builders
    // =========================================================================

    private static ServerGameMessages.ServerGameMessage wrapState(Types.GameStateP state) {
        return ServerGameMessages.ServerGameMessage.newBuilder()
                .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder().setGame(state))
                .build();
    }

    private static Types.GameStateP.Builder baseState(Types.Phase phase, int selfHealth, int oppHealth) {
        return Types.GameStateP.newBuilder()
                .setId("90000000-0000-0000-0000-000000000001")
                .setPhase(phase)
                .setTurnPlayer(SELF_ID.toString())
                .setActivePlayer(SELF_ID.toString());
    }

    private static Types.Player.Builder playerBuilder(UUID id, int health) {
        return Types.Player.newBuilder()
                .setId(id.toString())
                .setUsername(id.equals(SELF_ID) ? "AI" : "Opponent")
                .setHealth(health)
                .setShield(0)
                .setDeckSize(30)
                .setEnergy(5)
                .setMaxEnergy(5)
                .setStudiesLeft(0);
    }

    private static Types.CardP unit(String id, String name, UUID controller,
                                    int attack, int health, int shield,
                                    boolean canAttack, boolean depleted) {
        return unitWithKeywords(id, name, controller, attack, health, shield, canAttack, depleted, Collections.emptyList());
    }

    private static Types.CardP unitWithKeywords(String id, String name, UUID controller,
                                                int attack, int health, int shield,
                                                boolean canAttack, boolean depleted,
                                                List<String> keywords) {
        Types.Combat.Builder combat = Types.Combat.newBuilder()
                .setAttack(attack)
                .setHealth(health)
                .setShield(shield)
                .setDeploying(false)
                .addAllCombatAbilities(keywords);
        return Types.CardP.newBuilder()
                .setId(id)
                .setName(name)
                .addTypes("Unit")
                .setController(controller.toString())
                .setDepleted(depleted)
                .addAllAbilityKeywords(keywords)
                .setDamagable(Types.DamagableP.newBuilder()
                        .setCanAttack(canAttack)
                        .setCanBlock(false)
                        .setCombat(combat))
                .build();
    }

    private static Types.CardP unitWithBlockTargets(String id, String name, UUID controller,
                                                    int attack, int health, int shield,
                                                    List<String> possibleBlockTargets) {
        Types.Combat.Builder combat = Types.Combat.newBuilder()
                .setAttack(attack)
                .setHealth(health)
                .setShield(shield)
                .setDeploying(false)
                .addAllPossibleBlockTargets(possibleBlockTargets);
        return Types.CardP.newBuilder()
                .setId(id)
                .setName(name)
                .addTypes("Unit")
                .setController(controller.toString())
                .setDepleted(false)
                .setDamagable(Types.DamagableP.newBuilder()
                        .setCanAttack(false)
                        .setCanBlock(true)
                        .setCombat(combat))
                .build();
    }

    private static Types.CardP handUnit(String id, String name, UUID controller,
                                        int cost, Types.Knowledge color, int pips,
                                        int attack, int health,
                                        boolean canPlay, boolean canStudy) {
        return Types.CardP.newBuilder()
                .setId(id)
                .setName(name)
                .addTypes("Unit")
                .setController(controller.toString())
                .setPlayable(Types.PlayableP.newBuilder()
                        .setCost(Integer.toString(cost))
                        .setCanPlay(canPlay)
                        .addKnowledgeCost(Types.KnowledgeGroup.newBuilder()
                                .setKnowledge(color).setCount(pips)))
                .setStudiable(Types.StudiableP.newBuilder().setCanStudy(canStudy).setStudied(false))
                .setDamagable(Types.DamagableP.newBuilder()
                        .setCombat(Types.Combat.newBuilder().setAttack(attack).setHealth(health)))
                .build();
    }
}
