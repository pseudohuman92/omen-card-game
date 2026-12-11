package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.RED;

public final class AshfrontSiegebreaker extends Unit {
    public AshfrontSiegebreaker(Game game, UUID owner) {
        super(game, "Ashfront Siegebreaker", 5, new CounterMap<>(RED, 3),
                "When this unit enters play, deal 2 damage to each enemy unit.",
                5, 5, 0, owner, Blitz);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Insurgent);
        addIntrinsicPrintedKeyword(Keyword.Shrapnel, 3);
        addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class,
                event -> zone == Base.Zone.Play && event.cardId().equals(getId()),
                event -> {
                    game.forEachInZone(controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(controller), id -> {
                        Card unit = game.getCard(id);
                        if (unit != null && unit.zone == Base.Zone.Play) {
                            game.dealDamage(getId(), id, 2);
                        }
                    });
                }));
    }
}
