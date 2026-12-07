package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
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
                "Whenever an Action you control kills an enemy unit, create an Explosive Shot in your hand.", owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Damage,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card
                        && event.data.get(2) instanceof Damage
                        && ((Damage) event.data.get(2)).amount > 0
                        && ((Card) event.data.get(0)).hasType(Card.CardType.Spell)
                        && controller.equals(((Card) event.data.get(0)).controller)
                        && event.data.get(1) instanceof UUID
                        && game.getCard((UUID) event.data.get(1)) instanceof Card
                        && game.getOpponentId(controller).equals(
                                game.getCard((UUID) event.data.get(1)).controller)
                        && game.getCard((UUID) event.data.get(1)).hasType(Card.CardType.Unit),
                event -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Action_Unit_Killed,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card
                        && event.data.get(1) instanceof Card
                        && ((Card) event.data.get(0)).hasType(Card.CardType.Spell)
                        && controller.equals(((Card) event.data.get(0)).controller)
                        && ((Card) event.data.get(1)).hasType(Card.CardType.Unit)
                        && game.getOpponentId(controller).equals(((Card) event.data.get(1)).controller),
                event -> game.putTo(controller, new ExplosiveShot(game, controller), Base.Zone.Hand)));
    }
}
