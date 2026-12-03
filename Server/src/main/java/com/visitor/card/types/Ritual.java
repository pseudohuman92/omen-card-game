package com.visitor.card.types;

import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;

import java.util.UUID;


/**
 * Slow spell subtype: playable only in its controller's open main phase, then
 * moved to the discard pile after its resolution effects run.
 */
public abstract class Ritual extends Spell {

    public Ritual(Game game, String name, int cost, CounterMap<Knowledge> knowledge, String text, UUID owner) {
        super(game, name, cost, knowledge, text, owner);

        subtypes.add(CardSubtype.Ritual);
        playable.setSlow().setEphemeral();
    }
}
