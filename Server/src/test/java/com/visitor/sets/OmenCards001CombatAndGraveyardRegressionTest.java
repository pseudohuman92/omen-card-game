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
public class OmenCards001CombatAndGraveyardRegressionTest extends OmenCards001TestSupport {

    @Test
    public void killerUnusedBeforeAlphaToApexTransformRemainsActivatableOnce() throws Exception {
        fund(a, 10, GREEN, 3);
        AlphaPredator alpha = board(new AlphaPredator(g, a.getId()), a);
        CinderMilitant victim1 = board(new CinderMilitant(g, b.getId()), b);
        CinderMilitant victim2 = board(new CinderMilitant(g, b.getId()), b);
        CinderMilitant victim3 = board(new CinderMilitant(g, b.getId()), b);

        // Kill victim1 via normal combat (no Killer activation).
        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        g.selectAttackers(a.getId(), new Types.AttackerAssignment[]{assignAttack(alpha, b.getId())});
        g.changePhase(); // ATTACK_PLAY -> BLOCK
        g.selectBlockers(b.getId(), new Types.BlockerAssignment[]{assignBlock(victim1, alpha)});
        g.changePhase(); // BLOCK_PLAY -> combat damage -> MAIN_AFTER
        assertEquals(Discard_Pile, victim1.zone);
        assertFalse(isKillerUsed(alpha.getId()));
        alpha.readyIndependently();
        alpha.damagable.clearAttackHistory();

        // Kill victim2 via normal combat -> reaches 2 combat kills and transforms into ApexPredator at checkpoint!
        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        g.selectAttackers(a.getId(), new Types.AttackerAssignment[]{assignAttack(alpha, b.getId())});
        g.changePhase();
        g.selectBlockers(b.getId(), new Types.BlockerAssignment[]{assignBlock(victim2, alpha)});
        g.changePhase();
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();
        assertEquals(0, g.pendingTransformCount());
        Card transformed = g.getCard(alpha.getId());
        assertTrue(transformed instanceof ApexPredator);
        assertEquals(6, transformed.getAttack());
        assertTrue(transformed.hasKeyword(Trample));
        assertEquals(2, transformed.getKeywordValue(Regenerate));

        // Ready ApexPredator in MAIN_BEFORE: Killer was NOT used before Transform, so ApexPredator can activate it once!
        transformed.readyIndependently();
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());
        assertFalse(isKillerUsed(transformed.getId()));
        assertTrue(transformed.hasKeyword(Killer));
        assertTrue(transformed.canActivate());

