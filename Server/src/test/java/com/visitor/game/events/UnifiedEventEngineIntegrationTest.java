package com.visitor.game.events;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.Types;
import com.visitor.sets.base.Stormtrooper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static com.visitor.game.parts.Base.Zone.*;
import static org.junit.Assert.*;

/**
 * Consolidated real-engine regression suite for OMEN-EVENT-001 covering:
 * - Full declarative StagedGamePlan & StagedDamagePlan commit/rollback
 * - Live coordinator routing for draws, damage, and zone/death transitions
 * - Mandatory/optional replacement ordering, depth-first child expansion, lineage consumption
 * - Lifecycle-A preference resets (exit, control change, Transform)
 * - Shield, Trample spillover, Lifelink, Drain, Deadly, deck-out, simultaneous death, and cancellation.
 */
public class UnifiedEventEngineIntegrationTest {

    private GameTestFixture f;

    @Before
    public void setUp() {
        f = new GameTestFixture();
    }

    @After
    public void tearDown() throws Exception {
        f.close();
    }

    private void onMatchThread(Runnable action) {
        f.game.executeAction(action).join();
    }

    private Unit unit(String name, int attack, int health, int shield, UUID owner) {
        return new Unit(f.game, name, 1, new CounterMap<>(), "", attack, health, shield, owner) {};
    }

    private Asset asset(String name, UUID owner) {
        return new Asset(f.game, name, 1, new CounterMap<>(), "", owner) {};
    }

    private static <A extends EventAttempt> EventAbilities.Replacement<A> replacement(
            UUID abilityId, UUID sourceId, Class<A> type,
            java.util.function.BiPredicate<A, EventAbilities.RulesView> applies,
            java.util.function.BiFunction<A, EventAbilities.RulesView, ReplacementResult> propose) {
        return new EventAbilities.Replacement<A>() {
            @Override public UUID id() { return abilityId; }
            @Override public UUID sourceCardId() { return sourceId; }
            @Override public SourcePolicy sourcePolicy() { return SourcePolicy.WHILE_IN_PLAY; }
            @Override public Class<A> attemptType() { return type; }
            @Override public boolean applies(A attempt, EventAbilities.RulesView before) { return applies.test(attempt, before); }
            @Override public ReplacementResult propose(A attempt, EventAbilities.RulesView before) { return propose.apply(attempt, before); }
        };
    }

    @Test
    public void stagedGamePlanCommitsActiveAndInactiveZonesResourcesAndFactsAtomically() {
        Unit doomed = f.play(unit("Doomed", 2, 2, 0, f.player.getId()), f.player);
        Unit incoming = f.hand(unit("Incoming", 3, 3, 0, f.player.getId()), f.player);
        UUID topDeckId = f.player.deck.get(0).getId();
        int initialHealth = f.player.damagable.getHealth();
        int initialEnergy = f.player.getRegularEnergy();
        int initialRed = f.player.getKnowledgeCount(Types.Knowledge.RED);

        onMatchThread(() -> {
            StagedGamePlan plan = f.game.beginStagedGamePlan();
            EventCause rule = new EventCause(EventCause.Kind.RULE, null, null);
            plan.stageMoveCard(doomed.getId(), f.player.getId(), Discard_Pile, false, rule, null, false);
            plan.stageMoveCard(incoming.getId(), f.player.getId(), Play, false, rule, null, false);
            plan.stageMoveCard(topDeckId, f.player.getId(), Hand, false, rule, null, false);
            plan.stageHealthDelta(f.player.getId(), 3);
            plan.stageEnergyDelta(f.player.getId(), 2, false);
            plan.stageKnowledgeAdd(f.player.getId(), Types.Knowledge.RED, 1);
            plan.bufferOutboundMessage(f.player.getId(),
                    ServerGameMessages.ServerGameMessage.newBuilder()
                            .setUpdateGameStateP(ServerGameMessages.UpdateGameStateP.newBuilder()
                                    .setGame(f.game.toGameState(f.player.getId(), false))).build());

            StagedGamePlan.CommitLog log = plan.seal();
            f.game.commitStagedGamePlan(log);
        });

        assertEquals(Discard_Pile, doomed.zone);
        assertEquals(Play, incoming.zone);
        assertEquals(Hand, f.game.getCard(topDeckId).zone);
        assertEquals(initialHealth + 3, f.player.damagable.getHealth());
        assertEquals(initialEnergy + 2, f.player.getRegularEnergy());
        assertEquals(initialRed + 1, f.player.getKnowledgeCount(Types.Knowledge.RED));
        assertTrue(f.game.liveEventCoordinator().committedFacts().stream().anyMatch(x -> x instanceof TypedFacts.CardDied));
        assertTrue(f.game.liveEventCoordinator().committedFacts().stream().anyMatch(x -> x instanceof TypedFacts.CardDrawn));
    }

