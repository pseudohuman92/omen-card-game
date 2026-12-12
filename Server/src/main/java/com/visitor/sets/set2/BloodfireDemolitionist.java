package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import java.util.UUID;

public class BloodfireDemolitionist extends Unit {
    public BloodfireDemolitionist(Game game, UUID owner) {
        super(game, "Bloodfire Demolitionist", 3, KnowledgeCost.of(RED, 2, PURPLE, 1),
                "{1}, Sacrifice another allied unit: Deal 2 damage to any enemy.", 3, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Demolitionist);
        Ability.fast(this, 1, text)
                .cost(Targets.otherAllyUnit("Destroy another ally unit."), game::destroy)
                .target(Targets.enemyUnitOrPlayer("Choose an enemy."), id -> game.dealDamage(getId(), id, 2))
                .register();
    }
}
