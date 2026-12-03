package com.visitor.card.types;

import com.visitor.card.properties.Playable;
import com.visitor.card.properties.Studiable;
import com.visitor.card.Card;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;

import java.util.UUID;


/**
 * Base for spells. A plain spell is playable and studiable; subclasses choose
 * its timing, while Playable defaults to the discard pile after resolution.
 */
public abstract class Spell extends Card {

    public Spell(Game game, String name, int cost, CounterMap<Knowledge> knowledge, String text, UUID owner) {
        super(game, name, knowledge, CardType.Spell, text, owner);

        playable = new Playable(game, this, cost);
        studiable = new Studiable(game, this);
    }
}
