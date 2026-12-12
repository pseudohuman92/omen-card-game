package com.visitor.sets.base;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

/** Generated-only concrete Transform destination. */
public final class SoulSculptor extends Unit {
    public SoulSculptor(Game game, UUID owner) {
        super(game, "Soul Sculptor", 2, KnowledgeCost.purple(1),
                "Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.\n"
                        + "Whenever you sacrifice an allied unit, Forecast 1.", 2, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Necromancer);

        addObserver(TypedObserver.on(
                this,
                TypedFacts.CardDied.class,
                fact -> zone == Base.Zone.Play
                        || (fact.cardId().equals(getId()) && Base.Zone.Play.name().equals(fact.before().zone())),
                fact -> {
                    Card dead = game.getCard(fact.cardId());
                    if (dead != null && dead.hasType(CardType.Unit)) {
                        game.loseHealth(game.getOpponentId(controller), 1);
                        game.gainHealth(controller, 1);
                    }
                }));
        TriggerDsl.onWhenInPlay(
                this,
                TypedFacts.CardSacrificed.class,
                event -> event.wasUnit() && event.before().controllerId().equals(controller),
                event -> game.forecast(controller, 1));
    }
}
