package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Generated-only Transform destination. */
public final class TheIronCitadel extends Asset {
    public TheIronCitadel(Game game, UUID owner) {
        super(game, "The Iron Citadel", 2, new CounterMap<>(YELLOW, 2), "At the start of your turn, gain 3{S} until end of turn. Mobilize 2.\nCommand 3: Other allied units gain +1{A}/+1{H}.\n{2}, {Use}: Suppress target enemy unit twice.", owner);


        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true, () -> game.addShield(controller, 3, true)));
    }
}
