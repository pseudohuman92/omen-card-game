package com.visitor.game.parts;

import com.visitor.game.events.TestFacts;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.properties.Targetable;
import com.visitor.game.IllegalGameActionException;
import com.visitor.game.Player;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import com.visitor.sets.base.*;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.UUID;
import java.util.function.Predicate;

import static com.visitor.card.Card.Keyword.*;
import static com.visitor.game.parts.Base.Zone.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static org.junit.Assert.*;

public class NewFactionCardsTest {
    private GameTestFixture f;

    @Before public void setUp() { f = new GameTestFixture(new DeterministicTestGame().withDeterministicForecast(false)); }
    @After public void tearDown() throws Exception { f.close(); }

    private void fund(Types.Knowledge color, int amount) {
        f.fundMax(f.player, 30, new CounterMap<>(color, amount));
    }

    private <T extends Card> T board(T card, Player owner) {
        f.play(card, owner);
        card.enterPlay();
        return card;
    }

    private void announce(Card card, UUID[]... targetGroups) {
        if (card.zone != Hand) f.hand(card, f.player);
        Arraylist<Types.TargetSelection> selections = new Arraylist<>();
        int targetIndex = 0;
        for (Types.Targeting group : card.toCardMessage().getPlayable().getPlayTargetsList()) {
            if (group.getMaxTargets() == 0) continue;
            assertTrue(card.name, targetIndex < targetGroups.length);
            selections.add(GameTestFixture.selectGroup(group, targetGroups[targetIndex++]));
        }
        assertEquals(card.name, targetGroups.length, targetIndex);
        f.game.playCard(f.player.getId(), card.getId(), selections);
    }

    private void resolve() {
        f.resolveTop();
    }

    private <T extends Card> T play(T card, UUID[]... targetGroups) {
        announce(card, targetGroups);
        if (card.getKeywordValue(Card.Keyword.Forecast) == 0) {
            resolve();
            return card;
        }
        f.runWithForecastTopOrder(this::resolve);
        return card;
    }

    private void runWithForecast(Runnable action) {
        f.runWithForecastTopOrder(action);
    }

    private UUID[] ids(Card... cards) {
        UUID[] ids = new UUID[cards.length];
        for (int i = 0; i < cards.length; i++) ids[i] = cards[i].getId();
        return ids;
    }

    @Test public void everyNewDatabaseCardLoadsWithPrintedProperties() {
        String[] names = {"NeuralShutdown", "CognitiveSuppression", "CalculatedErasure", "RealityRejection",
                "PredatoryInstinct", "SavagePounce", "NaturalSelection", "ApexPredation", "PhaseInterceptor",
                "SingularityManifestation", "GeneticMemory", "SurvivaloftheFittest", "RegenerativeChamber",
                "EvolutionaryCrucible", "GraveRetrieval", "SoulArchivist", "GreaterSacrifice",
                "CombatSupplies", "SpoilsofWar", "SecurityOfficer", "ShieldTechnician", "AegisCommander",
                "DefenseNetwork", "CommandCenter", "EmergencyResupply", "StrategicReinforcements"};
        for (String name : names) {
            Card card = com.visitor.helpers.HelperFunctions.createCard(f.game, f.player.getId(), "base." + name);
            assertNotNull(name, card);
            assertTrue(name, card.getPrintedCost() > 0);
        }
        assertEquals(26, names.length);
        assertEquals(1, new SecurityOfficer(f.game, f.player.getId()).getShield());
        assertEquals(2, new AegisCommander(f.game, f.player.getId()).getShield());
        assertFalse(new SecurityOfficer(f.game, f.player.getId()).hasKeyword(Vigilance));
        assertTrue(new SecurityOfficer(f.game, f.player.getId()).hasKeyword(Transform));
    }