    @Test
    public void stagedGamePlanInvalidLaterChildAbortsEntireParentWithoutMutation() {
        Unit target = f.play(unit("Target", 2, 2, 0, f.player.getId()), f.player);
        int healthBefore = f.player.damagable.getHealth();
        int energyBefore = f.player.getRegularEnergy();
        int factsBefore = f.game.liveEventCoordinator().committedFacts().size();

        onMatchThread(() -> {
            StagedGamePlan plan = f.game.beginStagedGamePlan();
            EventCause rule = new EventCause(EventCause.Kind.RULE, null, null);
            plan.stageMoveCard(target.getId(), f.player.getId(), Discard_Pile, false, rule, null, false);
            plan.stageHealthDelta(f.player.getId(), 4);
            // Invalid later child: spending more energy than available.
            assertThrows(IllegalArgumentException.class,
                    () -> plan.stageEnergyDelta(f.player.getId(), -(energyBefore + 10), false));
            // Sealing an invalidated plan must fail closed.
            assertThrows(IllegalStateException.class, plan::seal);
        });

        assertEquals(Play, target.zone);
        assertTrue(f.player.playArea.contains(target));
        assertEquals(healthBefore, f.player.damagable.getHealth());
        assertEquals(energyBefore, f.player.getRegularEnergy());
        assertEquals(factsBefore, f.game.liveEventCoordinator().committedFacts().size());
    }

    @Test
    public void stagedDamagePlanPreservesShieldAbsorptionAndZeroDamageEmitsNoFact() {
        Unit attacker = f.play(unit("Attacker", 3, 3, 0, f.player.getId()), f.player);
        Unit shielded = f.play(unit("Shielded", 2, 4, 3, f.opponent.getId()), f.opponent);

        onMatchThread(() -> {
            StagedGamePlan plan = f.game.beginStagedGamePlan();
            plan.stageDamage(attacker.getId(), shielded.getId(), 3, false, true);
            StagedGamePlan.CommitLog log = plan.seal();
            assertEquals(1, log.damageResult.packets.size());
            assertEquals(3, log.damageResult.packets.get(0).absorbed);
            assertEquals(0, log.damageResult.packets.get(0).dealt);
            assertTrue(log.damageResult.packets.get(0).survived);
            assertFalse(log.damageResult.packets.get(0).lethal);
            assertTrue(log.facts.isEmpty());
        });
    }

    @Test
    public void stagedDamagePlanPreservesTrampleSpilloverLifelinkAndDrain() {
        Unit attacker = f.play(unit("Titan", 6, 6, 0, f.player.getId()), f.player);
        attacker.addKeyword(Card.Keyword.Trample, false);
        attacker.addKeyword(Card.Keyword.Lifelink, false);
        attacker.addKeyword(Card.Keyword.Drain, false);
        attacker.damagable.loseHealth(3); // 3/6 damaged
        Unit blocker = f.play(unit("Blocker", 1, 2, 0, f.opponent.getId()), f.opponent);
        attacker.setAttacking(f.opponent.getId());

        int pHealthBefore = f.player.damagable.getHealth();
        int oppHealthBefore = f.opponent.damagable.getHealth();

        onMatchThread(() -> {
            StagedGamePlan plan = f.game.beginStagedGamePlan();
            plan.stageDamage(attacker.getId(), blocker.getId(), 6, true, true);
            StagedGamePlan.CommitLog log = plan.seal();
            // 2 packets: 6 combat to blocker (dealt 2, lethal) + 4 Trample spillover to opponent.
            assertEquals(2, log.damageResult.packets.size());
            assertEquals(2, log.damageResult.packets.get(0).dealt);
            assertTrue(log.damageResult.packets.get(0).lethal);
            assertTrue(log.damageResult.packets.get(1).trampleSpillover);
            assertEquals(4, log.damageResult.packets.get(1).dealt);
            assertEquals(f.opponent.getId(), log.damageResult.packets.get(1).targetId);
            assertEquals(oppHealthBefore - 4, (int) log.damageResult.finalPlayerHealth.get(f.opponent.getId()));
            // Lifelink gained 2 (from blocker) + 4 (from spillover) = 6
            assertEquals(pHealthBefore + 6, (int) log.damageResult.finalPlayerHealth.get(f.player.getId()));
            // Drain healed up to missing health (3)
            assertFalse(log.damageResult.drainHeals.isEmpty());
            assertTrue(log.damageResult.lethalUnits.contains(blocker.getId()));
        });
    }

