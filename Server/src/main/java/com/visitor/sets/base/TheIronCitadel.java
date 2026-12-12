package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.Auras;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.dsl.Targets;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

/** Generated-only Transform destination. */
public final class TheIronCitadel extends Asset {
    public TheIronCitadel(Game game, UUID owner) {
        super(game, "The Iron Citadel", 2, KnowledgeCost.yellow(2),
                "At the start of your turn, gain 3{S} until end of turn. Mobilize 2.\n"
                        + "Command 3: Other allied units gain +1{A}/+1{H}.\n"
                        + "{2}, {Use}: Suppress target enemy unit twice.", owner);
        addIntrinsicKeyword(Keyword.Command, false);
        TriggerDsl.onMyTurnStart(this, () -> {
            game.addShield(controller, 3, true);
            game.mobilize(controller, getId(), 2);
        }).asLifecycle();
        Auras.continuousStatBonus(
                this,
                () -> Queries.readyAllyUnits(game, this) >= 3,
                Auras.otherAllyUnits(),
                1, 1);
        Ability.slow(this, 2, "{2}, {Use}: Suppress target enemy unit twice.")
                .depleting()
                .target(Targets.enemyUnit("Choose an enemy unit to Suppress twice."),
                        id -> MulticolorEffects.suppress(game, id, 2))
                .register();
    }
}
