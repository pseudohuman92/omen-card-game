package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.Damage;
import com.visitor.game.Event;
import com.visitor.game.IllegalGameActionException;
import com.visitor.game.Player;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.HelperFunctions;
import com.visitor.sets.base.*;
import com.visitor.protocol.Types;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import java.util.UUID;
import java.util.function.Predicate;

import static com.visitor.game.parts.Base.Zone.*;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import static org.junit.Assert.*;

public class StrainCardsTest {
    private GameTestFixture f;

    @Before public void setUp() { f = new GameTestFixture(); }
    @After public void tearDown() throws Exception { f.close(); }

    private <T extends Card> T board(T card, Player owner) {
        f.play(card, owner);
        card.enterPlay();
        return card;
    }

    private void fund(int green) {
        f.player.addKnowledge(new CounterMap<>(GREEN, green));
        f.player.addEnergy(20, false);
        f.player.addMaxEnergy(20);
    }

    private Types.TargetSelection select(Types.Targeting group, UUID id) {
        return Types.TargetSelection.newBuilder().setId(group.getId()).addTargets(id.toString()).build();
    }

    private void resolve() {
        f.game.pass(f.opponent.getId());
        f.game.pass(f.player.getId());
    }

    private void autoSelectFirstLegalTarget() throws Exception {
        f.close();
        f = new GameTestFixture(new Game() {
            @Override public Arraylist<UUID> selectFromZone(UUID player, Zone zone,
                    Predicate<Targetable> valid, int min, int max, String message) {
                return new Arraylist<>(getAllFrom(player, zone, valid).get(0).getId());
            }
        });
    }

    @Test public void strainCardsRemainLoadableByDeckId() {
        String[] names = {"PatientZero", "CarrionFeeder", "PitbornBruiser", "DiscardedSpecimen",
                "AcceleratedMutation", "ExperimentalSerum", "Bonebreaker", "RapidRegenerator",
                "FleshHarvester", "TissueTransplant", "AlphaPredator", "FleshboundColossus",
                "MutationCatalyst", "UnstableChimera", "ThePrimeOrganism"};
        assertEquals(15, names.length);
        for (String name : names) {
            Card card = HelperFunctions.createCard(f.game, f.player.getId(), "base." + name);
            assertNotNull(name, card);
            assertEquals(1, card.types.size());
            assertTrue(card.knowledge.getOrDefault(GREEN, 0) >= 1);
            if (card.hasType(Card.CardType.Unit)) {
                assertEquals(2, card.subtypes.size());
                assertEquals(card.getAttack(), card.damagable.getPrintedAttack());
                assertEquals(card.getHealth(), card.damagable.getPrintedHealth());
            } else {
                assertTrue(card.hasType(Card.CardType.Spell));
                assertEquals(1, card.subtypes.size());
                assertTrue(card.subtypes.contains(Card.CardSubtype.Ritual));
            }
            assertEquals(card.text, card.toCardMessage().getDescription());
            assertEquals(card.subtypes.size(), card.toCardMessage().getSubtypesCount());
        }
    }

    @Test public void adaptOnlyAfterSurvivingDamageAndOnceEachTurn() {
        PatientZero patient = board(new PatientZero(f.game, f.player.getId()), f.player);
        patient.receiveDamage(new Damage(1, true, false), null);
        f.game.processEvents();
        assertEquals(2, patient.getAttack());
        assertEquals(3, patient.damagable.getMaxHealth());
        patient.receiveDamage(new Damage(1, true, false), null);
        f.game.processEvents();
        assertEquals(2, patient.getAttack());
        f.game.addEvent(Event.turnStart(f.opponent.getId()), true);
        patient.heal(2);
        patient.receiveDamage(new Damage(1, true, false), null);
        f.game.processEvents();
        assertEquals(3, patient.getAttack());

        PatientZero lethal = board(new PatientZero(f.game, f.player.getId()), f.player);
        lethal.receiveDamage(new Damage(2, true, false), null);
        f.game.processEvents();
        assertEquals(Discard_Pile, lethal.zone);
        assertEquals(1, lethal.getAttack());
    }

