package com.visitor.sets;

import com.visitor.game.events.TestFacts;

import com.visitor.sets.base.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.properties.Playable;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Spell;
import com.visitor.game.Draft;
import com.visitor.game.IllegalGameActionException;
import com.visitor.game.PendingTransform;
import com.visitor.game.Player;
import com.visitor.game.TransformCatalog;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Combat;
import com.visitor.game.parts.Game;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;
import com.visitor.sets.MulticolorEffects;
import com.visitor.sets.token.UnitToken;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.visitor.card.Card.CardSubtype.Amalgam;
import static com.visitor.card.Card.CardSubtype.Undead;
import static com.visitor.card.Card.CardSubtype.Zombie;
import static com.visitor.card.Card.Keyword.Forecast;
import static com.visitor.card.Card.Keyword.Insight;
import static com.visitor.card.Card.Keyword.Killer;
import static com.visitor.card.Card.Keyword.Regenerate;
import static com.visitor.card.Card.Keyword.Trample;
import static com.visitor.game.parts.Base.Zone.Deck;
import static com.visitor.game.parts.Base.Zone.Discard_Pile;
import static com.visitor.game.parts.Base.Zone.Hand;
import static com.visitor.game.parts.Base.Zone.Play;
import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;
import static com.visitor.protocol.Types.Knowledge.YELLOW;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Consolidated end-to-end catalogue parity, shared Transform lifecycle, and 2026-12-10
 * approved-ruling regression suite for OMEN-CARDS-001 (scoped strictly to com.visitor.sets).
 */
public class OmenCards001BlueMechanicsRegressionTest extends OmenCards001TestSupport {

    @Test
    public void insightDiscountsByExcessBlueRespectsCapAndZeroFloor() {
        RealityArchitect architect = f.hand(new RealityArchitect(g, a.getId()), a);
        ParallaxEntity parallax = f.hand(new ParallaxEntity(g, a.getId()), a);
        AbsoluteUnderstanding understanding = f.hand(new AbsoluteUnderstanding(g, a.getId()), a);
        Card cheapInsight = f.hand(new Spell(g, "Cheap Insight", 1, new CounterMap<>(BLUE, 1), "", a.getId()) {
            {
                MulticolorEffects.installInsight(g, this, playable, 3);
            }

            @Override
            public int getCost() {
                return MulticolorEffects.syncInsightCost(g, this, playable, 3);
            }
        }, a);

        a.knowledgePool.put(BLUE, 2);
        assertEquals(4, architect.getCost());
        assertEquals(0, cheapInsight.getCost()); // 1 excess Blue over {B} floors cost 1 -> 0.

        a.knowledgePool.put(BLUE, 3);
        assertEquals(3, architect.getCost());

        a.knowledgePool.put(BLUE, 4);
        assertEquals(3, architect.getCost()); // Capped at Insight 1.
        assertEquals(7, parallax.getCost());
        assertEquals(7, understanding.getCost()); // Exact {B}{B}{B}{B} requirement -> 0 excess.

        a.knowledgePool.put(BLUE, 6);
        assertEquals(5, parallax.getCost()); // Capped at Insight 2 (7 - 2 = 5).
        assertEquals(5, understanding.getCost()); // 2 excess Blue.

        a.knowledgePool.put(BLUE, 10);
        assertEquals(5, parallax.getCost()); // Capped at Insight 2.
        assertEquals(4, understanding.getCost()); // Capped at Insight 3 (7 - 3 = 4).
        assertEquals(0, cheapInsight.getCost()); // Floored at {0}.
    }


    @Test
    public void insightLocksPlayCostAtAcceptanceAndTriggersSingularityProtocol() {
        fund(a, 10, BLUE, 6);
        board(new SingularityProtocol(g, a.getId()), a);
        SecurityOfficer enemy = board(new SecurityOfficer(g, b.getId()), b);
        enemy.removeShields(1);
        assertEquals(3, enemy.getHealth());

        // Undiscounted Action (cost 1 == printed 1) must NOT trigger Singularity Protocol damage.
        AcceleratedLearning learning = f.hand(new AcceleratedLearning(g, a.getId()), a);
        g.playCard(a.getId(), learning.getId(), new Arraylist<>());
        assertEquals(3, enemy.getHealth());
        resolveTop();

        int enemyAttackBefore = enemy.getAttack();
        int handBefore = a.hand.size();
        // Now at 7{B} (after AcceleratedLearning), AbsoluteUnderstanding (printed 7, {B}4, Insight 3) costs 4.
        AbsoluteUnderstanding understanding = f.hand(new AbsoluteUnderstanding(g, a.getId()), a);
        assertEquals(4, understanding.getCost());
        int energyBefore = a.getEnergy();
        g.playCard(a.getId(), understanding.getId(), new Arraylist<>());
        assertEquals(energyBefore - 4, a.getEnergy());
        assertEquals("Singularity Protocol gives -2{A}/-0{H} until end of turn when essencePaid < printedCost",
                Math.max(0, enemyAttackBefore - 2), enemy.getAttack());
        assertEquals("Singularity Protocol draws a card when essencePaid < printedCost",
                handBefore + 1, a.hand.size());
        resolveTop();
    }


