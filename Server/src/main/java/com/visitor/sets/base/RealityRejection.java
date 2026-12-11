package com.visitor.sets.base;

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

public final class RealityRejection extends Ritual {
    public RealityRejection(Game game, UUID owner) {
        super(game, "Reality Rejection", 5, new CounterMap<>(BLUE, 4),
                "Displace target enemy unit or Asset 3.\n6{B} - Displace it 5 and draw a card instead.", owner);
        playable.addTargetSingleCard(Base.Zone.Both_Play,
                target -> target instanceof Card
                        && Predicates.isEnemy(controller).test(target)
                        && (((Card) target).hasType(CardType.Unit) || ((Card) target).hasType(CardType.Asset)),
                "Choose an enemy unit or Asset.",
                id -> {
                    if (game.getKnowledgeCount(controller, BLUE) >= 6) {
                        game.displace(id, 5);
                        game.draw(controller, 1);
                    } else {
                        game.displace(id, 3);
                    }
                }, false);
    }
}
