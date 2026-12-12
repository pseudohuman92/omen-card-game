package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.dsl.VictoryHooks;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;

import java.util.UUID;

/** Counts individual allied attackers and allied deaths only on its controller's turn. */
public final class TotalInsurrection extends Asset {
    public TotalInsurrection(Game game, UUID owner) {
        super(game, "Total Insurrection", 4, KnowledgeCost.red(3),
                "Whenever an allied unit attacks, give this Asset an assault counter.\n" +
                "Whenever an allied unit dies during your turn, deal 1 damage to your opponent.\n" +
                "At the end of your turn, if this Asset has at least 15 assault counters, you win the game.", owner);
        TriggerDsl.onWhenInPlay(this, TypedFacts.AttackersDeclared.class,
                event -> !event.attackerIds().isEmpty(),
                event -> {
                    for (UUID attackerId : event.attackerIds()) {
                        Card attacker = game.getCard(attackerId);
                        if (attacker != null && controller.equals(attacker.controller)
                                && attacker.hasType(Card.CardType.Unit)) {
                            addCounters("assault", 1);
                        }
                    }
                });
        TriggerDsl.onDeathInPlay(this,
                event -> game.isControllerTurn(controller)
                        && event.wasUnit()
                        && controller.equals(event.before().controllerId()),
                event -> game.dealDamage(getId(), game.getOpponentId(controller), 1));
        VictoryHooks.atEndOfMyTurn(this, () -> hasCounters("assault", 15));
    }
}