    @Test
    public void quantumReactorScalesStartOfTurnEssenceAndDrawsOncePerTurnOnInsightPlay() throws Exception {
        fund(a, 10, BLUE, 2);
        board(new QuantumReactor(g, a.getId()), a);

        int energyAtTwoBlue = a.getEnergy();
        g.publishFact(TestFacts.turnStart(a.getId()), true);
        assertEquals(energyAtTwoBlue, a.getEnergy());

        a.knowledgePool.put(BLUE, 3);
        g.publishFact(TestFacts.turnStart(a.getId()), true);
        assertEquals(energyAtTwoBlue + 1, a.getEnergy());

        a.knowledgePool.put(BLUE, 9);
        int beforeNineBlue = a.getEnergy();
        g.publishFact(TestFacts.turnStart(a.getId()), true);
        assertEquals("Capped at {2} temporary essence", beforeNineBlue + 2, a.getEnergy());

        // First Insight play this turn draws 1 card; second Insight play same turn does not.
        RealityArchitect first = f.hand(new RealityArchitect(g, a.getId()), a);
        RealityArchitect second = f.hand(new RealityArchitect(g, a.getId()), a);
        int deckBeforeFirst = a.deck.size();
        g.playCard(a.getId(), first.getId(), new Arraylist<>());
        assertEquals(deckBeforeFirst - 1, a.deck.size());
        resolveTop();

        int deckBeforeSecond = a.deck.size();
        g.playCard(a.getId(), second.getId(), new Arraylist<>());
        assertEquals("Once-per-turn Insight draw must not fire twice in one turn", deckBeforeSecond, a.deck.size());
        resolveTop();

        advanceGlobalTurnAndStart(a);
        RealityArchitect third = f.hand(new RealityArchitect(g, a.getId()), a);
        int deckBeforeThird = a.deck.size();
        g.playCard(a.getId(), third.getId(), new Arraylist<>());
        assertEquals("Resets on next turn", deckBeforeThird - 1, a.deck.size());
        resolveTop();
    }


    @Test
    public void experimentalDroneCreditsOwnPrintedForecastOnStackResolutionButNotDirectEnterPlay() throws Exception {
        fund(a, 10, BLUE, 2);
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        turnCount.setInt(g, 1);

        ExperimentalDrone directDrone = board(new ExperimentalDrone(g, a.getId()), a);
        assertEquals("Direct enterPlay() without stack Forecast must start at 0/3",
                0, directDrone.getTransformProgress().total());

        ExperimentalDrone playedDrone = f.hand(new ExperimentalDrone(g, a.getId()), a);
        g.playCard(a.getId(), playedDrone.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(Play, playedDrone.zone);
        assertEquals(1, playedDrone.getKeywordValue(Forecast));
        assertEquals("Played ExperimentalDrone credits its own printed Forecast 1 on entry turn (1/3)",
                1, playedDrone.getTransformProgress().total());

        g.forecast(a.getId(), 1);
        g.flushFacts();
        assertEquals(1, playedDrone.getTransformProgress().total());
        assertEquals(1, directDrone.getTransformProgress().total());

        turnCount.setInt(g, 2);
        g.forecast(a.getId(), 1);
        g.flushFacts();
        assertEquals(2, playedDrone.getTransformProgress().total());
        assertEquals(2, directDrone.getTransformProgress().total());

        ExperimentalDrone directDrone2 = board(new ExperimentalDrone(g, a.getId()), a);
        turnCount.setInt(g, 3);
        g.forecast(a.getId(), 1);
        g.flushFacts();
        assertEquals(1, directDrone2.getTransformProgress().total());
        assertTrue(g.pendingTransformCount() >= 1);
        g.changePhase();
        assertTrue(g.getCard(playedDrone.getId()) instanceof PredictiveDrone);
    }


    @Test
    public void preResolutionKnowledgeSnapshotPreventsSelfQualifyingThresholdOnExperimentalBreakthrough() {
        fund(a, 10, BLUE, 4);
        ExperimentalBreakthrough first = f.hand(new ExperimentalBreakthrough(g, a.getId()), a);
        int deckBeforeFirst = a.deck.size();
        g.playCard(a.getId(), first.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(5, a.getKnowledgeCount(BLUE));
        assertEquals("At 4{B} pre-resolution, Experimental Breakthrough gains {B} to 5{B} but draws only 1 card",
                deckBeforeFirst - 1, a.deck.size());

        ExperimentalBreakthrough second = f.hand(new ExperimentalBreakthrough(g, a.getId()), a);
        int deckBeforeSecond = a.deck.size();
        g.playCard(a.getId(), second.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(6, a.getKnowledgeCount(BLUE));
        assertEquals("At 5{B} pre-resolution, Experimental Breakthrough draws 2 cards",
                deckBeforeSecond - 2, a.deck.size());
    }

}
