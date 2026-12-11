package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import com.visitor.card.containers.Damage;
import com.visitor.game.parts.Base;

public final class UnstableChimera extends Unit {
    public UnstableChimera(Game game, UUID owner) {
        super(game, "Unstable Chimera", 5, new CounterMap<>(GREEN, 3), "At the end of your turn, deal 1 damage to this unit.", 5, 5, owner);
        subtypes.add(Aberration);
        subtypes.add(Chimera);
        adapt(2);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.TurnEnded.class, e -> zone == Base.Zone.Play && e.isPlayersTurn(controller), e -> game.dealDamage(getId(), getId(), new Damage(1, true, false))));
    }
}
