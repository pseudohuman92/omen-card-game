package com.visitor.sets.set2;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class GenomeArchive extends Asset {
  public GenomeArchive(Game game, UUID owner) {
    super(
        game,
        "Genome Archive",
        4,
        cost(BLUE, 2, GREEN, 2),
        "The first time each turn you gain knowledge, give target allied unit +1{A}/+1{H}.",
        owner);
    oncePerTurn(game, this, TypedFacts.KnowledgeGained.class,
        event -> zone == Base.Zone.Play && controller.equals(event.playerId()),
        event -> {
          Card unit = chooseAlly(game, this, false, "Choose an allied unit to grow.");
          if (unit != null) unit.addAttackAndHealth(1, 1, false);
        });
  }
}