    @Test
    public void stagedDamagePlanPreservesDeadlyCombatLethality() {
        Unit viper = f.play(unit("Viper", 1, 1, 0, f.player.getId()), f.player);
        viper.addKeyword(Card.Keyword.Deadly, false);
        Unit giant = f.play(unit("Giant", 5, 6, 0, f.opponent.getId()), f.opponent);

        onMatchThread(() -> {
            StagedGamePlan plan = f.game.beginStagedGamePlan();
            plan.stageDamage(viper.getId(), giant.getId(), 1, true, true);
            StagedGamePlan.CommitLog log = plan.seal();
            assertTrue(log.damageResult.lethalUnits.contains(giant.getId()));
            assertFalse(log.damageResult.packets.get(0).survived);
        });
    }

    @Test
    public void stagedGamePlanPublishesDamageFactsBeforeResultingDeathFacts() {
        Unit source = f.play(unit("Mage", 3, 3, 0, f.player.getId()), f.player);
        Unit victim = f.play(unit("Victim", 1, 2, 0, f.opponent.getId()), f.opponent);

        onMatchThread(() -> {
            StagedGamePlan plan = f.game.beginStagedGamePlan();
            EventCause combat = new EventCause(EventCause.Kind.COMBAT, source.getId(), null);
            plan.stageDamage(source.getId(), victim.getId(), 2, true, true);
            plan.stageMoveCard(victim.getId(), f.opponent.getId(), Discard_Pile, false, combat, source.getId(), false);
            StagedGamePlan.CommitLog log = plan.seal();
            int dmgIdx = -1, dieIdx = -1;
            for (int i = 0; i < log.facts.size(); i++) {
                if (log.facts.get(i) instanceof TypedFacts.DamageDealt) dmgIdx = i;
                if (log.facts.get(i) instanceof TypedFacts.CardDied) dieIdx = i;
            }
            assertTrue("DamageDealt must exist", dmgIdx >= 0);
            assertTrue("CardDied must exist", dieIdx >= 0);
            assertTrue("DamageDealt must precede CardDied", dmgIdx < dieIdx);
        });
    }

    @Test
    public void liveCoordinatorBaselineDrawParityWithNoReplacements() {
        int handBefore = f.player.hand.size();
        int deckBefore = f.player.deck.size();
        onMatchThread(() -> {
            Arraylist<UUID> drawn = f.game.draw(f.player.getId(), 2);
            assertEquals(2, drawn.size());
        });
        assertEquals(handBefore + 2, f.player.hand.size());
        assertEquals(deckBefore - 2, f.player.deck.size());
    }

