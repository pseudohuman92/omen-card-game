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

public final class SecurityOfficer extends Unit {
    public SecurityOfficer(Game game, UUID owner) {
        super(game, "Security Officer", 2, new CounterMap<>(YELLOW, 1), "", 1, 3, 1, owner, Vigilance);
        subtypes.add(Human);
        subtypes.add(Guardian);
    }

    @Override public Card createTransformDestination() {
        return new AegisMarshal(game, controller);
    }
}
