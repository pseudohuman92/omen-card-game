package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class SoulArchivist extends Unit {
    private boolean usedThisTurn;
    public SoulArchivist(Game game, UUID owner) {
        super(game, "Soul Archivist", 4, new CounterMap<>(PURPLE, 2), "The first time each turn another allied unit dies, you may return a unit card with cost {2} or less from your discard pile to your hand.", 2, 4, 0, owner);

        subtypes.add(Human);
        subtypes.add(Necromancer);
        addKeyword(Transform, false);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this,
                () -> usedThisTurn = false));
        triggering.addEventChecker(EventChecker.deathChecker(game, this, dead -> {
            if (zone != Base.Zone.Play || usedThisTurn || !dead.hasType(CardType.Unit)
                    || !dead.controller.equals(controller) || dead.getId().equals(getId())) return;
            usedThisTurn = true;
            if (game.getAllFrom(controller, Base.Zone.Discard_Pile,
                    target -> target instanceof Card && ((Card) target).hasType(CardType.Unit)
                            && ((Card) target).getPrintedCost() <= 2).isEmpty()) return;
            UUID chosen = game.selectFromZone(controller, Base.Zone.Discard_Pile,
                    target -> target instanceof Card && ((Card) target).hasType(CardType.Unit)
                            && ((Card) target).getPrintedCost() <= 2,
                    0, 1, "You may return a unit card costing 2 or less to your hand.")
                    .getOrDefault(0, null);
            if (chosen != null) {
                Card returned = game.getCard(chosen);
                if (returned != null && returned.zone == Base.Zone.Discard_Pile) {
                    returned.moveToZone(Base.Zone.Hand);
                    if (zone == Base.Zone.Play && !getTransformProgress().isTransformed()) {
                        getTransformProgress().creditEvent(1);
                        if (getTransformProgress().reached(3))
                            game.enqueuePendingTransform(new PendingTransform(this,
                                    "base.SoulArchivist", "base.KeeperoftheDead"));
                    }
                }
            }
        }));
    }

    @Override public void leavePlay() { usedThisTurn = false; super.leavePlay(); }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new KeeperoftheDead(game, controller);
    }

}