    @Test public void blueRemovalThresholdsAndChangedTargets() {
        fund(BLUE, 2);
        SecurityOfficer enemy = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        play(new NeuralShutdown(f.game, f.player.getId()), ids(enemy));
        assertEquals(Play, enemy.zone);
        assertTrue(enemy.isDepleted());
        f.player.addKnowledge(new CounterMap<>(BLUE, 1));
        SecurityOfficer bounced = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        play(new NeuralShutdown(f.game, f.player.getId()), ids(bounced));
        assertEquals(Hand, bounced.zone);
        assertFalse(bounced.isDepleted());

        SecurityOfficer moved = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        announce(new NeuralShutdown(f.game, f.player.getId()), ids(moved));
        moved.returnToHand();
        resolve();
        assertEquals(Hand, moved.zone);
        assertFalse(moved.isDepleted());

        SecurityOfficer decked = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        f.player.addKnowledge(new CounterMap<>(BLUE, 2));
        play(new SpatialDisplacement(f.game, f.player.getId()), ids(decked));
        assertEquals(Deck, decked.zone);
        assertSame(decked, f.opponent.deck.get(Math.min(3, f.opponent.deck.size() - 1)));

        SecurityOfficer rejected = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        f.player.addKnowledge(new CounterMap<>(BLUE, 1));
        int deaths = f.game.getUnitDeathsThisTurn(f.opponent.getId());
        int deckBefore = f.player.deck.size();
        play(new RealityRejection(f.game, f.player.getId()), ids(rejected));
        assertEquals(Deck, rejected.zone);
        assertSame(rejected, f.opponent.deck.get(Math.min(4, f.opponent.deck.size() - 1)));
        assertEquals(deckBefore - 1, f.player.deck.size());
        assertEquals(deaths, f.game.getUnitDeathsThisTurn(f.opponent.getId()));
    }

    @Test public void blueRitualsBounceBelowTheirUpgradeThresholds() {
        fund(BLUE, 3);
        SecurityOfficer first = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        play(new SpatialDisplacement(f.game, f.player.getId()), ids(first));
        assertEquals(Deck, first.zone);
        assertSame(first, f.opponent.deck.get(Math.min(2, f.opponent.deck.size() - 1)));
        fund(BLUE, 1);
        SecurityOfficer second = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        play(new RealityRejection(f.game, f.player.getId()), ids(second));
        assertEquals(Deck, second.zone);
        assertSame(second, f.opponent.deck.get(Math.min(2, f.opponent.deck.size() - 1)));
    }

    @Test public void cognitiveSuppressionExpiresAtCorrectBoundaries() {
        fund(BLUE, 4);
        SecurityOfficer enemy = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        play(new CognitiveSuppression(f.game, f.player.getId()), ids(enemy));
        assertEquals(0, enemy.getAttack());
        f.player.endTurn();
        f.opponent.endTurn();
        assertEquals(1, enemy.getAttack());
        f.opponent.newTurn();
        f.setPhase(Types.Phase.ATTACK, f.opponent.getId(), f.opponent.getId());
        assertFalse(enemy.canAttack());
        assertFalse(enemy.damagable.canBlock(new SecurityOfficer(f.game, f.player.getId())));
        f.opponent.endTurn();
        f.setPhase(Types.Phase.ATTACK, f.opponent.getId(), f.opponent.getId());
        assertTrue(enemy.canAttack());
        assertTrue(enemy.damagable.canBlock(new SecurityOfficer(f.game, f.player.getId())));
        SecurityOfficer returned = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        f.setPhase(Types.Phase.MAIN_BEFORE, f.player.getId(), f.player.getId());
        play(new CognitiveSuppression(f.game, f.player.getId()), ids(returned));
        returned.returnToHand();
        returned.moveToZone(Play);
        returned.enterPlay();
        f.opponent.newTurn();
        f.setPhase(Types.Phase.ATTACK, f.opponent.getId(), f.opponent.getId());
        assertTrue(returned.canAttack());
    }

    @Test public void phaseInterceptorAndSingularityUseBlueThresholds() {
        fund(BLUE, 3);
        SecurityOfficer enemy = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        play(new PhaseDisruptor(f.game, f.player.getId()));
        assertTrue(enemy.isDepleted());
        f.player.addKnowledge(new CounterMap<>(BLUE, 1));
        SecurityOfficer second = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        enemy.returnToHand();
        play(new PhaseDisruptor(f.game, f.player.getId()));
        assertEquals(Hand, second.zone);
        SingularityManifestation singularity = board(new SingularityManifestation(f.game, f.player.getId()), f.player);
        assertEquals(5, singularity.getAttack());
        assertFalse(singularity.hasKeyword(Trample));
        f.player.addKnowledge(new CounterMap<>(BLUE, 2));
        assertEquals(8, singularity.getAttack());
        assertEquals(8, singularity.getHealth());
        assertTrue(singularity.hasKeyword(Trample));
        assertTrue(singularity.toCardMessage().getAbilityKeywordsList().contains("Trample"));
        f.player.knowledgePool.decrease(BLUE, 1);
        assertEquals(5, singularity.getAttack());
        assertFalse(singularity.hasKeyword(Trample));
    }