        Types.TargetingAbility killerAbility = transformed.toCardMessage().getActivatable().getActivateTargets(0);
        Types.Targeting killerTarget = killerAbility.getTargetsList().stream()
                .filter(t -> t.getMaxTargets() > 0).findFirst().get();
        g.activateCard(a.getId(), transformed.getId(), UUID.fromString(killerAbility.getId()),
                selections(selectGroup(killerTarget, victim3.getId())));
        resolveTop();
        assertEquals(Discard_Pile, victim3.zone);
        assertTrue(isKillerUsed(transformed.getId()));
        assertFalse("Killer keyword suppressed once used for this battlefield entry", transformed.hasKeyword(Killer));
        transformed.readyIndependently();
        assertFalse("ApexPredator cannot activate Killer a second time in same entry", transformed.canActivate());
    }


    @Test
    public void killerUsedBeforeAlphaToApexTransformStaysConsumedUntilLeaveAndReenterPlay() throws Exception {
        fund(a, 10, GREEN, 3);
        AlphaPredator alpha = board(new AlphaPredator(g, a.getId()), a);
        CinderMilitant victim1 = board(new CinderMilitant(g, b.getId()), b);
        CinderMilitant victim2 = board(new CinderMilitant(g, b.getId()), b);
        CinderMilitant victim3 = board(new CinderMilitant(g, b.getId()), b);

        // Kill victim1 by activating AlphaPredator's Killer ability!
        Types.TargetingAbility killerAbility = alpha.toCardMessage().getActivatable().getActivateTargets(0);
        Types.Targeting killerTarget = killerAbility.getTargetsList().stream()
                .filter(t -> t.getMaxTargets() > 0).findFirst().get();
        g.activateCard(a.getId(), alpha.getId(), UUID.fromString(killerAbility.getId()),
                selections(selectGroup(killerTarget, victim1.getId())));
        resolveTop();
        assertEquals(Discard_Pile, victim1.zone);
        assertTrue(isKillerUsed(alpha.getId()));
        assertFalse(alpha.hasKeyword(Killer));

        // Ready AlphaPredator and kill victim2 via normal combat -> transforms into ApexPredator at checkpoint.
        alpha.readyIndependently();
        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        g.selectAttackers(a.getId(), new Types.AttackerAssignment[]{assignAttack(alpha, b.getId())});
        g.changePhase();
        g.selectBlockers(b.getId(), new Types.BlockerAssignment[]{assignBlock(victim2, alpha)});
        g.changePhase();
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();
        assertEquals(0, g.pendingTransformCount());

        Card apex = g.getCard(alpha.getId());
        assertTrue(apex instanceof ApexPredator);
        apex.readyIndependently();
        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());

        // 2026-12-10 Ruling #2: Killer usage persists across Transform on the same battlefield entry!
        assertTrue(isKillerUsed(apex.getId()));
        assertFalse("ApexPredator must not regain Killer when AlphaPredator already consumed it", apex.canActivate());
        assertThrows(
                IllegalGameActionException.class,
                () -> g.activateCard(a.getId(), apex.getId(), UUID.randomUUID(), new Arraylist<>()));

        // Leaving Play and re-entering Play creates a new battlefield entry, resetting Killer eligibility!
        long genBefore = apex.getBattlefieldGeneration();
        apex.moveToZone(Hand);
        assertFalse(isKillerUsed(apex.getId()));
        a.addEnergy(10, false);
        g.playCard(a.getId(), apex.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(Play, apex.zone);
        assertTrue(apex.getBattlefieldGeneration() > genBefore);
        assertTrue(apex.hasKeyword(Killer));
        assertTrue("Re-entered ApexPredator can activate Killer on its new entry", apex.canActivate());
        assertNotNull(victim3);
    }


    @Test
    public void mortuaryReanimatorExcludesLethalDamageEnemiesZombieTokensAndZombieAmalgam() {
        ZombieAmalgam amalgamCheck = new ZombieAmalgam(g, a.getId());
        assertEquals(3, amalgamCheck.getAttack());
        assertEquals(4, amalgamCheck.getHealth());
        assertTrue(amalgamCheck.hasSubtype(Undead));
        assertTrue(amalgamCheck.hasSubtype(Zombie));
        assertTrue(amalgamCheck.hasSubtype(Amalgam));

        board(new MortuaryReanimator(g, a.getId()), a);

        // 1) Lethal-damage allied non-Zombie death (health <= 0) must NOT create a Zombie.
        CinderMilitant burned = board(new CinderMilitant(g, a.getId()), a);
        g.dealDamage(burned.getId(), burned.getId(), 1);
        g.flushFacts();
        assertEquals(Discard_Pile, burned.zone);
        assertEquals(1, a.playArea.size());

        // 2) Enemy non-Zombie unit destroyed above 0{H} must NOT create a Zombie.
        CinderMilitant enemy = board(new CinderMilitant(g, b.getId()), b);
        g.destroy(enemy.getId());
        g.flushFacts();
        assertEquals(1, a.playArea.size());

        // 3) Allied Zombie Amalgam destroyed above 0{H}: ZombieAmalgam's own death trigger creates 2 Zombies
        //    (playArea = Ressurrector + 2 Zombies = 3, NOT 4), proving Mortuary Reanimator did NOT trigger!
        ZombieAmalgam amalgam = board(new ZombieAmalgam(g, a.getId()), a);
        g.destroy(amalgam.getId());
        g.flushFacts();
        assertEquals(Discard_Pile, amalgam.zone);
        assertEquals(3, a.playArea.size());

        // 4) Allied Zombie tokens destroyed above 0{H} must NOT trigger Mortuary Reanimator either!
        Card spawnedZombie1 = a.playArea.get(1);
        Card spawnedZombie2 = a.playArea.get(2);
        g.destroy(spawnedZombie1.getId());
        g.destroy(spawnedZombie2.getId());
        g.flushFacts();
        assertEquals(1, a.playArea.size());

        // 5) Allied non-Zombie unit destroyed/sacrificed above 0{H} DOES create a 2/2 Zombie!
        CinderMilitant validSacrifice = board(new CinderMilitant(g, a.getId()), a);
        g.destroy(validSacrifice.getId());
        g.flushFacts();
        assertEquals(2, a.playArea.size());
        Card spawned = a.playArea.get(1);
        assertEquals("Zombie", spawned.name);
        assertEquals(2, spawned.getAttack());
        assertEquals(2, spawned.getHealth());
        assertTrue(spawned.hasSubtype(Zombie));
    }


    @Test
    public void mortuaryReanimatorTriggersUncappedWheneverEligibleAlliedNonZombieDiesAboveZeroHealth() {
        board(new MortuaryReanimator(g, a.getId()), a);
        CinderMilitant first = board(new CinderMilitant(g, a.getId()), a);
        CinderMilitant second = board(new CinderMilitant(g, a.getId()), a);

        g.destroy(first.getId());
        g.flushFacts();
        assertEquals(3, a.playArea.size()); // Ressurrector + second + Zombie #1.

        g.destroy(second.getId());
        g.flushFacts();
        assertEquals("Uncapped Whenever trigger spawns Zombie #2 on second eligible death", 3, a.playArea.size());
        assertEquals("Zombie", a.playArea.get(1).name);
        assertEquals("Zombie", a.playArea.get(2).name);
    }


    @Test
    public void newlyDeployedUnitWithoutBlitzCanActivateUseAbilityAtSlowSpeedOnEntryTurn() {
        fund(a, 10, BLUE, 3);
        QuantumTechnician tech = f.hand(new QuantumTechnician(g, a.getId()), a);
        g.playCard(a.getId(), tech.getId(), new Arraylist<>());
        resolveTop();
        assertEquals(Play, tech.zone);

        f.setPhase(Types.Phase.ATTACK, a.getId(), a.getId());
        assertFalse("Newly deployed unit without Blitz cannot attack", tech.canAttack());

        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());
        assertTrue("Deployment sickness must not block {Use} activated ability", tech.canActivate());
        UUID abilityId = UUID.fromString(tech.toCardMessage().getActivatable().getActivateTargets(0).getId());
        int energyBefore = a.getEnergy();
        g.activateCard(a.getId(), tech.getId(), abilityId, new Arraylist<>());
        assertTrue(tech.isDepleted());
        assertEquals(1, tech.getTransformProgress().total());
        resolveTop();
        assertEquals(energyBefore + 1, a.getEnergy());
    }


    @Test
    public void unitUseActivatedAbilitiesEnforceSlowTimingRejectingAttackPlayAndNonEmptyStack() {
        fund(a, 10, BLUE, 3);
        a.knowledgePool.put(PURPLE, 2);
        a.knowledgePool.put(GREEN, 2);
        QuantumTechnician tech = board(new QuantumTechnician(g, a.getId()), a);
        CorpseAssimilator grafter = board(new CorpseAssimilator(g, a.getId()), a);
        CinderMilitant corpse = discard(new CinderMilitant(g, a.getId()), a);

        UUID techAbility = UUID.fromString(tech.toCardMessage().getActivatable().getActivateTargets(0).getId());
        Types.TargetingAbility grafterAbility = grafter.toCardMessage().getActivatable().getActivateTargets(0);
        UUID grafterAbilityId = UUID.fromString(grafterAbility.getId());

        assertTrue(tech.canActivate(techAbility));
        assertTrue(grafter.canActivate(grafterAbilityId));

        f.setPhase(Types.Phase.ATTACK_PLAY, a.getId(), a.getId());
        assertFalse(tech.canActivate(techAbility));
        assertFalse(grafter.canActivate(grafterAbilityId));
        assertThrows(
                IllegalGameActionException.class,
                () -> g.activateCard(a.getId(), tech.getId(), techAbility, new Arraylist<>()));
        assertThrows(
                IllegalGameActionException.class,
                () -> g.activateCard(a.getId(), grafter.getId(), grafterAbilityId,
                        selections(selectGroup(grafterAbility.getTargets(0), corpse.getId()))));

        f.setPhase(Types.Phase.MAIN_BEFORE, a.getId(), a.getId());
        AcceleratedCalibration fastAction = f.hand(new AcceleratedCalibration(g, a.getId()), a);
        g.playCard(a.getId(), fastAction.getId(), new Arraylist<>());
        g.pass(b.getId());
        assertEquals(a.getId(), g.activePlayer);
        assertEquals(1, g.toGameState(a.getId(), false).getStackCount());
        assertFalse(tech.canActivate(techAbility));
        assertThrows(
                IllegalGameActionException.class,
                () -> g.activateCard(a.getId(), tech.getId(), techAbility, new Arraylist<>()));
    }


    @Test
    public void soulArchivistCountsExternalDiscardToHandReturnsAndSharesOncePerTurnAcrossKeeperTransform() throws Exception {
        fund(a, 10, PURPLE, 3);
        SoulArchivist archivist = board(new SoulArchivist(g, a.getId()), a);
        CinderMilitant fodder1 = board(new CinderMilitant(g, a.getId()), a);
        CinderMilitant corpse2 = discard(new CinderMilitant(g, a.getId()), a);
        CinderMilitant corpse3 = discard(new CinderMilitant(g, a.getId()), a);

        g.destroy(fodder1.getId());
        g.flushFacts();
        assertEquals(1, archivist.getTransformProgress().total());

        if (corpse2.zone != Discard_Pile) discard(corpse2, a);
        if (corpse3.zone != Discard_Pile) discard(corpse3, a);
        GraveRetrieval retrieval = f.hand(new GraveRetrieval(g, a.getId()), a);
        List<Types.Targeting> groups = retrieval.toCardMessage().getPlayable().getPlayTargetsList();
        g.playCard(a.getId(), retrieval.getId(), selections(
                selectGroup(groups.get(0), corpse2.getId()),
                selectGroup(groups.get(1), corpse3.getId())));
        resolveTop();
        assertEquals(Hand, corpse2.zone);
        assertEquals(Hand, corpse3.zone);
        assertEquals(1, g.pendingTransformCount());
        g.changePhase();

        Card keeper = g.getCard(archivist.getId());
        assertTrue("External discard-to-hand returns must transform SoulArchivist into KeeperoftheDead",
                keeper instanceof KeeperoftheDead);

        a.discardPile.clear();
        CinderMilitant extraCorpse = discard(new CinderMilitant(g, a.getId()), a);
        CinderMilitant sameTurnDeath = board(new CinderMilitant(g, a.getId()), a);
        g.destroy(sameTurnDeath.getId());
        g.flushFacts();
        assertEquals("KeeperoftheDead inherits same-turn once-per-turn usage across Transform",
                Discard_Pile, extraCorpse.zone);
        assertEquals(Discard_Pile, sameTurnDeath.zone);

        advanceGlobalTurnAndStart(a);
        CinderMilitant nextTurnDeath = board(new CinderMilitant(g, a.getId()), a);
        g.destroy(nextTurnDeath.getId());
        g.flushFacts();
        assertEquals(Hand, extraCorpse.zone);
    }


    @Test
    public void bloodPriceLosesZeroHealthWhenDrawingNullCostTomeAndPrintedCostWhenDrawingPlayableCard() {
        board(new BloodPrice(g, a.getId()), a);
        a.deck.clear();
        ExperimentalDrone threeCost = new ExperimentalDrone(g, a.getId());
        threeCost.zone = Deck;
        Bioinformatics tome = new Bioinformatics(g, a.getId());
        tome.zone = Deck;
        a.deck.add(tome);
        a.deck.add(threeCost);
        CinderMilitant filler = new CinderMilitant(g, a.getId());
        filler.zone = Deck;
        a.deck.add(filler);

        int healthBeforeTome = a.damagable.getHealth();
        g.publishFact(TestFacts.turnStart(a.getId()), true);
        assertEquals(Hand, tome.zone);
        assertEquals("Drawing a Tome with Blood Price must lose 0 Health", healthBeforeTome, a.damagable.getHealth());

        g.publishFact(TestFacts.turnStart(a.getId()), true);
        assertEquals(Hand, threeCost.zone);
        assertEquals("Drawing a {3}-cost unit loses 3 Health", healthBeforeTome - 3, a.damagable.getHealth());
    }


    @Test
    public void fullTargetInvalidationSkipsPrintedDebtOnPureTargetedActionWhilePreservingPartialResolutionDraw() {
        fund(a, 10, PURPLE, 3);
        a.knowledgePool.put(BLUE, 2);
        a.knowledgePool.put(GREEN, 2);

        CinderMilitant corpse = discard(new CinderMilitant(g, a.getId()), a);
        ForbiddenResurrection resurrection = f.hand(new ForbiddenResurrection(g, a.getId()), a);
        Types.Targeting resTarget = resurrection.toCardMessage().getPlayable().getPlayTargets(0);
        g.playCard(a.getId(), resurrection.getId(), selections(selectGroup(resTarget, corpse.getId())));
        a.discardPile.remove(corpse);
        corpse.zone = Base.Zone.None;
        resolveTop();
        assertEquals(Discard_Pile, resurrection.zone);
        assertEquals("Full target invalidation skips printed Debt 3", 0, g.getDebtDue(a.getId()));

        CinderMilitant doomedAlly = board(new CinderMilitant(g, a.getId()), a);
        EvolutionaryInsight insight = f.hand(new EvolutionaryInsight(g, a.getId()), a);
        Types.Targeting insightTarget = insight.toCardMessage().getPlayable().getPlayTargetsList().stream()
                .filter(t -> t.getMaxTargets() > 0).findFirst().get();
        int deckBefore = a.deck.size();
        g.playCard(a.getId(), insight.getId(), selections(selectGroup(insightTarget, doomedAlly.getId())));
        g.destroy(doomedAlly.getId());
        g.flushFacts();
        assertEquals(Discard_Pile, doomedAlly.zone);
        resolveTop();
        assertEquals("Untargeted draw still resolves under partial target invalidation",
                deckBefore - 2, a.deck.size());
    }

}
