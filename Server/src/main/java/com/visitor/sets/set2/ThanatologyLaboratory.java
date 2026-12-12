package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ThanatologyLaboratory extends Asset {
  public ThanatologyLaboratory(Game game, UUID owner) {
    super(
        game,
        "Thanatology Laboratory",
        4,
        KnowledgeCost.of(BLUE, 2, PURPLE, 2),
        "The first time each turn another allied unit dies, draw a card.",
        owner);
    TriggerDsl.onOncePerTurnInPlay(
        game, this, TypedFacts.CardDied.class,
        event -> alliedDeath(this, event),
        event -> game.draw(controller, 1));
  }
}
