package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;

/** Generated-only concrete Transform destination. */
public final class NeuralAscendant extends Unit {
    public NeuralAscendant(Game game, UUID owner) {
        super(game, "Neural Ascendant", 3, new CounterMap<>(BLUE, 2), "The first time each turn you gain {B}, draw a card.\nWhenever you gain knowledge, give this unit +2{A}/+2{H} until end of turn.", 3, 5, owner);
        com.visitor.sets.MulticolorEffects.registerOncePerTurnReset(game, this);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Analyst);

        addObserver(TypedObserver.lifecycle(this, TypedFacts.KnowledgeGained.class, event -> zone == com.visitor.game.parts.Base.Zone.Play
                        && event.playerId().equals(controller)
                        && event.getGainedKnowledge(BLUE) > 0
                        && com.visitor.sets.MulticolorEffects.canClaimOncePerTurn(game, this), event -> {
                    com.visitor.sets.MulticolorEffects.claimOncePerTurn(game, this);
                    game.draw(controller, 1);
                }));
        addObserver(TypedObserver.lifecycle(this, TypedFacts.KnowledgeGained.class, event -> zone == com.visitor.game.parts.Base.Zone.Play && event.playerId().equals(controller), event -> addAttackAndHealth(2, 2, true)));
    }
}
