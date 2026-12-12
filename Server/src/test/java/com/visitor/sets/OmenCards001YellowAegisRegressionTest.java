package com.visitor.sets;

import com.visitor.game.events.TestFacts;

import com.visitor.sets.base.*;
import com.visitor.sets.set2.*;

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
public class OmenCards001YellowAegisRegressionTest extends OmenCards001TestSupport {

    @Test
    public void citadelConstructionSiteTransformsAfterThreeUndamagedIntervalsAndFiresIronCitadelTurnStart() throws Exception {
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        turnCount.setInt(g, 1);

        CitadelConstructionSite site = board(new CitadelConstructionSite(g, a.getId()), a);
        SecurityOfficer ally1 = board(new SecurityOfficer(g, a.getId()), a);
        SecurityOfficer ally2 = board(new SecurityOfficer(g, a.getId()), a);

        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase(); // Baseline observed (0/3).
        assertEquals(0, site.getTransformProgress().total());
        assertTrue(g.getCard(site.getId()) instanceof CitadelConstructionSite);

        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase(); // Interval 1 -> 1/3.
        assertEquals(1, site.getTransformProgress().total());

        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase(); // Interval 2 -> 2/3.
        assertEquals(2, site.getTransformProgress().total());

        // Interval 3 -> 3/3: Transforms before refresh (Step 1), suppression clears at refresh (Step 2),
        // and TheIronCitadel triggers in Step 5 of THIS SAME TURN (+3{S} and Mobilize 2 readying allies).
        MulticolorEffects.suppress(g, ally1.getId(), 1);
        MulticolorEffects.suppress(g, ally2.getId(), 1);
        int shieldBefore = a.damagable.getShield();
        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase();
        Card transformed = g.getCard(site.getId());
        assertTrue("Expected TheIronCitadel after 3 complete undamaged intervals", transformed instanceof TheIronCitadel);
        assertEquals("TheIronCitadel must trigger in the same turn's start-of-turn phase",
                shieldBefore + 3, a.damagable.getShield());
        assertFalse(ally1.isDepleted());
        assertFalse(ally2.isDepleted());
    }


    @Test
    public void citadelConstructionSitePlayerHealthDamageResetsOnlyCurrentIntervalWhileShieldHitDoesNot() throws Exception {
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        turnCount.setInt(g, 1);

        CitadelConstructionSite site = board(new CitadelConstructionSite(g, a.getId()), a);
        CinderMilitant enemy = board(new CinderMilitant(g, b.getId()), b);

        for (int i = 0; i < 3; i++) {
            f.setPhase(Types.Phase.END, b.getId(), b.getId());
            g.changePhase();
        }
        assertEquals(2, site.getTransformProgress().total());

        g.dealDamage(enemy.getId(), a.getId(), 1);
        g.flushFacts();
        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase();
        assertEquals("Banked 2 intervals preserved, damaged 3rd interval discarded", 2, site.getTransformProgress().total());
        assertTrue(g.getCard(site.getId()) instanceof CitadelConstructionSite);

        g.addShield(a.getId(), 2, true);
        g.dealDamage(enemy.getId(), a.getId(), 1);
        g.flushFacts();
        f.setPhase(Types.Phase.END, b.getId(), b.getId());
        g.changePhase();
        assertTrue("Fully Shield-absorbed hit causes 0 Health damage and completes 3/3 Transform",
                g.getCard(site.getId()) instanceof TheIronCitadel);
    }


    @Test
    public void aegisCommanderEvaluatesEndOfTurnTransformBeforeDefenseNetworkMobilizeTrigger() {
        AegisCommander commander = board(new AegisCommander(g, a.getId()), a);
        board(new DefenseNetwork(g, a.getId()), a);
        board(new SecurityOfficer(g, a.getId()), a);
        board(new SecurityOfficer(g, a.getId()), a);
        board(new SecurityOfficer(g, a.getId()), a);
        SecurityOfficer fourth = board(new SecurityOfficer(g, a.getId()), a);
        fourth.deplete();

        g.publishFact(TestFacts.turnEnd(a.getId()), true);
        assertFalse("DefenseNetwork Mobilize 1 readied the 4th ally", fourth.isDepleted());
        assertEquals(0, g.pendingTransformCount());
        assertTrue(g.getCard(commander.getId()) instanceof AegisCommander);

        g.publishFact(TestFacts.turnEnd(a.getId()), true);
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();
        assertEquals(0, g.pendingTransformCount());
        assertTrue(g.getCard(commander.getId()) instanceof AegisSectorDirector);
    }


