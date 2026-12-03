package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import java.util.UUID;

public final class ForwardCommand extends Asset {
  public ForwardCommand(Game game, UUID owner) {
    super(
        game,
        "Forward Command",
        4,
        cost(RED, 2, YELLOW, 2),
        "The first time each turn an allied unit attacks, give another attacking allied unit 2{S} until " +
                "end of turn.",
        owner);
    oncePerTurn(
        game,
        this,
        triggering,
        Event.EventType.Attack,
        event -> ((Arraylist<Card>) event.data.get(0)).hasOne(c -> c.controller.equals(controller)),
        event -> {
          Arraylist<Card> attackers = (Arraylist<Card>) event.data.get(0);
          Card first =
              attackers.stream()
                  .filter(c -> c.controller.equals(controller))
                  .findFirst()
                  .orElse(null);
          if (first == null) return;
          Card unit =
              chooseOtherAttacker(
                  game,
                  controller,
                  first.getId(),
                  attackers,
                  "Choose another attacking allied unit to gain Shield 2.");
          if (unit != null) unit.addShield(2, true);
        });
  }
}
