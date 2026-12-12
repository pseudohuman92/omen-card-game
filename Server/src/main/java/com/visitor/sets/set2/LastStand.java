package com.visitor.sets.set2;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Game;
import java.util.UUID;

public class LastStand extends Cantrip {
    public LastStand(Game game, UUID owner) {
        super(game, "Last Stand", 3, KnowledgeCost.of(RED, 2, PURPLE, 1),
                "Each allied unit gains +2{A}/+0{H} and Blitz until end of turn.\n"
                        + "At the end of your turn, destroy each allied unit that attacked this turn.", owner);
        playable.addResolveEffect(() -> {
            for (Card unit : Queries.allyUnits(game, this)) {
                game.addAttackAndHealth(unit.getId(), 2, 0, true);
                game.addCombatAbility(unit.getId(), Blitz, true);
            }
            game.armLastStand(controller);
        });
    }
}
