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
                    if (isLegalTargetAtResolution(target)) {
                        game.possessTo(controller, id, Base.Zone.Play);
                    }
                }, "Choose a unit card from your discard pile to return to play.", false);
    }

    private boolean isLegalTargetAtResolution(Card target) {
        int maxCost = game.getKnowledgeCount(controller, PURPLE) >= 4 ? 7 : 5;
        return target != null && target.zone == Base.Zone.Discard_Pile
                && target.hasType(Card.CardType.Unit)
                && controller.equals(target.controller)
                && target.getPrintedCost() <= maxCost;
    }

    private boolean hasLegalSelectedTarget() {
        for (UUID id : getAllTargets()) {
            if (isLegalTargetAtResolution(game.getCard(id))) return true;
        }
        return false;
    }

    @Override
    public int getKeywordValue(Keyword keyword) {
        if (keyword == Keyword.Debt && zone == Base.Zone.Stack && !hasLegalSelectedTarget()) {
            return 0;
        }
        return super.getKeywordValue(keyword);
    }

    private boolean canReturnAtPlay(Targetable target) {
        return target instanceof Card && ((Card) target).hasType(Card.CardType.Unit)
                && ((Card) target).getPrintedCost()
                        <= (game.getKnowledgeCount(controller, PURPLE) >= 4 ? 7 : 5);
    }
}
