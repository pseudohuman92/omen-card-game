package com.visitor.sets.base;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class QuantumReactor extends Asset {
    private boolean drewThisTurn;

    public QuantumReactor(Game game, UUID owner) {
        super(game, "Quantum Reactor", 4, new CounterMap<>(BLUE, 4),
                "At the start of your turn, gain {1} this turn for every {B}{B} you have, up to {3}. The " +
                        "first time each turn you play a card with Research, draw a card.", owner);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true,
                () -> game.addEnergy(controller,
                        Math.min(3, game.getKnowledgeCount(controller, BLUE) / 2), true)));
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, () -> drewThisTurn = false));
        triggering.addEventChecker(EventChecker.playChecker(game, this,
                card -> card.controller.equals(controller) && !drewThisTurn
                        && card.getKeywords().containsKey(Card.Keyword.Research),
                card -> {
                    drewThisTurn = true;
                    game.draw(controller, 1);
                }));
    }

    @Override public void leavePlay() {
        drewThisTurn = false;
        super.leavePlay();
    }
}
