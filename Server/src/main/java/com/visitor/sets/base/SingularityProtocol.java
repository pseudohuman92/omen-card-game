package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Blue gain forecasts once per turn; discounted accepted Actions trigger enemy targeting. */
public final class SingularityProtocol extends Asset {
    public SingularityProtocol(Game game, UUID owner) {
        super(game, "Singularity Protocol", 5, new CounterMap<>(BLUE, 3),
                "The first time each turn you gain {B}, Forecast 2.\n" +
                "Whenever you play an Action with a printed cost greater than the essence paid to play it, deal 1 damage to target enemy unit.", owner);
        MulticolorEffects.oncePerTurn(game, this, triggering, Event.EventType.Knowledge_Gained,
                event -> zone == Base.Zone.Play && controller.equals(event.data.get(0))
                        && event.getGainedKnowledge(BLUE) > 0,
                event -> game.forecast(controller, 2));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Play_Card,
                event -> zone == Base.Zone.Play && event.data.get(0) instanceof Card
                        && ((Card)event.data.get(0)).controller.equals(controller)
                        && ((Card)event.data.get(0)).hasType(Card.CardType.Spell)
                        && event.data.size() > 1
                        && ((Card)event.data.get(0)).isPlayable()
                        && ((Card)event.data.get(0)).getPrintedCost() > event.getEssencePaid()
                        && !game.getAllFrom(game.getOpponentId(controller), Base.Zone.Play,
                                Predicates.isEnemyUnit(controller)).isEmpty(),
                event -> {
                    UUID target = game.selectFromZone(controller, Base.Zone.Both_Play,
                            Predicates.isEnemyUnit(controller), 1, 1,
                            "Choose an enemy unit for Singularity Protocol.").get(0);
                    Card unit = game.getCard(target);
                    if (unit != null && unit.zone == Base.Zone.Play
                            && Predicates.isEnemyUnit(controller).test(unit))
                        game.dealDamage(getId(), target, 1);
                }));
    }
}