    @Test
    public void aegisHighCommanderAppliesCumulativeCommandTwoAndCommandThreeAuras() {
        AegisSectorDirector high = board(new AegisSectorDirector(g, a.getId()), a);
        CinderMilitant ally1 = board(new CinderMilitant(g, a.getId()), a);
        CinderMilitant ally2 = board(new CinderMilitant(g, a.getId()), a);
        CinderMilitant ally3 = board(new CinderMilitant(g, a.getId()), a);
        ally2.deplete();
        ally3.deplete();

        assertEquals(1, ally1.getAttack());
        assertEquals(1, ally1.getHealth());

        ally2.readyIndependently();
        assertEquals(2, ally1.getAttack());
        assertEquals(2, ally1.getHealth());
        assertEquals(2, ally3.getAttack());
        assertEquals(2, ally3.getHealth());

        ally3.readyIndependently();
        assertEquals(3, ally1.getAttack());
        assertEquals(3, ally1.getHealth());
        assertEquals(3, ally2.getAttack());
        assertEquals(3, ally2.getHealth());
        assertEquals("AegisHighCommander buffs OTHER allied units, not itself (printed 4)", 4, high.getAttack());
    }


    @Test
    public void depletingUnitDropsCommandAuraAndLethalCheckDoesNotEmitSacrifice() {
        board(new AegisCommander(g, a.getId()), a);
        board(new TheBloodworks(g, a.getId()), a);
        AltarofAscension altar = board(new AltarofAscension(g, a.getId()), a);
        Card wounded = board(UnitToken.Warrior_1_1(g, a.getId()), a);
        CinderMilitant helper = board(new CinderMilitant(g, a.getId()), a);
        assertEquals(2, wounded.getHealth());

        wounded.receiveDamage(new Damage(1), null);
        g.flushFacts();
        assertEquals(Play, wounded.zone);
        assertEquals(1, wounded.getHealth());

        int opponentHealthBefore = b.damagable.getHealth();
        helper.deplete();
        g.checkLethalUnits();
        g.flushFacts();
        assertEquals(Discard_Pile, wounded.zone);
        assertEquals("Collateral aura-loss death must not trigger TheBloodworks Sacrifice damage",
                opponentHealthBefore, b.damagable.getHealth());
        assertEquals("Collateral aura-loss death must not credit AltarofAscension Sacrifice progress",
                0, altar.getTransformProgress().total());
    }


    @Test
    public void aegisMarshalGrantsTemporaryShieldToOtherBlockingAlliesAndBarracksSpawnsOnTwoPlusAttackers() {
        AegisMarshal marshal = board(new AegisMarshal(g, a.getId()), a);
        CinderMilitant blocker = board(new CinderMilitant(g, a.getId()), a);
        CinderMilitant enemy1 = board(new CinderMilitant(g, b.getId()), b);
        CinderMilitant enemy2 = board(new CinderMilitant(g, b.getId()), b);
        board(new StrikeCellSafehouse(g, b.getId()), b);

        // Player B attacks with 2 allied units (qualifying Barracks), and Player A blocks enemy1 with 1/1 blocker.
        // AegisMarshal grants +1{S} until end of turn to blocker before combat damage, so 1/1 blocker survives 1 damage!
        f.setPhase(Types.Phase.ATTACK, b.getId(), b.getId());
        g.selectAttackers(b.getId(), new Types.AttackerAssignment[]{
                assignAttack(enemy1, a.getId()),
                assignAttack(enemy2, a.getId())
        });
        g.changePhase();
        g.selectBlockers(a.getId(), new Types.BlockerAssignment[]{assignBlock(blocker, enemy1)});
        assertNotNull(blocker.toCardMessage()); // Triggers continuous keyword scan during BLOCK_PLAY.
        assertEquals("Aegis Marshal grants +1{S} to other blocking ally", 1, blocker.getShield());
        g.changePhase(); // Combat damage: 1/1 blocker absorbs 1 on Shield and kills enemy1!
        assertEquals(Play, blocker.zone);
        assertEquals(1, blocker.getHealth());
        assertEquals(Discard_Pile, enemy1.zone);
        assertNotNull(marshal);

        // At end of Player B's turn, Barracks saw 2 declared attackers this turn -> creates a Stormtrooper!
        int bUnitsBeforeEnd = b.playArea.size();
        g.publishFact(TestFacts.turnEnd(b.getId()), true);
        assertEquals("Barracks spawns a Stormtrooper at Turn_End after 2+ attackers",
                bUnitsBeforeEnd + 1, b.playArea.size());
    }


