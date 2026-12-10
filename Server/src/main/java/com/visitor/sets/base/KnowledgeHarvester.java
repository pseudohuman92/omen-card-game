package com.visitor.sets.base;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class KnowledgeHarvester extends Unit {
    private boolean gainedEssenceThisTurn;

    public KnowledgeHarvester(Game game, UUID owner) {
        super(game, "Cognitive Converter", 2, new CounterMap<>(BLUE, 2),
                "The first time each turn you gain {B} outside of studying, gain {1} this turn.\n" +
                "{B}{B}{B}{B}{B} - Gain {2} instead.", 1, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Scholar);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,
                () -> gainedEssenceThisTurn = false));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
                e -> controller.equals(e.data.get(0)) && e.getGainedKnowledge(BLUE) > 0
                        && !e.isStudyKnowledgeGain() && !gainedEssenceThisTurn,
                e -> {
                    gainedEssenceThisTurn = true;
                    game.addEnergy(controller, game.getKnowledgeCount(controller, BLUE) >= 5 ? 2 : 1, true);
                }));
    }

    @Override public void leavePlay() {
        gainedEssenceThisTurn = false;
        super.leavePlay();
    }
}
