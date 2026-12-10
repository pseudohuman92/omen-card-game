package com.visitor.card.types;

import com.visitor.card.properties.*;
import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;

import java.util.UUID;

/**
 * Base for units: slow, persistent cards that can be studied and participate
 * in combat. On resolution they enter play deploying; optional keyword values
 * and a turn-end Regenerate trigger are installed here for every unit.
 */
public abstract class Unit extends Card {

    public Unit(Game game, String name, int cost, CounterMap<Knowledge> knowledge, String text, int attack, int health, int shield, UUID owner, Card.Keyword... combatAbilities) {
        super(game, name, knowledge, CardType.Unit, text, owner);
        playable = new Playable(game, this, cost, () -> damagable.setDeploying()).setSlow().setPersistent();
        studiable = new Studiable(game, this);
        activatable = new Activatable(game, this);
        triggering = new Triggering(game, this);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> zone == Base.Zone.Play && event.playersTurnEnd(controller)
                        && getKeywordValue(Keyword.Regenerate) > 0,
                event -> game.heal(getId(), getKeywordValue(Keyword.Regenerate))));
        damagable = new Damagable(game, this, attack, health, shield);
        for (Card.Keyword combatAbility : combatAbilities) {
            addIntrinsicKeyword(combatAbility, false);
        }
    }

    public Unit(Game game, String name, int cost, CounterMap<Knowledge> knowledge, String text, int attack, int health, UUID owner, Card.Keyword... combatAbilities) {
        this(game, name, cost, knowledge, text, attack, health, 0, owner, combatAbilities);
    }

}
