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
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;
public final class ProbabilityEngine extends Asset {
 public ProbabilityEngine(Game game, UUID owner) {
  super(game, "Probability Engine", 2, new CounterMap<>(BLUE, 2),
   "{1}, {Use}: Forecast 1.\nTransform: At the end of your turn, if you have completed a Forecast that inspected at least one card on three of your turns while this Asset is in play, transform into Oracle of Singularity.", owner);
  activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, "{1}, {Use}: Forecast 1.",
   () -> game.forecast(controller, 1)).setDepleting().setSlow());
  triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Forecast_Completed,
   event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
    && game.isControllerTurn(controller)
    && controller.equals(event.data.get(0)) && (Integer) event.data.get(1) > 0,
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
                    "base.ProbabilityEngine", "base.OracleofSingularity"));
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
        return new OracleofSingularity(game, controller);
    }
}