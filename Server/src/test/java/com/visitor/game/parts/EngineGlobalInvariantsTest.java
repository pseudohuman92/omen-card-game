package com.visitor.game.parts;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.properties.Activatable;
import com.visitor.card.types.Cantrip;
import com.visitor.card.types.Tome;
import com.visitor.card.types.Unit;
import com.visitor.game.IllegalGameActionException;
import com.visitor.game.PendingDecision;
import com.visitor.game.Player;
import com.visitor.game.events.EventAbilities;
import com.visitor.game.events.EventAbility;
import com.visitor.game.events.EventCause;
import com.visitor.game.events.EventFoundation;
import com.visitor.game.events.EventId;
import com.visitor.game.events.MixedReplacementResolver;
import com.visitor.game.events.OptionalReplacementPreferences;
import com.visitor.game.events.PendingOptionalReplacement;
import com.visitor.game.events.ReplacementResult;
import com.visitor.game.events.SourceSnapshot;
import com.visitor.game.events.TypedAttempts;
import com.visitor.game.events.TypedFacts;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.Knowledge;
import com.visitor.server.GameEndpoint;
import com.visitor.server.GameServer;
import com.visitor.server.GeneralEndpoint;
import com.visitor.sets.base.Stormtrooper;
import com.visitor.sets.test.Attacher;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.visitor.card.Card.Keyword.FirstStrike;
import static com.visitor.card.Card.Keyword.Lifelink;
import static com.visitor.card.Card.Keyword.Trample;
import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;
import static com.visitor.protocol.Types.Knowledge.YELLOW;
import static org.junit.Assert.*;

/**
 * Consolidated OMEN-ENGINE-001 rules-engine invariant, privacy, atomicity,
 * exception-consistency, terminal-immutability, and model-based regression suite.
 */
public class EngineGlobalInvariantsTest {

    // -------------------------------------------------------------------------
    // 1. Explicit match-state & perspective-privacy invariant verification
    // -------------------------------------------------------------------------

    @Test
    public void preSetupAndActiveLifecycleSatisfyExplicitMatchAndPrivacyInvariants() throws Exception {
        try (Game preSetup = new Game()) {
            preSetup.validateMatchStateInvariants();
            assertThrows(IllegalStateException.class, preSetup::validatePerspectivePrivacyInvariants);
        }

        try (GameTestFixture f = new GameTestFixture()) {
            f.game.validateMatchStateInvariants();
            f.game.validatePerspectivePrivacyInvariants();

            // Study, deploy unit, attach attachment, cast fast spell, and step through combat & turn end.
            Card studied = f.player.hand.get(0);
            f.game.studyCard(f.player.getId(), studied.getId(), true, new CounterMap<>(RED, 1));
            f.game.validateMatchStateInvariants();
            f.game.validatePerspectivePrivacyInvariants();

            TestUnit host = f.play(new TestUnit(f.game, "Host", 0, 2, 3, f.player.getId()), f.player);
            Attacher att = f.hand(new Attacher(f.game, f.player.getId()), f.player);
            Types.TargetSelection sel = Types.TargetSelection.newBuilder()
                    .setId(att.toCardMessage().getPlayable().getPlayTargets(0).getId())
                    .addTargets(host.getId().toString())
                    .build();
            f.game.playCard(f.player.getId(), att.getId(), new Arraylist<>(sel));
            f.game.validateMatchStateInvariants();
            f.game.validatePerspectivePrivacyInvariants();

            f.game.pass(f.opponent.getId());
            f.game.pass(f.player.getId());
            assertEquals(Base.Zone.Play, att.zone);
            assertEquals(host.getId(), att.getAttachmentTarget());
            assertTrue(host.attachments.contains(att.getId()));
            f.game.validateMatchStateInvariants();
            f.game.validatePerspectivePrivacyInvariants();

            // Advance into combat, declare attack, settle combat, and cross into MAIN_AFTER.
            host.newTurn();
            f.setPhase(Types.Phase.ATTACK, f.player.getId(), f.player.getId());
            Types.AttackerAssignment atk = Types.AttackerAssignment.newBuilder()
                    .setAttackerId(host.getId().toString())
                    .setAttacksTo(f.opponent.getId().toString())
                    .build();
            f.game.selectAttackers(f.player.getId(), new Types.AttackerAssignment[]{atk});
            f.game.validateMatchStateInvariants();

            // Pass through ATTACK_PLAY -> BLOCK -> select empty blockers -> BLOCK_PLAY -> MAIN_AFTER.
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            assertEquals(Types.Phase.BLOCK, f.game.phase);
            f.game.selectBlockers(f.opponent.getId(), new Types.BlockerAssignment[0]);
            assertEquals(Types.Phase.BLOCK_PLAY, f.game.phase);
            f.game.validateMatchStateInvariants();

            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            assertEquals(Types.Phase.MAIN_AFTER, f.game.phase);
            assertTrue(f.game.attackers.isEmpty());
            f.game.validateMatchStateInvariants();
            f.game.validatePerspectivePrivacyInvariants();

            // Destroy host and verify attachment cleanup preserves bidirectional invariants.
            f.game.destroy(host.getId());
            assertEquals(Base.Zone.Discard_Pile, host.zone);
            assertEquals(Base.Zone.Discard_Pile, att.zone);
            assertNull(att.getAttachmentTarget());
            assertTrue(host.attachments.isEmpty());
            f.game.validateMatchStateInvariants();
            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void invariantVerifierDetectsDuplicateCardIdsAndZoneControllerCorruption() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card handCard = f.player.hand.get(0);

            // Duplicate physical instance in two containers.
            f.player.discardPile.add(handCard);
            try {
                assertThrows(IllegalStateException.class, f.game::validateMatchStateInvariants);
            } finally {
                f.player.discardPile.remove(f.player.discardPile.size() - 1);
            }
            f.game.validateMatchStateInvariants();

            // Container-to-zone mismatch.
            handCard.zone = Base.Zone.Play;
            try {
                assertThrows(IllegalStateException.class, f.game::validateMatchStateInvariants);
            } finally {
                handCard.zone = Base.Zone.Hand;
            }
            f.game.validateMatchStateInvariants();

            // Container-to-controller mismatch.
            handCard.controller = f.opponent.getId();
            try {
                assertThrows(IllegalStateException.class, f.game::validateMatchStateInvariants);
            } finally {
                handCard.controller = f.player.getId();
            }
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void invariantVerifierDetectsBrokenAttachmentLinksAndOffBattlefieldAttachments() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit host = f.play(new TestUnit(f.game, "Host", 0, 2, 2, f.player.getId()), f.player);
            Attacher att = f.play(new Attacher(f.game, f.player.getId()), f.player);
            att.setAttachmentTarget(host.getId());
            att.attachToSelectedTarget();
            f.game.validateMatchStateInvariants();

            // Dangling UUID in host.attachments.
            UUID phantom = UUID.randomUUID();
            host.attachments.add(phantom);
            try {
                assertThrows(IllegalStateException.class, f.game::validateMatchStateInvariants);
            } finally {
                host.attachments.remove(phantom);
            }
            f.game.validateMatchStateInvariants();

            // Unreciprocated attachment target when host unlinks without clearing attachment pointer.
            host.attachments.remove(att.getId());
            try {
                assertThrows(IllegalStateException.class, f.game::validateMatchStateInvariants);
            } finally {
                host.attachments.add(att.getId());
            }
            f.game.validateMatchStateInvariants();

            // Off-battlefield card retaining hosted attachment UUID.
            Card handCard = f.player.hand.get(0);
            handCard.attachments.add(att.getId());
            try {
                assertThrows(IllegalStateException.class, f.game::validateMatchStateInvariants);
            } finally {
                handCard.attachments.clear();
            }
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void invariantVerifierDetectsInvalidInitiativeCombatRostersAndTriggerDuplicates() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            UUID validActive = f.game.activePlayer;
            f.game.activePlayer = UUID.randomUUID();
            try {
                assertThrows(IllegalStateException.class, f.game::validateMatchStateInvariants);
            } finally {
                f.game.activePlayer = validActive;
            }

            f.game.passCount = 3;
            try {
                assertThrows(IllegalStateException.class, f.game::validateMatchStateInvariants);
            } finally {
                f.game.passCount = 0;
            }

            TestUnit unit = f.play(new TestUnit(f.game, "Soldier", 0, 2, 2, f.player.getId()), f.player);
            // Non-combat phase with non-empty attackers roster must fail invariant verification.
            f.game.attackers.add(unit.getId());
            try {
                assertThrows(IllegalStateException.class, f.game::validateMatchStateInvariants);
            } finally {
                f.game.attackers.clear();
            }

            // Cross-controller duplicate observer registration must fail invariant verification.
            java.lang.reflect.Field bucketsField = com.visitor.game.events.LiveEventCoordinator.class
                    .getDeclaredField("observerBuckets");
            bucketsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            java.util.Map<UUID, java.util.List<Card>> rawBuckets =
                    (java.util.Map<UUID, java.util.List<Card>>) bucketsField.get(f.game.liveEventCoordinator());
            rawBuckets.get(f.player.getId()).add(unit);
            rawBuckets.get(f.opponent.getId()).add(unit);
            try {
                assertThrows(IllegalStateException.class, f.game::validateMatchStateInvariants);
            } finally {
                rawBuckets.get(f.player.getId()).remove(unit);
                rawBuckets.get(f.opponent.getId()).remove(unit);
            }
            f.game.validateMatchStateInvariants();
        }
    }

