package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public class AshenReclaimer extends Unit {
    public AshenReclaimer(Game game, UUID owner) {
        super(game, "Ashen Reclaimer", 4, KnowledgeCost.of(RED, 2, PURPLE, 1),
                "Whenever another allied unit dies, this unit gains +1{A}/+0{H} until end of turn.", 3, 4, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Reclaimer);
        TriggerDsl.onDeathInPlay(this,
                e -> Predicates.isAllyUnit(controller).test(game.getCard(e.cardId())) && !e.cardId().equals(getId()),
                e -> game.addAttackAndHealth(getId(), 1, 0, true));
    }
}
