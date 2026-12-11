package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Counts individual allied attackers and allied deaths only on its controller's turn. */
public final class TotalWar extends Asset {
    public TotalWar(Game game, UUID owner) {
        super(game, "Total Insurrection", 4, new CounterMap<>(RED, 3),
                "Whenever an allied unit attacks, give this Asset an assault counter.\n" +
                "Whenever an allied unit dies during your turn, deal 1 damage to your opponent.\n" +
                "At the end of your turn, if this Asset has at least 15 assault counters, you win the game.", owner);
        addObserver(TypedObserver.on(this, TypedFacts.AttackersDeclared.class, event -> zone == Base.Zone.Play && !event.attackerIds().isEmpty(), event -> {
                    for (UUID attackerId : event.attackerIds()) {
                        Card attacker = game.getCard(attackerId);
                        if (attacker != null && controller.equals(attacker.controller)
                                && attacker.hasType(Card.CardType.Unit))
                            addCounters("assault", 1);
                    }
                }));
        addObserver(TypedObserver.on(this, TypedFacts.CardDied.class, event -> zone == Base.Zone.Play && game.isControllerTurn(controller)
                        && event.wasUnit()
                        && controller.equals(event.before().controllerId()), event -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
        addObserver(TypedObserver.on(this, TypedFacts.TurnEnded.class, event -> zone == Base.Zone.Play && event.isPlayersTurn(controller)
                        && hasCounters("assault", 15), event -> claimBattlefieldVictory(() ->
                        zone == Base.Zone.Play && hasCounters("assault", 15))));
    }
}
