package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Action damage and lethal-kill payoffs preserve the actual source and controller. */
public final class ChainReaction extends Asset {
    public ChainReaction(Game game, UUID owner) {
        super(game, "Chain Reaction", 4, new CounterMap<>(RED, 3),
                "Whenever an Action you control deals damage to an enemy unit, deal 1 damage to your opponent.\n" +
                "The first time each turn an Action you control kills an enemy unit, create an Explosive Shot in your hand.", owner);
        addObserver(TypedObserver.on(this, TypedFacts.DamageDealt.class, event -> zone == Base.Zone.Play && event.sourceCardId() != null && event.actualAmount() > 0
                        && game.getCard(event.sourceCardId()).hasType(Card.CardType.Spell)
                        && controller.equals(event.sourceControllerId())
                        && event.targetIsUnit() && game.getOpponentId(controller).equals(event.targetControllerId())
                        && event.targetIsUnit(), event -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
        com.visitor.sets.MulticolorEffects.oncePerTurn(game, this, TypedFacts.ActionUnitKilled.class,
                event -> zone == Base.Zone.Play
                        && game.getCard(event.sourceCardId()).hasType(Card.CardType.Spell)
                        && controller.equals(event.sourceControllerId())
                        && game.getCard(event.targetCardId()).hasType(Card.CardType.Unit)
                        && game.getOpponentId(controller).equals(event.targetControllerId()),
                event -> game.putTo(controller, new ExplosiveShot(game, controller), Base.Zone.Hand));
    }
}
