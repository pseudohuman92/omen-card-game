package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class AegisCommander extends Unit {

    public AegisCommander(Game game, UUID owner) {
        super(game, "Aegis Commander", 5, new CounterMap<>(YELLOW, 3), "Command 2: Other allied units gain +1{A}/+1{H}.\nTransform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis High Commander.", 3, 5, 2, owner);
        addIntrinsicKeyword(Command, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
                        && !game.isDispatchingEvents(),
                event -> evaluateTurnEndTransformBeforeTriggers(controller)));
        subtypes.add(Human);
        subtypes.add(Commander);
    }

    @Override public void evaluateTurnEndTransformBeforeTriggers(UUID endingTurnPlayer) {
        if (zone != Base.Zone.Play || !controller.equals(endingTurnPlayer) || getTransformProgress().isTransformed()) return;
        if (hasFourOtherReadyAllies()) {
            game.enqueuePendingTransform(new PendingTransform(this,
                    "base.AegisCommander", "base.AegisHighCommander"));
        }
    }

    private boolean commands(Card target) {
        return zone == Base.Zone.Play && target != this && target.zone == Base.Zone.Play
                && controller.equals(target.controller) && target.hasType(CardType.Unit)
                && game.getAllFrom(controller, Base.Zone.Play, candidate ->
                    candidate instanceof Card && candidate != this
                        && ((Card) candidate).hasType(CardType.Unit)
                        && !((Card) candidate).isDepleted()).size() >= 2;
    }

    private boolean hasFourOtherReadyAllies() {
        return game.getAllFrom(controller, Base.Zone.Play, target ->
                target instanceof Card && target != this
                        && ((Card) target).hasType(CardType.Unit)
                        && !((Card) target).isDepleted()).size() >= 4;
    }

    @Override public int getContinuousAttackBonusFor(Card target) { return commands(target) ? 1 : 0; }
    @Override public int getContinuousHealthBonusFor(Card target) { return commands(target) ? 1 : 0; }

    @Override public Card createTransformDestination() {
        return new AegisHighCommander(game, controller);
    }
}
