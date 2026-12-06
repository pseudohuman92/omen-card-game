package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Generated-only concrete destination for ExperimentalDrone. */
public final class PredictiveDrone extends Unit {
    public PredictiveDrone(Game game, UUID owner) {
        super(game, "Predictive Drone", 3, new CounterMap<>(BLUE, 1), "At the start of your turn, Forecast 1.", 2, 3, owner);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Researcher);
        addIntrinsicKeyword(Keyword.Evasive, false);
        addIntrinsicPrintedKeyword(Keyword.Forecast, 2);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true,
                () -> game.forecast(controller, 1)));
    }
}
