package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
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
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
                e -> zone == Base.Zone.Play && controller.equals(e.data.get(0)) && e.getGainedKnowledge(BLUE) > 0
                        && lastOncePerTurnTriggerGlobalTurn != game.currentGlobalTurn(),
                e -> {
                    lastOncePerTurnTriggerGlobalTurn = game.currentGlobalTurn();
                    game.addEnergy(controller, 1, true);
                }));
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1,
                "{1}, {Use}: Forecast 1.", () -> game.forecast(controller, 1))
                .setDepleting().setSlow());
    }
}