    @Test
    public void liveCoordinatorMandatoryDrawDoublerExpandsDepthFirstWithInheritedLineage() {
        Asset doubler = f.play(asset("DrawDoubler", f.player.getId()), f.player);
        UUID abilityId = UUID.randomUUID();
        f.game.registerLiveMandatoryReplacement(doubler, replacement(
                abilityId, doubler.getId(), TypedAttempts.DrawOne.class,
                (draw, view) -> draw.playerId().equals(f.player.getId()),
                (draw, view) -> ReplacementResult.expand(Arrays.asList(
                        new TypedAttempts.DrawOne(EventId.fresh(), draw.id(), draw.cause(), draw.playerId()),
                        new TypedAttempts.DrawOne(EventId.fresh(), draw.id(), draw.cause(), draw.playerId())))));

        int handBefore = f.player.hand.size();
        onMatchThread(() -> {
            Arraylist<UUID> drawn = f.game.draw(f.player.getId(), 1);
            assertEquals(2, drawn.size());
        });
        assertEquals(handBefore + 2, f.player.hand.size());
        long drawnFacts = f.game.liveEventCoordinator().committedFacts().stream()
                .filter(fact -> fact instanceof TypedFacts.CardDrawn).count();
        assertEquals(2, drawnFacts);
    }

    @Test
    public void liveCoordinatorTwoChainedMandatoryDrawDoublersApplyInRegistrationOrder() {
        Asset d1 = f.play(asset("Doubler1", f.player.getId()), f.player);
        Asset d2 = f.play(asset("Doubler2", f.player.getId()), f.player);
        f.game.registerLiveMandatoryReplacement(d1, replacement(
                UUID.randomUUID(), d1.getId(), TypedAttempts.DrawOne.class,
                (draw, view) -> draw.playerId().equals(f.player.getId()),
                (draw, view) -> ReplacementResult.expand(Arrays.asList(
                        new TypedAttempts.DrawOne(EventId.fresh(), draw.id(), draw.cause(), draw.playerId()),
                        new TypedAttempts.DrawOne(EventId.fresh(), draw.id(), draw.cause(), draw.playerId())))));
        f.game.registerLiveMandatoryReplacement(d2, replacement(
                UUID.randomUUID(), d2.getId(), TypedAttempts.DrawOne.class,
                (draw, view) -> draw.playerId().equals(f.player.getId()),
                (draw, view) -> ReplacementResult.expand(Arrays.asList(
                        new TypedAttempts.DrawOne(EventId.fresh(), draw.id(), draw.cause(), draw.playerId()),
                        new TypedAttempts.DrawOne(EventId.fresh(), draw.id(), draw.cause(), draw.playerId())))));

        int handBefore = f.player.hand.size();
        onMatchThread(() -> {
            Arraylist<UUID> drawn = f.game.draw(f.player.getId(), 1);
            assertEquals(4, drawn.size());
        });
        assertEquals(handBefore + 4, f.player.hand.size());
    }

    @Test
    public void liveCoordinatorPreventedDrawDoesNotCauseDeckOut() {
        Asset preventer = f.play(asset("DrawPreventer", f.player.getId()), f.player);
        f.game.registerLiveMandatoryReplacement(preventer, replacement(
                UUID.randomUUID(), preventer.getId(), TypedAttempts.DrawOne.class,
                (draw, view) -> draw.playerId().equals(f.player.getId()),
                (draw, view) -> ReplacementResult.prevent()));

        f.player.deck.clear();
        onMatchThread(() -> {
            Arraylist<UUID> drawn = f.game.draw(f.player.getId(), 1);
            assertTrue(drawn.isEmpty());
        });
        assertFalse("Prevented draw from empty deck must not cause deck-out", f.game.isEnded());
        assertTrue(f.game.liveEventCoordinator().committedFacts().isEmpty());
    }

