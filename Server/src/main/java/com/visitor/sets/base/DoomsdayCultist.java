package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.Cultist;
import static com.visitor.card.Card.CardSubtype.Human;
import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

public final class DoomsdayCultist extends Unit {
    public DoomsdayCultist(Game game, UUID owner) {
        super(game, "Doomsday Cultist", 3, new CounterMap<>(PURPLE, 1).add(RED, 1),
                "When this unit dies, deal 3 damage to your opponent.\n"
                        + "{P}{P}{R}{R} - When this unit enters play, you may incur Debt {3}. "
                        + "If you do, give it +2{A}/+2{H}.",
                3, 2, owner, Blitz);
        subtypes.add(Human);
        subtypes.add(Cultist);
        triggering.addEventChecker(EventChecker.selfDeathChecker(game, this,
                () -> game.dealDamage(getId(), game.getOpponentId(controller), 3)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> ((Card) event.data.get(0)).getId().equals(getId())
                        && zone == com.visitor.game.parts.Base.Zone.Play
                        && game.getKnowledgeCount(controller, PURPLE) >= 2
                        && game.getKnowledgeCount(controller, RED) >= 2,
                event -> {
                    Arraylist<Targetable> choice = new Arraylist<>(this);
                    if (!game.selectFromList(controller, choice,
                            target -> target.getId().equals(getId()), 0, 1,
                            "Select Doomsday Cultist to incur Debt 3 and give it +2/+2, or continue without selecting it to decline.")
                            .isEmpty()) {
                        game.incurDebt(controller, 3);
                        if (zone == com.visitor.game.parts.Base.Zone.Play) addAttackAndHealth(2, 2, false);
                    }
                }));
    }
}
