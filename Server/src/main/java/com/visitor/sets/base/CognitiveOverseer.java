package com.visitor.sets.base;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class CognitiveOverseer extends Unit {
    private boolean drewThisTurn;

    public CognitiveOverseer(Game game, UUID owner) {
        super(game, "Cognitive Overseer", 5, new CounterMap<>(BLUE, 4),
                "The first time each turn you gain {B}, draw a card.\n" +
                "{B}{B}{B}{B}{B}{B} - Draw 2 cards instead.",
                3, 5, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Overseer);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> drewThisTurn = false));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
                e -> controller.equals(e.data.get(0)) && e.getGainedKnowledge(BLUE) > 0 && !drewThisTurn,
                e -> {
                    drewThisTurn = true;
                    game.draw(controller, game.getKnowledgeCount(controller, BLUE) >= 6 ? 2 : 1);
                }));
    }

    @Override public void leavePlay() {
        drewThisTurn = false;
        super.leavePlay();
    }
}
