package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class GreaterSacrifice extends Ritual {
    private int sacrificedPrintedCost;
    public GreaterSacrifice(Game game, UUID owner) {
        super(game, "Rite of Revelation", 3, new CounterMap<>(PURPLE, 2), "Additional Cost — Sacrifice an allied unit.\n" +
                "Draw cards equal to half the sacrificed unit's printed cost, rounded up, up to 3 cards.\n" +
                "{P}{P}{P}{P} - Gain 2{H} for each card drawn this way.", owner);

        addIntrinsicPrintedKeyword(Forecast, 2);
        playable.addTargetSingleUnit(Base.Zone.Play, Predicates.isAllyUnit(controller), id -> {
            Card unit = game.getCard(id);
            sacrificedPrintedCost = unit.getPrintedCost();
            game.destroy(id);
        }, "Choose an allied unit to sacrifice.", true);
        playable.addResolveEffect(() -> {
            int count = Math.min(3, (sacrificedPrintedCost + 1) / 2);
            int drawn = game.draw(controller, count).size();
            if (game.getKnowledgeCount(controller, PURPLE) >= 4)
                game.gainHealth(controller, 2 * drawn);
        });
    }
}
