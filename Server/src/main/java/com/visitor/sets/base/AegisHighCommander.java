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
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Generated-only Transform destination. */
public final class AegisHighCommander extends Unit {
    public AegisHighCommander(Game game, UUID owner) {
        super(game, "Aegis High Commander", 5, new CounterMap<>(YELLOW, 3), "Command 2: Other allied units gain +1{A}/+1{H}.\nCommand 3: Other allied units gain +1{A}/+1{H}.", 4, 6, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Commander);
        addIntrinsicKeyword(Keyword.Command, false);
    }

    private int activeCommandAuras(Card target) {
        if (zone != Base.Zone.Play || target == this || target.zone != Base.Zone.Play
                || !controller.equals(target.controller) || !target.hasType(Card.CardType.Unit)) return 0;
        long ready = game.getAllFrom(controller, Base.Zone.Play,
                candidate -> candidate instanceof Card && candidate != this
                        && ((Card) candidate).hasType(Card.CardType.Unit)
                        && !((Card) candidate).isDepleted()).size();
        return (ready >= 2 ? 1 : 0) + (ready >= 3 ? 1 : 0);
    }

    @Override public int getContinuousAttackBonusFor(Card target) { return activeCommandAuras(target); }
    @Override public int getContinuousHealthBonusFor(Card target) { return activeCommandAuras(target); }
}

