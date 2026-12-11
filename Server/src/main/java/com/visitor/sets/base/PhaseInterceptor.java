package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class PhaseInterceptor extends Unit {
    public PhaseInterceptor(Game game, UUID owner) {
        super(game, "Phase Disruptor", 3, new CounterMap<>(BLUE, 2), "When this unit enters play, deplete target enemy unit.\n{B}{B}{B}{B} - Return that unit to its controller's hand instead.", 2, 3, 0, owner);
        subtypes.add(Machine);
        subtypes.add(Sentinel);
        addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class, event -> zone == Base.Zone.Play && event.cardId().equals(getId()), event -> {
                    if (game.getAllFrom(controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(controller)).isEmpty()) return;
                    UUID chosen = game.selectFromZone(controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(controller),
                            1, 1, "Choose an enemy unit for Phase Disruptor.").get(0);
                    if (game.getKnowledgeCount(controller, BLUE) >= 4) game.returnToHand(chosen);
                    else game.deplete(chosen);
                }));
    }
}
