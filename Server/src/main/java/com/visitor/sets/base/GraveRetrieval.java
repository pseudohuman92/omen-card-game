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

public final class GraveRetrieval extends Ritual {
    public GraveRetrieval(Game game, UUID owner) {
        super(game, "Grave Retrieval", 2, new CounterMap<>(PURPLE, 1), "Return target unit card from your discard pile to your hand. Lose 2{H}.\n" +
                "{P}{P}{P} - Return up to two unit cards instead.", owner);
        addIntrinsicPrintedKeyword(Forecast, 1);
        playable.addTargetSingleCard(Base.Zone.Discard_Pile,
                target -> Predicates.isAllyUnit(controller).test(target),
                "Choose a unit card from your discard pile.", id -> com.visitor.sets.MulticolorEffects.returnFromDiscardToHand(game, controller, game.getCard(id)), false);
        playable.addTargetMultipleCards(Base.Zone.Discard_Pile,
                target -> game.getKnowledgeCount(controller, PURPLE) >= 3
                        && Predicates.isAllyUnit(controller).test(target)
                        && Predicates.isUnit(target), 0, 1,
                "Choose another unit card, if you have three Purple knowledge.",
                id -> com.visitor.sets.MulticolorEffects.returnFromDiscardToHand(game, controller, game.getCard(id)), false);
        playable.addResolveEffect(() -> game.loseHealth(controller, 2));
    }

    @Override public void validatePlayableTargets(Arraylist<Types.TargetSelection> targets) {
        super.validatePlayableTargets(targets);
        require(!targets.isEmpty() && targets.get(0).getTargetsCount() == 1,
                "Choose a unit card to return");
        require(targets.size() == 1 || targets.get(1).getTargetsCount() == 0
                || (game.getKnowledgeCount(controller, PURPLE) >= 3
                && !targets.get(0).getTargets(0).equals(targets.get(1).getTargets(0))),
                "The second card must be different and requires three Purple knowledge");
    }
}
