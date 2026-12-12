package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.dsl.Targets;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

/** Generated-only concrete Transform destination. */
public final class BarrierEngineer extends Unit {
    public BarrierEngineer(Game game, UUID owner) {
        super(game, "Barrier Engineer", 3, KnowledgeCost.yellow(2),
                "When this unit enters play, give another allied unit 1{S}.\n"
                        + "{1}, {Use}: Give another allied unit 1{S}.", 3, 4, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Engineer);
        TriggerDsl.onSelfEnterPlay(this, () -> {
            if (zone != Base.Zone.Play || Queries.otherAllyUnits(game, this).isEmpty()) return;
            UUID chosen = game.selectFromZone(controller, Base.Zone.Play,
                    target -> Predicates.isAllyUnit(controller).test(target)
                            && !target.getId().equals(getId()),
                    1, 1, "Choose another allied unit to gain Shield 1.").get(0);
            MulticolorEffects.grantShield(game, controller, chosen, 1, false);
        });
        Ability.slow(this, 1, "{1}, {Use}: Give another allied unit 1{S}.")
                .depleting()
                .target(Targets.otherAllyUnit("Choose another allied unit."),
                        id -> MulticolorEffects.grantShield(game, controller, id, 1, false))
                .register();
    }
}
