package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class DeathfedGrowth extends Asset {
  public DeathfedGrowth(Game game, UUID owner) {
    super(
        game,
        "Necrobiotic Reactor",
        5,
        cost(GREEN, 2, PURPLE, 2),
        "Whenever another allied unit dies, give target allied unit +1{A}/+1{H}.",
        owner);
    addObserver(
        TypedObserver.on(this, TypedFacts.CardDied.class, event -> zone == Base.Zone.Play && alliedDeath(this, event), event -> {
              Card unit = chooseAlly(game, this, false, "Choose an allied unit to grow.");
              if (unit != null) unit.addAttackAndHealth(1, 1, false);
            }));
  }
}
