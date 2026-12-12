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

public class StrikeCellSafehouse extends Asset {
    private int declaredTwoPlusAttackersTurn = Integer.MIN_VALUE;

    public StrikeCellSafehouse(Game game, UUID owner) {
        super(game, "Strike Cell Safehouse",
                3, new CounterMap<>(RED, 1),
                "At the end of your turn, if you declared an attack with at least two allied units this turn, create a Cinder Militant.",
                owner);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.AttackersDeclared.class, event -> zone == Base.Zone.Play && !event.attackerIds().isEmpty(), event -> {
                    @SuppressWarnings("unchecked")
                    Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(event.attackerIds()));
                    long alliedCount = attackers.stream()
                            .filter(c -> c != null && controller.equals(c.controller))
                            .count();
                    if (alliedCount >= 2) {
                        declaredTwoPlusAttackersTurn = game.currentGlobalTurn();
                    }
                }));
        addObserver(TypedObserver.lifecycle(this, TypedFacts.TurnEnded.class, event -> zone == Base.Zone.Play && event.isPlayersTurn(controller)
                        && hadTwoPlusAlliedAttackersThisTurn(), event -> new CinderMilitant(game, controller).resolve()));
    }

    private boolean hadTwoPlusAlliedAttackersThisTurn() {
        if (declaredTwoPlusAttackersTurn == game.currentGlobalTurn()) return true;
        return game.getAllFrom(controller, Base.Zone.Play,
                c -> c instanceof Card && ((Card) c).attackedThisTurn()).size() >= 2;
    }
}
