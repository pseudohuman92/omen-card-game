package com.visitor.card.dsl;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.card.types.Unit;
import com.visitor.game.Player;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types;
import com.visitor.sets.base.ASoulforaSoul;
import com.visitor.sets.base.TotalContainmentMandate;
import com.visitor.sets.base.AegisCommander;
import com.visitor.sets.base.AegisSectorDirector;
import com.visitor.sets.base.DirectorateHeadquarters;
import com.visitor.sets.base.EvolutionaryIncubator;
import com.visitor.sets.base.RiteofRevelation;
import com.visitor.sets.base.ProtectiveField;
import com.visitor.sets.set2.GravefrontSummoner;
import com.visitor.sets.token.UnitToken;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static com.visitor.protocol.Types.Knowledge.*;
import static org.junit.Assert.*;

/**
 * Consolidated unit & regression suite for OMEN-ENGINE-003 Phase 2:
 * fluent card-authoring DSL, dynamic controller targeting, declarative auras,
 * MultiTurnTransformTracker, VictoryHooks, Arraylist safety, and refactored
 * Game collaborators (EventStagingEngine, CombatEngine, TurnManager).
 */
public class CardAuthoringDslAndEngineRefactorTest {
    private Game game;
    private Player p1;
    private Player p2;

    @Before
    public void setUp() {
        game = new Game(9001L);
        game.disableClocks();
        p1 = new Player(game, "P1", new String[0]);
        p2 = new Player(game, "P2", new String[0]);
        game.addPlayers(p1, p2);
    }

    @After
    public void tearDown() {
        if (game != null) {
            game.close();
        }
    }

    private Unit placeUnit(Player owner, String name, int attack, int health) {
        Unit unit = new Unit(game, name, 2, KnowledgeCost.none(), "", attack, health, owner.getId()) {};
        unit.zone = Base.Zone.Play;
        owner.playArea.add(unit);
        unit.enterPlay();
        return unit;
    }

    @Test
    public void knowledgeCostBuildsExactCounterMaps() {
        assertTrue(KnowledgeCost.none().isEmpty());
        assertEquals(Integer.valueOf(2), KnowledgeCost.red(2).get(RED));
        assertEquals(Integer.valueOf(3), KnowledgeCost.blue(3).get(BLUE));
        assertEquals(Integer.valueOf(1), KnowledgeCost.green(1).get(GREEN));
        assertEquals(Integer.valueOf(4), KnowledgeCost.yellow(4).get(YELLOW));
        assertEquals(Integer.valueOf(2), KnowledgeCost.purple(2).get(PURPLE));

        CounterMap<Types.Knowledge> multi = KnowledgeCost.of(RED, 1, PURPLE, 2, BLUE, 3);
        assertEquals(Integer.valueOf(1), multi.get(RED));
        assertEquals(Integer.valueOf(2), multi.get(PURPLE));
        assertEquals(Integer.valueOf(3), multi.get(BLUE));
        assertEquals(3, multi.size());
    }

    @Test
    public void dynamicTargetsFollowControllerChangesAtRuntime() {
        Unit p1Unit = placeUnit(p1, "P1 Ally", 2, 2);
        Unit p2Unit = placeUnit(p2, "P2 Ally", 2, 2);

        ASoulforaSoul spell = new ASoulforaSoul(game, p1.getId());
        Targets.TargetSpec allySpec = Targets.allyUnit("ally");
        Targets.TargetSpec enemySpec = Targets.enemyUnit("enemy");

        assertTrue(allySpec.test(spell, p1Unit));
        assertFalse(allySpec.test(spell, p2Unit));
        assertTrue(enemySpec.test(spell, p2Unit));
        assertFalse(enemySpec.test(spell, p1Unit));

        // Change controller AFTER construction: dynamic targeting must follow new controller.
        spell.controller = p2.getId();
        assertTrue(allySpec.test(spell, p2Unit));
        assertFalse(allySpec.test(spell, p1Unit));
        assertTrue(enemySpec.test(spell, p1Unit));
        assertFalse(enemySpec.test(spell, p2Unit));
    }

