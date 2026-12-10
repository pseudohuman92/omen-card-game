package com.visitor.card.types;

import com.visitor.card.properties.Activatable;
import com.visitor.card.properties.Playable;
import com.visitor.card.properties.Studiable;
import com.visitor.card.properties.Triggering;
import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;

import java.util.UUID;

/**
 * Slow, persistent non-unit card. Assets can be studied, can expose activated
 * abilities, and register triggered effects while they remain in play.
 */
public abstract class Asset extends Card {

    public Asset(Game game, String name, int cost, CounterMap<Knowledge> knowledge, String text, UUID owner) {
        super(game, name, knowledge, CardType.Asset, text, owner);

        playable = new Playable(game, this, cost, this::markDeployingFromEntry).setSlow().setPersistent();
        studiable = new Studiable(game, this);
        activatable = new Activatable(game, this);
        triggering = new Triggering(game, this);
    }
}
