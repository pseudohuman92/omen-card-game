package com.visitor.sets.set2;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import java.util.UUID;

public class Bloodrunner extends Unit {
    public Bloodrunner(Game game, UUID owner) {
        super(game, "Bloodrunner", 1, KnowledgeCost.of(RED, 1, PURPLE, 1),
                "When this unit dies, deal 1 damage to your opponent.", 2, 1, owner, Blitz);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Raider);
        TriggerDsl.onSelfDeath(this, () -> game.dealDamage(getId(), game.getOpponentId(controller), 1));
    }
}
