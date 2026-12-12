package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.dsl.Auras;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.dsl.TransformSupport;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;

import java.util.UUID;

import static com.visitor.card.Card.CardSubtype.Commander;
import static com.visitor.card.Card.CardSubtype.Human;
import static com.visitor.card.Card.Keyword.Command;
import static com.visitor.card.Card.Keyword.Transform;

public final class AegisCommander extends Unit {

    public AegisCommander(Game game, UUID owner) {
        super(game, "Aegis Commander", 5, KnowledgeCost.yellow(3),
                "Command 2: Other allied units gain +1{A}/+1{H}.\nTransform: At the end of your turn, you control at least four other ready allied units. Transform into Aegis Sector Director.",
                3, 5, 2, owner);
        addIntrinsicKeyword(Command, false);
        addIntrinsicKeyword(Transform, false);
        subtypes.add(Human);
        subtypes.add(Commander);
        Auras.continuousStatBonus(this,
                () -> Queries.otherReadyAllyUnits(game, this) >= 2,
                Auras.otherAllyUnits(), +1, +1);
        TransformSupport.atEndOfMyTurn(this,
                () -> Queries.otherReadyAllyUnits(game, this) >= 4,
                AegisSectorDirector.class);
    }

    @Override public Card createTransformDestination() {
        return new AegisSectorDirector(game, controller);
    }
}
