package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.helpers.CounterMap;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import com.visitor.game.parts.Game;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.parts.Base;

public final class PitbornBruiser extends Unit {
    public PitbornBruiser(Game game, UUID owner) {
        super(game, "Pitborn Bruiser", 2, new CounterMap<>(GREEN, 1), "Whenever this unit survives combat damage, give it +1{A}/+0{H}.", 2, 3, owner);
        subtypes.add(CardSubtype.Mutant);
        subtypes.add(CardSubtype.Brawler);
        triggering.addEventChecker(EventChecker.damageChecker(game, this,
                (source, target, damage) -> target.equals(getId()) && damage.combat && damage.amount > 0
                        && zone == Base.Zone.Play && getHealth() > 0,
                (source, target, damage) -> addAttackAndHealth(1, 0, false)));
    }
}
