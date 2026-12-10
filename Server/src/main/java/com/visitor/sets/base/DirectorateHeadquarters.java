package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Independent Command thresholds on a non-unit source count every ready allied unit. */
public final class DirectorateHeadquarters extends Asset {
    public DirectorateHeadquarters(Game game, UUID owner) {
        super(game, "Directorate Headquarters", 4, new CounterMap<>(YELLOW, 3),
                "Command 2: At the start of your turn, draw a card.\n" +
                "Command 4: At the end of your turn, Mobilize 2.\n" +
                "Command 6: Allied units gain +2{A}/+2{H}.", owner);
        addIntrinsicKeyword(Card.Keyword.Command, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,
                event -> zone == Base.Zone.Play && event.playersTurnStart(controller) && readyAllies() >= 2,
                event -> game.draw(controller, 1)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller) && readyAllies() >= 4,
                event -> game.mobilize(controller, getId(), 2)));
    }

    private int readyAllies() {
        return game.getAllFrom(controller, Base.Zone.Play, target -> target instanceof Card
                && ((Card) target).hasType(Card.CardType.Unit) && !((Card) target).isDepleted()).size();
    }

    private boolean commands(Card target) {
        return zone == Base.Zone.Play && target.zone == Base.Zone.Play
                && controller.equals(target.controller) && target.hasType(Card.CardType.Unit)
                && readyAllies() >= 6;
    }

    @Override public int getContinuousAttackBonusFor(Card target) { return commands(target) ? 2 : 0; }
    @Override public int getContinuousHealthBonusFor(Card target) { return commands(target) ? 2 : 0; }
}
