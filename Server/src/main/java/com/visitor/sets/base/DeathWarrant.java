package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Fast enemy-unit removal; printed Debt is incurred only on successful resolution. */
public final class DeathWarrant extends Cantrip {
    public DeathWarrant(Game game, UUID owner) {
        super(game, "Death Warrant", 1, new CounterMap<>(PURPLE, 2),
                "Destroy target enemy unit.", owner);
        addIntrinsicPrintedKeyword(Keyword.Debt, 4);
        playable.addTargetSingleUnit(Base.Zone.Both_Play,
                Predicates.isEnemyUnit(controller), id -> {
                    Card target = game.getCard(id);
                    if (isLegalTargetAtResolution(target)) {
                        game.destroy(id);
                    }
                },
                "Choose an enemy unit to destroy.", false);
    }

    private boolean isLegalTargetAtResolution(Card target) {
        return target != null && target.zone == Base.Zone.Play
                && Predicates.isEnemyUnit(controller).test(target);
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
}
