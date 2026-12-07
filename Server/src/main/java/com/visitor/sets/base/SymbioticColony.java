package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Each surviving allied unit's damage can heal another allied unit. */
public final class SymbioticColony extends Asset {
    public SymbioticColony(Game game, UUID owner) {
        super(game, "Symbiotic Colony", 2, new CounterMap<>(GREEN, 2),
                "Whenever an allied unit survives damage, heal 1{H} from another target allied unit.", owner);
        triggering.addEventChecker(EventChecker.of(game, this, com.visitor.game.Event.EventType.Health_Damage_Survived,
                event -> {
                    if (zone != Base.Zone.Play || !(event.data.get(0) instanceof Card)
                            || !(event.data.get(1) instanceof Integer)
                            || (Integer) event.data.get(1) <= 0) return false;
                    Card damaged = (Card) event.data.get(0);
                    return damaged.zone == Base.Zone.Play
                            && damaged.hasType(Card.CardType.Unit)
                            && controller.equals(damaged.controller)
                            && damaged.getHealth() > 0
                            && !game.getAllFrom(controller, Base.Zone.Play,
                                c -> c instanceof Card && ((Card)c).hasType(Card.CardType.Unit)
                                    && controller.equals(((Card)c).controller)
                                    && !c.getId().equals(damaged.getId())).isEmpty();
                }, event -> {
                    Card damaged = (Card) event.data.get(0);
                    java.util.UUID selected = game.selectFromZone(controller, Base.Zone.Play,
                            c -> c instanceof Card && ((Card)c).hasType(Card.CardType.Unit)
                                    && controller.equals(((Card)c).controller)
                                    && !c.getId().equals(damaged.getId()),
                            1, 1, "Choose another allied unit to heal.").get(0);
                    Card other = game.getCard(selected);
                    if (other != null && other.zone == Base.Zone.Play
                            && controller.equals(other.controller)
                            && !other.getId().equals(damaged.getId()))
                        other.heal(1);
                }));
    }
}
