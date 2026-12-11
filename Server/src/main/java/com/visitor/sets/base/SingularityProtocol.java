package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Blue gain forecasts once per turn; discounted accepted card plays weaken an enemy unit and draw once per turn. */
public final class SingularityProtocol extends Asset {
    public SingularityProtocol(Game game, UUID owner) {
        super(game, "Singularity Protocol", 5, new CounterMap<>(BLUE, 3),
                "The first time each turn you gain {B}, Forecast 2.\n" +
                "The first time each turn you play a card for less than its printed cost, give target enemy unit -2{A}/-0{H} until end of turn and draw a card.", owner);
        MulticolorEffects.oncePerTurn(game, this, TypedFacts.KnowledgeGained.class,
                event -> zone == Base.Zone.Play && controller.equals(event.playerId())
                        && event.getGainedKnowledge(BLUE) > 0,
                event -> game.forecast(controller, 2));
        MulticolorEffects.oncePerTurn(game, this, TypedFacts.CardPlayed.class,
                event -> {
                    Card played = game.getCard(event.cardId());
                    return zone == Base.Zone.Play && event.controllerId().equals(controller)
                            && played != null && played.isPlayable()
                            && played.getPrintedCost() > event.essencePaid();
                },
                event -> {
                    if (!game.getAllFrom(game.getOpponentId(controller), Base.Zone.Play,
                            Predicates.isEnemyUnit(controller)).isEmpty()) {
                        UUID target = game.selectFromZone(controller, Base.Zone.Both_Play,
                                Predicates.isEnemyUnit(controller), 1, 1,
                                "Choose an enemy unit for Singularity Protocol.").get(0);
                        Card unit = game.getCard(target);
                        if (unit != null && unit.zone == Base.Zone.Play
                                && Predicates.isEnemyUnit(controller).test(unit)) {
                            unit.damagable.reduceAttackUntilEndOfTurn(2);
                        }
                    }
                    game.draw(controller, 1);
                });
    }
}
