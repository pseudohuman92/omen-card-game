package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Generated-only concrete Transform destination. */
public final class KeeperoftheDead extends Unit {
    public KeeperoftheDead(Game game, UUID owner) {
        super(game, "Keeper of the Dead", 4, new CounterMap<>(PURPLE, 2), "The first time each turn another allied unit dies, Forecast 1. You may return a unit card with cost {3} or less from your discard pile to your hand.", 3, 5, 0, owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Necromancer);
        addIntrinsicKeyword(Keyword.Deadly, false);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.CardDied.class, fact -> true, fact -> { Card dead = game.getCard(fact.cardId()); if (dead == null) return; if (zone != Base.Zone.Play || !com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this)
                    || !dead.hasType(CardType.Unit)
                    || !dead.controller.equals(controller) || dead.getId().equals(getId())) return;
            com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
            game.forecast(controller, 1);
            java.util.function.Predicate<com.visitor.card.properties.Targetable> eligible = target ->
                    target instanceof Card && ((Card) target).hasType(CardType.Unit)
                            && ((Card) target).getPrintedCost() <= 3;
            if (game.getAllFrom(controller, Base.Zone.Discard_Pile, eligible).isEmpty()) return;
            UUID chosen = game.selectFromZone(controller, Base.Zone.Discard_Pile, eligible,
                    0, 1, "You may return a unit costing 3 or less to your hand.").getOrDefault(0, null);
            if (chosen != null) {
                Card returned = game.getCard(chosen);
                if (returned != null && returned.zone == Base.Zone.Discard_Pile) {
                    com.visitor.sets.MulticolorEffects.returnFromDiscardToHand(game, controller, returned);
                }
            } }));
    }
}
