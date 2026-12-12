package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class BallisticAnalysis extends Asset {
  public BallisticAnalysis(Game game, UUID owner) {
    super(
        game,
        "Ballistic Analysis",
        3,
        KnowledgeCost.of(BLUE, 1, RED, 2),
        "The first time each turn you gain {B}, deal 1 damage to any enemy.\n"
            + "{1}, {Use}: Forecast 1.",
        owner);
    TriggerDsl.onOncePerTurnInPlay(
        game,
        this,
        TypedFacts.KnowledgeGained.class,
        event -> controller.equals(event.playerId()) && event.getGainedKnowledge(BLUE) > 0,
        event -> {
          UUID opponentId = game.getOpponentId(controller);
          UUID target = game.selectDamageTargetsConditional(
                  controller,
                  Predicates.isEnemyUnit(this),
                  p -> p.getId().equals(opponentId),
                  1,
                  1,
                  "Choose an enemy for Ballistic Analysis.")
              .get(0);
          game.dealDamage(getId(), target, 1);
        });
    Ability.slow(this, 1, "{1}, {Use}: Forecast 1.")
        .depleting()
        .effect(() -> game.forecast(controller, 1))
        .register();
  }
}
