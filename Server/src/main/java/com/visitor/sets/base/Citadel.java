package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Generated-only Transform destination. */
public final class Citadel extends Unit {
    public Citadel(Game game, UUID owner) {
        super(game, "Mobile Citadel", 5, new CounterMap<>(YELLOW, 3), "{1}, {Use}: Target allied unit gains 3{S}.\n{2}, {Use}: Suppress target enemy unit.", 2, 6, 6, owner);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Defender);
        addIntrinsicKeyword(Keyword.Defender, false);
        addIntrinsicKeyword(Keyword.Reach, false);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, "{1}, {Use}: Target allied unit gains 3{S}.")
                .addTargeting(Base.Zone.Both_Play, target -> Predicates.isAllyUnit(controller).test(target), 1, 1,
                        "Choose an allied unit.", id -> com.visitor.sets.MulticolorEffects.grantShield(game, controller, id, 3, false), false)
                .setDepleting().setSlow());
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 2, "{2}, {Use}: Suppress target enemy unit.")
                .addTargeting(Base.Zone.Both_Play, target -> Predicates.isEnemyUnit(controller).test(target), 1, 1,
                        "Choose an enemy unit to Suppress.", id -> com.visitor.sets.MulticolorEffects.suppress(game, id), false)
                .setDepleting().setSlow());
    }
}
