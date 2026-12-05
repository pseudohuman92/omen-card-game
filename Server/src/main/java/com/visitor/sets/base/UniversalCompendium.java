package com.visitor.sets.base;

import com.visitor.card.types.Tome;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.*;

/** Choose exactly one knowledge color, then privately Forecast 1. */
public final class UniversalCompendium extends Tome {
    public UniversalCompendium(Game game, UUID owner) {
        super(game, "Universal Compendium",
                "Study: Gain one of {B}, {G}, {P}, {R}, or {Y}. Forecast 1.", owner,
                (player, regular, knowledge) -> game.forecast(player.getId(), 1));
        this.knowledge = new CounterMap<>(BLUE, 1).add(GREEN, 1).add(PURPLE, 1)
                .add(RED, 1).add(YELLOW, 1);
    }
}