    // -------------------------------------------------------------------------
    // 2. Unique card identities, zone consistency, ownership & combat rosters
    // -------------------------------------------------------------------------

    @Test
    public void putToEnforcesControllerAlignmentAndRejectsDuplicateContainerInsertion() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card stolen = f.game.extractCard(f.opponent.hand.get(0).getId());
            assertNotNull(stolen);
            assertEquals(Base.Zone.None, stolen.zone);

            // Placing into player's Hand aligns controller to player and sets Zone.Hand.
            f.game.putTo(f.player.getId(), stolen, Base.Zone.Hand);
            assertEquals(Base.Zone.Hand, stolen.zone);
            assertEquals(f.player.getId(), stolen.controller);
            assertEquals(1, Collections.frequency(f.player.hand, stolen));

            // Re-inserting an already-present card into the same container is a safe no-op, never duplicating.
            int sizeBefore = f.player.hand.size();
            f.game.putTo(f.player.getId(), stolen, Base.Zone.Hand);
            assertEquals(sizeBefore, f.player.hand.size());
            assertEquals(1, Collections.frequency(f.player.hand, stolen));
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void deckPlacementAlignsControllerAndRejectsUnplacedResolvingCard() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card extracted = f.game.extractCard(f.opponent.hand.get(0).getId());
            f.game.executeAction(() -> f.game.putToBottomOfDeck(f.player.getId(), new Arraylist<>(extracted))).join();
            assertEquals(Base.Zone.Deck, extracted.zone);
            assertEquals(f.player.getId(), extracted.controller);
            assertSame(extracted, f.player.deck.get(f.player.deck.size() - 1));

            // Calling putToBottomOfDeck on an unplaced currentlyResolving card must not move it into Deck.
            AtomicReference<Card> spellRef = new AtomicReference<>();
            Card selfDeckAttempt = new Cantrip(f.game, "SelfDeck", 0, new CounterMap<>(), "", f.player.getId()) {{
                playable.addResolveEffect(() -> game.putToBottomOfDeck(getId()));
            }};
            spellRef.set(f.hand(selfDeckAttempt, f.player));
            f.game.executeAction(() -> {
                f.game.playCard(f.player.getId(), spellRef.get().getId(), new Arraylist<>());
                f.game.pass(f.opponent.getId());
                f.game.pass(f.player.getId());
            }).join();
            assertFalse(f.player.deck.contains(selfDeckAttempt));
            assertEquals(Base.Zone.Discard_Pile, selfDeckAttempt.zone);
            assertTrue(f.player.discardPile.contains(selfDeckAttempt));
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void extractionsAndPurgesAssignZoneNoneAndRemainSafeToSerialize() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card c1 = f.player.extractCard(f.player.hand.get(0).getId());
            assertNotNull(c1);
            assertEquals(Base.Zone.None, c1.zone);
            assertNotNull(c1.toCardMessage().build());

            Card c2 = f.player.extractAtRandom(f.player.hand);
            assertNotNull(c2);
            assertEquals(Base.Zone.None, c2.zone);
            assertNotNull(c2.toCardMessage().build());

            Card c3 = f.player.hand.get(0);
            f.player.purge(c3.getId());
            assertEquals(Base.Zone.None, c3.zone);
            assertNull(f.game.getCard(c3.getId()));
            assertNotNull(c3.toCardMessage().build());

            TestUnit onBoard = f.play(new TestUnit(f.game, "PurgeTarget", 0, 2, 2, f.player.getId()), f.player);
            f.game.purge(onBoard.getId());
            assertEquals(Base.Zone.None, onBoard.zone);
            assertNull(f.game.getCard(onBoard.getId()));

            Tome tome = f.hand(new Tome(f.game, "Test Tome", "Study: Gain {G}", f.player.getId(),
                    new CounterMap<>(GREEN, 1)) {}, f.player);
            f.game.studyCard(f.player.getId(), tome.getId(), true, new CounterMap<>());
            assertEquals(Base.Zone.None, tome.zone);
            assertFalse(f.player.hand.contains(tome));
            assertNotNull(tome.toCardMessage().build());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void departingAttackerAndBlockerLeaveCombatRostersWithoutBreakingBlockedState() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit nonTrample = f.play(new TestUnit(f.game, "NonTrample", 0, 4, 4, f.player.getId()), f.player);
            TestUnit trample = f.play(new TestUnit(f.game, "Trampler", 0, 5, 4, f.player.getId()), f.player);
            trample.addKeyword(Trample, false);
            nonTrample.newTurn();
            trample.newTurn();

            TestUnit blocker1 = f.play(new TestUnit(f.game, "Blocker1", 0, 2, 2, f.opponent.getId()), f.opponent);
            TestUnit blocker2 = f.play(new TestUnit(f.game, "Blocker2", 0, 2, 2, f.opponent.getId()), f.opponent);
            blocker1.newTurn();
            blocker2.newTurn();

            f.setPhase(Types.Phase.ATTACK, f.player.getId(), f.player.getId());
            f.game.selectAttackers(f.player.getId(), new Types.AttackerAssignment[]{
                    Types.AttackerAssignment.newBuilder()
                            .setAttackerId(nonTrample.getId().toString())
                            .setAttacksTo(f.opponent.getId().toString()).build(),
                    Types.AttackerAssignment.newBuilder()
                            .setAttackerId(trample.getId().toString())
                            .setAttacksTo(f.opponent.getId().toString()).build()});
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            assertEquals(Types.Phase.BLOCK, f.game.phase);

            f.game.selectBlockers(f.opponent.getId(), new Types.BlockerAssignment[]{
                    Types.BlockerAssignment.newBuilder()
                            .setBlockerId(blocker1.getId().toString())
                            .setBlockedBy(nonTrample.getId().toString()).build(),
                    Types.BlockerAssignment.newBuilder()
                            .setBlockerId(blocker2.getId().toString())
                            .setBlockedBy(trample.getId().toString()).build()});
            assertEquals(Types.Phase.BLOCK_PLAY, f.game.phase);

            // Bounce blocker1 and destroy blocker2 during BLOCK_PLAY before combat damage.
            f.game.returnToHand(blocker1.getId());
            f.game.destroy(blocker2.getId());
            assertTrue(f.game.blockers.isEmpty());
            f.game.validateMatchStateInvariants();

            int opponentHealthBefore = f.opponent.damagable.getHealth();
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            assertEquals(Types.Phase.MAIN_AFTER, f.game.phase);
            // Non-Trample blocked attacker deals 0 to defending player; Trample blocked attacker deals 5.
            assertEquals(opponentHealthBefore - 5, f.opponent.damagable.getHealth());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void purgedCombatParticipantsDuringFastWindowsSettleCleanly() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit attacker = f.play(new TestUnit(f.game, "PurgedAtk", 0, 3, 3, f.player.getId()), f.player);
            TestUnit survivor = f.play(new TestUnit(f.game, "SurvivingAtk", 0, 2, 3, f.player.getId()), f.player);
            attacker.newTurn();
            survivor.newTurn();
            TestUnit blocker = f.play(new TestUnit(f.game, "PurgedBlk", 0, 2, 2, f.opponent.getId()), f.opponent);
            blocker.newTurn();

            f.setPhase(Types.Phase.ATTACK, f.player.getId(), f.player.getId());
            f.game.selectAttackers(f.player.getId(), new Types.AttackerAssignment[]{
                    Types.AttackerAssignment.newBuilder()
                            .setAttackerId(attacker.getId().toString())
                            .setAttacksTo(f.opponent.getId().toString()).build(),
                    Types.AttackerAssignment.newBuilder()
                            .setAttackerId(survivor.getId().toString())
                            .setAttacksTo(f.opponent.getId().toString()).build()});

            // Purge one attacker in ATTACK_PLAY.
            f.game.purge(attacker.getId());
            assertFalse(f.game.attackers.contains(attacker.getId()));
            f.game.validateMatchStateInvariants();

            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            f.game.selectBlockers(f.opponent.getId(), new Types.BlockerAssignment[]{
                    Types.BlockerAssignment.newBuilder()
                            .setBlockerId(blocker.getId().toString())
                            .setBlockedBy(survivor.getId().toString()).build()});

            // Purge blocker in BLOCK_PLAY and settle combat cleanly without NPE.
            f.game.purge(blocker.getId());
            assertFalse(f.game.blockers.contains(blocker.getId()));
            f.game.validateMatchStateInvariants();

