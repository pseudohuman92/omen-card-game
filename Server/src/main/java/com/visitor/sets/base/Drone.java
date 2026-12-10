/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Evasive;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/**
 * @author pseudo
 */
public class Drone extends Unit {

    public Drone(Game game, UUID owner) {
        super(game, "Recon Drone",
                2, new CounterMap(YELLOW, 1),
                "{Y}{Y}{Y} - When this unit enters play, Suppress target enemy unit.",
                2, 1, 1,
                owner, Evasive);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Scout);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this
                        && game.getKnowledgeCount(controller, YELLOW) >= 3,
                event -> {
                    if (game.getAllFrom(controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(controller)).isEmpty()) return;
                    UUID chosen = game.selectFromZone(controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(controller),
                            1, 1, "Choose an enemy unit to Suppress.").get(0);
                    com.visitor.sets.MulticolorEffects.suppress(game, chosen);
                }));
    }
}