    @Test
    public void dynamicPredicatesCardOverloadsFollowControllerChanges() {
        Unit p1Unit = placeUnit(p1, "Alpha", 2, 2);
        Unit p2Unit = placeUnit(p2, "Beta", 2, 2);
        Asset source = new Asset(game, "Relic", 1, KnowledgeCost.none(), "", p1.getId()) {};

        assertTrue(Predicates.isAllyUnit(source).test(p1Unit));
        assertFalse(Predicates.isAllyUnit(source).test(p2Unit));
        assertTrue(Predicates.isEnemyUnit(source).test(p2Unit));
        assertTrue(Predicates.isEnemyDamagable(source).test(p2));

        source.controller = p2.getId();
        assertTrue(Predicates.isAllyUnit(source).test(p2Unit));
        assertFalse(Predicates.isAllyUnit(source).test(p1Unit));
        assertTrue(Predicates.isEnemyUnit(source).test(p1Unit));
        assertTrue(Predicates.isEnemyDamagable(source).test(p1));
    }

    @Test
    public void migratedCostCardsExposeDynamicTargetsAfterControllerChange() {
        Unit p1Unit = placeUnit(p1, "P1 Unit", 3, 3);
        Unit p2Unit = placeUnit(p2, "P2 Unit", 3, 3);

        RiteofRevelation rite = new RiteofRevelation(game, p1.getId());
        rite.zone = Base.Zone.Hand;
        p1.hand.add(rite);
        assertTrue(rite.getPlayable().canPlay(false));

        // Move control to p2: only p2's unit should be a legal sacrifice cost.
        rite.controller = p2.getId();
        assertTrue(rite.getPlayable().canPlay(false));
        ProtectiveField shieldSpell = new ProtectiveField(game, p1.getId());
        shieldSpell.zone = Base.Zone.Hand;
        shieldSpell.controller = p2.getId();
        assertTrue(shieldSpell.getPlayable().canPlay(false));
        assertNotNull(p1Unit);
        assertNotNull(p2Unit);
    }

    @Test
    public void queriesReturnTypedCardListsWithoutManualCasts() {
        Unit u1 = placeUnit(p1, "Ready1", 2, 2);
        Unit u2 = placeUnit(p1, "Depleted2", 2, 2);
        u2.deplete();
        Unit e1 = placeUnit(p2, "Enemy1", 2, 2);

        assertEquals(2, Queries.allyUnits(game, u1).size());
        assertEquals(1, Queries.otherAllyUnits(game, u1).size());
        assertEquals(1, Queries.enemyUnits(game, u1).size());
        assertEquals(e1.getId(), Queries.enemyUnits(game, u1).get(0).getId());
        assertEquals(1, Queries.readyAllyUnits(game, u1));
        assertEquals(0, Queries.otherReadyAllyUnits(game, u1));
    }

    @Test
    public void declarativeAurasApplyStatAndKeywordBonusesOnlyWhileInPlay() {
        Unit ally = placeUnit(p1, "Soldier", 2, 2);
        Unit otherReady1 = placeUnit(p1, "Guard1", 1, 1);
        Unit otherReady2 = placeUnit(p1, "Guard2", 1, 1);

        AegisCommander commander = new AegisCommander(game, p1.getId());
        // Not in play yet -> no aura bonus.
        assertEquals(0, ally.getContinuousAttackBonus());
        assertEquals(0, ally.getContinuousHealthBonus());

        commander.zone = Base.Zone.Play;
        p1.playArea.add(commander);
        commander.enterPlay();

        // 3 ready other allies >= Command 2 -> +1/+1 to other allied units, not self.
        assertEquals(1, ally.getContinuousAttackBonus());
        assertEquals(1, ally.getContinuousHealthBonus());
        assertEquals(0, commander.getContinuousAttackBonus());
        assertNotNull(otherReady1);
        assertNotNull(otherReady2);

        // Removing aura source from play removes continuous bonus immediately.
        commander.leavePlay();
        p1.playArea.remove(commander);
        commander.zone = Base.Zone.Discard_Pile;
        assertEquals(0, ally.getContinuousAttackBonus());
        assertEquals(0, ally.getContinuousHealthBonus());
    }

