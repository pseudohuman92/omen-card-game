package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Blitz entry damage and a controller-turn-only continuous Attack aura. */
public final class InsurgentCommander extends Unit {
    public InsurgentCommander(Game game, UUID owner) {
        super(game, "Insurgent Commander", 3, new CounterMap<>(RED, 2),
                "Whenever another allied unit with Blitz enters play, deal 1 damage to your opponent.\n" +
                "Other allied units with Blitz gain +1{A}/+0{H} during your turn.",
                2, 3, 0, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Commander);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card
                        && event.data.get(0) != this
                        && ((Card)event.data.get(0)).zone == Base.Zone.Play
                        && ((Card)event.data.get(0)).hasType(Card.CardType.Unit)
                        && controller.equals(((Card)event.data.get(0)).controller)
                        && ((Card)event.data.get(0)).hasKeyword(Card.Keyword.Blitz),
                event -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
    }

    @Override public int getContinuousAttackBonusFor(Card target) {
        return zone == Base.Zone.Play && target != this && target.zone == Base.Zone.Play
                && target.hasType(Card.CardType.Unit)
                && controller.equals(target.controller)
                && target.hasKeyword(Card.Keyword.Blitz)
                && game.isControllerTurn(controller) ? 1 : 0;
    }

    @Override public boolean isTemporaryContinuousAttackAura() {
        return true;
    }
}
