package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class KnowledgeBastion extends Asset {
  public KnowledgeBastion(Game game, UUID owner) {
    super(
        game,
        "Knowledge Bastion",
        4,
        cost(BLUE, 2, YELLOW, 2),
        "The first time each turn you gain knowledge, give target allied unit 2{S} until end of turn.",
        owner);
    oncePerTurn(
        game,
        this,
        triggering,
        Event.EventType.Knowledge_Gained,
        event -> controller.equals(event.data.get(0)),
        event -> {
          Card unit = chooseAlly(game, this, false, "Choose an allied unit to gain Shield 2.");
          if (unit != null) unit.addShield(2, true);
        });
  }
}
