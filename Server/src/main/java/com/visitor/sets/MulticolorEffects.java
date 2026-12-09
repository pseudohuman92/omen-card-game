package com.visitor.sets;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.properties.Targetable;
import com.visitor.card.properties.Triggering;
import com.visitor.game.Event;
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

  public static boolean survivingUnit(Game game, UUID target, int dealtDamage, UUID controller) {
    Card unit = game.getCard(target);
    return dealtDamage > 0
        && unit != null
        && unit.zone == Base.Zone.Play
        && unit.hasType(Card.CardType.Unit)
        && unit.controller.equals(controller)
        && unit.getHealth() > 0;
  }

  public static void oncePerTurn(
      Game game,
      Card source,
      Triggering triggering,
      Event.EventType type,
      Predicate<Event> condition,
      Consumer<Event> effect) {
    // Global-turn limit; a fresh battlefield entry resets this source's trigger window.
    final int[] lastTriggeredTurn = {Integer.MIN_VALUE};
    triggering.addEventChecker(
        EventChecker.of(game, source, Event.EventType.Enter_Play,
            event -> event.data.get(0) == source,
            event -> lastTriggeredTurn[0] = Integer.MIN_VALUE));
    triggering.addEventChecker(
        EventChecker.of(
            game,
            source,
            type,
            event -> source.zone == Base.Zone.Play
                && lastTriggeredTurn[0] != game.currentGlobalTurn()
                && condition.test(event),
            event -> {
              lastTriggeredTurn[0] = game.currentGlobalTurn();
              effect.accept(event);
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
      Game game, UUID controller, UUID excludedId, Arraylist<Card> attackers, String message) {
    Arraylist<Targetable> choices = new Arraylist<>();
    for (Card attacker : attackers) {
      if (!attacker.getId().equals(excludedId)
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
}
