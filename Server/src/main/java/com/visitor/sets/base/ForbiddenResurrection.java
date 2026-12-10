package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Spell;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

public final class ForbiddenResurrection extends Spell {
    public ForbiddenResurrection(Game game, UUID owner) {
        super(game, "Forbidden Resurrection", 3, new CounterMap<>(PURPLE, 2),
                "Return target unit card with cost {5} or less from your discard pile to play.\n"
                        + "{P}{P}{P}{P} - Return a unit card with cost {7} or less instead.", owner);
        playable.setSlow().setEphemeral();
        addIntrinsicPrintedKeyword(Keyword.Debt, 3);
        playable.addTargetSingleUnit(Base.Zone.Discard_Pile,
                this::canReturnAtPlay, id -> {
                    Card target = game.getCard(id);
                    int maxCost = getPreResolutionKnowledgeCount(PURPLE) >= 4 ? 7 : 5;
                    if (target != null && target.zone == Base.Zone.Discard_Pile
                            && target.hasType(Card.CardType.Unit)
                            && target.getPrintedCost() <= maxCost) {
                        game.possessTo(controller, id, Base.Zone.Play);
                    }
                }, "Choose a unit card from your discard pile to return to play.", false);
    }

    private boolean canReturnAtPlay(Targetable target) {
        return target instanceof Card && ((Card) target).hasType(Card.CardType.Unit)
                && ((Card) target).getPrintedCost()
                        <= (game.getKnowledgeCount(controller, PURPLE) >= 4 ? 7 : 5);
    }
}
