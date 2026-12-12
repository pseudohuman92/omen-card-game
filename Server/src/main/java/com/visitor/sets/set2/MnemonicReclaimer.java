package com.visitor.sets.set2;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class MnemonicReclaimer extends Unit {
  public MnemonicReclaimer(Game game, UUID owner) {
    super(
        game,
        "Mnemonic Reclaimer",
        3,
        KnowledgeCost.of(BLUE, 1, PURPLE, 1),
        "The first time each turn another allied unit dies, gain {B}.",
        2,
        4,
        0,
        owner);
    subtypes.add(Human);
    subtypes.add(Reclaimer);
    TriggerDsl.onOncePerTurnInPlay(
        game, this, TypedFacts.CardDied.class,
        event -> alliedDeath(this, event),
        event -> game.addKnowledge(controller, KnowledgeCost.blue(1)));
  }
}
