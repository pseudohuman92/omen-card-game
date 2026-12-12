package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import java.util.UUID;

public final class ForwardCommand extends Asset {
  public ForwardCommand(Game game, UUID owner) {
    super(
        game,
        "Forward Command",
        4,
        KnowledgeCost.of(RED, 2, YELLOW, 2),
        "Whenever an allied unit attacks, give another attacking allied unit 2{S} until end of turn.",
        owner);
    TriggerDsl.onWhenInPlay(
        this,
        TypedFacts.AttackersDeclared.class,
        fact -> game.getAllCardsById(new Arraylist<>(fact.attackerIds())).stream()
            .anyMatch(c -> c.controller.equals(controller)),
        fact -> {
          for (Card attacker : game.getAllCardsById(new Arraylist<>(fact.attackerIds()))) {
            if (!attacker.controller.equals(controller)) continue;
            Card unit = chooseOtherAttacker(
                game, controller, attacker.getId(), fact.attackerIds(),
                "Choose another attacking allied unit to gain Shield 2.");
            if (unit != null) grantShield(game, controller, unit.getId(), 2, true);
          }
        });
  }
}