    @Test
    public void liveCoordinatorRedirectedDestroyToPurgeLeavesPlayOnceWithNoDeathFact() {
        Asset exiler = f.play(asset("RestInPurge", f.player.getId()), f.player);
        Unit victim = f.play(unit("Victim", 2, 2, 0, f.opponent.getId()), f.opponent);
        AtomicInteger legacyDeaths = new AtomicInteger();
        Asset watcher = f.play(new Asset(f.game, "DeathWatcher", 1, new CounterMap<>(), "", f.player.getId()) {
            { triggering.addEventChecker(EventChecker.deathChecker(f.game, this, c -> legacyDeaths.incrementAndGet())); }
        }, f.player);
        watcher.enterPlay();

        f.game.registerLiveMandatoryReplacement(exiler, replacement(
                UUID.randomUUID(), exiler.getId(), TypedAttempts.MoveCard.class,
                (move, view) -> move.cardId().equals(victim.getId())
                        && Play.name().equals(move.fromZone()) && Discard_Pile.name().equals(move.toZone()),
                (move, view) -> ReplacementResult.rewrite(new TypedAttempts.MoveCard(
                        EventId.fresh(), move.id(), move.cause(), move.affectedPlayer(),
                        move.cardId(), move.fromZone(), None.name()))));

        long genBefore = victim.getBattlefieldGeneration();
        onMatchThread(() -> {
            f.game.destroy(victim.getId());
            f.game.processEvents();
        });

        assertEquals(None, victim.zone);
        assertEquals("LeavePlay must run exactly once", genBefore + 1, victim.getBattlefieldGeneration());
        assertEquals("Redirected death must emit no legacy Death event", 0, legacyDeaths.get());
        assertEquals(0, f.game.liveEventCoordinator().committedFacts().stream()
                .filter(fact -> fact instanceof TypedFacts.CardDied).count());
        assertEquals(1, f.game.liveEventCoordinator().committedFacts().stream()
                .filter(fact -> fact instanceof TypedFacts.CardMoved).count());
    }

    @Test
    public void liveCoordinatorRedirectedDestroyToHandLeavesPlayOnceWithNoDeathFact() {
        Asset saver = f.play(asset("BounceSaver", f.player.getId()), f.player);
        Unit victim = f.play(unit("SavedUnit", 2, 2, 0, f.player.getId()), f.player);

        f.game.registerLiveMandatoryReplacement(saver, replacement(
                UUID.randomUUID(), saver.getId(), TypedAttempts.MoveCard.class,
                (move, view) -> move.cardId().equals(victim.getId()) && Discard_Pile.name().equals(move.toZone()),
                (move, view) -> ReplacementResult.rewrite(new TypedAttempts.MoveCard(
                        EventId.fresh(), move.id(), move.cause(), move.affectedPlayer(),
                        move.cardId(), move.fromZone(), Hand.name()))));

        onMatchThread(() -> f.game.destroy(victim.getId()));
        assertEquals(Hand, victim.zone);
        assertTrue(f.player.hand.contains(victim));
        assertEquals(0, f.game.liveEventCoordinator().committedFacts().stream()
                .filter(fact -> fact instanceof TypedFacts.CardDied).count());
    }

    @Test
    public void liveCoordinatorPreventedDestroyKeepsCardInPlayWithoutCleanupOrDeath() {
        Asset shield = f.play(asset("Indestructible", f.player.getId()), f.player);
        Unit unit = f.play(unit("Stalwart", 2, 2, 0, f.player.getId()), f.player);

        f.game.registerLiveMandatoryReplacement(shield, replacement(
                UUID.randomUUID(), shield.getId(), TypedAttempts.MoveCard.class,
                (move, view) -> move.cardId().equals(unit.getId()) && Discard_Pile.name().equals(move.toZone()),
                (move, view) -> ReplacementResult.prevent()));

        long genBefore = unit.getBattlefieldGeneration();
        onMatchThread(() -> f.game.destroy(unit.getId()));
        assertEquals(Play, unit.zone);
        assertEquals(genBefore, unit.getBattlefieldGeneration());
        assertTrue(f.game.liveEventCoordinator().committedFacts().isEmpty());
    }

    @Test
    public void liveCoordinatorDamagePreventionEmitsNoDamageDealtOrSurvivedTrigger() {
        Asset fog = f.play(asset("Fog", f.player.getId()), f.player);
        Unit source = f.play(unit("Burn", 3, 3, 0, f.opponent.getId()), f.opponent);
        Unit target = f.play(unit("Target", 2, 4, 1, f.player.getId()), f.player);
        AtomicInteger damageTriggers = new AtomicInteger();
        Asset watcher = f.play(new Asset(f.game, "DamageWatcher", 1, new CounterMap<>(), "", f.player.getId()) {
            { triggering.addEventChecker(EventChecker.damageChecker(f.game, this,
                    (s, t, d) -> true, (s, t, d) -> damageTriggers.incrementAndGet())); }
        }, f.player);
        watcher.enterPlay();

        f.game.registerLiveMandatoryReplacement(fog, replacement(
                UUID.randomUUID(), fog.getId(), TypedAttempts.DealDamage.class,
                (dmg, view) -> dmg.targetId().equals(target.getId()),
                (dmg, view) -> ReplacementResult.prevent()));

        onMatchThread(() -> {
            f.game.dealDamage(source.getId(), target.getId(), new Damage(3, true, false));
            f.game.processEvents();
        });

        assertEquals(4, target.getHealth());
        assertEquals(1, target.getShield());
        assertEquals(0, damageTriggers.get());
        assertTrue(f.game.liveEventCoordinator().committedFacts().isEmpty());
    }

