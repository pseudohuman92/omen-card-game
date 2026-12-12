package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import com.visitor.card.Card;
import com.visitor.game.parts.Base;

public final class StrainGraftkeeper extends Unit {
    public StrainGraftkeeper(Game game, UUID owner) {
        super(game, "Strain Graftkeeper", 4, new CounterMap<>(GREEN, 3),
                "Whenever another allied unit survives combat damage, give it +1{A}/+1{H}.", 2, 4, owner);
        subtypes.add(Human);
        subtypes.add(Scientist);
        addObserver(TypedObserver.onDamage(this, fact -> {
                    Card recipient = game.getCard(fact.targetId());
                    return zone == Base.Zone.Play && fact.combat() && fact.actualAmount() > 0
                            && recipient != null && recipient.zone == Base.Zone.Play
                            && recipient.getHealth() > 0 && anotherFriendlyUnit(recipient);
                }, fact -> game.addAttackAndHealth(fact.targetId(), 1, 1, false)));
    }
}
