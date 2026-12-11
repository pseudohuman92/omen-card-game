package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Every allied unit sacrifice grants temporary essence; no implicit frequency cap. */
public final class EconomyofSouls extends Asset {
    public EconomyofSouls(Game game, UUID owner) {
        super(game, "Economy of Souls", 2, new CounterMap<>(PURPLE, 2),
                "Whenever you sacrifice an allied unit, gain {1} this turn.", owner);
        addObserver(TypedObserver.on(this, TypedFacts.CardSacrificed.class, event -> zone == Base.Zone.Play && event.wasUnit()
                        && controller.equals(event.before().controllerId()), event -> game.addEnergy(controller, 1, true)));
    }
}
