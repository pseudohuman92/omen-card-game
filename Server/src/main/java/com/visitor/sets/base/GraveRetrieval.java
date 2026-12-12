package com.visitor.sets.base;

import static com.visitor.card.Card.Keyword.Forecast;
import static com.visitor.game.IllegalGameActionException.require;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

public final class GraveRetrieval extends Ritual {
    public GraveRetrieval(Game game, UUID owner) {
        super(game, "Grave Retrieval", 2, KnowledgeCost.purple(1),
                "Return target unit card from your discard pile to your hand. Lose 2{H}.\n"
                        + "{P}{P}{P} - Return up to two unit cards instead.", owner);
        addIntrinsicPrintedKeyword(Forecast, 1);
        Targets.addEffect(
                this,
                Targets.inZone(Base.Zone.Discard_Pile, "Choose a unit card from your discard pile.",
                        (src, target) -> Predicates.isAllyUnit(src.controller).test(target)),
                id -> MulticolorEffects.returnFromDiscardToHand(game, controller, game.getCard(id)));
        Targets.addEffect(
                this,
                Targets.inZone(Base.Zone.Discard_Pile,
                        "Choose another unit card, if you have three Purple knowledge.",
                        (src, target) -> game.getKnowledgeCount(src.controller, PURPLE) >= 3
                                && Predicates.isAllyUnit(src.controller).test(target)
                                && Predicates.isUnit(target)).upTo(1),
                id -> MulticolorEffects.returnFromDiscardToHand(game, controller, game.getCard(id)));
        playable.addResolveEffect(() -> game.loseHealth(controller, 2));
    }

    @Override
    public void validatePlayableTargets(Arraylist<Types.TargetSelection> targets) {
        super.validatePlayableTargets(targets);
        require(!targets.isEmpty() && targets.get(0).getTargetsCount() == 1,
                "Choose a unit card to return");
        require(targets.size() == 1 || targets.get(1).getTargetsCount() == 0
                        || (game.getKnowledgeCount(controller, PURPLE) >= 3
                        && !targets.get(0).getTargets(0).equals(targets.get(1).getTargets(0))),
                "The second card must be different and requires three Purple knowledge");
    }
}