    @Test public void greenKnowledgeIsAPlayRequirementNotAnExtraPayment() {
        PatientZero patient = f.hand(new PatientZero(f.game, f.player.getId()), f.player);
        assertFalse(patient.canPlay(true));
        f.player.addEnergy(1, false);
        assertFalse(patient.canPlay(true));
        f.player.addKnowledge(new CounterMap<>(GREEN, 1));
        assertTrue(patient.canPlay(true));
        f.game.playCard(f.player.getId(), patient.getId(), new Arraylist<>());
        assertEquals(0, f.player.getEnergy());
        assertEquals(1, f.player.getKnowledgeCount(GREEN));
        resolve();
        assertEquals(Play, patient.zone);
    }

    @Test public void harvestCountsOtherFriendlyDeathsAndColossusCapsAtTwo() {
        CarrionFeeder feeder = board(new CarrionFeeder(f.game, f.player.getId()), f.player);
        FleshboundColossus colossus = board(new FleshboundColossus(f.game, f.player.getId()), f.player);
        for (int i = 0; i < 3; i++) {
            PatientZero victim = board(new PatientZero(f.game, f.player.getId()), f.player);
            f.game.destroy(victim.getId());
            f.game.processEvents();
        }
        assertEquals(4, feeder.getAttack());
        assertEquals(6, colossus.getAttack());
        PatientZero enemy = board(new PatientZero(f.game, f.opponent.getId()), f.opponent);
        f.game.destroy(enemy.getId());
        f.game.processEvents();
        assertEquals(4, feeder.getAttack());
        f.game.addEvent(Event.turnStart(f.opponent.getId()), true);
        PatientZero newVictim = board(new PatientZero(f.game, f.player.getId()), f.player);
        f.game.destroy(newVictim.getId());
        f.game.processEvents();
        assertEquals(7, colossus.getAttack());
    }

    @Test public void killerExchangesCombatDamageCreditsKillAndIsUsedOnce() {
        Bonebreaker bonebreaker = board(new Bonebreaker(f.game, f.player.getId()), f.player);
        PatientZero enemy = board(new PatientZero(f.game, f.opponent.getId()), f.opponent);
        Types.TargetingAbility ability = bonebreaker.toCardMessage().getActivatable().getActivateTargets(0);
        f.game.activateCard(f.player.getId(), bonebreaker.getId(), UUID.fromString(ability.getId()),
                new Arraylist<>(select(ability.getTargets(1), enemy.getId())));
        resolve();
        assertEquals(Discard_Pile, enemy.zone);
        assertEquals(4, bonebreaker.getAttack());
        assertTrue(bonebreaker.isDepleted());
        assertFalse(bonebreaker.hasKeyword(Card.Keyword.Killer));
        f.game.ready(bonebreaker.getId());
        assertFalse(bonebreaker.canActivate());
    }

    @Test public void killerCanActivateDuringDeploymentButOnlyOncePerBattlefieldEntry() {
        fund(2);
        Bonebreaker bonebreaker = f.hand(new Bonebreaker(f.game, f.player.getId()), f.player);
        f.game.playCard(f.player.getId(), bonebreaker.getId(), new Arraylist<>());
        resolve();
        assertEquals(Play, bonebreaker.zone);
        assertTrue(bonebreaker.isDeploying());
        PatientZero first = board(new PatientZero(f.game, f.opponent.getId()), f.opponent);
        assertTrue(bonebreaker.canActivate());
        Types.TargetingAbility ability = bonebreaker.toCardMessage().getActivatable().getActivateTargets(0);
        f.game.activateCard(f.player.getId(), bonebreaker.getId(), UUID.fromString(ability.getId()),
                new Arraylist<>(select(ability.getTargets(1), first.getId())));
        resolve();
        assertEquals(Discard_Pile, first.zone);
        assertFalse(bonebreaker.hasKeyword(Card.Keyword.Killer));
        assertEquals(first.damagable.getMaxHealth(), first.getHealth());
        f.player.newTurn();
        PatientZero second = board(new PatientZero(f.game, f.opponent.getId()), f.opponent);
        assertFalse(bonebreaker.canActivate());
        bonebreaker.returnToHand();
        bonebreaker.moveToZone(Play);
        bonebreaker.enterPlay();
        f.player.newTurn();
        assertTrue(bonebreaker.hasKeyword(Card.Keyword.Killer));
        assertTrue(bonebreaker.canActivate());
        assertEquals(Play, second.zone);
    }

