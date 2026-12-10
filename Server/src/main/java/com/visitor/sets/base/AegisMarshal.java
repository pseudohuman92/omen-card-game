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
public final class AegisMarshal extends Unit {
    public AegisMarshal(Game game, UUID owner) {
        super(game, "Aegis Marshal", 2, new CounterMap<>(YELLOW, 1), "Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.\nWhenever another allied unit blocks, give it 1{S} until end of turn.", 3, 4, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Guardian);
        addIntrinsicKeyword(Keyword.Reach, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Blocker_Combat_Survived,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> game.mobilize(controller, getId(), 2)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Block,
                event -> zone == Base.Zone.Play && !event.data.isEmpty()
                        && event.data.get(0) instanceof com.visitor.helpers.Arraylist,
                event -> {
                    @SuppressWarnings("unchecked")
                    com.visitor.helpers.Arraylist<Card> blockingUnits =
                            (com.visitor.helpers.Arraylist<Card>) event.data.get(0);
                    for (Card blocker : blockingUnits) {
                        if (blocker != null && blocker != this && blocker.zone == Base.Zone.Play
                                && controller.equals(blocker.controller) && blocker.hasType(CardType.Unit)) {
                            blocker.addShield(1, true);
                        }
                    }
                }));
    }
}
