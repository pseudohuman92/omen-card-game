package com.visitor.sets.base;

import com.visitor.card.Card;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Generated-only concrete Transform destination. */
public final class SoulPainter extends Unit {
    public SoulPainter(Game game, UUID owner) {
        super(game, "Soul Sculptor", 2, new CounterMap<>(PURPLE, 1), "Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.\nWhenever you sacrifice an allied unit, Forecast 1.", 2, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Necromancer);

        addObserver(TypedObserver.on(this, TypedFacts.CardDied.class, fact -> true, fact -> { Card dead = game.getCard(fact.cardId()); if (dead == null) return; if (dead.hasType(CardType.Unit)) {
                game.loseHealth(game.getOpponentId(controller), 1);
                game.gainHealth(controller, 1);
            } }));
        addObserver(TypedObserver.on(this, TypedFacts.CardSacrificed.class, event -> event.wasUnit()
                        && event.before().controllerId().equals(controller), event -> game.forecast(controller, 1)));
    }
}