    @Test public void pitbornOnlyGrowsFromCombatAndAlphaHealsAfterACombatKill() {
        PitbornBruiser bruiser = board(new PitbornBruiser(f.game, f.player.getId()), f.player);
        bruiser.receiveDamage(new Damage(1, true, false), null);
        f.game.processEvents();
        assertEquals(2, bruiser.getAttack());
        bruiser.receiveDamage(new Damage(1, false, true), null);
        f.game.processEvents();
        assertEquals(3, bruiser.getAttack());

        AlphaPredator alpha = board(new AlphaPredator(f.game, f.player.getId()), f.player);
        PatientZero enemy = board(new PatientZero(f.game, f.opponent.getId()), f.opponent);
        Types.TargetingAbility ability = alpha.toCardMessage().getActivatable().getActivateTargets(0);
        f.game.activateCard(f.player.getId(), alpha.getId(), UUID.fromString(ability.getId()),
                new Arraylist<>(select(ability.getTargets(1), enemy.getId())));
        resolve();
        assertEquals(Discard_Pile, enemy.zone);
        assertEquals(4, alpha.getHealth());
    }

    @Test public void acceleratedMutationBuffsThenHealsItsSingleTarget() {
        fund(1);
        PitbornBruiser target = board(new PitbornBruiser(f.game, f.player.getId()), f.player);
        target.receiveDamage(new Damage(1, true, false), null);
        f.game.processEvents();
        AcceleratedMutation spell = f.hand(new AcceleratedMutation(f.game, f.player.getId()), f.player);
        f.game.playCard(f.player.getId(), spell.getId(),
                new Arraylist<>(select(spell.toCardMessage().getPlayable().getPlayTargets(0), target.getId())));
        resolve();
        assertEquals(3, target.getAttack());
        assertEquals(5, target.getHealth());
        assertEquals(5, target.damagable.getMaxHealth());
    }

    @Test public void graftAndFleshHarvesterChooseSurvivingOtherUnits() throws Exception {
        autoSelectFirstLegalTarget();
        PitbornBruiser recipient = board(new PitbornBruiser(f.game, f.player.getId()), f.player);
        DiscardedSpecimen specimen = board(new DiscardedSpecimen(f.game, f.player.getId()), f.player);
        assertTrue(specimen.hasKeyword(Card.Keyword.Transform));
        assertFalse(specimen.hasKeyword(Card.Keyword.Graft));
        f.game.destroy(specimen.getId());
        f.game.processEvents();
        assertEquals(2, recipient.getAttack());

        FleshHarvester harvester = board(new FleshHarvester(f.game, f.player.getId()), f.player);
        recipient.receiveDamage(new Damage(1, true, false), null);
        f.game.processEvents();
        PatientZero victim = board(new PatientZero(f.game, f.player.getId()), f.player);
        f.game.destroy(victim.getId());
        f.game.processEvents();
        f.game.pass(f.player.getId());
        f.game.pass(f.opponent.getId());
        assertEquals(3, recipient.getAttack());
        assertEquals(recipient.damagable.getMaxHealth(), recipient.getHealth());
        assertEquals(2, harvester.getAttack());
    }

    @Test public void serumUsesDamagePipelineAndAdaptAfterItsOwnBonus() {
        fund(2);
        PatientZero target = board(new PatientZero(f.game, f.player.getId()), f.player);
        ExperimentalSerum serum = f.hand(new ExperimentalSerum(f.game, f.player.getId()), f.player);
        f.game.playCard(f.player.getId(), serum.getId(),
                new Arraylist<>(select(serum.toCardMessage().getPlayable().getPlayTargets(0), target.getId())));
        resolve();
        assertEquals(4, target.getAttack());
        assertEquals(5, target.damagable.getMaxHealth());
        assertEquals(18, f.player.getEnergy());
        assertEquals(2, f.player.getKnowledgeCount(GREEN));
    }

