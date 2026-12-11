package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class CalculatedAssault extends Asset {
  public CalculatedAssault(Game game, UUID owner) {
    super(
        game,
        "Ballistic Analysis",
        3,
        cost(BLUE, 1, RED, 2),
        "The first time each turn you gain {B}, deal 1 damage to any enemy.\n"
            + "{1}, {Use}: Forecast 1.",
        owner);
    oncePerTurn(
        game,
        this,
        TypedFacts.KnowledgeGained.class,
        event -> zone == Base.Zone.Play
            && controller.equals(event.playerId())
            && event.getGainedKnowledge(BLUE) > 0,
        event -> {
          UUID opponentId = game.getOpponentId(controller);
          UUID target = game.selectDamageTargetsConditional(
                  controller,
                  Predicates.isEnemyUnit(controller),
                  p -> p.getId().equals(opponentId),
                  1,
                  1,
                  "Choose an enemy for Ballistic Analysis.")
              .get(0);
          game.dealDamage(getId(), target, 1);
        });
    activatable.addActivatedAbility(
        new ActivatedAbility(game, this, 1, "{1}, {Use}: Forecast 1.",
            () -> game.forecast(controller, 1))
            .setDepleting()
            .setSlow());
  }
}
