package com.visitor.sets.base;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class QuantumReactor extends Asset {
    public QuantumReactor(Game game, UUID owner) {
        super(game, "Quantum Reactor", 5, new CounterMap<>(BLUE, 4),
                "At the start of your turn, gain {1} this turn for each {B}{B}{B} you have, up to {2}.\n" +
                "The first time each turn you play a card with Insight, draw a card.", owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this, triggering);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true,
                () -> game.addEnergy(controller,
                        Math.min(2, game.getKnowledgeCount(controller, BLUE) / 3), true)));
        triggering.addEventChecker(EventChecker.playChecker(game, this,
                card -> zone == com.visitor.game.parts.Base.Zone.Play
                        && card.controller.equals(controller)
                        && com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this)
                        && card.hasKeyword(Card.Keyword.Insight),
                card -> {
                    com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
                    game.draw(controller, 1);
                }));
    }
}
