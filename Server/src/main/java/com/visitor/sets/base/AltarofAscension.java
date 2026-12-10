package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.Card.CardSubtype;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.game.parts.Base.Zone.Both_Play;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
public final class AltarofAscension extends Asset {
 public AltarofAscension(Game game, UUID owner) {
  super(game, "Altar of Ascension", 2, new CounterMap<>(PURPLE, 2),
   "{Use}, Sacrifice an allied unit: Gain 2{H}. Forecast 1.\nTransform: At the end of your turn, if you have sacrificed an allied unit on three of your turns while this Asset is in play, transform into The Unhallowed.", owner);
  activatable.addActivatedAbility(new ActivatedAbility(game, this, 0, "{Use}, Sacrifice an allied unit: Gain 2{H}. Forecast 1.")
   .addTargeting(Both_Play, target -> Predicates.isAllyUnit(controller).test(target), 1, 1,
    "Choose an allied unit to sacrifice.", id -> game.destroy(id), true)
   .addAbility("Gain 2 Health and Forecast 1.", () -> {
    game.gainHealth(controller, 2); game.forecast(controller, 1);
   }, false).setDepleting().setSlow());
  triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,
   event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
    && game.isControllerTurn(controller)
    && event.data.get(0) instanceof Card
    && ((Card) event.data.get(0)).hasType(CardType.Unit)
    && ((Card) event.data.get(0)).controller.equals(controller),
   event -> getTransformProgress().creditQualifiedTurn(game.currentGlobalTurn(), true)));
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
                    "base.AltarofAscension", "base.TheUnhallowed"));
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
        return new TheUnhallowed(game, controller);
    }
}