/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

/**
 * @author pseudo
 */
public class BloodPrice extends Asset {

    public BloodPrice(Game game, UUID owner) {
        super(game, "Blood Price",
                2, new CounterMap<>(PURPLE, 1),
                "At the start of your turn, Forecast 1. Draw a card and lose {H} equal to its printed cost.",
                owner);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true, () -> {
            game.forecast(controller, 1);
            Arraylist<UUID> drawn = game.draw(controller, 1);
            if (!drawn.isEmpty()) {
                Card drawnCard = game.getCard(drawn.get(0));
                if (drawnCard != null && drawnCard.isPlayable()) {
                    game.loseHealth(controller, drawnCard.getPrintedCost());
                }
            }
        }));
    }
}
