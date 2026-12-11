package com.visitor.sets;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.game.events.EventFact;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types.Knowledge;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Common, rules-neutral building blocks for two-faction cards. */
public final class MulticolorEffects {
  private MulticolorEffects() {}

  public static CounterMap<Knowledge> cost(
      Knowledge first, int firstCount, Knowledge second, int secondCount) {
    return new CounterMap<>(first, firstCount).add(second, secondCount);
  }

  public static boolean has(
      Game game,
      UUID controller,
      Knowledge first,
      int firstCount,
      Knowledge second,
      int secondCount) {
    return game.getKnowledgeCount(controller, first) >= firstCount
        && game.getKnowledgeCount(controller, second) >= secondCount;
  }

  public static boolean alliedDeath(Card source, Card dead) {
    return dead.hasType(Card.CardType.Unit)
        && dead.controller.equals(source.controller)
        && !dead.getId().equals(source.getId());
  }

  public static boolean alliedDeath(Card source, TypedFacts.CardDied fact) {
    return fact.wasUnit()
        && fact.before().controllerId().equals(source.controller)
        && !fact.cardId().equals(source.getId());
  }

  public static boolean survivingUnit(Game game, UUID target, int dealtDamage, UUID controller) {
    Card unit = game.getCard(target);
    return dealtDamage > 0
        && unit != null
        && unit.zone == Base.Zone.Play
        && unit.hasType(Card.CardType.Unit)
        && unit.controller.equals(controller)
        && unit.getHealth() > 0;
  }

  public static <F extends EventFact> void oncePerTurn(
      Game game,
      Card source,
      Class<F> factType,
      Predicate<F> condition,
      Consumer<F> effect) {
    // Global-turn limit; a fresh battlefield entry resets this source's trigger window.
    final int[] lastTriggeredTurn = {Integer.MIN_VALUE};
    source.addObserver(
        TypedObserver.lifecycle(source, TypedFacts.CardEnteredPlay.class,
            fact -> fact.cardId().equals(source.getId()),
            fact -> lastTriggeredTurn[0] = Integer.MIN_VALUE));
    source.addObserver(
        TypedObserver.on(
            source,
            factType,
            fact -> source.zone == Base.Zone.Play
                && lastTriggeredTurn[0] != game.currentGlobalTurn()
                && condition.test(fact),
            fact -> {
              lastTriggeredTurn[0] = game.currentGlobalTurn();
              effect.accept(fact);
            }));
  }

  public static Card chooseAlly(Game game, Card source, boolean another, String message) {
    Predicate<Targetable> valid =
        target ->
            Predicates.isAllyUnit(source.controller).test(target)
                && (!another || !target.getId().equals(source.getId()));
    if (game.getAllFrom(source.controller, Base.Zone.Play, valid).isEmpty()) return null;
    UUID id = game.selectFromZone(source.controller, Base.Zone.Play, valid, 1, 1, message).get(0);
    Card chosen = game.getCard(id);
    return chosen != null && chosen.zone == Base.Zone.Play && valid.test(chosen) ? chosen : null;
  }

  public static Card chooseOtherAttacker(
      Game game, UUID controller, UUID excludedId, java.util.List<UUID> attackerIds, String message) {
    Arraylist<Targetable> choices = new Arraylist<>();
    for (UUID attackerId : attackerIds) {
      Card attacker = game.getCard(attackerId);
      if (attacker != null
          && !attacker.getId().equals(excludedId)
          && attacker.controller.equals(controller)
          && attacker.zone == Base.Zone.Play
          && attacker.isAttacking()) choices.add(attacker);
    }
    if (choices.isEmpty()) return null;
    UUID id = game.selectFromList(controller, choices, Predicates::isUnit, 1, 1, message).get(0);
    Card chosen = game.getCard(id);
    return chosen != null
            && chosen.zone == Base.Zone.Play
            && chosen.isAttacking()
            && chosen.controller.equals(controller)
            && !chosen.getId().equals(excludedId)
        ? chosen
        : null;
  }

  public static boolean purgeOptionalUnit(Game game, Card source, String message) {
    Predicate<Targetable> valid = target -> Predicates.isAllyUnit(source.controller).test(target);
    if (game.getAllFrom(source.controller, Base.Zone.Discard_Pile, valid).isEmpty()) return false;
    UUID id =
        game.selectFromZone(source.controller, Base.Zone.Discard_Pile, valid, 0, 1, message)
            .getOrDefault(0, null);
    Card chosen = id == null ? null : game.getCard(id);
    if (chosen == null || chosen.zone != Base.Zone.Discard_Pile || !valid.test(chosen))
      return false;
    game.purge(source.controller, id);
    return true;
  }

  private static final java.util.Map<Game, java.util.Map<String, Integer>> ONCE_PER_TURN_CLAIMS =
      new java.util.WeakHashMap<>();

