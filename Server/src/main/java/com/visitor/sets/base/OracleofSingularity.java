package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Generated-only Transform destination. */
public final class OracleofSingularity extends Unit {
    public OracleofSingularity(Game game, UUID owner) {
        super(game, "Oracle of Singularity", 2, new CounterMap<>(BLUE, 2), "At the start of your turn, Forecast 2.\nWhenever you gain {B}, give this unit +1{A}/+1{H} until end of turn.\nThe first time each turn you Forecast, draw a card.", 4, 5, 0, owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Oracle);
        addIntrinsicKeyword(Keyword.Evasive, false);
        addObserver(TypedObserver.onTurnStart(this, game, true, () -> game.forecast(controller, 2)));
        addObserver(TypedObserver.lifecycle(this, TypedFacts.KnowledgeGained.class, event -> zone == Base.Zone.Play && event.playerId().equals(controller) && event.getGainedKnowledge(BLUE) > 0, event -> addAttackAndHealth(1, 1, true)));
        addObserver(TypedObserver.lifecycle(this, TypedFacts.ForecastCompleted.class, event -> zone == Base.Zone.Play
                        && com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this)
                        && controller.equals(event.playerId())
                        && event.inspectedCount() > 0, event -> {
                    com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
                    game.draw(controller, 1);
                }));
    }
}
