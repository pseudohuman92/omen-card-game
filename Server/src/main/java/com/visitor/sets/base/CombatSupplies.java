package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class CombatSupplies extends Cantrip {
    public CombatSupplies(Game game, UUID owner) {
        super(game, "Combat Supplies", 2, new CounterMap<>(RED, 1),
                "Discard a card, then draw 2 cards.\nIf you attacked with a unit this turn, target allied unit gains +1{A}/+0{H} until end of turn.", owner);
        playable.addResolveEffect(() -> {
            if (!game.getAllFrom(controller, Base.Zone.Hand, t -> true).isEmpty()) {
                game.discard(controller, 1);
            }
            game.draw(controller, 2);
            if (!game.isEnded() && game.hasAttackedThisTurn(controller)) {
                Card ally = com.visitor.sets.MulticolorEffects.chooseAlly(
                        game, this, false, "Choose an allied unit to gain +1{A}/+0{H} until end of turn.");
                if (ally != null) {
                    ally.addAttackAndHealth(1, 0, true);
                }
            }
        });
    }
}
