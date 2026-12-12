package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;
import java.util.UUID;

public class PredictiveResearchLab extends Asset {
    public PredictiveResearchLab(Game game, UUID owner) {
        super(game, "Predictive Research Lab", 2, KnowledgeCost.blue(2),
                "The first time each turn you gain {B}, gain {1} this turn.\n{1}, {Use}: Forecast 1.", owner);
        registerOncePerTurnReset(game, this);
        TriggerDsl.onWhenInPlay(
                this,
                TypedFacts.KnowledgeGained.class,
                e -> controller.equals(e.playerId())
                        && e.getGainedKnowledge(BLUE) > 0
                        && canClaimOncePerTurn(game, this),
                e -> {
                    claimOncePerTurn(game, this);
                    game.addEnergy(controller, 1, true);
                }).asLifecycle();
        Ability.slow(this, 1, "{1}, {Use}: Forecast 1.")
                .depleting()
                .effect(() -> game.forecast(controller, 1))
                .register();
    }
}
