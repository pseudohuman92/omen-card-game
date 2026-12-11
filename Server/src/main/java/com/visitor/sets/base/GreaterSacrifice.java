package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Forecast;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

public final class GreaterSacrifice extends Ritual {
    private int sacrificedPrintedCost;

    public GreaterSacrifice(Game game, UUID owner) {
        super(game, "Rite of Revelation", 3, KnowledgeCost.purple(2),
                "Additional Cost — Sacrifice an allied unit.\n" +
                "Draw cards equal to half the sacrificed unit's printed cost, rounded up, up to 3 cards.\n" +
                "{P}{P}{P}{P} - Gain 2{H} for each card drawn this way.", owner);

        addIntrinsicPrintedKeyword(Forecast, 2);
        Targets.addCost(this, Targets.allyUnit("Choose an allied unit to sacrifice."), id -> {
            Card unit = game.getCard(id);
            sacrificedPrintedCost = unit.getPrintedCost();
            game.destroy(id);
        });
        playable.addResolveEffect(() -> {
            int count = Math.min(3, (sacrificedPrintedCost + 1) / 2);
            int drawn = game.draw(controller, count).size();
            if (game.getKnowledgeCount(controller, PURPLE) >= 4) {
                game.gainHealth(controller, 2 * drawn);
            }
        });
    }
}
