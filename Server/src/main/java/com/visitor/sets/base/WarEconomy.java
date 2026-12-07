package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Rewards the first allied attack-damage event against the opposing player. */
public final class WarEconomy extends Asset {
    public WarEconomy(Game game, UUID owner) {
        super(game, "War Economy", 2, new CounterMap<>(RED, 2),
                "The first time each turn an allied unit deals attack damage to your opponent, gain {2} this turn.", owner);
        MulticolorEffects.oncePerTurn(game, this, triggering, Event.EventType.Damage,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card
                        && ((Card)event.data.get(0)).hasType(Card.CardType.Unit)
                        && controller.equals(((Card)event.data.get(0)).controller)
                        && game.getOpponentId(controller).equals(event.data.get(1))
                        && event.data.get(2) instanceof Damage
                        && ((Damage)event.data.get(2)).combat
                        && ((Damage)event.data.get(2)).amount > 0,
                event -> game.addEnergy(controller, 2, true));
    }
}