            int healthBefore = f.opponent.damagable.getHealth();
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            assertEquals(Types.Phase.MAIN_AFTER, f.game.phase);
            assertEquals(healthBefore, f.opponent.damagable.getHealth());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void midCombatPossessToRemovesTransferredUnitsFromCombatWithoutFriendlyFire() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit stolenAttacker = f.play(new TestUnit(f.game, "StolenAtk", 0, 4, 4, f.player.getId()), f.player);
            TestUnit normalAttacker = f.play(new TestUnit(f.game, "NormalAtk", 0, 3, 4, f.player.getId()), f.player);
            stolenAttacker.newTurn();
            normalAttacker.newTurn();
            TestUnit stolenBlocker = f.play(new TestUnit(f.game, "StolenBlk", 0, 3, 3, f.opponent.getId()), f.opponent);
            stolenBlocker.newTurn();

            f.setPhase(Types.Phase.ATTACK, f.player.getId(), f.player.getId());
            f.game.selectAttackers(f.player.getId(), new Types.AttackerAssignment[]{
                    Types.AttackerAssignment.newBuilder()
                            .setAttackerId(stolenAttacker.getId().toString())
                            .setAttacksTo(f.opponent.getId().toString()).build(),
                    Types.AttackerAssignment.newBuilder()
                            .setAttackerId(normalAttacker.getId().toString())
                            .setAttacksTo(f.opponent.getId().toString()).build()});
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());

            f.game.selectBlockers(f.opponent.getId(), new Types.BlockerAssignment[]{
                    Types.BlockerAssignment.newBuilder()
                            .setBlockerId(stolenBlocker.getId().toString())
                            .setBlockedBy(normalAttacker.getId().toString()).build()});

            // Opponent steals stolenAttacker; player steals stolenBlocker during BLOCK_PLAY.
            f.game.possessTo(f.opponent.getId(), stolenAttacker.getId(), Base.Zone.Play);
            f.game.possessTo(f.player.getId(), stolenBlocker.getId(), Base.Zone.Play);

            assertFalse(f.game.attackers.contains(stolenAttacker.getId()));
            assertFalse(stolenAttacker.isAttacking());
            assertFalse(f.game.blockers.contains(stolenBlocker.getId()));
            f.game.validateMatchStateInvariants();

            int opponentHealthBefore = f.opponent.damagable.getHealth();
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            assertEquals(Types.Phase.MAIN_AFTER, f.game.phase);
            // Neither stolenAttacker (now opponent's) nor blocked non-Trample normalAttacker hits opponent,
            // and stolenBlocker (now player's) does not deal friendly-fire damage to normalAttacker.
            assertEquals(opponentHealthBefore, f.opponent.damagable.getHealth());
            assertEquals(4, normalAttacker.getHealth());
            assertEquals(3, stolenBlocker.getHealth());
            f.game.validateMatchStateInvariants();
        }
    }

    // -------------------------------------------------------------------------
    // 3. Resource & initiative legality, pending decisions & information hiding
    // -------------------------------------------------------------------------

    @Test
    public void slowActionsAndStudiesAreIllegalWhileTypedTriggersAreOnStack() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Unit slowUnit = f.hand(new Stormtrooper(f.game, f.player.getId()), f.player);
            Cantrip fastSpell = f.hand(new Cantrip(f.game, "FastPing", 0, new CounterMap<>(), "", f.player.getId()) {}, f.player);
            f.player.addEnergy(2, false);
            f.player.addKnowledge(new CounterMap<>(RED, 2));

            assertTrue(f.game.canPlaySlow(f.player.getId()));
            assertTrue(slowUnit.canPlay(true));
            assertTrue(slowUnit.canStudy());

            UUID abilityId = UUID.randomUUID();
            SourceSnapshot source = new SourceSnapshot(UUID.randomUUID(), f.player.getId(), Base.Zone.Play.name(), 0);
            TypedFacts.CardDrawn fact = new TypedFacts.CardDrawn(
                    EventId.fresh(), new EventCause(EventCause.Kind.RULE, null, null),
                    0, f.player.getId(), slowUnit.getId());
            EventAbilities.CapturedTrigger captured = new EventAbilities.CapturedTrigger(abilityId, source, fact);

            f.game.executeAction(() -> {
                f.game.bindTypedTriggerExecutor(trigger -> {});
                f.game.placeTypedTriggersOnStack(Collections.singletonList(captured));
                assertFalse(f.game.canPlaySlow(f.player.getId()));
                assertFalse(slowUnit.canPlay(true));
                assertFalse(slowUnit.canStudy());
                assertTrue(fastSpell.canPlay(true));
                f.game.validateMatchStateInvariants();

                // Resolve the typed stack item via two priority passes and verify slow legality returns.
                f.game.pass(f.player.getId());
                f.game.pass(f.opponent.getId());
                assertTrue(f.game.typedAbilityStackSnapshot().isEmpty());
                assertTrue(f.game.canPlaySlow(f.player.getId()));
                assertTrue(slowUnit.canPlay(true));
                f.game.validateMatchStateInvariants();
            }).join();
        }
    }

    @Test
    public void damagableIgnoresNonPositiveLossesAndHealsWithoutSignInversion() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit unit = f.play(new TestUnit(f.game, "Tough", 0, 4, 5, f.player.getId()), f.player);
            unit.damagable.loseHealth(2);
            assertEquals(3, unit.getHealth());

            // Negative or zero inputs must be strict no-ops, never healing or damaging.
            unit.damagable.loseHealth(-10);
            unit.damagable.loseHealth(0);
            assertEquals(3, unit.getHealth());

            unit.damagable.heal(-5);
            unit.damagable.heal(0);
            assertEquals(3, unit.getHealth());

            unit.damagable.loseMaxHealth(-5);
            unit.damagable.loseMaxHealth(0);
            assertEquals(5, unit.damagable.getMaxHealth());

            unit.damagable.loseAttack(-4);
            unit.damagable.loseAttack(0);
            assertEquals(4, unit.damagable.getAttack());

            int playerHealth = f.player.damagable.getHealth();
            f.player.damagable.loseHealth(-5);
            f.player.damagable.heal(-5);
            assertEquals(playerHealth, f.player.damagable.getHealth());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void cardCounterOperationsEnforceValidNamesNonNegativeAmountsAndZeroCleanup() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit unit = f.play(new TestUnit(f.game, "CounterUnit", 0, 2, 2, f.player.getId()), f.player);

            assertThrows(IllegalArgumentException.class, () -> unit.addCounters(null, 1));
            assertThrows(IllegalArgumentException.class, () -> unit.addCounters("   ", 1));
            assertThrows(IllegalArgumentException.class, () -> unit.addCounters("charge", -1));
            assertThrows(IllegalArgumentException.class, () -> unit.removeCounters(null, 1));
            assertThrows(IllegalArgumentException.class, () -> unit.removeCounters("  ", 1));
            assertThrows(IllegalArgumentException.class, () -> unit.removeCounters("charge", -1));

            // Zero add/remove and removing a missing counter must not leave zero-count entries or NPE.
            unit.addCounters("charge", 0);
            unit.removeCounters("missing", 3);
            assertTrue(unit.getCountersSnapshot().isEmpty());
            assertFalse(unit.hasCounters(null, 1));
            assertFalse(unit.hasCounters("  ", 1));
            assertFalse(unit.hasCounters("charge", -1));

            unit.addCounters("charge", 2);
            assertThrows(IllegalArgumentException.class, () -> unit.addCounters("charge", Integer.MAX_VALUE));
            assertEquals(Integer.valueOf(2), unit.getCountersSnapshot().get("charge"));

            unit.removeCounters("charge", 5);
            assertFalse(unit.getCountersSnapshot().containsKey("charge"));
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void freePlayCreditOverflowAndNullKnowledgeChecksFailSafely() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            assertFalse(f.player.hasKnowledge(null));
            assertFalse(f.game.hasKnowledge(null, new CounterMap<>(RED, 1)));
            assertFalse(f.game.hasKnowledge(f.player.getId(), null));

            java.lang.reflect.Field creditsField = Player.class.getDeclaredField("freePlayCredits");
            creditsField.setAccessible(true);
            creditsField.setInt(f.player, Integer.MAX_VALUE);
            assertThrows(IllegalGameActionException.class, f.player::addFreePlayCredit);
            assertEquals(Integer.MAX_VALUE, f.player.getFreePlayCredits());
            creditsField.setInt(f.player, 0);
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void clientActionsAreRejectedAtomicallyWhilePendingDecisionIsActive() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit unit = f.play(new TestUnit(f.game, "ReadyUnit", 0, 2, 2, f.player.getId()), f.player);
            ActivatedAbility ability = new ActivatedAbility(f.game, unit, 0, "Tap", () -> {});
            unit.activatableForTransformOrInit(f.game, ability);

            AtomicInteger chosen = new AtomicInteger(-1);
            CompletableFuture<Void> promptTask = f.game.executeAction(() -> chosen.set(f.game.selectX(f.player.getId(), 4)));
            ServerGameMessage prompt = waitForPrompt(f.game, f.player.getId(), ServerGameMessage::hasSelectXValue);

            String before = f.snapshot();
            Card handCard = f.player.hand.get(0);
            assertThrows(IllegalGameActionException.class,
                    () -> f.game.playCard(f.player.getId(), handCard.getId(), new Arraylist<>()));
            assertThrows(IllegalGameActionException.class,
                    () -> f.game.studyCard(f.player.getId(), handCard.getId(), true, new CounterMap<>(RED, 1)));
            assertThrows(IllegalGameActionException.class,
                    () -> f.game.activateCard(f.player.getId(), unit.getId(), ability.id, new Arraylist<>()));
            assertThrows(IllegalGameActionException.class,
                    () -> f.game.pass(f.player.getId()));
            assertThrows(IllegalGameActionException.class,
                    () -> f.game.keep(f.player.getId()));
            assertThrows(IllegalGameActionException.class,
                    () -> f.game.redraw(f.player.getId()));
            assertThrows(IllegalGameActionException.class,
                    () -> f.game.selectAttackers(f.player.getId(), new Types.AttackerAssignment[0]));
            assertThrows(IllegalGameActionException.class,
                    () -> f.game.selectBlockers(f.opponent.getId(), new Types.BlockerAssignment[0]));
            assertEquals(before, f.snapshot());

            assertTrue(f.game.acceptResponse(f.player.getId(),
                    ClientGameMessages.ClientGameMessage.newBuilder()
                            .setSelectXValueResponse(ClientGameMessages.SelectXValueResponse.newBuilder()
                                    .setDecisionId(prompt.getSelectXValue().getDecisionId())
                                    .setSelectedXValue(3))
                            .build()));
            promptTask.get(3, TimeUnit.SECONDS);
            assertEquals(3, chosen.get());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void clientActionsAreRejectedWhileOptionalReplacementDecisionIsSuspended() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Stormtrooper source = f.play(new Stormtrooper(f.game, f.player.getId()), f.player);
            Stormtrooper target = f.play(new Stormtrooper(f.game, f.opponent.getId()), f.opponent);
            target.addAttackAndHealth(0, 3, false);

            UUID abilityId = UUID.randomUUID();
            SourceSnapshot snap = new SourceSnapshot(
                    source.getId(), f.player.getId(), Base.Zone.Play.name(), source.getBattlefieldGeneration());
            EventFoundation.Registry registry = new EventFoundation.Registry();
            registry.register(abilityId, snap, true);
            OptionalReplacementPreferences prefs = new OptionalReplacementPreferences(registry);
            EventAbilities.Replacement<TypedAttempts.DealDamage> optReplacement =
                    new EventAbilities.Replacement<TypedAttempts.DealDamage>() {
                        public UUID id() { return abilityId; }
                        public UUID sourceCardId() { return source.getId(); }
                        public EventAbility.SourcePolicy sourcePolicy() { return EventAbility.SourcePolicy.WHILE_IN_PLAY; }
                        public Class<TypedAttempts.DealDamage> attemptType() { return TypedAttempts.DealDamage.class; }
                        public boolean applies(TypedAttempts.DealDamage a, EventAbilities.RulesView v) { return true; }
                        public ReplacementResult propose(TypedAttempts.DealDamage a, EventAbilities.RulesView v) {
                            return ReplacementResult.prevent();
                        }
                    };
            List<MixedReplacementResolver.Binding> bindings = Collections.singletonList(
                    new MixedReplacementResolver.Binding(optReplacement, true, "If damage would be dealt, you may prevent it."));

            f.game.executeAction(() -> {
                PendingOptionalReplacement pending = f.game.beginRegisteredDamageParent(
                        source.getId(), Collections.singletonList(target.getId()), 1,
                        registry, bindings, prefs, id -> source.getId().equals(id) ? snap : null);
                assertNotNull(pending);
                f.game.validateMatchStateInvariants();

                // Both ClientActions and concurrent Messaging prompts must reject while suspended.
                assertThrows(IllegalGameActionException.class, () -> f.game.pass(f.player.getId()));
                assertThrows(IllegalGameActionException.class,
                        () -> f.game.studyCard(f.player.getId(), f.player.hand.get(0).getId(), true, new CounterMap<>(RED, 1)));
                assertThrows(IllegalStateException.class, () -> f.game.selectX(f.player.getId(), 2));

                PendingOptionalReplacement next = f.game.answerRegisteredOptionalReplacement(
                        f.player.getId(), pending.decisionId(), abilityId,
                        PendingOptionalReplacement.Answer.APPLY);
                assertNull(next);
                f.game.validateMatchStateInvariants();
            }).join();
        }
    }

    @Test
    public void invalidPromptParametersFailBeforePublishingPendingDecisionOrActivatingClock() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            UUID unknownPlayer = UUID.randomUUID();
            assertThrows(IllegalArgumentException.class, () -> f.game.selectX(f.player.getId(), -1));
            assertThrows(IllegalArgumentException.class, () -> f.game.selectX(unknownPlayer, 2));
            assertThrows(IllegalArgumentException.class,
                    () -> f.game.selectKnowledge(f.player.getId(), Collections.emptySet()));
            assertThrows(IllegalArgumentException.class,
                    () -> f.game.selectKnowledge(f.player.getId(), EnumSet.of(Knowledge.NONE)));
            assertThrows(IllegalArgumentException.class,
                    () -> f.game.selectKnowledge(unknownPlayer, EnumSet.of(GREEN)));
            assertThrows(IllegalArgumentException.class,
                    () -> f.game.selectFromList(f.player.getId(), new Arraylist<>(), Predicates::any, 1, 2, "impossible"));
            assertThrows(IllegalArgumentException.class,
                    () -> f.game.selectFromList(f.player.getId(), new Arraylist<>(), Predicates::any, 2, 1, "inverted"));
            assertThrows(IllegalArgumentException.class, () -> f.game.forecast(f.player.getId(), -1));
            assertThrows(IllegalArgumentException.class, () -> f.game.forecast(unknownPlayer, 2));

            assertNull(f.game.pendingDecision);
            assertFalse(f.player.clock.isActive());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void pendingDecisionRejectsUnrecognizedKnowledgeAndMalformedTargetUuids() {
        UUID chooser = UUID.randomUUID();
        UUID validTarget = UUID.randomUUID();

        String knowledgeDecisionId = UUID.randomUUID().toString();
        PendingDecision knowledgeDecision = new PendingDecision(chooser,
                ServerGameMessage.newBuilder()
                        .setSelectKnowledge(ServerGameMessages.SelectKnowledge.newBuilder()
                                .setDecisionId(knowledgeDecisionId)
                                .addKnowledgeList(GREEN)
                                .addKnowledgeList(Knowledge.NONE))
                        .build());
        assertFalse(knowledgeDecision.accept(chooser,
                ClientGameMessages.ClientGameMessage.newBuilder()
                        .setSelectKnowledgeResponse(ClientGameMessages.SelectKnowledgeResponse.newBuilder()
                                .setDecisionId(knowledgeDecisionId)
                                .setSelectedKnowledge(Knowledge.NONE))
                        .build()));
        assertFalse(knowledgeDecision.accept(chooser,
                ClientGameMessages.ClientGameMessage.newBuilder()
                        .setSelectKnowledgeResponse(ClientGameMessages.SelectKnowledgeResponse.newBuilder()
                                .setDecisionId(knowledgeDecisionId)
                                .setSelectedKnowledgeValue(999))
                        .build()));
        assertTrue(knowledgeDecision.accept(chooser,
                ClientGameMessages.ClientGameMessage.newBuilder()
                        .setSelectKnowledgeResponse(ClientGameMessages.SelectKnowledgeResponse.newBuilder()
                                .setDecisionId(knowledgeDecisionId)
                                .setSelectedKnowledge(GREEN))
                        .build()));

        String selectDecisionId = UUID.randomUUID().toString();
        PendingDecision selectDecision = new PendingDecision(chooser,
                ServerGameMessage.newBuilder()
                        .setSelectFrom(ServerGameMessages.SelectFrom.newBuilder()
                                .setDecisionId(selectDecisionId)
                                .setMessageType(Types.SelectFromType.LIST)
                                .setTargets(Types.Targeting.newBuilder()
                                        .setMinTargets(1)
                                        .setMaxTargets(1)
                                        .addPossibleTargets("not-a-uuid")
                                        .addPossibleTargets(validTarget.toString())))
                        .build());
        assertFalse(selectDecision.accept(chooser,
                ClientGameMessages.ClientGameMessage.newBuilder()
                        .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                                .setDecisionId(selectDecisionId)
                                .setMessageType(Types.SelectFromType.LIST)
                                .addSelected("not-a-uuid"))
                        .build()));
        assertTrue(selectDecision.accept(chooser,
                ClientGameMessages.ClientGameMessage.newBuilder()
                        .setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                                .setDecisionId(selectDecisionId)
                                .setMessageType(Types.SelectFromType.LIST)
                                .addSelected(validTarget.toString()))
                        .build()));

        String assignDecisionId = UUID.randomUUID().toString();
        PendingDecision assignDecision = new PendingDecision(chooser,
                ServerGameMessage.newBuilder()
                        .setAssignDamage(ServerGameMessages.AssignDamage.newBuilder()
                                .setDecisionId(assignDecisionId)
                                .setTotalDamage(2)
                                .addPossibleTargets("bad-uuid")
                                .addPossibleTargets(validTarget.toString()))
                        .build());
        assertFalse(assignDecision.accept(chooser,
                ClientGameMessages.ClientGameMessage.newBuilder()
                        .setAssignDamageResponse(ClientGameMessages.AssignDamageResponse.newBuilder()
                                .setDecisionId(assignDecisionId)
                                .addDamageAssignments(Types.DamageAssignment.newBuilder()
                                        .setTargetId("bad-uuid")
                                        .setDamage(2)))
                        .build()));
        assertTrue(assignDecision.accept(chooser,
                ClientGameMessages.ClientGameMessage.newBuilder()
                        .setAssignDamageResponse(ClientGameMessages.AssignDamageResponse.newBuilder()
                                .setDecisionId(assignDecisionId)
                                .addDamageAssignments(Types.DamageAssignment.newBuilder()
                                        .setTargetId(validTarget.toString())
                                        .setDamage(2)))
                        .build()));
    }

    @Test
    public void playerSnapshotsHideOpponentDeckColorsWhilePreservingViewerDeckColors() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Types.GameStateP playerView = f.game.toGameState(f.player.getId(), false).build();
            Types.GameStateP opponentView = f.game.toGameState(f.opponent.getId(), false).build();

            assertTrue("Viewer should see own remaining deck color breakdown",
                    playerView.getPlayer().getDeckColorsCount() > 0);
            assertEquals("Viewer must never see opponent remaining deck color breakdown",
                    0, playerView.getOpponent().getDeckColorsCount());

            assertTrue("Opponent should see own remaining deck color breakdown",
                    opponentView.getPlayer().getDeckColorsCount() > 0);
            assertEquals("Opponent must never see player remaining deck color breakdown",
                    0, opponentView.getOpponent().getDeckColorsCount());

            f.game.validatePerspectivePrivacyInvariants();
        }
    }

    @Test
    public void forecastOrderPromptRedactsHiddenCandidateMetadataOnInspectedCards() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            // Put a card on top of player's deck whose playable target predicate inspects Deck & opponent Hand.
            Card hiddenDeckCard = f.player.deck.get(2);
            Card hiddenOpponentHandCard = f.opponent.hand.get(0);
            TestUnit publicUnit = f.play(new TestUnit(f.game, "PublicUnit", 0, 2, 2, f.opponent.getId()), f.opponent);

            Card deckTargetingSpell = new Cantrip(f.game, "ProbeSpell", 0, new CounterMap<>(), "", f.player.getId()) {{
                playable.addTargetMultipleCards(Base.Zone.Deck, Predicates::any, 0, 1, "Deck target", id -> {}, false);
                playable.addTargetMultipleCards(Base.Zone.Both_Play, Predicates::any, 0, 1, "Play target", id -> {}, false);
            }};
            deckTargetingSpell.zone = Base.Zone.Deck;
            f.player.deck.add(0, deckTargetingSpell);

            CompletableFuture<Void> forecastTask = f.game.executeAction(() -> f.game.forecast(f.player.getId(), 1));
            ServerGameMessage prompt = waitForPrompt(f.game, f.player.getId(),
                    msg -> msg.hasOrderCards() && msg.getOrderCards().getForecast());

            Types.CardP inspected = prompt.getOrderCards().getCardsToOrder(0);
            assertEquals(deckTargetingSpell.getId().toString(), inspected.getId());
            Set<String> leakedCandidates = new HashSet<>();
            for (Types.Targeting group : inspected.getPlayable().getPlayTargetsList()) {
                leakedCandidates.addAll(group.getPossibleTargetsList());
            }
            assertFalse("Uninspected deck card UUID must be redacted from Forecast card metadata",
                    leakedCandidates.contains(hiddenDeckCard.getId().toString()));
            assertFalse("Opponent hand card UUID must be redacted from Forecast card metadata",
                    leakedCandidates.contains(hiddenOpponentHandCard.getId().toString()));
            assertTrue("Public battlefield target remains visible",
                    leakedCandidates.contains(publicUnit.getId().toString()));

            assertTrue(f.game.acceptResponse(f.player.getId(),
                    ClientGameMessages.ClientGameMessage.newBuilder()
                            .setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                                    .setDecisionId(prompt.getOrderCards().getDecisionId())
                                    .addOrderedCards(deckTargetingSpell.getId().toString()))
                            .build()));
            forecastTask.get(3, TimeUnit.SECONDS);
            f.game.validateMatchStateInvariants();
        }
    }

    // -------------------------------------------------------------------------
    // 4. Match termination & post-terminal immutability
    // -------------------------------------------------------------------------

    @Test
    public void firstStrikeLethalPlayerDefeatStopsNormalCombatWaveAndPhaseTransition() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit firstStriker = f.play(new TestUnit(f.game, "FirstStriker", 0, 5, 3, f.player.getId()), f.player);
            firstStriker.addKeyword(FirstStrike, false);
            TestUnit lifelinkNormal = f.play(new TestUnit(f.game, "NormalLifelink", 0, 4, 3, f.player.getId()), f.player);
            lifelinkNormal.addKeyword(Lifelink, false);
            firstStriker.newTurn();
            lifelinkNormal.newTurn();

            f.player.damagable.loseHealth(10);
            int playerDamagedHealth = f.player.damagable.getHealth();
            f.opponent.damagable.setHealth(4);

            f.setPhase(Types.Phase.ATTACK, f.player.getId(), f.player.getId());
            f.game.selectAttackers(f.player.getId(), new Types.AttackerAssignment[]{
                    Types.AttackerAssignment.newBuilder()
                            .setAttackerId(firstStriker.getId().toString())
                            .setAttacksTo(f.opponent.getId().toString()).build(),
                    Types.AttackerAssignment.newBuilder()
                            .setAttackerId(lifelinkNormal.getId().toString())
                            .setAttacksTo(f.opponent.getId().toString()).build()});
            f.game.pass(f.player.getId());
            f.game.pass(f.opponent.getId());
            f.game.selectBlockers(f.opponent.getId(), new Types.BlockerAssignment[0]);
            assertEquals(Types.Phase.BLOCK_PLAY, f.game.phase);

            f.game.executeAction(() -> {
                f.game.pass(f.player.getId());
                f.game.pass(f.opponent.getId());
            }).join();

            assertTrue(f.game.isEnded());
            // Phase must NOT advance to MAIN_AFTER and normal-wave Lifelink attacker must NOT strike.
            assertEquals(Types.Phase.BLOCK_PLAY, f.game.phase);
            assertEquals(playerDamagedHealth, f.player.damagable.getHealth());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void terminalMatchRejectsAllDirectEngineAndDelegatorMutations() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit unit = f.play(new TestUnit(f.game, "Immortal", 0, 3, 4, f.player.getId()), f.player);
            TestUnit enemy = f.play(new TestUnit(f.game, "EnemyImmortal", 0, 2, 3, f.opponent.getId()), f.opponent);
            f.player.addEnergy(3, false);
            f.player.addMaxEnergy(3);
            f.player.addKnowledge(new CounterMap<>(BLUE, 2));

            f.game.executeAction(() -> f.game.gameEnd(f.player.getId(), true)).join();
            assertTrue(f.game.isEnded());
            String terminalSnapshot = f.snapshot();
            int debtBefore = f.game.getDebtDue(f.player.getId());
            int deckBefore = f.player.deck.size();

            // Attempt direct mutators across Base, Actions, Combat, Putters, CardDelegators, PlayerDelegators, Turns.
            f.game.incurDebt(f.player.getId(), 4);
            f.game.destroy(unit.getId());
            f.game.destroyFromCombat(unit.getId());
            f.game.destroyAllUnits();
            f.game.destroyAttackedUnits(f.player.getId());
            f.game.returnAllCardsToHand();
            f.game.purge(unit.getId());
            f.game.purge(f.player.getId(), unit.getId());
            f.game.purgeFromDeck(f.player.getId(), 3);
            f.game.deplete(unit.getId());
            f.game.ready(unit.getId());
            f.game.dealDamage(unit.getId(), enemy.getId(), 10);
            f.game.dealDamageToAll(f.player.getId(), unit.getId(), new com.visitor.card.containers.Damage(5));
            f.game.heal(unit.getId(), 5);
            f.game.addShield(unit.getId(), 4, false);
            f.game.addAttackAndHealth(unit.getId(), 5, 5, false);
            f.game.removeAttackAndHealth(unit.getId(), 2, 2);
            f.game.setAttackAndHealth(unit.getId(), 9, 9);
            f.game.addEnergy(f.player.getId(), 5, false);
            f.game.removeEnergy(f.player.getId(), 2);
            f.game.addKnowledge(f.player.getId(), new CounterMap<>(PURPLE, 3));
            f.game.loseHealth(f.player.getId(), 10);
            f.game.gainHealth(f.player.getId(), 10);
            f.game.changePhase();

            assertEquals(debtBefore, f.game.getDebtDue(f.player.getId()));
            assertEquals(deckBefore, f.player.deck.size());
            assertEquals(terminalSnapshot, f.snapshot());
            f.game.validateMatchStateInvariants();
        }
    }

    // -------------------------------------------------------------------------
    // 5. Rejected-command atomicity & unexpected-exception consistency
    // -------------------------------------------------------------------------

    @Test
    public void unexpectedCostExceptionDuringPlayCardRestoresHandOrderEssenceBucketsAndClearsTargets() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit targetUnit = f.play(new TestUnit(f.game, "TargetUnit", 0, 2, 2, f.opponent.getId()), f.opponent);
            f.player.addEnergy(2, false);
            f.player.addEnergy(1, true);

            Card throwingSpell = new Cantrip(f.game, "ExplodingCost", 2, new CounterMap<>(), "", f.player.getId()) {{
                playable.addTargetSingleCard(Base.Zone.Both_Play, Predicates::isUnit, "Cost target",
                        id -> { throw new IllegalStateException("Injected cost failure"); }, true);
            }};
            // Insert at index 1 in Hand to verify exact index restoration.
            throwingSpell.zone = Base.Zone.Hand;
            f.player.hand.add(1, throwingSpell);

            List<Card> handOrderBefore = new ArrayList<>(f.player.hand);
            String targetGroupId = throwingSpell.toCardMessage().getPlayable().getPlayTargets(0).getId();
            Types.TargetSelection sel = Types.TargetSelection.newBuilder()
                    .setId(targetGroupId)
                    .addTargets(targetUnit.getId().toString())
                    .build();

            assertThrows(IllegalStateException.class,
                    () -> f.game.playCard(f.player.getId(), throwingSpell.getId(), new Arraylist<>(sel)));

            assertEquals(handOrderBefore, new ArrayList<>(f.player.hand));
            assertEquals(Base.Zone.Hand, throwingSpell.zone);
            assertEquals(2, f.player.getRegularEnergy());
            assertEquals(1, f.player.getTurnlyEnergy());
            assertEquals(0, f.game.getCostPaymentDepth());
            assertTrue(f.game.stack.isEmpty());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void unexpectedExceptionDuringActivateCardClearsSelectedTargetsAndPreservesInvariants() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit source = f.play(new TestUnit(f.game, "FaultyActivator", 0, 2, 3, f.player.getId()), f.player);
            TestUnit target = f.play(new TestUnit(f.game, "Target", 0, 2, 2, f.opponent.getId()), f.opponent);

            ActivatedAbility faultyAbility = new ActivatedAbility(f.game, source, 0, "Faulty cost");
            faultyAbility.addTargeting(Base.Zone.Both_Play, Predicates::isUnit, 1, 1, "Pick unit",
                    id -> { throw new IllegalStateException("Injected activation cost failure"); }, true);
            source.activatableForTransformOrInit(f.game, faultyAbility);

            String targetGroupId = faultyAbility.getTargetingAbility().getTargets(0).getId();
            Types.TargetSelection sel = Types.TargetSelection.newBuilder()
                    .setId(targetGroupId)
                    .addTargets(target.getId().toString())
                    .build();

            assertThrows(IllegalStateException.class,
                    () -> f.game.activateCard(f.player.getId(), source.getId(), faultyAbility.id, new Arraylist<>(sel)));
            assertEquals(0, f.game.getCostPaymentDepth());
            assertTrue(f.game.stack.isEmpty());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void triggerRegistrationMigrationAndDeferredDeregistrationPreserveInvariants() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            AtomicInteger fires = new AtomicInteger();
            Card watcher = new com.visitor.card.types.Asset(
                    f.game, "Watcher", 0, new CounterMap<>(), "", f.player.getId()) {{
                addObserver(TypedObserver.onAnyTurnStart(this, fires::incrementAndGet));
            }};
            f.game.putTo(f.player.getId(), watcher, Base.Zone.Play);
            watcher.enterPlay();
            f.game.validateMatchStateInvariants();

            // Repeated enterPlay/register must remain idempotent under the same controller.
            watcher.deregister();
            f.game.flushFacts();
            f.game.validateMatchStateInvariants();

            // Re-enter and transfer control on battlefield via possessTo; verify registry moves once.
            watcher.enterPlay();
            assertEquals(1, Collections.frequency(f.game.liveEventCoordinator().observerBucketsView().get(f.player.getId()), watcher));
            assertEquals(0, Collections.frequency(f.game.liveEventCoordinator().observerBucketsView().get(f.opponent.getId()), watcher));

            f.game.possessTo(f.opponent.getId(), watcher.getId(), Base.Zone.Play);
            assertEquals(0, Collections.frequency(f.game.liveEventCoordinator().observerBucketsView().get(f.player.getId()), watcher));
            assertEquals(1, Collections.frequency(f.game.liveEventCoordinator().observerBucketsView().get(f.opponent.getId()), watcher));
            f.game.validateMatchStateInvariants();

            f.game.destroy(watcher.getId());
            f.game.flushFacts();
            assertEquals(0, Collections.frequency(f.game.liveEventCoordinator().observerBucketsView().get(f.opponent.getId()), watcher));
            assertTrue(f.game.liveEventCoordinator().pendingDeregisterView().isEmpty());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void attachCallbackExceptionRollsBackBothHostAndAttachmentTargetPointers() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit host = f.play(new TestUnit(f.game, "AttachHost", 0, 2, 3, f.player.getId()), f.player);
            Card brokenAttachment = new com.visitor.card.types.Attachment(
                    f.game, "BrokenAttachment", 0, new CounterMap<>(), "",
                    f.player.getId(), Predicates::isUnit,
                    id -> { throw new IllegalStateException("Injected afterAttached failure"); },
                    id -> {}) {};
            f.game.putTo(f.player.getId(), brokenAttachment, Base.Zone.Play);
            brokenAttachment.setAttachmentTarget(host.getId());

            assertThrows(IllegalStateException.class, brokenAttachment::attachToSelectedTarget);
            assertTrue(host.attachments.isEmpty());
            assertNull(brokenAttachment.getAttachmentTarget());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void forEachInZoneSnapshotsLiveContainerAndStopsOnTerminalOutcome() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit u1 = f.play(new TestUnit(f.game, "ZoneU1", 0, 2, 2, f.player.getId()), f.player);
            TestUnit u2 = f.play(new TestUnit(f.game, "ZoneU2", 0, 2, 2, f.player.getId()), f.player);
            TestUnit u3 = f.play(new TestUnit(f.game, "ZoneU3", 0, 2, 2, f.player.getId()), f.player);

            // Mutating Play container during forEachInZone must not throw ConcurrentModificationException.
            List<UUID> visited = new ArrayList<>();
            f.game.forEachInZone(f.player.getId(), Base.Zone.Play, Predicates::isUnit, id -> {
                visited.add(id);
                if (id.equals(u1.getId())) {
                    f.game.destroy(u1.getId());
                }
            });
            assertEquals(java.util.Arrays.asList(u1.getId(), u2.getId(), u3.getId()), visited);
            assertEquals(0, f.game.countInZone(UUID.randomUUID(), Base.Zone.Play, Predicates::any));
            f.game.validateMatchStateInvariants();

            // Ending match mid-iteration halts remaining callbacks and runIf* helpers.
            AtomicInteger postEndCalls = new AtomicInteger();
            f.game.executeAction(() -> {
                f.game.forEachInZone(f.player.getId(), Base.Zone.Play, Predicates::isUnit, id -> {
                    if (id.equals(u2.getId())) {
                        f.game.gameEnd(f.player.getId(), true);
                    } else {
                        postEndCalls.incrementAndGet();
                    }
                });
                f.game.runIfInPlay(u3.getId(), postEndCalls::incrementAndGet);
                f.game.runIfHasKnowledge(f.player.getId(), new CounterMap<>(), postEndCalls::incrementAndGet);
            }).join();
            assertTrue(f.game.isEnded());
            assertEquals(0, postEndCalls.get());
            f.game.validateMatchStateInvariants();
        }
    }

    @Test
    public void unknownPlayerVictoryClaimTriggerRegistrationAndNullConnectionGuardsPreserveInvariants() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            TestUnit unit = f.play(new TestUnit(f.game, "GuardUnit", 0, 2, 2, f.player.getId()), f.player);
            UUID unknown = UUID.randomUUID();

            // Unknown winner alternate-victory claim and unknown controller trigger registration must no-op safely.
            f.game.claimAlternateVictory(unknown, () -> true);
            assertFalse(f.game.isEnded());
            f.game.registerObserverCard(unknown, unit);
            f.game.registerObserverCard(f.player.getId(), null);

            // Null keys/values on Connections ConcurrentHashMap wrappers must not throw NPE.
            f.game.setLastMessage(null, ServerGameMessage.newBuilder().build());
            f.game.setLastMessage(f.player.getId(), null);
            f.game.setLastMessage(unknown, ServerGameMessage.newBuilder().build());
            assertNull(f.game.getLastMessage(null));
            assertNull(f.game.getLastMessage(unknown));
            f.game.addConnection(null, null);
            f.game.removeConnection(null, null);
            f.game.validateMatchStateInvariants();
        }
    }

    // -------------------------------------------------------------------------
    // 6. Seeded property-based & model-based fuzzing harnesses
    // -------------------------------------------------------------------------

    @Test
    public void seededModelBasedResourceEssenceBucketAndStudyFuzzer() throws Exception {
        long[] seeds = {0x51A7E1L, 0xC0FFEE2L, 0x9E3779B9L, 0x42424242L, 0xDEADBEEFL};
        for (long seed : seeds) {
            Random rng = new Random(seed);
            try (GameTestFixture f = new GameTestFixture()) {
                int modelReg = f.player.getRegularEnergy();
                int modelTurnly = f.player.getTurnlyEnergy();
                int modelMax = f.player.getMaxEnergy();
                int modelStudies = f.player.getStudiesLeft();
                int modelCredits = f.player.getFreePlayCredits();

                for (int step = 0; step < 120; step++) {
                    int op = rng.nextInt(7);
                    String snapBefore = f.snapshot();
                    switch (op) {
                        case 0: { // addEnergy(delta, turnly)
                            boolean turnly = rng.nextBoolean();
                            int delta = rng.nextInt(11) - 4; // [-4, 6]
                            long nextBucket = (long) (turnly ? modelTurnly : modelReg) + delta;
                            long nextTotal = (long) modelReg + modelTurnly + delta;
                            if (nextBucket >= 0 && nextTotal <= Integer.MAX_VALUE) {
                                f.player.addEnergy(delta, turnly);
                                if (turnly) modelTurnly += delta;
                                else modelReg += delta;
                            } else {
                                assertThrows(IllegalGameActionException.class, () -> f.player.addEnergy(delta, turnly));
                                assertEquals(snapBefore, f.snapshot());
                            }
                            break;
                        }
                        case 1: { // removeEnergy(cost) — spends turnly essence first, then regular
                            int cost = rng.nextInt(12) - 2; // [-2, 9]
                            if (cost >= 0 && cost <= modelReg + modelTurnly) {
                                f.player.removeEnergy(cost);
                                int fromTurnly = Math.min(modelTurnly, cost);
                                modelTurnly -= fromTurnly;
                                modelReg -= (cost - fromTurnly);
                            } else {
                                assertThrows(IllegalGameActionException.class, () -> f.player.removeEnergy(cost));
                                assertEquals(snapBefore, f.snapshot());
                            }
                            break;
                        }
                        case 2: { // addMaxEnergy(delta)
                            int delta = rng.nextInt(9) - 3;
                            if (modelMax + delta >= 0) {
                                f.player.addMaxEnergy(delta);
                                modelMax += delta;
                            } else {
                                assertThrows(IllegalGameActionException.class, () -> f.player.addMaxEnergy(delta));
                                assertEquals(snapBefore, f.snapshot());
                            }
                            break;
                        }
                        case 3: { // removeMaxEnergy(count)
                            int count = rng.nextInt(8) - 2;
                            if (count >= 0 && count <= modelMax) {
                                f.player.removeMaxEnergy(count);
                                modelMax -= count;
                            } else {
                                assertThrows(IllegalGameActionException.class, () -> f.player.removeMaxEnergy(count));
                                assertEquals(snapBefore, f.snapshot());
                            }
                            break;
                        }
                        case 4: { // addStudyCount(delta)
                            int delta = rng.nextInt(7) - 3;
                            if (modelStudies + delta >= 0) {
                                f.player.addStudyCount(delta);
                                modelStudies += delta;
                            } else {
                                assertThrows(IllegalGameActionException.class, () -> f.player.addStudyCount(delta));
                                assertEquals(snapBefore, f.snapshot());
                            }
                            break;
                        }
                        case 5: { // removeStudy(count)
                            int count = rng.nextInt(6) - 2;
                            if (count >= 0 && count <= modelStudies) {
                                f.player.removeStudy(count);
                                modelStudies -= count;
                            } else {
                                assertThrows(IllegalGameActionException.class, () -> f.player.removeStudy(count));
                                assertEquals(snapBefore, f.snapshot());
                            }
                            break;
                        }
                        case 6: { // addFreePlayCredit / useFreePlayCredit
                            if (rng.nextBoolean()) {
                                f.player.addFreePlayCredit();
                                modelCredits++;
                            } else if (modelCredits > 0) {
                                f.player.useFreePlayCredit();
                                modelCredits--;
                            } else {
                                assertThrows(IllegalGameActionException.class, f.player::useFreePlayCredit);
                                assertEquals(snapBefore, f.snapshot());
                            }
                            break;
                        }
                    }

                    assertEquals(modelReg, f.player.getRegularEnergy());
                    assertEquals(modelTurnly, f.player.getTurnlyEnergy());
                    assertEquals(modelReg + modelTurnly, f.player.getEnergy());
                    assertEquals(modelMax, f.player.getMaxEnergy());
                    assertEquals(modelStudies, f.player.getStudiesLeft());
                    assertEquals(modelCredits, f.player.getFreePlayCredits());
                    f.game.validateMatchStateInvariants();
                }
            }
        }
    }

    @Test
    public void seededModelBasedZoneOwnershipCombatAndAttachmentFuzzer() throws Exception {
        long[] seeds = {101L, 202L, 303L, 404L, 505L};
        for (long seed : seeds) {
            Random rng = new Random(seed);
            try (GameTestFixture f = new GameTestFixture()) {
                Set<UUID> allKnownCardIds = new HashSet<>();
                Set<UUID> purgedIds = new HashSet<>();
                for (Card c : f.game.getAllCards(t -> true)) allKnownCardIds.add(c.getId());

                f.game.executeAction(() -> {
                    for (int step = 0; step < 100; step++) {
                        Player actor = rng.nextBoolean() ? f.player : f.opponent;
                        Player other = actor == f.player ? f.opponent : f.player;
                        int op = rng.nextInt(10);

                        switch (op) {
                            case 0: { // Draw 0..2 cards if deck permits
                                int count = Math.min(rng.nextInt(3), actor.deck.size());
                                if (count < actor.deck.size()) {
                                    f.game.draw(actor.getId(), count);
                                }
                                break;
                            }
                            case 1: { // Single discard (valid or foreign/random rejected no-op)
                                UUID target = (!actor.hand.isEmpty() && rng.nextInt(3) > 0)
                                        ? actor.hand.get(rng.nextInt(actor.hand.size())).getId()
                                        : (!other.hand.isEmpty() ? other.hand.get(0).getId() : UUID.randomUUID());
                                f.game.discard(actor.getId(), target);
                                break;
                            }
                            case 2: { // Random discard
                                f.game.discardAtRandom(actor.getId());
                                break;
                            }
                            case 3: { // Deploy a fresh unit to Play
                                TestUnit u = new TestUnit(f.game, "FuzzUnit-" + step, 0,
                                        1 + rng.nextInt(4), 1 + rng.nextInt(4), actor.getId());
                                allKnownCardIds.add(u.getId());
                                f.game.putTo(actor.getId(), u, Base.Zone.Play);
                                u.enterPlay();
                                u.newTurn();
                                break;
                            }
                            case 4: { // Deploy and attach an Attacher to an existing unit in Play
                                List<Card> units = new ArrayList<>();
                                for (Card c : actor.playArea) if (c.hasType(Card.CardType.Unit)) units.add(c);
                                for (Card c : other.playArea) if (c.hasType(Card.CardType.Unit)) units.add(c);
                                if (!units.isEmpty()) {
                                    Card host = units.get(rng.nextInt(units.size()));
                                    Attacher att = new Attacher(f.game, actor.getId());
                                    allKnownCardIds.add(att.getId());
                                    f.game.putTo(actor.getId(), att, Base.Zone.Play);
                                    att.setAttachmentTarget(host.getId());
                                    att.enterPlay();
                                }
                                break;
                            }
                            case 5: { // possessTo across zones
                                List<Card> candidates = new ArrayList<>(other.playArea);
                                if (candidates.isEmpty()) candidates.addAll(other.discardPile);
                                if (!candidates.isEmpty()) {
                                    Card chosen = candidates.get(rng.nextInt(candidates.size()));
                                    if (chosen.getAttachmentTarget() == null) {
                                        Base.Zone dest = rng.nextBoolean() ? Base.Zone.Play : Base.Zone.Hand;
                                        f.game.possessTo(actor.getId(), chosen.getId(), dest);
                                    }
                                }
                                break;
                            }
                            case 6: { // Return battlefield card to Hand or move Discard card to Deck
                                if (!actor.playArea.isEmpty() && rng.nextBoolean()) {
                                    Card c = actor.playArea.get(rng.nextInt(actor.playArea.size()));
                                    f.game.returnToHand(c.getId());
                                } else if (!actor.discardPile.isEmpty()) {
                                    Card c = actor.discardPile.get(rng.nextInt(actor.discardPile.size()));
                                    if (rng.nextBoolean()) f.game.putToTopOfDeck(c.getId());
                                    else f.game.putToBottomOfDeck(c.getId());
                                }
                                break;
                            }
                            case 7: { // Non-lethal or lethal damage / counter operations
                                if (!actor.playArea.isEmpty()) {
                                    Card c = actor.playArea.get(rng.nextInt(actor.playArea.size()));
                                    c.addCounters("charge", rng.nextInt(3));
                                    c.removeCounters("charge", rng.nextInt(3));
                                    if (c.isDamagable() && c.hasType(Card.CardType.Unit)) {
                                        f.game.dealDamage(c.getId(), c.getId(), rng.nextInt(3));
                                    }
                                }
                                break;
                            }
                            case 8: { // Destroy or purge a card
                                if (!other.playArea.isEmpty()) {
                                    Card c = other.playArea.get(rng.nextInt(other.playArea.size()));
                                    if (rng.nextBoolean()) {
                                        f.game.destroy(c.getId());
                                    } else if (c.attachments.isEmpty()) {
                                        f.game.purge(c.getId());
                                        purgedIds.add(c.getId());
                                    }
                                }
                                break;
                            }
                            case 9: { // Full combat round simulation if in MAIN_BEFORE
                                if (f.game.phase == Types.Phase.MAIN_BEFORE && !f.game.isEnded()) {
                                    f.setPhase(Types.Phase.ATTACK, f.player.getId(), f.player.getId());
                                    List<Types.AttackerAssignment> atks = new ArrayList<>();
                                    for (Card c : f.player.playArea) {
                                        if (c.canAttack() && rng.nextBoolean()) {
                                            atks.add(Types.AttackerAssignment.newBuilder()
                                                    .setAttackerId(c.getId().toString())
                                                    .setAttacksTo(f.opponent.getId().toString())
                                                    .build());
                                        }
                                    }
                                    f.game.selectAttackers(f.player.getId(), atks.toArray(new Types.AttackerAssignment[0]));
                                    f.game.validateMatchStateInvariants();
                                    if (!atks.isEmpty()) {
                                        f.game.pass(f.player.getId());
                                        f.game.pass(f.opponent.getId());
                                        f.game.selectBlockers(f.opponent.getId(), new Types.BlockerAssignment[0]);
                                        f.game.validateMatchStateInvariants();
                                        f.game.pass(f.player.getId());
                                        f.game.pass(f.opponent.getId());
                                    }
                                    if (!f.game.isEnded()) {
                                        f.setPhase(Types.Phase.MAIN_BEFORE, f.player.getId(), f.player.getId());
                                    }
                                }
                                break;
                            }
                        }

                        f.game.validateMatchStateInvariants();
                        f.game.validatePerspectivePrivacyInvariants();

                        // Conservation law: every created/deck card is either in exactly one live zone or purged.
                        int liveCount = f.player.deck.size() + f.player.hand.size()
                                + f.player.playArea.size() + f.player.discardPile.size()
                                + f.opponent.deck.size() + f.opponent.hand.size()
                                + f.opponent.playArea.size() + f.opponent.discardPile.size()
                                + f.game.stack.size();
                        assertEquals("Card conservation violated at seed=" + seed + " step=" + step,
                                allKnownCardIds.size(), liveCount + purgedIds.size());
                    }
                }).join();
            }
        }
    }

    @Test
    public void seededModelBasedClientCommandAtomicityAndTerminalImmutabilityFuzzer() throws Exception {
        long[] seeds = {7001L, 7002L, 7003L, 7004L, 7005L, 7006L};
        Knowledge[] colors = {RED, BLUE, GREEN, YELLOW, PURPLE};
        for (long seed : seeds) {
            Random rng = new Random(seed);
            try (Game game = new Game()) {
                Player p1 = new Player(game, "p1", new String[]{"24;base.Stormtrooper"});
                Player p2 = new Player(game, "p2", new String[]{"24;base.Stormtrooper"});
                game.addPlayers(p1, p2);
                p1.clock.pause();
                p2.clock.pause();

                game.executeAction(() -> {
                    for (int step = 0; step < 90; step++) {
                        UUID actor = rng.nextInt(4) == 0
                                ? UUID.randomUUID()
                                : (rng.nextBoolean() ? p1.getId() : p2.getId());
                        Player actorPlayer = game.players.get(actor);
                        String snapBefore = snapshotMatch(game, p1, p2);
                        int historyBefore = game.history.size();
                        boolean wasEnded = game.isEnded();

                        try {
                            int cmd = rng.nextInt(8);
                            switch (cmd) {
                                case 0:
                                    game.keep(actor);
                                    break;
                                case 1:
                                    game.redraw(actor);
                                    break;
                                case 2:
                                    game.pass(actor);
                                    break;
                                case 3: {
                                    UUID cardId = (actorPlayer != null && !actorPlayer.hand.isEmpty() && rng.nextInt(3) > 0)
                                            ? actorPlayer.hand.get(rng.nextInt(actorPlayer.hand.size())).getId()
                                            : UUID.randomUUID();
                                    Knowledge k = colors[rng.nextInt(colors.length)];
                                    game.studyCard(actor, cardId, true, new CounterMap<>(k, 1));
                                    break;
                                }
                                case 4: {
                                    UUID cardId = (actorPlayer != null && !actorPlayer.hand.isEmpty() && rng.nextInt(3) > 0)
                                            ? actorPlayer.hand.get(rng.nextInt(actorPlayer.hand.size())).getId()
                                            : UUID.randomUUID();
                                    game.playCard(actor, cardId, new Arraylist<>());
                                    break;
                                }
                                case 5: {
                                    List<Types.AttackerAssignment> atks = new ArrayList<>();
                                    if (actorPlayer != null && !actorPlayer.playArea.isEmpty() && rng.nextBoolean()) {
                                        Card c = actorPlayer.playArea.get(rng.nextInt(actorPlayer.playArea.size()));
                                        UUID target = rng.nextInt(4) == 0
                                                ? actor
                                                : game.getOpponentId(actor);
                                        atks.add(Types.AttackerAssignment.newBuilder()
                                                .setAttackerId(c.getId().toString())
                                                .setAttacksTo(target.toString())
                                                .build());
                                    }
                                    game.selectAttackers(actor, atks.toArray(new Types.AttackerAssignment[0]));
                                    break;
                                }
                                case 6: {
                                    List<Types.BlockerAssignment> blks = new ArrayList<>();
                                    if (actorPlayer != null && !actorPlayer.playArea.isEmpty()
                                            && !game.attackers.isEmpty() && rng.nextBoolean()) {
                                        Card c = actorPlayer.playArea.get(rng.nextInt(actorPlayer.playArea.size()));
                                        UUID atk = game.attackers.get(rng.nextInt(game.attackers.size()));
                                        blks.add(Types.BlockerAssignment.newBuilder()
                                                .setBlockerId(c.getId().toString())
                                                .setBlockedBy(atk.toString())
                                                .build());
                                    }
                                    game.selectBlockers(actor, blks.toArray(new Types.BlockerAssignment[0]));
                                    break;
                                }
                                case 7: {
                                    if (step == 70 && !game.isEnded()) {
                                        game.gameEnd(p1.getId(), true);
                                    } else {
                                        game.activateCard(actor, UUID.randomUUID(), UUID.randomUUID(), new Arraylist<>());
                                    }
                                    break;
                                }
                            }
                            assertFalse("Ended match should reject all ClientActions at seed=" + seed + " step=" + step,
                                    wasEnded);
                        } catch (IllegalGameActionException rejected) {
                            assertEquals("Rejected command mutated match state at seed=" + seed + " step=" + step
                                            + " (" + rejected.getMessage() + ")",
                                    snapBefore, snapshotMatch(game, p1, p2));
                            assertEquals(historyBefore, game.history.size());
                        }

                        if (wasEnded) {
                            assertEquals("Post-terminal state changed at seed=" + seed + " step=" + step,
                                    snapBefore, snapshotMatch(game, p1, p2));
                        }
                        game.validateMatchStateInvariants();
                        game.validatePerspectivePrivacyInvariants();
                    }
                }).join();
            }
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static ServerGameMessage waitForPrompt(
            Game game,
            UUID playerId,
            java.util.function.Predicate<ServerGameMessage> matcher) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (System.nanoTime() < deadline) {
            ServerGameMessage msg = game.getLastMessage(playerId);
            if (msg != null && matcher.test(msg)) {
                return msg;
            }
            Thread.sleep(10);
        }
        fail("Timed out waiting for expected prompt to " + playerId);
        return null;
    }

    private static String snapshotMatch(Game game, Player p1, Player p2) {
        Types.GameStateP.Builder s1 = game.toGameState(p1.getId(), false);
        s1.getPlayerBuilder().clearTime();
        s1.getOpponentBuilder().clearTime();
        Types.GameStateP.Builder s2 = game.toGameState(p2.getId(), false);
        s2.getPlayerBuilder().clearTime();
        s2.getOpponentBuilder().clearTime();
        return s1.build().toString() + "|" + s2.build().toString()
                + "|passes=" + game.passCount
                + "|turn=" + game.turnCount
                + "|ended=" + game.isEnded();
    }

    private static class TestUnit extends Unit {
        TestUnit(Game game, String name, int cost, int attack, int health, UUID owner) {
            super(game, name, cost, new CounterMap<>(), "", attack, health, owner);
        }

        void activatableForTransformOrInit(Game g, ActivatedAbility ability) {
            if (activatable == null) {
                activatable = new Activatable(g, this);
            }
            activatable.addActivatedAbility(ability);
        }
    }
}
