package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class CognitiveSuppression extends Cantrip {
    public CognitiveSuppression(Game game, UUID owner) {
        super(game, "Cognitive Suppression", 3, new CounterMap<>(BLUE, 2),
                "Give target enemy unit -3{A}/-0{H} until end of turn.\n" +
                "{B}{B}{B}{B} - That unit cannot attack or block during its controller's next turn.", owner);
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isEnemyUnit(controller), id -> {
            Card unit = game.getCard(id);
            if (unit == null || unit.zone != Base.Zone.Play) return;
            unit.damagable.reduceAttackUntilEndOfTurn(3);
            if (game.getKnowledgeCount(controller, BLUE) >= 4)
                unit.damagable.lockDuringNextControllerTurn();
        }, "Choose an enemy unit.", false);
    }
}
