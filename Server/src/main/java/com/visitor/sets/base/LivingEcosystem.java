package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.GREEN;

/** Allied deaths grant permanent growth; Green-five grants conditional Trample. */
public final class LivingEcosystem extends Asset {
    public LivingEcosystem(Game game, UUID owner) {
        super(game, "Living Ecosystem", 4, new CounterMap<>(GREEN, 3),
                "Whenever an allied unit dies, give target allied unit +1{A}/+1{H}.\n" +
                "{G}{G}{G}{G}{G} - Allied units with at least 6{A} have Trample.", owner);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card
                        && ((Card) event.data.get(0)).hasType(Card.CardType.Unit)
                        && controller.equals(((Card) event.data.get(0)).controller)
                        && !game.getAllFrom(controller, Base.Zone.Play,
                                target -> Predicates.isAllyUnit(controller).test(target)).isEmpty(),
                event -> {
                    UUID selected = game.selectFromZone(controller, Base.Zone.Play,
                            Predicates.isAllyUnit(controller), 1, 1,
                            "Choose an allied unit to gain +1/+1.").get(0);
                    Card target = game.getCard(selected);
                    if (target != null && target.zone == Base.Zone.Play
                            && controller.equals(target.controller)
                            && target.hasType(Card.CardType.Unit))
                        target.addAttackAndHealth(1, 1, false);
                }));
    }

    @Override public int getContinuousKeywordBonus(Card target, Card.Keyword keyword) {
        return keyword == Card.Keyword.Trample && zone == Base.Zone.Play
                && target.zone == Base.Zone.Play && target.hasType(Card.CardType.Unit)
                && controller.equals(target.controller)
                && game.getKnowledgeCount(controller, GREEN) >= 5
                && target.getAttack() >= 6 ? 1 : 0;
    }
}
