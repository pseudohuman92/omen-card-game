package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class GenomeArchive extends Asset {
  public GenomeArchive(Game game, UUID owner) {
    super(
        game,
        "Genome Archive",
        5,
        cost(BLUE, 2, GREEN, 2),
        "Whenever you gain knowledge, give target allied unit +1{A}/+1{H}.",
        owner);
    triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
        event -> zone == Base.Zone.Play && controller.equals(event.data.get(0)),
        event -> {
          Card unit = chooseAlly(game, this, false, "Choose an allied unit to grow.");
          if (unit != null) unit.addAttackAndHealth(1, 1, false);
        }));
  }
}