    @Test public void tissueTransplantRejectsSameUnitAndUsesPrintedStats() {
        fund(2);
        PitbornBruiser recipient = board(new PitbornBruiser(f.game, f.player.getId()), f.player);
        recipient.receiveDamage(new Damage(2, true, false), null);
        f.game.processEvents();
        assertEquals(1, recipient.getHealth());
        TissueTransplant spell = f.hand(new TissueTransplant(f.game, f.player.getId()), f.player);
        Types.Targeting targetGroup = spell.toCardMessage().getPlayable().getPlayTargets(0);
        f.game.playCard(f.player.getId(), spell.getId(),
                new Arraylist<>(select(targetGroup, recipient.getId())));
        resolve();
        assertEquals(4, recipient.getAttack());
        assertEquals(5, recipient.getHealth());
        assertEquals(5, recipient.damagable.getMaxHealth());
        assertEquals(0, recipient.getKeywordValue(Card.Keyword.Regenerate));

        f.player.addKnowledge(new CounterMap<>(GREEN, 2));
        recipient.receiveDamage(new Damage(3, true, false), null);
        f.game.processEvents();
        TissueTransplant upgraded = f.hand(new TissueTransplant(f.game, f.player.getId()), f.player);
        f.game.playCard(f.player.getId(), upgraded.getId(),
                new Arraylist<>(select(upgraded.toCardMessage().getPlayable().getPlayTargets(0), recipient.getId())));
        resolve();
        assertEquals(6, recipient.getAttack());
        assertEquals(7, recipient.getHealth());
        assertEquals(1, recipient.getKeywordValue(Card.Keyword.Regenerate));
    }

    @Test public void regenerateAtOwnEndStepAndChimeraSelfDamageAdapts() {
        RapidRegenerator regenerator = board(new RapidRegenerator(f.game, f.player.getId()), f.player);
        regenerator.receiveDamage(new Damage(2, true, false), null);
        f.game.processEvents();
        UnstableChimera chimera = board(new UnstableChimera(f.game, f.player.getId()), f.player);
        int before = regenerator.getHealth();
        f.game.addEvent(Event.turnEnd(f.opponent.getId()), true);
        assertEquals(before, regenerator.getHealth());
        assertEquals(5, chimera.getAttack());
        f.game.addEvent(Event.turnEnd(f.player.getId()), true);
        f.game.processEvents();
        assertEquals(regenerator.damagable.getMaxHealth(), regenerator.getHealth());
        assertEquals(7, chimera.getAttack());
    }

    @Test public void catalystOnlyGrowsFirstOtherFriendlySurvivor() {
        board(new MutationCatalyst(f.game, f.player.getId()), f.player);
        PitbornBruiser first = board(new PitbornBruiser(f.game, f.player.getId()), f.player);
        PitbornBruiser second = board(new PitbornBruiser(f.game, f.player.getId()), f.player);
        first.receiveDamage(new Damage(1, true, false), null);
        f.game.processEvents();
        assertEquals(2, first.getAttack());
        first.receiveDamage(new Damage(1, false, true), null);
        second.receiveDamage(new Damage(1, false, true), null);
        f.game.processEvents();
        assertEquals(4, first.getAttack());
        assertEquals(4, second.getAttack());
    }

    @Test public void primeOrganismCountsPriorFriendlyDeathsUpToThree() {
        for (int i = 0; i < 5; i++) {
            PatientZero victim = board(new PatientZero(f.game, f.player.getId()), f.player);
            f.game.destroy(victim.getId());
            f.game.processEvents();
        }
        ThePrimeOrganism prime = board(new ThePrimeOrganism(f.game, f.player.getId()), f.player);
        assertEquals(9, prime.getAttack());
        assertEquals(9, prime.damagable.getMaxHealth());
    }
}
