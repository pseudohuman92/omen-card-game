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

public final class GeneticMemory extends Ritual {
    public GeneticMemory(Game game, UUID owner) {
        super(game, "Genetic Memory", 2, new CounterMap<>(GREEN, 2), "Return target unit card from your discard pile to your hand.\n" +
                "{G}{G}{G} - Give that card +1{A}/+1{H}.", owner);
        playable.addTargetSingleCard(Base.Zone.Discard_Pile,
                target -> Predicates.isAllyUnit(controller).test(target),
                "Choose a unit card from your discard pile.", id -> {
                    Card unit = game.getCard(id);
                    unit.moveToZone(Base.Zone.Hand);
                    if (game.getKnowledgeCount(controller, GREEN) >= 3)
                        unit.addPersistentAttackAndHealth(1, 1);
                }, false);
    }
}
