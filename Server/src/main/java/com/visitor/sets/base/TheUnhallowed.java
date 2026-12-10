package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Generated-only Transform destination. */
public final class TheUnhallowed extends Unit {
    public TheUnhallowed(Game game, UUID owner) {
        super(game, "The Unhallowed", 2, new CounterMap<>(PURPLE, 2), "Whenever you sacrifice an allied unit, your opponent loses 2{H} and you gain 2{H}.\n{Use}, Sacrifice another allied unit: Draw a card.", 5, 5, 0, owner);
        subtypes.add(CardSubtype.Demon);
        subtypes.add(CardSubtype.Entity);
        addIntrinsicKeyword(Keyword.Deadly, false);
        addIntrinsicKeyword(Keyword.Drain, false);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 0,
                "{Use}, Sacrifice another allied unit: Draw a card.")
                .addTargeting(Base.Zone.Both_Play,
                        target -> Predicates.isAllyUnit(controller).test(target)
                                && !target.getId().equals(getId()),
                        1, 1, "Choose another allied unit to sacrifice.",
                        id -> game.destroy(id), true)
                .addAbility("Draw a card.", () -> game.draw(controller, 1), false)
                .setDepleting().setSlow());
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Sacrifice,
                event -> zone == Base.Zone.Play
                        && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).hasType(CardType.Unit)
                        && ((Card) event.data.get(0)).controller.equals(controller)
                        && !((Card) event.data.get(0)).getId().equals(getId()),
                event -> {
                    game.loseHealth(game.getOpponentId(controller), 2);
                    game.gainHealth(controller, 2);
                }));
    }
}
