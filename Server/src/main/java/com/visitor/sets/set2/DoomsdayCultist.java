package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import java.util.UUID;

public final class DoomsdayCultist extends Unit {
    public DoomsdayCultist(Game game, UUID owner) {
        super(game, "Doomsday Cultist", 3, KnowledgeCost.of(PURPLE, 1, RED, 1),
                "When this unit dies, deal 3 damage to your opponent.\n"
                        + "{P}{P}{R}{R} - When this unit enters play, you may incur Debt {3}. "
                        + "If you do, give it +2{A}/+2{H}.",
                3, 2, owner, Blitz);
        subtypes.add(Human);
        subtypes.add(Cultist);
        TriggerDsl.onSelfDeath(this, () -> game.dealDamage(getId(), game.getOpponentId(controller), 3));
        TriggerDsl.onSelfEnterPlay(this, () -> {
            if (zone != Base.Zone.Play
                    || game.getKnowledgeCount(controller, PURPLE) < 2
                    || game.getKnowledgeCount(controller, RED) < 2) return;
            Arraylist<Targetable> choice = new Arraylist<>(this);
            if (!game.selectFromList(controller, choice,
                    target -> target.getId().equals(getId()), 0, 1,
                    "Select Doomsday Cultist to incur Debt 3 and give it +2/+2, or continue without selecting it to decline.")
                    .isEmpty()) {
                game.incurDebt(controller, 3);
                if (zone == Base.Zone.Play) addAttackAndHealth(2, 2, false);
            }
        });
    }
}