    @Test
    public void liveCoordinatorDamageRewriteReducesAmountAndPreservesLethalCheck() {
        Asset armor = f.play(asset("Armor", f.player.getId()), f.player);
        Unit source = f.play(unit("Striker", 4, 4, 0, f.opponent.getId()), f.opponent);
        Unit target = f.play(unit("Defender", 2, 3, 0, f.player.getId()), f.player);

        f.game.registerLiveMandatoryReplacement(armor, replacement(
                UUID.randomUUID(), armor.getId(), TypedAttempts.DealDamage.class,
                (dmg, view) -> dmg.targetId().equals(target.getId()) && dmg.amount() > 0,
                (dmg, view) -> ReplacementResult.rewrite(new TypedAttempts.DealDamage(
                        EventId.fresh(), dmg.id(), dmg.cause(), dmg.affectedPlayer(),
                        dmg.sourceId(), dmg.targetId(), Math.max(0, dmg.amount() - 2), dmg.combat()))));

        onMatchThread(() -> f.game.dealDamage(source.getId(), target.getId(), new Damage(4, true, false)));
        // 4 - 2 = 2 damage -> survives at 1 health instead of dying!
        assertEquals(Play, target.zone);
        assertEquals(1, target.getHealth());
        List<EventFact> facts = f.game.liveEventCoordinator().committedFacts();
        assertEquals(1, facts.size());
        assertEquals(2, ((TypedFacts.DamageDealt) facts.get(0)).actualAmount());
    }

    @Test
    public void liveCoordinatorDamageRedirectionChangesTargetBeforeMutation() {
        Asset redirect = f.play(asset("Redirector", f.player.getId()), f.player);
        Unit source = f.play(unit("Archer", 3, 3, 0, f.opponent.getId()), f.opponent);
        Unit unitA = f.play(unit("UnitA", 2, 5, 0, f.player.getId()), f.player);
        Unit unitB = f.play(unit("UnitB", 2, 5, 0, f.player.getId()), f.player);

        f.game.registerLiveMandatoryReplacement(redirect, replacement(
                UUID.randomUUID(), redirect.getId(), TypedAttempts.DealDamage.class,
                (dmg, view) -> dmg.targetId().equals(unitA.getId()),
                (dmg, view) -> ReplacementResult.rewrite(new TypedAttempts.DealDamage(
                        EventId.fresh(), dmg.id(), dmg.cause(), unitB.controller,
                        dmg.sourceId(), unitB.getId(), dmg.amount(), dmg.combat()))));

        onMatchThread(() -> f.game.dealDamage(source.getId(), unitA.getId(), new Damage(3, true, false)));
        assertEquals(5, unitA.getHealth());
        assertEquals(2, unitB.getHealth());
    }

    @Test
    public void liveCoordinatorTrampleSpilloverIsReplaceableChildAttempt() {
        Asset playerShield = f.play(asset("PlayerBarrier", f.opponent.getId()), f.opponent);
        Unit trampler = f.play(unit("Trampler", 5, 5, 0, f.player.getId()), f.player);
        trampler.addKeyword(Card.Keyword.Trample, false);
        trampler.setAttacking(f.opponent.getId());
        Unit blocker = f.play(unit("SmallBlocker", 1, 2, 0, f.opponent.getId()), f.opponent);
        int oppHealthBefore = f.opponent.damagable.getHealth();

        // Prevent damage targeting the defending player (the Trample spillover child).
        f.game.registerLiveMandatoryReplacement(playerShield, replacement(
                UUID.randomUUID(), playerShield.getId(), TypedAttempts.DealDamage.class,
                (dmg, view) -> dmg.targetId().equals(f.opponent.getId()),
                (dmg, view) -> ReplacementResult.prevent()));

        onMatchThread(() -> f.game.dealDamage(trampler.getId(), blocker.getId(), new Damage(5, true, true)));
        assertEquals(Discard_Pile, blocker.zone);
        assertEquals("Prevented Trample spillover must leave defending player unharmed",
                oppHealthBefore, f.opponent.damagable.getHealth());
    }

