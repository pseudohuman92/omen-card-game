package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Game;
import java.util.UUID;

public class BloodAmmunition extends Cantrip {
    private int sacrificedAttack;

    public BloodAmmunition(Game game, UUID owner) {
        super(game, "Blood Ammunition", 1, KnowledgeCost.of(RED, 1, PURPLE, 1),
                "Additional Cost — Sacrifice an allied unit.\nDeal damage to any enemy equal to the sacrificed unit's Attack.", owner);
        Targets.addCost(this, Targets.allyUnit("Destroy an ally unit as an additional cost."), id -> {
            Card unit = game.getCard(id);
            sacrificedAttack = unit.getAttack();
            game.destroy(id);
        });
        Targets.addEffect(this, Targets.enemyUnitOrPlayer("Choose an enemy."),
                id -> game.dealDamage(getId(), id, sacrificedAttack));
    }
}
