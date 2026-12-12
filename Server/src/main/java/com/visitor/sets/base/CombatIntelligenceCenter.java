package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class CombatIntelligenceCenter extends Asset {
    public CombatIntelligenceCenter(Game game, UUID owner) {
        super(game, "Combat Intelligence Center", 4, new CounterMap<>(YELLOW, 3),
                "The first time each turn an allied unit survives combat as a blocker, draw a card.\n" +
                "Command 3: Whenever an allied unit survives combat as a blocker, give it 1{S} until end of turn.",
                owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this);
        addIntrinsicKeyword(Command, false);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.BlockerCombatSurvived.class, event -> zone == Base.Zone.Play && game.getCard(event.cardId()).hasType(CardType.Unit)
                        && controller.equals(event.controllerId()), event -> {
                    Card survivor = game.getCard(event.cardId());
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
