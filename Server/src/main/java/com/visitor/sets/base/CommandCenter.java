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

public final class CommandCenter extends Asset {
    public CommandCenter(Game game, UUID owner) {
        super(game, "Combat Intelligence Center", 4, new CounterMap<>(YELLOW, 3),
                "The first time each turn an allied unit survives combat as a blocker, draw a card.\n" +
                "Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.",
                owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this, triggering);
        addIntrinsicKeyword(Command, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Blocker_Combat_Survived,
                event -> zone == Base.Zone.Play && !event.data.isEmpty() && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).hasType(CardType.Unit)
                        && controller.equals(((Card) event.data.get(0)).controller),
                event -> {
                    Card survivor = (Card) event.data.get(0);
                    if (com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this)) {
                        com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
                        game.draw(controller, 1);
                    }
                    if (zone == Base.Zone.Play && survivor.zone == Base.Zone.Play && hasCommandThree()) {
                        com.visitor.sets.MulticolorEffects.grantShield(game, controller, survivor.getId(), 1, true);
                    }
                }));
    }

    private boolean hasCommandThree() {
        return game.getAllFrom(controller, Base.Zone.Play, candidate -> candidate instanceof Card
                && ((Card) candidate).hasType(CardType.Unit)
                && !((Card) candidate).isDepleted()).size() >= 3;
    }
}
