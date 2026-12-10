package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types.Knowledge;
import java.util.UUID;

public final class TissueTransplant extends Ritual {
    public TissueTransplant(Game game, UUID owner) {
        super(game, "Tissue Transplant", 3, new CounterMap<>(Knowledge.GREEN, 2),
                "Give target allied unit +2{A}/+2{H}. Heal all damage from it.\n" +
                "{G}{G}{G}{G} - Give it Regenerate 1.", owner);
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isAllyUnit(controller), id -> {
            Card target = game.getCard(id);
            if (target == null || target.zone != Base.Zone.Play || !target.controller.equals(controller)) return;
            target.addAttackAndHealth(2, 2, false);
            target.heal(target.damagable.getMaxHealth() - target.getHealth());
            if (game.getKnowledgeCount(controller, Knowledge.GREEN) >= 4) {
                target.addKeyword(Card.Keyword.Regenerate, 1, false);
            }
        }, "Choose an allied unit.", false);
    }
}
