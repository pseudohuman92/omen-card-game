package com.visitor.sets.base;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Game;

import java.util.UUID;

public class ASoulforASoul extends Ritual {
    public ASoulforASoul(Game game, UUID owner) {
        super(game, "A Soul for a Soul", 1,
                KnowledgeCost.purple(1),
                "Additional Cost — Sacrifice an allied unit.\nDestroy target enemy unit.",
                owner);

        Targets.addCost(this, Targets.allyUnit("Select an ally unit to destroy."), game::destroy);
        Targets.addEffect(this, Targets.enemyUnit("Select an enemy unit to destroy."), game::destroy);
    }
}