  private static String oncePerTurnKey(Card source) {
    return source.getId() + "#" + source.getBattlefieldGeneration();
  }

  public static synchronized boolean canClaimOncePerTurn(Game game, Card source) {
    if (game == null || source == null) return false;
    java.util.Map<String, Integer> byCard = ONCE_PER_TURN_CLAIMS.get(game);
    if (byCard == null) return true;
    Integer claimedTurn = byCard.get(oncePerTurnKey(source));
    return claimedTurn == null || claimedTurn.intValue() != game.currentGlobalTurn();
  }

  public static synchronized void claimOncePerTurn(Game game, Card source) {
    if (game == null || source == null) return;
    ONCE_PER_TURN_CLAIMS
        .computeIfAbsent(game, g -> new java.util.HashMap<>())
        .put(oncePerTurnKey(source), game.currentGlobalTurn());
  }

  public static synchronized void resetOncePerTurn(Game game, Card source) {
    if (game == null || source == null) return;
    java.util.Map<String, Integer> byCard = ONCE_PER_TURN_CLAIMS.get(game);
    if (byCard != null) byCard.remove(oncePerTurnKey(source));
  }

  public static void registerOncePerTurnReset(Game game, Card source) {
    if (game == null || source == null) return;
    source.addObserver(
        TypedObserver.lifecycle(
            source,
            TypedFacts.TurnStarted.class,
            fact -> true,
            fact -> resetOncePerTurn(game, source)));
  }

  public static void suppress(Game game, UUID targetId) {
    suppress(game, targetId, 1);
  }

  public static void suppress(Game game, UUID targetId, int times) {
    if (game == null || targetId == null || times <= 0) return;
    Card target = game.getCard(targetId);
    if (target == null || target.zone != Base.Zone.Play || !target.hasType(Card.CardType.Unit))
      return;
    target.deplete();
    target.addCounters("suppression", times);
  }

  public static void grantShield(
      Game game, UUID sourceController, UUID targetId, int amount, boolean turnly) {
    if (game == null || targetId == null || amount <= 0) return;
    game.addShield(targetId, amount, turnly);
    Card target = game.getCard(targetId);
    if (target == null
        || target.zone != Base.Zone.Play
        || !target.hasType(Card.CardType.Unit)
        || sourceController == null
        || !sourceController.equals(target.controller)) return;
    for (Targetable ally : new Arraylist<>(game.getAllFrom(sourceController, Base.Zone.Play, c -> c instanceof Card))) {
      if (ally instanceof com.visitor.sets.base.ShieldTechnician && ally != target) {
        ((com.visitor.sets.base.ShieldTechnician) ally).onAlliedUnitGrantedShield(target, amount);
      }
    }
  }

  public static void returnFromDiscardToHand(Game game, UUID sourceController, Card card) {
    if (game == null || card == null || card.zone != Base.Zone.Discard_Pile) return;
    boolean wasUnit = card.hasType(Card.CardType.Unit);
    UUID cardController = card.controller;
    card.moveToZone(Base.Zone.Hand);
    if (!wasUnit || card.zone != Base.Zone.Hand) return;
    UUID observerOwner = sourceController != null ? sourceController : cardController;
    if (observerOwner == null) return;
    for (Targetable ally : new Arraylist<>(game.getAllFrom(observerOwner, Base.Zone.Play, c -> c instanceof Card))) {
      if (ally instanceof com.visitor.sets.base.SoulArchivist) {
        ((com.visitor.sets.base.SoulArchivist) ally).onUnitReturnedFromDiscardToHand();
      }
    }
  }

  public static int syncInsightCost(
      Game game, Card card, com.visitor.card.properties.Playable playable, int insightCap) {
    if (playable == null) return 0;
    int printed = playable.getPrintedCost();
    if (game == null || card == null || insightCap <= 0) {
      playable.setCost(printed);
      return printed;
    }
    int blueReq = card.knowledge.getOrDefault(Knowledge.BLUE, 0);
    int excessBlue = Math.max(0, game.getKnowledgeCount(card.controller, Knowledge.BLUE) - blueReq);
    int discount = Math.min(insightCap, excessBlue);
    int effective = Math.max(0, printed - discount);
    playable.setCost(effective);
    return playable.getCost();
  }

  public static void installInsight(
      Game game, Card card, com.visitor.card.properties.Playable playable, int insightCap) {
    if (card == null || playable == null || insightCap <= 0) return;
    card.addIntrinsicPrintedKeyword(Card.Keyword.Insight, insightCap);
    playable.setPlayResourceCondition(
        () -> {
          int effective = syncInsightCost(game, card, playable, insightCap);
          return (game.hasEnergy(card.controller, effective)
                  || game.hasFreePlayCredit(card.controller))
              && game.hasKnowledge(card.controller, card.knowledge);
        });
  }
}
