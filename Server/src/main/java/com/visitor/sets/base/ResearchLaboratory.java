package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class ResearchLaboratory extends Asset {
    public ResearchLaboratory(Game game, UUID owner) {
        super(game, "Predictive Research Lab", 2, new CounterMap<>(BLUE, 2),
                "The first time each turn you gain {B}, gain {1} this turn.\n{1}, {Use}: Forecast 1.", owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.KnowledgeGained.class, e -> zone == Base.Zone.Play && controller.equals(e.playerId()) && e.getGainedKnowledge(BLUE) > 0
                        && com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this), e -> {
                    com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
                    game.addEnergy(controller, 1, true);
                }));
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1,
                "{1}, {Use}: Forecast 1.", () -> game.forecast(controller, 1))
                .setDepleting().setSlow());
    }
}
