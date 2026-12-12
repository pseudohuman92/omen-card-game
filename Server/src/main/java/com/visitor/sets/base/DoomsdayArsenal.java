package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.Card;
import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import java.util.UUID;

/** Generated-only Transform destination. */
public final class DoomsdayArsenal extends Asset {
    public DoomsdayArsenal(Game game, UUID owner) {
        super(game, "Doomsday Arsenal", 2, KnowledgeCost.red(2),
                "At the start of your turn, create an Explosive Shot in your hand.\n"
                        + "Whenever an allied unit attacks, deal 1 damage to your opponent.\n"
                        + "{2}, {Use}: Deal 3 damage to any enemy.", owner);
        TriggerDsl.onMyTurnStart(this, () -> game.draw(controller, new ExplosiveShot(game, controller)));
        TriggerDsl.onWhenInPlay(
                this,
                TypedFacts.AttackersDeclared.class,
                fact -> game.getAllCardsById(new Arraylist<>(fact.attackerIds())).stream()
                        .anyMatch(card -> card.controller.equals(controller)),
                fact -> {
                    for (Card attacker : game.getAllCardsById(new Arraylist<>(fact.attackerIds()))) {
                        if (attacker.controller.equals(controller)) {
                            game.dealDamage(getId(), game.getOpponentId(controller), 1);
                        }
                    }
                });
        Ability.slow(this, 2, "{2}, {Use}: Deal 3 damage to any enemy.")
                .depleting()
                .target(Targets.enemyUnitOrPlayer("Choose an enemy unit or player."),
                        id -> game.dealDamage(getId(), id, 3))
                .register();
    }
}
