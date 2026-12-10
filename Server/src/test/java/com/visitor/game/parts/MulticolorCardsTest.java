package com.visitor.game.parts;

import static com.visitor.card.Card.Keyword.*;
import static com.visitor.game.parts.Base.Zone.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static org.junit.Assert.*;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.properties.Targetable;
import com.visitor.game.Event;
import com.visitor.game.Player;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;
import com.visitor.sets.base.*;
import com.visitor.sets.token.UnitToken;
import java.util.HashSet;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class MulticolorCardsTest {
  private static final String[] NEW_CARDS = {
    "SynapticSymbiote", "DirectedEvolution", "MnemonicReclaimer", "ForbiddenAutopsy",
    "OverclockedRaider", "CombustionFormula", "PredictiveShielding", "DefensiveCalculation",
    "CorpseGrafter", "RecycledBiomass", "FrenziedMutation", "RiotbornPredator",
    "ArmoredSurvivor", "AdaptiveBulwark", "FallenGuardian", "MemorialWard",
    "VanguardCaptain", "CoveringFire", "NeurogeneticCultivator", "EvolutionaryInsight",
    "GenomeArchive", "GraveScholar", "NecroticInquiry", "SoulResearchFacility",
    "TacticalDataRunner", "CalculatedAssault", "AcceleratedWarhead", "ShieldSystemsAnalyst",
    "ContingencyMatrix", "KnowledgeBastion", "CarrionMutator", "AncestralTissue",
    "DeathfedGrowth", "RiotMutant", "FeralAssault", "WarbornEvolution",
    "LivingRampart", "ReinforcedTissue", "BastionEvolution", "FuneralSentinel",
    "LastingTribute", "SanctuaryofRemains", "ShieldedSkirmisher", "CoordinatedBarrage",
    "ForwardCommand"
  };

  private static final class ChoosingGame extends Game {
    @Override
    public Arraylist<UUID> selectFromZone(
        UUID player, Zone zone, Predicate<Targetable> valid, int min, int max, String message) {
      Arraylist<UUID> result = new Arraylist<>();
      for (Targetable target : getAllFrom(player, zone, valid)) {
        if (result.size() == max) break;
        result.add(target.getId());
      }
      assertTrue(message, result.size() >= min);
      return result;
    }

    @Override
    public Arraylist<UUID> selectFromList(
        UUID player,
        Arraylist<Targetable> choices,
        Predicate<Targetable> valid,
        int min,
        int max,
        String message) {
      Arraylist<UUID> result = new Arraylist<>();
      for (Targetable target : choices) {
        if (result.size() == max) break;
        if (valid.test(target)) result.add(target.getId());
      }
      assertTrue(message, result.size() >= min);
      return result;
    }
  }

  private GameTestFixture f;

  @Before
  public void setUp() {
    f = new GameTestFixture(new ChoosingGame());
    f.player.addEnergy(500, false);
    for (Types.Knowledge color : new Types.Knowledge[] {BLUE, GREEN, PURPLE, RED, YELLOW})
      f.player.knowledgePool.put(color, 6);
  }

  @After
  public void tearDown() throws Exception {
    f.close();
  }

  private UnitToken unit(Player owner) {
    return UnitToken.Golem_3_3(f.game, owner.getId());
  }

  private <T extends Card> T board(T card, Player owner) {
    f.play(card, owner);
    card.enterPlay();
    return card;
  }

  private <T extends Card> T discard(T card, Player owner) {
    card.zone = Discard_Pile;
    owner.discardPile.add(card);
    return card;
  }

  private void announce(Card card, UUID[]... groups) {
    f.setPhase(Types.Phase.MAIN_BEFORE, f.player.getId(), f.player.getId());
    if (card.zone != Hand) f.hand(card, f.player);
    Arraylist<Types.TargetSelection> selections = new Arraylist<>();
    int index = 0;
    for (Types.Targeting group : card.toCardMessage().getPlayable().getPlayTargetsList()) {
      if (group.getMaxTargets() == 0) continue;
      assertTrue(card.name + " missing target group", index < groups.length);
      Types.TargetSelection.Builder selection =
          Types.TargetSelection.newBuilder().setId(group.getId());
      for (UUID id : groups[index++]) selection.addTargets(id.toString());
      selections.add(selection.build());
    }
    assertEquals(card.name, groups.length, index);
    f.game.playCard(f.player.getId(), card.getId(), selections);
  }

  private void resolve() {
    f.game.pass(f.opponent.getId());
    f.game.pass(f.player.getId());
  }

  private <T extends Card> T play(T card, UUID[]... groups) {
    announce(card, groups);
    resolve();
    return card;
  }

  private UUID[] ids(Card... cards) {
    UUID[] result = new UUID[cards.length];
    for (int i = 0; i < cards.length; i++) result[i] = cards[i].getId();
    return result;
  }

  private void gain(Types.Knowledge color) {
    f.game.addKnowledge(f.player.getId(), new CounterMap<>(color, 1));
    f.game.processEvents();
  }

  private void knowledge(
      Types.Knowledge first, int firstCount, Types.Knowledge second, int secondCount) {
    f.player.knowledgePool.clear();
    f.player.knowledgePool.put(first, firstCount);
    f.player.knowledgePool.put(second, secondCount);
  }

  private void newTurn() {
    // Advance the real global-turn identifier as well as dispatching the trigger.
    // A synthetic Turn_Start event alone does not advance the engine's turn counter.
    try {
      java.lang.reflect.Field turnCount = Base.class.getDeclaredField("turnCount");
      turnCount.setAccessible(true);
      turnCount.setInt(f.game, f.game.currentGlobalTurn() + 1);
    } catch (ReflectiveOperationException error) {
      throw new AssertionError("Unable to advance fixture turn", error);
    }
    f.game.addEvent(Event.turnStart(f.player.getId()), true);
  }

  private void hit(Card source, Card target, int amount) {
    f.game.dealDamage(source.getId(), target.getId(), new Damage(amount, true, false));
    f.game.processEvents();
  }

  private void attack(Card... attackers) {
    Arraylist<Card> list = new Arraylist<>();
    for (Card attacker : attackers) {
      attacker.setAttacking(f.opponent.getId());
      f.game.recordUnitAttack(f.player.getId());
      list.add(attacker);
    }
    f.game.addEvent(Event.attack(list), true);
  }

  private void attackDamage(Card attacker, int amount) {
    f.game.dealDamage(attacker.getId(), f.opponent.getId(), new Damage(amount, false, true));
    f.game.processEvents();
  }

  @Test
  public void allCardsLoadAndRequireBothKnowledgeColors() {
    assertEquals(45, NEW_CARDS.length);
    assertEquals(45, new HashSet<>(java.util.Arrays.asList(NEW_CARDS)).size());
    board(unit(f.player), f.player);
    board(unit(f.opponent), f.opponent);
    discard(unit(f.player), f.player);
    for (String name : NEW_CARDS) {
      Card card = HelperFunctions.createCard(f.game, f.player.getId(), "base." + name);
      assertNotNull(name, card);
      assertEquals(name, 2, card.knowledge.size());
      assertTrue(name, card.getPrintedCost() > 0);
      f.hand(card, f.player);
      for (Types.Knowledge color : card.knowledge.keySet()) {
        f.player.knowledgePool.clear();
        card.knowledge.forEach((c, count) -> f.player.knowledgePool.put(c, count));
        f.player.knowledgePool.put(color, card.knowledge.get(color) - 1);
        assertFalse(name + " plays short of " + color, card.canPlay(true));
      }
      f.player.knowledgePool.clear();
      f.player.knowledgePool.putAll(card.knowledge);
      assertTrue(name + " fails at exact gate", card.canPlay(true));
      f.setPhase(Types.Phase.ATTACK_PLAY, f.player.getId(), f.player.getId());
      assertEquals(
          name + " has wrong play speed",
          card.hasSubtype(Card.CardSubtype.Cantrip),
          card.canPlay(true));
      f.setPhase(Types.Phase.MAIN_BEFORE, f.player.getId(), f.player.getId());
      f.player.hand.remove(card);
    }
  }

  @Test
  public void blueGreenEntryKnowledgeAndGrowth() {
    UnitToken ally = board(unit(f.player), f.player);
    SynapticSymbiote symbiote = play(new SynapticSymbiote(f.game, f.player.getId()));
    assertEquals(2, symbiote.getAttack()); // Printed 1 + 1 from its own entry {B}.
    gain(GREEN);
    assertEquals(3, symbiote.getAttack());
    gain(BLUE);
    assertEquals(4, symbiote.getAttack());
    newTurn();
    gain(BLUE);
    assertEquals(5, symbiote.getAttack());

    NeurogeneticCultivator cultivator = play(new NeurogeneticCultivator(f.game, f.player.getId()));
    assertEquals(4, ally.getAttack());
    int before = f.player.deck.size();
    play(new EvolutionaryInsight(f.game, f.player.getId()), ids(ally));
    assertEquals(before - 2, f.player.deck.size());
    assertEquals(5, ally.getAttack());
    play(new DirectedEvolution(f.game, f.player.getId()), ids(ally));
    assertEquals(7, ally.getAttack());
    GenomeArchive archive = board(new GenomeArchive(f.game, f.player.getId()), f.player);
    gain(GREEN);
    assertEquals(8, ally.getAttack());
    gain(BLUE);
    assertEquals(9, ally.getAttack());
    archive.moveToZone(Hand);
  }

  @Test
  public void knowledgeShieldsAndDrawUpgrades() {
    UnitToken ally = board(unit(f.player), f.player);
    board(new PredictiveShielding(f.game, f.player.getId()), f.player);
    board(new KnowledgeBastion(f.game, f.player.getId()), f.player);
    gain(BLUE);
    assertEquals(1, ally.getShield()); // Predictive Shielding grants 1{S} on each knowledge gain.
    gain(BLUE);
    assertEquals(2, ally.getShield());
    f.game.addEvent(Event.forecastCompleted(f.player.getId(), 1, 0), true);
    assertEquals(4, ally.getShield()); // Predictive Defense Grid grants 2{S} on Forecast.
    int before = f.player.deck.size();
    play(new DefensiveCalculation(f.game, f.player.getId()), ids(ally));
    assertEquals(before - 1, f.player.deck.size());
    assertEquals(7, ally.getShield());
    before = f.player.deck.size();
    play(new ContingencyMatrix(f.game, f.player.getId()), ids(ally));
    assertEquals(before - 2, f.player.deck.size());
    assertEquals(9, ally.getShield());
    play(new ReinforcedTissue(f.game, f.player.getId()), ids(ally));
    assertEquals(11, ally.getShield());
    assertEquals(4, ally.getAttack());
    f.player.endTurn();
    f.opponent.endTurn();
    assertEquals(0, ally.getShield());
  }

  @Test
  public void purgeRecursionAndSacrificeEffects() {
    UnitToken ally = board(unit(f.player), f.player);
    UnitToken corpse = discard(unit(f.player), f.player);
    int before = f.player.deck.size();
    play(new GraveScholar(f.game, f.player.getId()));
    assertNull(f.game.getCard(corpse.getId()));
    assertEquals(7, f.game.getKnowledgeCount(f.player.getId(), BLUE));
    corpse = discard(unit(f.player), f.player);
    CarrionMutator mutator = play(new CarrionMutator(f.game, f.player.getId()));
    assertNull(f.game.getCard(corpse.getId()));
    assertEquals(3, mutator.getAttack());
    corpse = discard(unit(f.player), f.player);
    play(new RecycledBiomass(f.game, f.player.getId()), ids(corpse), ids(ally));
    assertNull(f.game.getCard(corpse.getId()));
    assertEquals(5, ally.getAttack());
    assertEquals(before - 1, f.player.deck.size());
    corpse = discard(unit(f.player), f.player);
    play(new AncestralTissue(f.game, f.player.getId()), ids(corpse), ids(ally));
    assertEquals(Hand, corpse.zone);
    assertEquals(6, ally.getAttack());
    corpse = discard(unit(f.player), f.player);
    before = f.player.deck.size();
    play(new NecroticInquiry(f.game, f.player.getId()), ids(corpse));
    assertEquals(Hand, corpse.zone);
    assertEquals(before - 1, f.player.deck.size());
    assertEquals(8, f.game.getKnowledgeCount(f.player.getId(), BLUE));
    UnitToken victim = board(unit(f.player), f.player);
    before = f.player.deck.size();
    play(new ForbiddenAutopsy(f.game, f.player.getId()), ids(victim));
    assertEquals(Discard_Pile, victim.zone);
    assertEquals(before - 2, f.player.deck.size());
    assertEquals(9, f.game.getKnowledgeCount(f.player.getId(), BLUE));
    victim = board(unit(f.player), f.player);
    before = f.player.deck.size();
    play(new LastingTribute(f.game, f.player.getId()), ids(victim));
    assertEquals(Discard_Pile, victim.zone);
    assertEquals(before - 1, f.player.deck.size());
    assertEquals(2, ally.getShield());
  }

  @Test
  public void deathTriggersCapAndSelfDeathShields() {
    MnemonicReclaimer reclaimer = board(new MnemonicReclaimer(f.game, f.player.getId()), f.player);
    CorpseGrafter grafter = board(new CorpseGrafter(f.game, f.player.getId()), f.player);
    board(new SoulResearchFacility(f.game, f.player.getId()), f.player);
    board(new DeathfedGrowth(f.game, f.player.getId()), f.player);
    board(new MemorialWard(f.game, f.player.getId()), f.player);
    board(new SanctuaryofRemains(f.game, f.player.getId()), f.player);
    UnitToken first = board(unit(f.player), f.player);
    int beforeDeck = f.player.deck.size();
    int beforeHealth = f.player.damagable.getHealth();
    f.game.destroy(first.getId());
    f.game.processEvents();
    assertEquals(7, f.game.getKnowledgeCount(f.player.getId(), BLUE));
    assertEquals(beforeDeck - 1, f.player.deck.size());
    assertEquals(beforeHealth + 1, f.player.damagable.getHealth());
    assertTrue(reclaimer.zone == Play);
    Types.TargetingAbility assimilate = grafter.toCardMessage().getActivatable().getActivateTargets(0);
    f.game.activateCard(f.player.getId(), grafter.getId(), UUID.fromString(assimilate.getId()),
        new Arraylist<>(Types.TargetSelection.newBuilder()
            .setId(assimilate.getTargets(0).getId())
            .addTargets(first.getId().toString())
            .build()));
    resolve();
    assertEquals(3, grafter.getAttack());
    assertNull(f.game.getCard(first.getId()));
    UnitToken second = board(unit(f.player), f.player);
    f.game.destroy(second.getId());
    f.game.processEvents();
    assertEquals(beforeDeck - 1, f.player.deck.size());
    newTurn();
    f.game.destroy(board(unit(f.player), f.player).getId());
    f.game.processEvents();
    assertEquals(beforeDeck - 2, f.player.deck.size());
    Stormtrooper cheapCorpse = discard(new Stormtrooper(f.game, f.player.getId()), f.player);
    UnitToken survivor = board(unit(f.player), f.player);
    FallenGuardian fallen = board(new FallenGuardian(f.game, f.player.getId()), f.player);
    FuneralSentinel sentinel = board(new FuneralSentinel(f.game, f.player.getId()), f.player);
    int beforeShield = reclaimer.getShield();
    f.game.destroy(fallen.getId());
    f.game.processEvents();
    assertEquals(Discard_Pile, fallen.zone);
    f.game.destroy(sentinel.getId());
    f.game.processEvents();
    assertEquals(Discard_Pile, sentinel.zone);
    assertEquals(Hand, cheapCorpse.zone); // Funeral Sentinel returns <= 1-cost unit card to hand.
    assertEquals(beforeShield + 6, reclaimer.getShield()); // Fallen Guardian (+2{S}) + two Reliquary triggers (+2{S} each).
    assertEquals(Play, survivor.zone);
  }

  @Test
  public void healthDamageSurvivalIgnoresFullyShieldedHits() {
    ArmoredSurvivor armored = board(new ArmoredSurvivor(f.game, f.player.getId()), f.player);
    LivingRampart rampart = board(new LivingRampart(f.game, f.player.getId()), f.player);
    board(new BastionEvolution(f.game, f.player.getId()), f.player);
    UnitToken enemy = board(unit(f.opponent), f.opponent);
    hit(enemy, armored, 1);
    hit(enemy, rampart, 1);
    assertEquals(2, armored.getAttack());
    assertEquals(3, rampart.getHealth());
    hit(enemy, armored, 1);
    assertEquals(3, armored.getAttack()); // Armored Survivor +1/+1; Reactive Bioarmor +0/+1.
    assertEquals(5, armored.damagable.getMaxHealth());
    f.game.dealDamage(enemy.getId(), rampart.getId(), new Damage(1, false, true));
    f.game.processEvents();
    assertEquals(4, rampart.getHealth()); // Reactive Bioarmor +0/+1, then Living Rampart heals 1 on combat damage.
    assertEquals(1, rampart.getAttack());
    hit(enemy, armored, 1);
    assertEquals(4, armored.getAttack()); // Uncapped survival growth.
  }

  @Test
  public void attackTriggersAndDamageWatchers() {
    UnitToken ally = board(unit(f.player), f.player);
    OverclockedRaider raider = board(new OverclockedRaider(f.game, f.player.getId()), f.player);
    VanguardCaptain captain = board(new VanguardCaptain(f.game, f.player.getId()), f.player);
    ShieldedSkirmisher skirmisher =
        board(new ShieldedSkirmisher(f.game, f.player.getId()), f.player);
    board(new ForwardCommand(f.game, f.player.getId()), f.player);
    attack(raider, captain, skirmisher, ally);
    assertEquals(6, raider.getAttack()); // Printed 3 + 2 ({B}{B}) + 1 (Vanguard Captain).
    assertEquals(2, captain.getShield()); // Printed 0 + 2 (Forward Command for raider).
    assertEquals(7, raider.getShield()); // 1 (Skirmisher) + 3 x 2 (Forward Command for captain, skirmisher, ally).
    assertEquals(1, skirmisher.getShield());
    assertFalse(captain.hasKeyword(Vigilance));
    TacticalDataRunner runner = board(new TacticalDataRunner(f.game, f.player.getId()), f.player);
    attack(runner);
    attackDamage(runner, 2);
    assertEquals(7, f.game.getKnowledgeCount(f.player.getId(), BLUE));
    board(new WarbornEvolution(f.game, f.player.getId()), f.player);
    attackDamage(runner, 1);
    assertEquals(3, runner.getAttack());
    attackDamage(runner, 1);
    assertEquals(4, runner.getAttack()); // Uncapped Combat Adaptation growth.
    UnitToken mutated = board(unit(f.player), f.player);
    int beforeMutation = f.player.deck.size();
    play(new FrenziedMutation(f.game, f.player.getId()), ids(mutated));
    assertEquals(beforeMutation, f.player.deck.size());
    assertEquals(5, mutated.getAttack());
    assertTrue(mutated.hasKeyword(Blitz));
    attack(mutated);
    attackDamage(mutated, 1);
    assertEquals(7, mutated.getAttack()); // Frenzied Mutation one-shot watcher +1/+1 AND Combat Adaptation +1/+1.
    attackDamage(mutated, 1);
    assertEquals(8, mutated.getAttack()); // Frenzied Mutation already fired; Combat Adaptation adds +1/+1.
    f.game.addEvent(Event.turnEnd(f.player.getId()), true);
    f.player.endTurn();
    f.opponent.endTurn();
    assertEquals(6, mutated.getAttack());
    attackDamage(mutated, 1);
    assertEquals(7, mutated.getAttack()); // Frenzied watcher expired; only Combat Adaptation applies.
    RiotbornPredator predator = play(new RiotbornPredator(f.game, f.player.getId()));
    RiotMutant riot = play(new RiotMutant(f.game, f.player.getId()));
    assertEquals(3, predator.getAttack());
    attackDamage(predator, 3);
    assertEquals(5, predator.getAttack()); // Riotborn Predator +1/+1 AND Combat Adaptation +1/+1.
    assertEquals(3, riot.getAttack());
  }

  @Test
  public void damageSpellsAndNoTargetWarhead() {
    UnitToken ally = board(unit(f.player), f.player);
    UnitToken allyTwo = board(unit(f.player), f.player);
    UnitToken allyThree = board(unit(f.player), f.player);
    UnitToken enemy = board(unit(f.opponent), f.opponent);
    play(new FeralAssault(f.game, f.player.getId()), ids(ally), ids(enemy));
    assertEquals(Discard_Pile, enemy.zone);
    assertEquals(4, ally.getAttack());
    enemy = board(unit(f.opponent), f.opponent);
    int before = f.player.deck.size();
    play(new CombustionFormula(f.game, f.player.getId()), ids(enemy));
    assertEquals(Discard_Pile, enemy.zone);
    assertEquals(before - 1, f.player.deck.size());
    enemy = board(unit(f.opponent), f.opponent);
    before = f.player.deck.size();
    play(new CalculatedAssault(f.game, f.player.getId()), ids(enemy));
    assertEquals(Discard_Pile, enemy.zone);
    assertEquals(before - 1, f.player.deck.size());
    enemy = board(unit(f.opponent), f.opponent);
    before = f.player.deck.size();
    play(new CoveringFire(f.game, f.player.getId()), ids(enemy), ids(ally));
    assertEquals(before, f.player.deck.size());
    assertEquals(Discard_Pile, enemy.zone);
    assertEquals(1, ally.getShield());
    enemy = board(unit(f.opponent), f.opponent);
    for (UnitToken attacker : new UnitToken[]{ally, allyTwo, allyThree}) {
      attacker.markAttackedThisTurn();
      attacker.setAttacking(f.opponent.getId());
    }
    before = f.player.deck.size();
    play(new CoordinatedBarrage(f.game, f.player.getId()), ids(enemy));
    assertEquals(before, f.player.deck.size());
    assertEquals(Discard_Pile, enemy.zone);
    assertEquals(2, ally.getShield());
    assertEquals(1, allyTwo.getShield());
    assertEquals(1, allyThree.getShield());
    enemy = board(unit(f.opponent), f.opponent);
    play(new AcceleratedWarhead(f.game, f.player.getId()));
    assertEquals(Discard_Pile, enemy.zone);
    assertEquals(Play, play(new AcceleratedWarhead(f.game, f.player.getId())).zone);
  }

  @Test
  public void startTurnShieldAndRemainingEntryKnowledge() {
    UnitToken ally = board(unit(f.player), f.player);
    board(new AdaptiveBulwark(f.game, f.player.getId()), f.player);
    f.game.dealDamage(ally.getId(), ally.getId(), new Damage(1, false, false));
    assertEquals(2, ally.getHealth());
    newTurn();
    assertEquals(3, ally.getHealth());
    assertEquals(1, ally.getShield());
    play(new ShieldSystemsAnalyst(f.game, f.player.getId()));
    assertEquals(7, f.game.getKnowledgeCount(f.player.getId(), BLUE));
  }

  @Test
  public void combustionAndFeralRewardsRequireTheirOwnDamageToKill() {
    f.player.knowledgePool.clear();
    f.player.knowledgePool.put(BLUE, 1);
    f.player.knowledgePool.put(RED, 1);
    UnitToken enemy = board(unit(f.opponent), f.opponent);
    int before = f.player.deck.size();
    play(new CombustionFormula(f.game, f.player.getId()), ids(enemy));
    assertEquals(1, enemy.getHealth());
    assertEquals(before, f.player.deck.size()); // Base Cantrip does not draw by type.

    f.player.knowledgePool.put(BLUE, 2);
    f.player.knowledgePool.put(RED, 2);
    enemy = board(unit(f.opponent), f.opponent);
    enemy.addShield(3, true);
    before = f.player.deck.size();
    play(new CombustionFormula(f.game, f.player.getId()), ids(enemy));
    assertEquals(Play, enemy.zone);
    assertEquals(before, f.player.deck.size());
    f.game.destroy(enemy.getId());
    f.game.processEvents();
    assertEquals(before, f.player.deck.size()); // A later death does not count.

    f.player.knowledgePool.put(GREEN, 2);
    UnitToken ally = board(unit(f.player), f.player);
    enemy = board(unit(f.opponent), f.opponent);
    enemy.addShield(3, true);
    before = f.player.deck.size();
    play(new FeralAssault(f.game, f.player.getId()), ids(ally), ids(enemy));
    assertEquals(Play, enemy.zone);
    assertEquals(3, ally.getAttack());
    assertEquals(before, f.player.deck.size());
    f.game.destroy(enemy.getId());
    f.game.processEvents();
    assertEquals(3, ally.getAttack());
  }

  @Test
  public void drawStillResolvesWhenEvolutionaryInsightTargetLeaves() {
    UnitToken ally = board(unit(f.player), f.player);
    int before = f.player.deck.size();
    announce(new EvolutionaryInsight(f.game, f.player.getId()), ids(ally));
    ally.returnToHand();
    resolve();
    assertEquals(Hand, ally.zone);
    assertEquals(3, ally.getAttack());
    assertEquals(before - 2, f.player.deck.size());
  }

  @Test
  public void firstDeathTriggerResetsOnZoneChangeAndDoesNotFireOutsidePlay() {
    MnemonicReclaimer reclaimer = board(new MnemonicReclaimer(f.game, f.player.getId()), f.player);
    f.game.destroy(board(unit(f.player), f.player).getId());
    f.game.processEvents();
    assertEquals(7, f.game.getKnowledgeCount(f.player.getId(), BLUE));
    reclaimer.returnToHand();
    f.game.destroy(board(unit(f.player), f.player).getId());
    f.game.processEvents();
    assertEquals(7, f.game.getKnowledgeCount(f.player.getId(), BLUE));
    reclaimer.moveToZone(Play);
    reclaimer.enterPlay();
    f.game.destroy(board(unit(f.player), f.player).getId());
    f.game.processEvents();
    assertEquals(8, f.game.getKnowledgeCount(f.player.getId(), BLUE));
  }

  @Test
  public void baseBranchesUsePrintedEffectsUntilBothUpgradeColorsArePresent() {
    UnitToken ally = board(unit(f.player), f.player);
    knowledge(BLUE, 2, GREEN, 1);
    int before = f.player.deck.size();
    play(new DirectedEvolution(f.game, f.player.getId()), ids(ally));
    assertEquals(4, ally.getAttack());
    assertEquals(before - 1, f.player.deck.size());
    knowledge(BLUE, 1, GREEN, 1);
    before = f.player.deck.size();
    play(new EvolutionaryInsight(f.game, f.player.getId()), ids(ally));
    assertEquals(5, ally.getAttack());
    assertEquals(before - 1, f.player.deck.size());

    knowledge(BLUE, 1, YELLOW, 1);
    before = f.player.deck.size();
    play(new DefensiveCalculation(f.game, f.player.getId()), ids(ally));
    assertEquals(2, ally.getShield());
    assertEquals(before - 1, f.player.deck.size());
    knowledge(BLUE, 2, YELLOW, 1);
    before = f.player.deck.size();
    play(new ContingencyMatrix(f.game, f.player.getId()), ids(ally));
    assertEquals(4, ally.getShield());
    assertEquals(before - 1, f.player.deck.size());

    knowledge(BLUE, 1, RED, 2);
    UnitToken enemy = board(unit(f.opponent), f.opponent);
    before = f.player.deck.size();
    play(new CalculatedAssault(f.game, f.player.getId()), ids(enemy));
    assertEquals(1, enemy.getHealth());
    assertEquals(before - 1, f.player.deck.size());
    f.game.destroy(enemy.getId());
    f.game.processEvents();
    knowledge(RED, 1, YELLOW, 1);
    enemy = board(unit(f.opponent), f.opponent);
    before = f.player.deck.size();
    play(new CoveringFire(f.game, f.player.getId()), ids(enemy), ids(ally));
    assertEquals(1, enemy.getHealth());
    assertEquals(before, f.player.deck.size());
    f.game.destroy(enemy.getId());
    f.game.processEvents();

    knowledge(BLUE, 2, RED, 2);
    enemy = board(unit(f.opponent), f.opponent);
    play(new AcceleratedWarhead(f.game, f.player.getId()));
    assertEquals(1, enemy.getHealth());
    knowledge(GREEN, 2, RED, 1);
    enemy = board(unit(f.opponent), f.opponent);
    play(new FeralAssault(f.game, f.player.getId()), ids(ally), ids(enemy));
    assertEquals(Discard_Pile, enemy.zone);
    assertEquals(5, ally.getAttack());
  }

  @Test
  public void entryAndDiscardUpgradesUseKnowledgeAtResolution() {
    UnitToken ally = board(unit(f.player), f.player);
    knowledge(BLUE, 1, GREEN, 2);
    play(new NeurogeneticCultivator(f.game, f.player.getId()));
    assertEquals(2, f.game.getKnowledgeCount(f.player.getId(), BLUE));
    assertEquals(3, ally.getAttack()); // Pre-resolution Blue was 1; own entry {B} does not self-qualify {B}{B}{G}{G}.
    play(new NeurogeneticCultivator(f.game, f.player.getId()));
    assertEquals(3, f.game.getKnowledgeCount(f.player.getId(), BLUE));
    assertEquals(4, ally.getAttack()); // Pre-resolution Blue is now 2, qualifying {B}{B}{G}{G}.

    knowledge(GREEN, 1, PURPLE, 1);
    UnitToken corpse = discard(unit(f.player), f.player);
    int before = f.player.deck.size();
    play(new RecycledBiomass(f.game, f.player.getId()), ids(corpse), ids(ally));
    assertEquals(before, f.player.deck.size());
    assertEquals(6, ally.getAttack());
    corpse = discard(unit(f.player), f.player);
    knowledge(BLUE, 1, PURPLE, 2);
    before = f.player.deck.size();
    play(new NecroticInquiry(f.game, f.player.getId()), ids(corpse));
    assertEquals(before - 1, f.player.deck.size());
    assertEquals(1, f.game.getKnowledgeCount(f.player.getId(), BLUE));

    knowledge(GREEN, 1, YELLOW, 1);
    f.game.dealDamage(ally.getId(), ally.getId(), new Damage(1, false, false));
    board(new AdaptiveBulwark(f.game, f.player.getId()), f.player);
    int health = ally.getHealth();
    newTurn();
    assertEquals(health, ally.getHealth()); // No healing below the upgraded threshold.
  }
}
