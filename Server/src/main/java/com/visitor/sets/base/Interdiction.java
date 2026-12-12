package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import static com.visitor.game.IllegalGameActionException.require;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

public class Interdiction extends Cantrip {
    private int suppressedOnResolve;

    public Interdiction(Game game, UUID owner) {
        super(game, "Interdiction", 3,
                new CounterMap<>(YELLOW, 2),
                "Suppress target enemy unit.\n{Y}{Y}{Y}{Y} - Suppress up to two target enemy units instead.",
                owner);

        playable.addPlayAdditionalConditions(() -> game.getKnowledgeCount(controller, YELLOW) >= 4
                || !game.getAllFrom(controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(this)).isEmpty());
        playable.addPlay(withCost -> suppressedOnResolve = 0);
        playable.addTargetMultipleCards(
                Base.Zone.Both_Play,
                Predicates.isEnemyUnit(this),
                0,
                2,
                "Select enemy unit(s) to Suppress",
                id -> {
                    int cap = game.getKnowledgeCount(controller, YELLOW) >= 4 ? 2 : 1;
                    if (suppressedOnResolve >= cap) return;
                    Card unit = game.getCard(id);
                    if (unit != null && unit.zone == Base.Zone.Play && Predicates.isEnemyUnit(controller).test(unit)) {
                        MulticolorEffects.suppress(game, id);
                        suppressedOnResolve++;
                    }
                },
                false);
    }

    @Override
    public Types.CardP.Builder toCardMessage() {
        Types.CardP.Builder builder = super.toCardMessage();
        if (builder.hasPlayable() && builder.getPlayable().getPlayTargetsCount() > 0) {
            boolean fourYellow = game.getKnowledgeCount(controller, YELLOW) >= 4;
            Types.Targeting.Builder targetBuilder = builder.getPlayableBuilder().getPlayTargetsBuilder(0);
            targetBuilder.setMinTargets(fourYellow ? 0 : 1);
            targetBuilder.setMaxTargets(fourYellow ? 2 : 1);
        }
        return builder;
    }

    @Override
    public void validatePlayableTargets(Arraylist<Types.TargetSelection> targets) {
        super.validatePlayableTargets(targets);
        int count = targets.isEmpty() ? 0 : targets.get(0).getTargetsCount();
        if (game.getKnowledgeCount(controller, YELLOW) >= 4) {
            require(count >= 0 && count <= 2, "Select up to two enemy units to Suppress");
        } else {
            require(count == 1, "Select an enemy unit to Suppress");
        }
    }
}