    @Test
    public void liveCoordinatorOptionalReplacementRequiresApprovedText() {
        Asset src = f.play(asset("OptSource", f.player.getId()), f.player);
        EventAbilities.Replacement<TypedAttempts.DrawOne> rep = replacement(
                UUID.randomUUID(), src.getId(), TypedAttempts.DrawOne.class,
                (d, v) -> true, (d, v) -> ReplacementResult.prevent());
        assertThrows(IllegalArgumentException.class,
                () -> f.game.registerLiveOptionalReplacement(src, rep, null));
        assertThrows(IllegalArgumentException.class,
                () -> f.game.registerLiveOptionalReplacement(src, rep, "   "));
    }

    @Test
    public void liveCoordinatorOptionalPreferencesAutoYesAndAutoNoConsumeLineage() {
        Asset opt = f.play(asset("OptDoubler", f.player.getId()), f.player);
        UUID abilityId = UUID.randomUUID();
        f.game.registerLiveOptionalReplacement(opt, replacement(
                abilityId, opt.getId(), TypedAttempts.DrawOne.class,
                (draw, view) -> draw.playerId().equals(f.player.getId()),
                (draw, view) -> ReplacementResult.expand(Arrays.asList(
                        new TypedAttempts.DrawOne(EventId.fresh(), draw.id(), draw.cause(), draw.playerId()),
                        new TypedAttempts.DrawOne(EventId.fresh(), draw.id(), draw.cause(), draw.playerId())))),
                "You may draw two cards instead.");

        // Non-controller cannot modify preference.
        assertThrows(SecurityException.class, () -> f.game.setLiveOptionalPreference(
                f.opponent.getId(), abilityId, OptionalReplacementPreferences.Choice.AUTO_YES));

        // AUTO_YES applies and consumes lineage (1 -> 2, not infinite).
        f.game.setLiveOptionalPreference(f.player.getId(), abilityId, OptionalReplacementPreferences.Choice.AUTO_YES);
        int hand0 = f.player.hand.size();
        onMatchThread(() -> f.game.draw(f.player.getId(), 1));
        assertEquals(hand0 + 2, f.player.hand.size());

        // AUTO_NO declines and consumes lineage (1 -> 1).
        f.game.setLiveOptionalPreference(f.player.getId(), abilityId, OptionalReplacementPreferences.Choice.AUTO_NO);
        int hand1 = f.player.hand.size();
        onMatchThread(() -> f.game.draw(f.player.getId(), 1));
        assertEquals(hand1 + 1, f.player.hand.size());
    }

    @Test
    public void liveCoordinatorLifecycleAResetsOptionalPreferencesOnExitControlChangeAndTransform() {
        Asset opt = f.play(asset("LifecycleOpt", f.player.getId()), f.player);
        UUID abilityId = UUID.randomUUID();
        f.game.registerLiveOptionalReplacement(opt, replacement(
                abilityId, opt.getId(), TypedAttempts.DrawOne.class,
                (d, v) -> true, (d, v) -> ReplacementResult.prevent()),
                "You may skip drawing a card.");

        // 1. Control change resets AUTO_YES -> ASK_EVERY_TIME
        f.game.setLiveOptionalPreference(f.player.getId(), abilityId, OptionalReplacementPreferences.Choice.AUTO_YES);
        assertEquals(OptionalReplacementPreferences.Choice.AUTO_YES,
                f.game.liveEventCoordinator().getPreference(abilityId));
        f.game.possessTo(f.opponent.getId(), opt.getId(), Play);
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,
                f.game.liveEventCoordinator().getPreference(abilityId));

