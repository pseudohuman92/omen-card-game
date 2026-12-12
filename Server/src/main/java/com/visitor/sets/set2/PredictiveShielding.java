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

public final class PredictiveShielding extends Asset {
  public PredictiveShielding(Game game, UUID owner) {
    super(
        game,
        "Predictive Shielding",
        3,
        KnowledgeCost.of(BLUE, 1, YELLOW, 1),
        "When this Asset enters play, Forecast 1.\n"
            + "Whenever you gain knowledge, give target allied unit 1{S} until end of turn.",
        owner);
    TriggerDsl.onSelfEnterPlay(this, () -> game.forecast(controller, 1));
    TriggerDsl.onWhenInPlay(
        this, TypedFacts.KnowledgeGained.class,
        event -> controller.equals(event.playerId()),
        event -> {
          Card unit = chooseAlly(game, this, false, "Choose an allied unit to gain Shield 1.");
          if (unit != null) grantShield(game, controller, unit.getId(), 1, true);
        });
  }
}