    @Test
    public void nonTemporaryAttackGateAndAssetToUnitTransformReadying() throws Exception {
        DiscardedSpecimen specimen = board(new DiscardedSpecimen(g, a.getId()), a);
        board(new InsurgentCommander(g, a.getId()), a);
        specimen.addKeyword(Card.Keyword.Blitz, true);
        specimen.addAttackAndHealth(1, 0, true); // Printed 2 + 1 turnly + 1 InsurgentCommander aura = 4 total, 2 non-temp.
        assertEquals(4, specimen.getAttack());
        assertEquals(2, specimen.damagable.getNonTemporaryAttack());
        g.publishFact(TestFacts.turnEnd(a.getId()), true);
        assertEquals("Temporary and aura Attack bonuses must not transform DiscardedSpecimen",
                0, g.pendingTransformCount());

        specimen.addAttackAndHealth(2, 0, false); // Printed 2 + 2 permanent = 4 non-temporary -> transforms!
        assertEquals(4, specimen.damagable.getNonTemporaryAttack());
        g.publishFact(TestFacts.turnEnd(a.getId()), true);
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();
        assertTrue(g.getCard(specimen.getId()) instanceof ReconstitutedSpecimen);
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());

        EvolutionaryIncubator incubator = board(new EvolutionaryIncubator(g, a.getId()), a);
        Card golem = board(UnitToken.Golem_3_3(g, a.getId()), a);
        golem.addAttackAndHealth(0, 3, false);

        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        for (int t = 1; t <= 3; t++) {
            turnCount.setInt(g, t);
            if (t == 2) {
                incubator.newTurn();
                incubator.deplete();
            }
            golem.receiveDamage(new Damage(1), null);
            g.flushFacts();
            g.publishFact(TestFacts.turnEnd(a.getId()), true);
        }
        assertEquals(1, g.pendingTransformCount());
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());
        g.changePhase();
        Card progenitor = g.getCard(incubator.getId());
        assertTrue(progenitor instanceof TheProgenitor);
        assertFalse("Asset-to-Unit Transform must ready a depleted Asset", progenitor.isDepleted());
        assertEquals(Types.Phase.ATTACK, g.toGameState(a.getId(), false).getPhase());
        assertTrue(progenitor.canAttack());
    }


    @Test
    public void endOfTurnTransformAssetDiscardsUnbankedMidTurnProgressOnLeavePlayWhilePreservingBankedTurns() throws Exception {
        ProbabilityEngine engine = board(new ProbabilityEngine(g, a.getId()), a);
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);

        // Turn 1: Forecast + Turn_End banks 1/3.
        turnCount.setInt(g, 1);
        g.forecast(a.getId(), 1);
        g.flushFacts();
        assertEquals(1, engine.getTransformProgress().total());
        g.publishFact(TestFacts.turnEnd(a.getId()), true);
        assertFalse("Banked turn 1 cannot be discarded", engine.discardUnbankedCurrentTurn());
        assertEquals(1, engine.getTransformProgress().total());

        // Turn 2: Forecast mid-turn (total 2), then leaving Play mid-turn discards unbanked turn 2 while preserving banked turn 1!
        turnCount.setInt(g, 2);
        g.forecast(a.getId(), 1);
        g.flushFacts();
        assertEquals(2, engine.getTransformProgress().total());
        engine.moveToZone(Hand);
        assertEquals("Leaving Play mid-turn discards unbanked turn 2 while preserving banked turn 1",
                1, engine.getTransformProgress().total());
    }


    @Test
    public void shieldTechnicianCountsTemporaryAndPermanentShieldGrantsToOtherAlliesAndTransforms() {
        fund(a, 10, YELLOW, 2);
        CinderMilitant ally = board(new CinderMilitant(g, a.getId()), a);
        ShieldTechnician tech = f.hand(new ShieldTechnician(g, a.getId()), a);

        // Playing ShieldTechnician ({Y}{Y}) grants +1{S} permanent to ally -> 1/5 Transform progress.
        g.playCard(a.getId(), tech.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(1, tech.getTransformProgress().total());

        // Self-shield on ShieldTechnician itself must NOT count toward "to other allied units".
        MulticolorEffects.grantShield(g, a.getId(), tech.getId(), 3, true);
        g.flushFacts();
        assertEquals(1, tech.getTransformProgress().total());

        // ProtectiveField at 1{Y} grants temporary 1{S} until end of turn -> counts for +1 (2/5)!
        a.knowledgePool.put(YELLOW, 1);
        ProtectiveField tempField = f.hand(new ProtectiveField(g, a.getId()), a);
        Types.Targeting pfGroup = tempField.toCardMessage().getPlayable().getPlayTargets(0);
        g.playCard(a.getId(), tempField.getId(), selections(selectGroup(pfGroup, ally.getId())));
        resolveTop();
        assertEquals(2, tech.getTransformProgress().total());

        // ProtectiveField at 2{Y} grants lasting 1{S} -> counts for +1 (3/5)!
        a.knowledgePool.put(YELLOW, 2);
        ProtectiveField permField = f.hand(new ProtectiveField(g, a.getId()), a);
        Types.Targeting pfGroup2 = permField.toCardMessage().getPlayable().getPlayTargets(0);
        g.playCard(a.getId(), permField.getId(), selections(selectGroup(pfGroup2, ally.getId())));
        resolveTop();
        assertEquals(3, tech.getTransformProgress().total());

        // ShieldDome grants +2{S} temporary to each allied unit (grants +2 to ally, ignoring tech itself) -> 5/5!
        ShieldDome dome = f.hand(new ShieldDome(g, a.getId()), a);
        g.playCard(a.getId(), dome.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();
        assertTrue(g.getCard(tech.getId()) instanceof BarrierEngineer);
    }


    @Test
    public void suppressStacksCountersBlocksNormalRefreshAndDecrementsOnMobilize() {
        fund(a, 10, YELLOW, 3);
        CinderMilitant enemy = board(new CinderMilitant(g, b.getId()), b);
        ExclusionOrder prohibit = f.hand(new ExclusionOrder(g, a.getId()), a);
        Types.Targeting group = prohibit.toCardMessage().getPlayable().getPlayTargets(0);

        g.playCard(a.getId(), prohibit.getId(), selections(selectGroup(group, enemy.getId())));
        resolveTop();
        assertTrue(enemy.isDepleted());
        assertTrue(enemy.hasCounters("suppression", 2));
        assertFalse(enemy.hasCounters("suppression", 3));

        b.newTurn();
        assertTrue(enemy.isDepleted());
        assertTrue(enemy.hasCounters("suppression", 1));
        assertFalse(enemy.hasCounters("suppression", 2));

        g.mobilize(b.getId(), UUID.randomUUID(), 1);
        assertTrue(enemy.isDepleted());
        assertFalse(enemy.hasCounters("suppression", 1));

        g.mobilize(b.getId(), UUID.randomUUID(), 1);
        assertFalse(enemy.isDepleted());
    }


    @Test
    public void interdictionDynamicTargetBoundsRequireOneTargetBelowFourYellowAndAllowZeroToTwoAtFourYellow() {
        fund(a, 10, YELLOW, 2);
        CinderMilitant enemy1 = board(new CinderMilitant(g, b.getId()), b);
        CinderMilitant enemy2 = board(new CinderMilitant(g, b.getId()), b);

        Interdiction atTwoYellow = f.hand(new Interdiction(g, a.getId()), a);
        Types.Targeting groupAtTwo = atTwoYellow.toCardMessage().getPlayable().getPlayTargets(0);
        assertEquals(1, groupAtTwo.getMinTargets());
        assertEquals(1, groupAtTwo.getMaxTargets());
        assertThrows(
                IllegalGameActionException.class,
                () -> g.playCard(a.getId(), atTwoYellow.getId(), selections(selectGroup(groupAtTwo))));
        assertThrows(
                IllegalGameActionException.class,
                () -> g.playCard(a.getId(), atTwoYellow.getId(),
                        selections(selectGroup(groupAtTwo, enemy1.getId(), enemy2.getId()))));

        a.knowledgePool.put(YELLOW, 4);
        Types.Targeting groupAtFour = atTwoYellow.toCardMessage().getPlayable().getPlayTargets(0);
        assertEquals(0, groupAtFour.getMinTargets());
        assertEquals(2, groupAtFour.getMaxTargets());
        g.playCard(a.getId(), atTwoYellow.getId(),
                selections(selectGroup(groupAtFour, enemy1.getId(), enemy2.getId())));
        resolveTop();
        assertTrue(enemy1.hasCounters("suppression", 1));
        assertFalse(enemy1.hasCounters("suppression", 2));
        assertTrue(enemy2.hasCounters("suppression", 1));
        assertFalse(enemy2.hasCounters("suppression", 2));
        assertTrue(enemy1.isDepleted());
        assertTrue(enemy2.isDepleted());
    }


    @Test
    public void retaliateFiresMobilizeWhenSurvivingCombatAsBlockerAndTriggersCombatIntelligenceCenter() {
        SecurityOfficer officer = board(new SecurityOfficer(g, a.getId()), a);
        CinderMilitant depletedAlly = board(new CinderMilitant(g, a.getId()), a);
        depletedAlly.deplete();
        assertTrue(officer.text.contains("Retaliate:"));
        assertTrue(officer.hasKeyword(Card.Keyword.Retaliate));
        assertTrue(officer.toCardMessage().getAbilityKeywordsList().contains("Retaliate"));
        board(new CombatIntelligenceCenter(g, a.getId()), a);

        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        g.selectAttackers(a.getId(), new Types.AttackerAssignment[]{assignAttack(officer, b.getId())});
        g.changePhase();
        g.selectBlockers(b.getId(), new Types.BlockerAssignment[0]);
        g.changePhase();
        assertTrue("Attacking must not fire blocker-only Retaliate Mobilize 1", depletedAlly.isDepleted());
        officer.readyIndependently();

        Card attacker = board(UnitToken.Zombie_2_2(g, b.getId()), b);
        int deckBeforeBlock = a.deck.size();
        f.setPhase(Types.Phase.ATTACK, b.getId(), b.getId());
        g.selectAttackers(b.getId(), new Types.AttackerAssignment[]{assignAttack(attacker, a.getId())});
        g.changePhase();
        g.selectBlockers(a.getId(), new Types.BlockerAssignment[]{assignBlock(officer, attacker)});
        g.changePhase();
        g.flushFacts();

        assertEquals(Play, officer.zone);
        assertEquals(2, officer.getHealth());
        assertFalse("SecurityOfficer Retaliate Mobilize 1 readies depletedAlly", depletedAlly.isDepleted());
        assertEquals(1, officer.getTransformProgress().total());
        assertEquals("Combat Intelligence Center draws 1 card on first surviving blocker",
                deckBeforeBlock - 1, a.deck.size());
    }

}
