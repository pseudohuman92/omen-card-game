package com.visitor.sets.base;

import com.visitor.card.dsl.Auras;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;

import java.util.UUID;

/** Generated-only Transform destination. */
public final class AegisSectorDirector extends Unit {
    public AegisSectorDirector(Game game, UUID owner) {
        super(game, "Aegis Sector Director", 5, KnowledgeCost.yellow(3),
                "Command 2: Other allied units gain +1{A}/+1{H}.\nCommand 3: Other allied units gain +1{A}/+1{H}.",
                4, 6, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Commander);
        addIntrinsicKeyword(Keyword.Command, false);
        Auras.continuousStatBonus(this,
                () -> Queries.otherReadyAllyUnits(game, this) >= 2,
                Auras.otherAllyUnits(), +1, +1);
        Auras.continuousStatBonus(this,
                () -> Queries.otherReadyAllyUnits(game, this) >= 3,
                Auras.otherAllyUnits(), +1, +1);
    }
}
