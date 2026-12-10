package com.visitor.sets.base;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class CognitiveOverseer extends Unit {

    public CognitiveOverseer(Game game, UUID owner) {
        super(game, "Cognitive Director", 5, new CounterMap<>(BLUE, 4),
                "The first time each turn you gain {B}, draw a card.\n" +
                "6{B} - Draw 2 cards instead.",
                3, 5, owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this, triggering);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Overseer);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
                e -> zone == Base.Zone.Play
                        && controller.equals(e.data.get(0))
                        && e.getGainedKnowledge(BLUE) > 0
                        && com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this),
                e -> {
                    com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
                    game.draw(controller, game.getKnowledgeCount(controller, BLUE) >= 6 ? 2 : 1);
                }));
    }
}
