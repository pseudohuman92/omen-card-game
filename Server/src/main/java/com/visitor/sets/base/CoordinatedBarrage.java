package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public final class CoordinatedBarrage extends Cantrip {
  public CoordinatedBarrage(Game game, UUID owner) {
    super(
        game,
        "Coordinated Barrage",
        3,
        cost(RED, 2, YELLOW, 1),
        "Deal 3 damage to target enemy unit. Give target allied unit 1{S} until end of turn.",
        owner);
    playable.addTargetSingleUnit(
        Base.Zone.Both_Play,
        Predicates.isEnemyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          if (unit != null && unit.zone == Base.Zone.Play) game.dealDamage(getId(), id, 3);
        },
        "Choose an enemy unit.",
        false);
    playable.addTargetSingleUnit(
        Base.Zone.Play,
        Predicates.isAllyUnit(controller),
        id -> {
          Card unit = game.getCard(id);
          if (unit != null && unit.zone == Base.Zone.Play) unit.addShield(1, true);
        },
        "Choose an allied unit.",
        false);
  }
}
