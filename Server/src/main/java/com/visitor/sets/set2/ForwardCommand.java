package com.visitor.sets.set2;

import com.visitor.game.events.TypedObserver;

import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public final class ForwardCommand extends Asset {
  public ForwardCommand(Game game, UUID owner) {
    super(
        game,
        "Forward Command",
        4,
        cost(RED, 2, YELLOW, 2),
        "Whenever an allied unit attacks, give another attacking allied unit 2{S} until end of turn.",
        owner);
    addObserver(
        TypedObserver.onAttack(this, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); return zone == Base.Zone.Play
                    && attackers.stream().anyMatch(c -> c.controller.equals(controller)); }, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); for (Card attacker : attackers) {
                if (!attacker.controller.equals(controller)) continue;
                Card unit =
                    chooseOtherAttacker(
                        game,
                        controller,
                        attacker.getId(),
                        fact.attackerIds(),
                        "Choose another attacking allied unit to gain Shield 2.");
                if (unit != null) com.visitor.sets.MulticolorEffects.grantShield(game, controller, unit.getId(), 2, true);
              } }));
  }
}
