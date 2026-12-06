package com.visitor.sets.base;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class NeuralAnalyst extends Unit {
    public NeuralAnalyst(Game game, UUID owner) {
        super(game, "Neural Analyst", 3, new CounterMap<>(BLUE, 2),
                "Whenever you gain knowledge, this unit gains +1{A}/+1{H} until end of turn.\n" +
                "{B}{B}{B}{B}{B} - It gains +2{A}/+2{H} instead.", 2, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Analyst);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
                e -> controller.equals(e.data.get(0)),
                e -> {
                    int bonus = game.getKnowledgeCount(controller, BLUE) >= 5 ? 2 : 1;
                    game.addAttackAndHealth(getId(), bonus, bonus, true);
                }));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new NeuralAscendant(game, controller);
    }

}
