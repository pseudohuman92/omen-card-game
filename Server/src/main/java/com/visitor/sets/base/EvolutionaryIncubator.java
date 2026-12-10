package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.Card.CardSubtype;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.parts.Base;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.game.parts.Base.Zone.Both_Play;
import static com.visitor.protocol.Types.Knowledge.GREEN;
public final class EvolutionaryIncubator extends Asset {
 public EvolutionaryIncubator(Game game, UUID owner) {
  super(game, "Evolutionary Incubator", 2, new CounterMap<>(GREEN, 2),
   "{1}, {Use}: Deal 1 damage to target allied unit.\nTransform: At the end of your turn, if an allied unit has survived actual Health damage on three of your turns while this Asset is in play, transform into The Progenitor.", owner);
  activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, "{1}, {Use}: Deal 1 damage to target allied unit.")
   .addTargeting(Both_Play, target -> Predicates.isAllyUnit(controller).test(target), 1, 1,
    "Choose an allied unit.", id -> game.dealDamage(getId(), id, 1), false)
   .setDepleting().setSlow());
  triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Health_Damage_Survived,
   event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
    && game.isControllerTurn(controller)
    && event.data.get(0) instanceof Card
    && ((Card) event.data.get(0)).zone == Base.Zone.Play
    && ((Card) event.data.get(0)).hasType(CardType.Unit)
    && controller.equals(((Card) event.data.get(0)).controller)
    && (Integer) event.data.get(1) > 0,
   event -> getTransformProgress().creditQualifiedTurn(game.currentGlobalTurn(), true)));
  triggering.addEventChecker(EventChecker.damageChecker(game, this,
   (source, targetId, damage) -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
    && game.isControllerTurn(controller)
    && damage.amount > 0 && game.getCard(targetId) != null
    && game.getCard(targetId).zone == Base.Zone.Play
    && game.getCard(targetId).hasType(CardType.Unit)
    && game.getCard(targetId).controller.equals(controller)
    && game.getCard(targetId).getHealth() > 0,
   (source, targetId, damage) -> getTransformProgress().creditQualifiedTurn(
    game.currentGlobalTurn(), true)));
  triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
   event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
    && !getTransformProgress().isTransformed(),
   event -> evaluateTurnEndTransformBeforeTriggers(controller)));
 }

    @Override public void evaluateTurnEndTransformBeforeTriggers(UUID endingTurnPlayer) {
        if (zone != Base.Zone.Play || !controller.equals(endingTurnPlayer) || getTransformProgress().isTransformed()) return;
        getTransformProgress().bankTurn(game.currentGlobalTurn());
        if (getTransformProgress().reached(3)) {
            game.enqueuePendingTransform(new PendingTransform(this,
                    "base.EvolutionaryIncubator", "base.TheProgenitor"));
        }
    }

    @Override public void onControllerChangedInPlay() {
        getTransformProgress().discardUnbankedTurn(game.currentGlobalTurn());
    }

    @Override public void leavePlay() {
        getTransformProgress().discardUnbankedTurn(game.currentGlobalTurn());
        super.leavePlay();
    }

    @Override public Card createTransformDestination() {
        return new TheProgenitor(game, controller);
    }
}