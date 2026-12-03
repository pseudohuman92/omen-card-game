package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class JuniorResearcher extends Unit {
    public JuniorResearcher(Game game, UUID owner) {
        super(game, "Junior Researcher", 1, new CounterMap<>(BLUE, 1), "When this unit enters play, gain {B}.", 1, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Researcher);
        playable.addAfterResolveEffect(() -> game.addKnowledge(controller, new CounterMap<>(BLUE, 1)));
    }
}