    @Test public void greenDamageSpellsApplySimultaneouslyAndRewardOnlyTheirOwnKill() {
        fund(GREEN, 3);
        ExperimentalDrone ally = board(new ExperimentalDrone(f.game, f.player.getId()), f.player);
        ExperimentalDrone enemy = board(new ExperimentalDrone(f.game, f.opponent.getId()), f.opponent);
        // Catalogue-approved Drone is 1/2; grant each +1 Attack so both take
        // lethal damage simultaneously. Keep the mutual-destruction assertion.
        ally.addAttackAndHealth(1, 0, false);
        enemy.addAttackAndHealth(1, 0, false);
        assertEquals(2, ally.getAttack());
        assertEquals(2, enemy.getAttack());
        play(new PredatoryInstinct(f.game, f.player.getId()), ids(ally), ids(enemy));
        assertEquals(Discard_Pile, ally.zone);
        assertEquals(Discard_Pile, enemy.zone);

        SecurityOfficer hunter = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        CinderMilitant victim = board(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
        play(new SavagePounce(f.game, f.player.getId()), ids(hunter), ids(victim));
        assertEquals(Discard_Pile, victim.zone);
        assertEquals(2, hunter.getAttack());
        SecurityOfficer sturdy = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        play(new SavagePounce(f.game, f.player.getId()), ids(hunter), ids(sturdy));
        assertEquals(2, hunter.getAttack());
        f.game.destroy(sturdy.getId());
        assertEquals(2, hunter.getAttack());
    }

    @Test public void predatoryInstinctUsesShieldAndLetsAdaptResolveBeforeHealing() {
        fund(GREEN, 1);
        PatientZero ally = board(new PatientZero(f.game, f.player.getId()), f.player);
        SecurityOfficer enemy = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        play(new PredatoryInstinct(f.game, f.player.getId()), ids(ally), ids(enemy));
        assertEquals(Play, ally.zone);
        assertEquals(2, ally.getAttack());
        assertEquals(3, ally.getHealth());
        assertEquals(0, enemy.getShield());
        assertEquals(3, enemy.getHealth());
    }

    @Test public void naturalSelectionChecksAttackAtAnnouncementAndResolutionButBonusIsSeparate() {
        fund(GREEN, 4);
        SecurityOfficer ally = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        ally.addAttackAndHealth(2, 0, false);
        SecurityOfficer enemy = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        announce(new NaturalSelection(f.game, f.player.getId()), ids(ally), ids(enemy));
        enemy.addAttackAndHealth(4, 0, false);
        resolve();
        assertEquals(Play, enemy.zone);
        assertEquals(3, ally.getAttack()); // Bonus only applies if the enemy unit was destroyed.
        SecurityOfficer tooStrong = board(new SecurityOfficer(f.game, f.opponent.getId()), f.opponent);
        tooStrong.addAttackAndHealth(8, 0, false);
        NaturalSelection illegal = f.hand(new NaturalSelection(f.game, f.player.getId()), f.player);
        Types.Targeting first = illegal.toCardMessage().getPlayable().getPlayTargets(0);
        Types.Targeting second = illegal.toCardMessage().getPlayable().getPlayTargets(1);
        Arraylist<Types.TargetSelection> targets = new Arraylist<>(new Types.TargetSelection[]{
                Types.TargetSelection.newBuilder().setId(first.getId()).addTargets(ally.getId().toString()).build(),
                Types.TargetSelection.newBuilder().setId(second.getId()).addTargets(tooStrong.getId().toString()).build()});
        try {
            f.game.playCard(f.player.getId(), illegal.getId(), targets);
            fail("A stronger enemy is not a legal target");
        } catch (IllegalGameActionException expected) { /* expected */ }
    }

    @Test public void apexPredationPermitsZeroOrTwoEnemiesAndHeals() {
        fund(GREEN, 3);
        AegisCommander ally = board(new AegisCommander(f.game, f.player.getId()), f.player);
        ally.receiveDamage(new Damage(3), null);
        f.game.flushFacts();
        assertEquals(4, ally.getHealth());
        play(new ApexPredation(f.game, f.player.getId()), ids(ally), ids());
        assertEquals(5, ally.getHealth());
        CinderMilitant e1 = board(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
        CinderMilitant e2 = board(new CinderMilitant(f.game, f.opponent.getId()), f.opponent);
        play(new ApexPredation(f.game, f.player.getId()), ids(ally), ids(e1, e2));
        assertEquals(Discard_Pile, e1.zone);
        assertEquals(Discard_Pile, e2.zone);
    }

    @Test public void geneticMemoryPersistsItsBuffAcrossPlay() {
        fund(GREEN, 3);
        SecurityOfficer unit = new SecurityOfficer(f.game, f.player.getId());
        unit.zone = Deck;
        f.player.deck.add(0, unit);
        play(new GeneticReconstruction(f.game, f.player.getId()));
        assertEquals(Hand, unit.zone);
        assertEquals(2, unit.getAttack());
        assertEquals(4, unit.getHealth());
        f.player.addKnowledge(new CounterMap<>(YELLOW, 1));
        play(unit);
        assertEquals(Play, unit.zone);
        assertEquals(2, unit.getAttack());
        assertEquals(4, unit.getHealth());
    }

    @Test public void survivalAndStrategicReinforcementsRouteChosenCardsAndShields() {
        fund(GREEN, 4);
        f.player.deck.clear();
        Card u1 = new CinderMilitant(f.game, f.player.getId());
        Card u2 = new SecurityOfficer(f.game, f.player.getId());
        Card other = new AcceleratedCalibration(f.game, f.player.getId());
        Card tail = new CombatSupplies(f.game, f.player.getId());
        for (Card c : new Card[]{u1, other, u2, tail}) { c.zone = Deck; f.player.deck.add(c); }
        play(new SurvivaloftheFittest(f.game, f.player.getId()));
        assertEquals(Hand, u1.zone);
        assertEquals(Hand, u2.zone);
        assertEquals(2, f.player.deck.size());
        assertSame(other, f.player.deck.get(0));
        assertSame(tail, f.player.deck.get(1));

        f.player.addKnowledge(new CounterMap<>(YELLOW, 2));
        Card search = new CinderMilitant(f.game, f.player.getId());
        search.zone = Deck;
        f.player.deck.add(search);
        SecurityOfficer recipient1 = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        SecurityOfficer recipient2 = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        recipient1.deplete();
        recipient2.deplete();
        play(new StrategicReinforcements(f.game, f.player.getId()));
        assertEquals(Hand, search.zone);
        assertFalse(recipient1.isDepleted()); // Mobilize 2 readies both depleted units.
        assertFalse(recipient2.isDepleted());
    }

    @Test public void greenAssetsTriggerOnlyOnHealthDamageAndAtTurnEnd() {
        fund(GREEN, 3);
        board(new RegenerativeChamber(f.game, f.player.getId()), f.player);
        SecurityOfficer ally = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        ally.receiveDamage(new Damage(1), null);
        f.game.flushFacts();
        assertEquals(1, ally.getAttack());
        ally.receiveDamage(new Damage(2), null);
        f.game.flushFacts();
        assertEquals(2, ally.getAttack());
        assertEquals(2, ally.getHealth()); // 3 - 2 + 1 healed; {G}{G}{G} gives +1{A}/+0{H}.
        board(new EvolutionaryCrucible(f.game, f.player.getId()), f.player);
        int deck = f.player.deck.size();
        f.game.publishFact(TestFacts.turnEnd(f.player.getId()), true);
        assertEquals(deck - 1, f.player.deck.size());
    }

    @Test public void regenerativeChamberBaseHealsWithoutGrowingAndResetsNextTurn() {
        fund(GREEN, 2);
        board(new RegenerativeChamber(f.game, f.player.getId()), f.player);
        PatientZero ally = board(new PatientZero(f.game, f.player.getId()), f.player);
        ally.receiveDamage(new Damage(1), null);
        f.game.flushFacts();
        assertEquals(2, ally.getAttack()); // Adapt, but no Chamber stat bonus at two Green.
        assertEquals(3, ally.getHealth());
        ally.receiveDamage(new Damage(1), null);
        f.game.flushFacts();
        assertEquals(2, ally.getAttack());
        f.game.publishFact(TestFacts.turnStart(f.opponent.getId()), true);
        ally.receiveDamage(new Damage(1), null);
        f.game.flushFacts();
        assertEquals(3, ally.getAttack());
        assertEquals(4, ally.getHealth());
    }

    @Test public void purpleRecursionAndSacrificeUsePrintedCostAndOneHealthPayment() {
        fund(PURPLE, 4);
        SecurityOfficer first = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        CinderMilitant second = board(new CinderMilitant(f.game, f.player.getId()), f.player);
        f.game.destroy(first.getId());
        f.game.destroy(second.getId());
        f.game.flushFacts();
        int health = f.player.damagable.getHealth();
        play(new GraveRetrieval(f.game, f.player.getId()), ids(first), ids(second));
        assertEquals(Hand, first.zone);
        assertEquals(Hand, second.zone);
        assertEquals(health - 2, f.player.damagable.getHealth());

        SecurityOfficer victim = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        int deck = f.player.deck.size();
        int before = f.player.damagable.getHealth();
        play(new RiteofRevelation(f.game, f.player.getId()), ids(victim));
        assertEquals(Discard_Pile, victim.zone);
        assertEquals(deck - 1, f.player.deck.size());
        assertEquals(before + 2, f.player.damagable.getHealth());
    }

    @Test public void soulArchivistReturnsOnlyFirstSmallUnitEachTurn() {
        fund(PURPLE, 2);
        SoulArchivist archivist = board(new SoulArchivist(f.game, f.player.getId()), f.player);
        SecurityOfficer first = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        runWithForecast(() -> {
            f.game.destroy(first.getId());
            f.game.flushFacts();
        });
        assertEquals(Hand, first.zone);
        CinderMilitant second = board(new CinderMilitant(f.game, f.player.getId()), f.player);
        f.game.destroy(second.getId());
        f.game.flushFacts();
        assertEquals(Discard_Pile, second.zone);
        f.game.publishFact(TestFacts.turnStart(f.opponent.getId()), true);
        CinderMilitant third = board(new CinderMilitant(f.game, f.player.getId()), f.player);
        runWithForecast(() -> {
            f.game.destroy(third.getId());
            f.game.flushFacts();
        });
        assertEquals(Hand, second.zone);
        assertEquals(Discard_Pile, third.zone);
        assertEquals(Play, archivist.zone);
    }

    @Test public void greaterSacrificeBaseDrawsFromPrintedCostWithoutHealing() {
        fund(PURPLE, 2);
        AegisCommander victim = board(new AegisCommander(f.game, f.player.getId()), f.player);
        int health = f.player.damagable.getHealth();
        int deck = f.player.deck.size();
        play(new RiteofRevelation(f.game, f.player.getId()), ids(victim));
        assertEquals(deck - 3, f.player.deck.size());
        assertEquals(health, f.player.damagable.getHealth());
    }

    @Test public void redDrawChecksAttackAndHealthLossHistory() {
        fund(RED, 3);
        int deck = f.player.deck.size();
        play(new CombatSupplies(f.game, f.player.getId()));
        assertEquals(deck - 2, f.player.deck.size());
        f.game.recordUnitAttack(f.player.getId());
        deck = f.player.deck.size();
        play(new CombatSupplies(f.game, f.player.getId()));
        assertEquals(deck - 2, f.player.deck.size());
        deck = f.player.deck.size();
        play(new SpoilsofWar(f.game, f.player.getId()));
        assertEquals(deck - 2, f.player.deck.size());
        f.game.loseHealth(f.opponent.getId(), 1);
        deck = f.player.deck.size();
        play(new SpoilsofWar(f.game, f.player.getId()));
        assertEquals(deck - 3, f.player.deck.size());
        f.game.clearTurnHistory();
        assertFalse(f.game.hasAttackedThisTurn(f.player.getId()));
        assertFalse(f.game.hasLostHealthThisTurn(f.opponent.getId()));
    }

    @Test public void spoilsOfWarDrawsTwoAtBaseThreshold() {
        fund(RED, 2);
        f.game.loseHealth(f.opponent.getId(), 1);
        int deck = f.player.deck.size();
        play(new SpoilsofWar(f.game, f.player.getId()));
        assertEquals(deck - 2, f.player.deck.size());
    }

    @Test public void attackDeclarationAndUnshieldedPlayerDamageRecordTurnHistory() {
        fund(RED, 2);
        CinderMilitant attacker = board(new CinderMilitant(f.game, f.player.getId()), f.player);
        f.setPhase(Types.Phase.ATTACK, f.player.getId(), f.player.getId());
        Types.AttackerAssignment assignment = Types.AttackerAssignment.newBuilder()
                .setAttackerId(attacker.getId().toString()).setAttacksTo(f.opponent.getId().toString()).build();
        f.game.selectAttackers(f.player.getId(), new Types.AttackerAssignment[]{assignment});
        assertTrue(f.game.hasAttackedThisTurn(f.player.getId()));
        f.opponent.damagable.addShield(1, false);
        f.game.dealDamage(attacker.getId(), f.opponent.getId(), 1);
        assertFalse(f.game.hasLostHealthThisTurn(f.opponent.getId()));
        f.game.dealDamage(attacker.getId(), f.opponent.getId(), 1);
        assertTrue(f.game.hasLostHealthThisTurn(f.opponent.getId()));
    }

    @Test public void yellowShieldAssetsAndDrawIgnoreFullyAbsorbedHits() {
        fund(YELLOW, 3);
        SecurityOfficer ally = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        board(new CombatIntelligenceCenter(f.game, f.player.getId()), f.player);
        int deck = f.player.deck.size();
        ally.receiveDamage(new Damage(1), null);
        f.game.flushFacts();
        assertEquals(deck, f.player.deck.size());
        f.game.publishFact(TestFacts.blockerCombatSurvived(ally), true);
        assertEquals(deck - 1, f.player.deck.size()); // First blocker combat survival draws 1.
        deck = f.player.deck.size();
        f.game.publishFact(TestFacts.blockerCombatSurvived(ally), true);
        assertEquals(deck, f.player.deck.size()); // Once per turn.
        ally.addShield(1, false);
        play(new EmergencyResupply(f.game, f.player.getId()));
        assertEquals(deck - 2, f.player.deck.size());

        board(new DefenseNetwork(f.game, f.player.getId()), f.player);
        ally.deplete();
        f.game.publishFact(TestFacts.turnEnd(f.player.getId()), true);
        assertFalse(ally.isDepleted()); // Defense Network Mobilize 1 at end of turn readies ally.
        SecurityOfficer other = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        int shieldBeforeTechnician = ally.getShield();
        play(new ShieldTechnician(f.game, f.player.getId()));
        assertEquals(shieldBeforeTechnician + 1, ally.getShield());
        assertEquals(1, other.getShield());
        ally.receiveDamage(new Damage(1), null);
        int spentShield = ally.getShield();
        assertTrue(spentShield < 3);
        f.player.endTurn();
        assertEquals("End-turn cleanup must preserve spent Shield", spentShield, ally.getShield());
        f.player.newTurn();
        assertEquals("Controller refresh restores permanent Shield", 3, ally.getShield());
    }

    @Test public void aegisCommanderContinuouslyTracksReadyAllies() {
        fund(YELLOW, 3);
        SecurityOfficer ally = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        assertEquals(1, ally.getAttack());
        AegisCommander commander = board(new AegisCommander(f.game, f.player.getId()), f.player);
        assertEquals(1, ally.getAttack());
        SecurityOfficer second = board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        assertEquals(2, ally.getAttack());
        assertEquals(4, ally.getHealth());
        second.deplete();
        assertEquals(1, ally.getAttack());
        assertEquals(3, ally.getHealth());
        board(new SecurityOfficer(f.game, f.player.getId()), f.player);
        assertEquals(2, ally.getAttack());
        assertEquals(4, ally.getHealth());
        commander.returnToHand();
        assertEquals(1, ally.getAttack());
        assertEquals(3, ally.getHealth());
    }
}
