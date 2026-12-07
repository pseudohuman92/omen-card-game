package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Each surviving allied unit's damage can heal another allied unit. */
public final class SymbioticColony extends Asset {
    public SymbioticColony(Game game, UUID owner) {
        super(game, "Symbiotic Colony", 2, new CounterMap<>(GREEN, 2),
                "Whenever an allied unit survives damage, heal 1{H} from another target allied unit.", owner);
        triggering.addEventChecker(EventChecker.damageChecker(game, this,
                (source, target, damage) -> {
                    Card unit = game.getCard(target);
                    return zone == Base.Zone.Play && damage.amount > 0
                            && unit != null && unit.zone == Base.Zone.Play
                            && unit.hasType(Card.CardType.Unit)
                            && controller.equals(unit.controller) && unit.getHealth() > 0
                            && !game.getAllFrom(controller, Base.Zone.Play,
                                c -> c instanceof Card && ((Card)c).hasType(Card.CardType.Unit)
                                    && !c.getId().equals(unit.getId())).isEmpty();
                }, (source, target, damage) -> {
                    Card damaged = game.getCard(target);
                    Card other = MulticolorEffects.chooseAlly(game, this, false,
                            "Choose another allied unit to heal.");
                    if (other != null && !other.getId().equals(damaged.getId()))
                        other.heal(1);
                }));
    }
}