    @Test
    public void aegisHighCommanderStacksIndependentCommandThresholds() {
        Unit ally = placeUnit(p1, "Soldier", 2, 2);
        Unit guard1 = placeUnit(p1, "Guard1", 1, 1);
        Unit guard2 = placeUnit(p1, "Guard2", 1, 1);

        AegisSectorDirector director = new AegisSectorDirector(game, p1.getId());
        director.zone = Base.Zone.Play;
        p1.playArea.add(director);
        director.enterPlay();

        // 3 other ready allies satisfies both Command 2 (+1/+1) and Command 3 (+1/+1) -> +2/+2.
        assertEquals(2, ally.getContinuousAttackBonus());
        assertEquals(2, ally.getContinuousHealthBonus());

        // Depleting one drops to 2 ready -> only Command 2 (+1/+1).
        guard1.deplete();
        assertEquals(1, ally.getContinuousAttackBonus());
        assertEquals(1, ally.getContinuousHealthBonus());

        // Depleting second drops to 1 ready -> +0/+0.
        guard2.deplete();
        assertEquals(0, ally.getContinuousAttackBonus());
        assertEquals(0, ally.getContinuousHealthBonus());
    }

    @Test
    public void directorateHeadquartersAuraRequiresSixReadyAllies() {
        DirectorateHeadquarters hq = new DirectorateHeadquarters(game, p1.getId());
        hq.zone = Base.Zone.Play;
        p1.playArea.add(hq);
        hq.enterPlay();

        List<Unit> units = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            units.add(placeUnit(p1, "U" + i, 1, 1));
        }
        assertEquals(0, units.get(0).getContinuousAttackBonus());

