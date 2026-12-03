package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class ResearchLaboratory extends Asset {
    private boolean gainedEssenceThisTurn;

    public ResearchLaboratory(Game game, UUID owner) {
        super(game, "Research Laboratory", 2, new CounterMap<>(BLUE, 2),
                "The first time each turn you gain {B}, gain {1} this turn.\n{Use}: Put a research counter " +
                        "on a card in your hand.", owner);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,
                () -> gainedEssenceThisTurn = false));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Knowledge_Gained,
                e -> controller.equals(e.data.get(0)) && e.getGainedKnowledge(BLUE) > 0
                        && !gainedEssenceThisTurn,
                e -> {
                    gainedEssenceThisTurn = true;
                    game.addEnergy(controller, 1, true);
                }));
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 0,
                "{Use}: Put a research counter on a card in your hand.")
                .addTargeting(Base.Zone.Hand, target -> Predicates.controlledBy(controller).test(target)
                                && ((Card) target).getKeywordValue(Card.Keyword.Research) > 0, 1, 1,
                        "Choose a card in your hand.", id -> {
                            Card card = game.getCard(id);
                            if (card != null && card.zone == Base.Zone.Hand)
                                // Research stores work remaining; removing one advances it.
                                card.removeKeyword(Card.Keyword.Research, 1);
                        }, false)
                .setDepleting());
    }

    @Override public void leavePlay() {
        gainedEssenceThisTurn = false;
        super.leavePlay();
    }
}
