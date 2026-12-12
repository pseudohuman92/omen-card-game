package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.sets.token.UnitToken;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

public class ReanimationChamber extends Asset {

    public ReanimationChamber(Game game, UUID owner) {
        super(game, "Reanimation Chamber",
                2, new CounterMap<>(PURPLE, 2),
                "Whenever an allied unit without the Bat subtype dies, create a Bat and lose 1{H}.",
                owner);
        addObserver(TypedObserver.on(this, TypedFacts.CardDied.class, event -> {
                    Card c = game.getCard(event.cardId());
                    return zone == Base.Zone.Play
                            && c != null
                            && c.hasType(CardType.Unit)
                            && controller.equals(c.controller)
                            && !c.hasSubtype(CardSubtype.Bat);
                }, event -> {
                    UnitToken.Bat_1_1(game, controller).resolve();
                    game.loseHealth(controller, 1);
                }));
    }
}
