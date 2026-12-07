package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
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
public final class AegisHighCommander extends Unit {
    public AegisHighCommander(Game game, UUID owner) {
        super(game, "Aegis High Commander", 5, new CounterMap<>(YELLOW, 3), "Command 2: Other allied units gain +1{A}/+1{H}.\nCommand 3: Other allied units gain +1{A}/+1{H}.", 4, 6, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Commander);


    }
}