        // 2. Transform (replaceCardObject) resets AUTO_NO -> ASK_EVERY_TIME
        f.game.setLiveOptionalPreference(f.opponent.getId(), abilityId, OptionalReplacementPreferences.Choice.AUTO_NO);
        assertEquals(OptionalReplacementPreferences.Choice.AUTO_NO,
                f.game.liveEventCoordinator().getPreference(abilityId));
        Asset transformed = new Asset(f.game, "TransformedOpt", 1, new CounterMap<>(), "", f.opponent.getId()) {
            { setId(opt.getId()); }
        };
        transformed.zone = Play;
        f.game.replaceCardObject(opt, transformed);
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,
                f.game.liveEventCoordinator().getPreference(abilityId));

        // 3. Battlefield departure unregisters replacement and resets preference
        f.game.setLiveOptionalPreference(f.opponent.getId(), abilityId, OptionalReplacementPreferences.Choice.AUTO_YES);
        transformed.leavePlay();
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,
                f.game.liveEventCoordinator().getPreference(abilityId));
        assertFalse(f.game.hasActiveLiveReplacements());
    }

    @Test
    public void liveCoordinatorSimultaneousDeathsPreservePreExitSnapshotsOncePerIncarnation() {
        Unit u1 = f.play(unit("Fighter1", 3, 2, 0, f.player.getId()), f.player);
        Unit u2 = f.play(unit("Fighter2", 3, 2, 0, f.opponent.getId()), f.opponent);
        u1.enterPlay();
        u2.enterPlay();
        long g1 = u1.getBattlefieldGeneration();
        long g2 = u2.getBattlefieldGeneration();

        onMatchThread(() -> {
            f.game.fight(u1.getId(), u2.getId());
            assertEquals(2, f.game.committedDeathFacts().size());
        });
        assertEquals(Discard_Pile, u1.zone);
        assertEquals(Discard_Pile, u2.zone);
        assertEquals(g1 + 1, u1.getBattlefieldGeneration());
        assertEquals(g2 + 1, u2.getBattlefieldGeneration());
    }

    @Test
    public void liveCoordinatorOptionalDecisionCancelOnMatchEndLeavesZeroPartialCommit() {
        Asset opt = f.play(asset("PendingOpt", f.player.getId()), f.player);
        UUID abilityId = UUID.randomUUID();
        EventFoundation.Registry reg = new EventFoundation.Registry();
        SourceSnapshot snap = new SourceSnapshot(opt.getId(), f.player.getId(), Play.name(), opt.getBattlefieldGeneration());
        reg.register(abilityId, snap, true);
        MixedReplacementResolver.Binding binding = new MixedReplacementResolver.Binding(
                replacement(abilityId, opt.getId(), TypedAttempts.DrawOne.class,
                        (d, v) -> d.playerId().equals(f.player.getId()),
                        (d, v) -> ReplacementResult.prevent()),
                true, "You may prevent this draw.");
        OptionalReplacementPreferences prefs = new OptionalReplacementPreferences(reg);
        int handBefore = f.player.hand.size();
        int deckBefore = f.player.deck.size();

        onMatchThread(() -> {
            TypedAttempts.DrawOne root = new TypedAttempts.DrawOne(
                    EventId.fresh(), null, new EventCause(EventCause.Kind.RULE, null, null), f.player.getId());
            PendingOptionalReplacement pending = f.game.beginRegisteredDrawOperation(
                    root, reg, Collections.singletonList(binding), prefs, f.game.liveRulesView());
            assertNotNull("ASK_EVERY_TIME must suspend for manual choice", pending);
            assertNotNull(f.game.getLastMessage(f.player.getId()));
            assertTrue(f.game.getLastMessage(f.player.getId()).hasOptionalReplacementChoice());
            // Match ends (e.g. concession/timeout) while decision is pending -> cancel cleanly.
            f.game.gameEnd(f.opponent.getId(), true);
            assertNull(f.game.pendingRegisteredOptionalDecision());
        });

        assertTrue(f.game.isEnded());
        assertEquals("Cancelled pending draw must not mutate hand", handBefore, f.player.hand.size());
        assertEquals("Cancelled pending draw must not mutate deck", deckBefore, f.player.deck.size());
    }
}
