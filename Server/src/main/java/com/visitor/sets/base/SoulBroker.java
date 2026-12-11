package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
public final class SoulBroker extends Unit {
    public SoulBroker(Game game, UUID owner) {
        super(game, "Soul Broker", 2, new CounterMap<>(PURPLE, 1),
                "When this unit enters play, draw a card and lose 2{H}.", 3, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Occultist);
        addIntrinsicPrintedKeyword(Keyword.Debt, 3);
        addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class, event -> zone == Base.Zone.Play && event.cardId().equals(getId()), event -> {
                    game.draw(controller, 1);
                    game.loseHealth(controller, 2);
                }));
    }
}
