package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.dsl.Auras;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;

import java.util.UUID;

/** Independent Command thresholds on a non-unit source count every ready allied unit. */
public final class DirectorateHeadquarters extends Asset {
    public DirectorateHeadquarters(Game game, UUID owner) {
        super(game, "Directorate Headquarters", 4, KnowledgeCost.yellow(3),
                "Command 2: At the start of your turn, draw a card.\n" +
                "Command 4: At the end of your turn, Mobilize 2.\n" +
                "Command 6: Allied units gain +2{A}/+2{H}.", owner);
        addIntrinsicKeyword(Card.Keyword.Command, false);
        TriggerDsl.onMyTurnStart(this, () -> Queries.readyAllyUnits(game, this) >= 2,
                () -> game.draw(controller, 1));
        TriggerDsl.onMyTurnEnd(this, () -> Queries.readyAllyUnits(game, this) >= 4,
                () -> game.mobilize(controller, getId(), 2));
        Auras.continuousStatBonus(this,
                () -> Queries.readyAllyUnits(game, this) >= 6,
                Auras.allyUnits(), +2, +2);
    }
}
