package com.visitor.sets.base;

import com.visitor.card.Card;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Evasive;
import static com.visitor.protocol.Types.Knowledge.BLUE;

public class ParallaxEntity extends Unit {
    public ParallaxEntity(Game game, UUID owner) {
        super(game, "Parallax Entity", 6, new CounterMap<>(BLUE, 4),
                "When this unit enters play, draw a card for every {B}{B} you have, up to 3 cards.",
                6, 6, owner, Evasive);
        subtypes.add(CardSubtype.Alien);
        subtypes.add(CardSubtype.Entity);
        playable.setResearch(3);
        playable.addAfterResolveEffect(() -> game.draw(controller,
                Math.min(3, game.getKnowledgeCount(controller, BLUE) / 2)));
    }
}
