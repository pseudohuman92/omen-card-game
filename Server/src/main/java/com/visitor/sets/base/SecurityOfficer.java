package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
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
    private int shieldAbsorbed;

    private void requestTransformIfQualified() {
        if (shieldAbsorbed >= 3 || getTransformProgress().reached(2))
            game.enqueuePendingTransform(new PendingTransform(this,
                    "base.SecurityOfficer", "base.AegisMarshal"));
    }

    public SecurityOfficer(Game game, UUID owner) {
        super(game, "Security Officer", 2, new CounterMap<>(YELLOW, 1),
                "Retaliate: Whenever this unit survives combat as a blocker, Mobilize 1.\nTransform: This unit survives combat as a blocker on two different turns or its shields have absorbed a total of at least 3 damage. Transform into Aegis Marshal.",
                1, 3, 1, owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        addIntrinsicKeyword(Keyword.Retaliate, false);
        subtypes.add(Human);
        subtypes.add(Guardian);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Shield_Damage_Absorbed,
                event -> zone == Base.Zone.Play && !getTransformProgress().isTransformed()
                        && event.data.get(0) == this && (Integer) event.data.get(1) > 0,
                event -> {
                    shieldAbsorbed += (Integer) event.data.get(1);
                    requestTransformIfQualified();
                }));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Blocker_Combat_Survived,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> {
                    game.mobilize(controller, getId(), 1);
                    if (zone == Base.Zone.Play && !getTransformProgress().isTransformed()) {
                        getTransformProgress().creditQualifiedTurn(game.currentGlobalTurn(), true);
                        requestTransformIfQualified();
                    }
                }));
    }

    @Override public Card createTransformDestination() {
        return new AegisMarshal(game, controller);
    }
}
