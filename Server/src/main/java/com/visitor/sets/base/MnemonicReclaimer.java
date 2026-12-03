package com.visitor.sets.base;

import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

public final class MnemonicReclaimer extends Unit {
  public MnemonicReclaimer(Game game, UUID owner) {
    super(
        game,
        "Mnemonic Reclaimer",
        3,
        cost(BLUE, 1, PURPLE, 2),
        "The first time each turn another allied unit dies, gain {B}.",
        2,
        3,
        0,
        owner);
    subtypes.add(Human);
    subtypes.add(Necromancer);
    oncePerTurn(
        game,
        this,
        triggering,
        Event.EventType.Death,
        event -> alliedDeath(this, (Card) event.data.get(0)),
        event -> {
          game.addKnowledge(controller, new CounterMap<>(BLUE, 1));
        });
  }
}
