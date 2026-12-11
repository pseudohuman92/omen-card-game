package com.visitor.sets.set2;

import com.visitor.sets.base.Stormtrooper;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

public class CrimsonWarmonger extends Unit {
    public CrimsonWarmonger(Game game, UUID owner) {
        super(game, "Crimson Warmonger", 6, new CounterMap<>(RED, 3).add(PURPLE, 2),
                "Whenever another allied unit dies, deal 1 damage to your opponent.\nWhen this unit dies, " +
                        "create 2 Cinder Militants.", 5, 5, owner, Blitz);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Warmonger);
        addObserver(TypedObserver.on(this, TypedFacts.CardDied.class, e -> Predicates.isAllyUnit(controller).test(game.getCard(e.cardId()))
                        && !e.cardId().equals(getId()), e -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
        addObserver(TypedObserver.onSelfDeath(this, () -> {
            for (int i = 0; i < 2; i++) new Stormtrooper(game, controller).resolve();
        }));
    }
}
