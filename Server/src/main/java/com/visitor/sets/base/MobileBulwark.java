package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

/** Generated-only Transform destination. */
public final class MobileBulwark extends Unit {
    public MobileBulwark(Game game, UUID owner) {
        super(game, "Mobile Bulwark", 5, KnowledgeCost.yellow(3),
                "{1}, {Use}: Target allied unit gains 3{S}.\n"
                        + "{2}, {Use}: Suppress target enemy unit.", 2, 6, 6, owner);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Defender);
        addIntrinsicKeyword(Keyword.Defender, false);
        addIntrinsicKeyword(Keyword.Reach, false);
        Ability.slow(this, 1, "{1}, {Use}: Target allied unit gains 3{S}.")
                .depleting()
                .target(Targets.allyUnit("Choose an allied unit."),
                        id -> MulticolorEffects.grantShield(game, controller, id, 3, false))
                .register();
        Ability.slow(this, 2, "{2}, {Use}: Suppress target enemy unit.")
                .depleting()
                .target(Targets.enemyUnit("Choose an enemy unit to Suppress."),
                        id -> MulticolorEffects.suppress(game, id))
                .register();
    }
}