        units.add(placeUnit(p1, "U5", 1, 1));
        assertEquals(2, units.get(0).getContinuousAttackBonus());
        assertEquals(2, units.get(0).getContinuousHealthBonus());
    }

    @Test
    public void transformSupportDerivesCanonicalSetQualifiedIds() {
        assertEquals("base.AegisCommander", TransformSupport.cardIdFor(AegisCommander.class));
        assertEquals("base.AegisSectorDirector", TransformSupport.cardIdFor(AegisSectorDirector.class));
        assertEquals("set2.GravefrontSummoner", TransformSupport.cardIdFor(GravefrontSummoner.class));
    }

    @Test
    public void multiTurnTransformTrackerDiscardsUnbankedTurnOnLeavePlay() {
        Asset source = new Asset(game, "Engine", 2, KnowledgeCost.none(), "", p1.getId()) {};
        source.zone = Base.Zone.Play;
        p1.playArea.add(source);
        source.enterPlay();

        TransformSupport.MultiTurnTransformTracker tracker =
                TransformSupport.trackQualifiedTurns(source, 3, AegisSectorDirector.class, null);
        assertFalse("Nothing unbanked initially", tracker.discardUnbankedCurrentTurn());
        tracker.recordQualifiedTurn(1);
        assertTrue(source.getTransformProgress().reached(1));
        source.leavePlay();
        assertFalse(source.getTransformProgress().reached(1));
    }

    @Test
    public void triggerDslEnforcesInPlayZoneGuard() {
        AtomicInteger fires = new AtomicInteger(0);
        Asset relic = new Asset(game, "Test Relic", 1, KnowledgeCost.none(), "", p1.getId()) {};
        TriggerDsl.onMyTurnStart(relic, fires::incrementAndGet);

        // In Hand: must NOT fire.
        relic.zone = Base.Zone.Hand;
        p1.hand.add(relic);
        game.executeControl(() -> game.publishFact(new com.visitor.game.events.TypedFacts.TurnStarted(
                com.visitor.game.events.EventId.fresh(),
                new com.visitor.game.events.EventCause(com.visitor.game.events.EventCause.Kind.RULE, null, null),
                1L, p1.getId()), true)).join();
        assertEquals(0, fires.get());

        // Move to Play: MUST fire.
        p1.hand.remove(relic);
        relic.zone = Base.Zone.Play;
        p1.playArea.add(relic);
        relic.enterPlay();
        game.executeControl(() -> game.publishFact(new com.visitor.game.events.TypedFacts.TurnStarted(
                com.visitor.game.events.EventId.fresh(),
                new com.visitor.game.events.EventCause(com.visitor.game.events.EventCause.Kind.RULE, null, null),
                2L, p1.getId()), true)).join();
        assertEquals(1, fires.get());
    }

    @Test
    public void victoryHooksTriggersAlternateVictoryAtEndOfControllersTurn() {
        TotalContainmentMandate mandate = new TotalContainmentMandate(game, p1.getId());
        mandate.zone = Base.Zone.Play;
        p1.playArea.add(mandate);
        mandate.enterPlay();
        mandate.addCounters("dominion", 5);

        // Opponent turn end does not trigger win.
        game.executeControl(() -> game.publishFact(new com.visitor.game.events.TypedFacts.TurnEnded(
                com.visitor.game.events.EventId.fresh(),
                new com.visitor.game.events.EventCause(com.visitor.game.events.EventCause.Kind.RULE, null, null),
                1L, p2.getId()), true)).join();
        assertFalse(game.isEnded());

        // Controller turn end triggers win synchronously on the match thread.
        game.executeControl(() -> game.publishFact(new com.visitor.game.events.TypedFacts.TurnEnded(
                com.visitor.game.events.EventId.fresh(),
                new com.visitor.game.events.EventCause(com.visitor.game.events.EventCause.Kind.RULE, null, null),
                2L, p1.getId()), true)).join();
        assertTrue(game.isEnded());
        assertEquals(p1.getId(), game.getWinnerId());
    }

    @Test
    public void modifiersRespectExplicitDuration() {
        Unit u = placeUnit(p1, "Test Unit", 2, 2);
        Modifiers.buff(game, u.getId(), 2, 1, Modifiers.Duration.UNTIL_END_OF_TURN);
        assertEquals(4, u.getAttack());
        assertEquals(3, u.getHealth());

        u.endTurn();
        assertEquals(2, u.getAttack());
        assertEquals(2, u.getHealth());

        Modifiers.buff(game, u.getId(), 1, 2, Modifiers.Duration.PERMANENT);
        u.endTurn();
        assertEquals(3, u.getAttack());
        assertEquals(4, u.getHealth());
    }

    @Test
    public void tokensCreateResolvesTokensIntoPlay() {
        int before = p1.playArea.size();
        Card bat = Tokens.create(game, p1.getId(), UnitToken::Bat_1_1);
        assertNotNull(bat);
        assertEquals(Base.Zone.Play, bat.zone);
        assertEquals(before + 1, p1.playArea.size());
    }

    @Test
    public void arraylistForEachIteratesDefensiveSnapshotWithoutSkippingRemovals() {
        Arraylist<String> list = new Arraylist<>();
        list.add("a", "b", "c", "d");
        List<String> visited = new ArrayList<>();
        list.forEach(item -> {
            visited.add(item);
            list.remove(item);
        });
        assertEquals(List.of("a", "b", "c", "d"), visited);
        assertTrue(list.isEmpty());
    }

    @Test
    public void arraylistTransformRunsSequentiallyAndPreservesOrder() {
        Arraylist<Integer> list = new Arraylist<>();
        for (int i = 0; i < 50; i++) list.add(i);
        List<? extends Integer> doubled = list.transform(x -> x * 2);
        assertEquals(50, doubled.size());
        for (int i = 0; i < 50; i++) {
            assertEquals(Integer.valueOf(i * 2), doubled.get(i));
        }
        List<String> strings = list.transformToStringList();
        assertEquals("0", strings.get(0));
        assertEquals("49", strings.get(49));
    }

    @Test
    public void gameCollaboratorsPreserveInvariantsAndResetKiller() {
        Unit killer = placeUnit(p1, "Hunter", 3, 3);
        game.enableKiller(killer);
        assertFalse(game.isKillerUsed(killer.getId()));
        game.resetKiller(killer.getId());
        assertFalse(game.isKillerUsed(killer.getId()));
        game.validateMatchStateInvariants();
    }
}
