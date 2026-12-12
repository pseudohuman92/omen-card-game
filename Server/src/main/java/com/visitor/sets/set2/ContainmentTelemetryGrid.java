package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ContainmentTelemetryGrid extends Asset {
  public ContainmentTelemetryGrid(Game game, UUID owner) {
    super(
        game,
        "Containment Telemetry Grid",
        4,
        KnowledgeCost.of(BLUE, 2, YELLOW, 2),
        "Whenever you Forecast, give target allied unit 2{S} until end of turn.",
        owner);
    TriggerDsl.onWhenInPlay(
        this, TypedFacts.ForecastCompleted.class,
        event -> controller.equals(event.playerId()) && event.inspectedCount() > 0,
        event -> {
          Card unit = chooseAlly(game, this, false, "Choose an allied unit to gain Shield 2.");
          if (unit != null) grantShield(game, controller, unit.getId(), 2, true);
        });
  }
}
