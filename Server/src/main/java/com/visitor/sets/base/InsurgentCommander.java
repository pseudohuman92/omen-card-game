package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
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
        addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class, event -> {
                    Card entered = game.getCard(event.cardId());
                    return zone == Base.Zone.Play && !event.cardId().equals(getId())
                            && entered != null && entered.zone == Base.Zone.Play
                            && entered.hasType(Card.CardType.Unit)
                            && controller.equals(event.controllerId())
                            && entered.hasKeyword(Card.Keyword.Blitz);
                }, event -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
    }

    @Override public int getContinuousAttackBonusFor(Card target) {
        return zone == Base.Zone.Play && target != this && target.zone == Base.Zone.Play
                && target.hasType(Card.CardType.Unit)
                && controller.equals(target.controller)
                && target.hasKeyword(Card.Keyword.Blitz)
                && game.isControllerTurn(controller) ? 1 : 0;
    }
}
