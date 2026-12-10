package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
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
public final class TheIronCitadel extends Asset {
    public TheIronCitadel(Game game, UUID owner) {
        super(game, "The Iron Citadel", 2, new CounterMap<>(YELLOW, 2), "At the start of your turn, gain 3{S} until end of turn. Mobilize 2.\nCommand 3: Other allied units gain +1{A}/+1{H}.\n{2}, {Use}: Suppress target enemy unit twice.", owner);
        addIntrinsicKeyword(Keyword.Command, false);
        triggering.addEventChecker(EventChecker.startOfTurnChecker(game, this, true, () -> {
            game.addShield(controller, 3, true);
            game.mobilize(controller, getId(), 2);
        }));
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 2, "{2}, {Use}: Suppress target enemy unit twice.")
                .addTargeting(Base.Zone.Both_Play,
                        target -> Predicates.isEnemyUnit(controller).test(target),
                        1, 1, "Choose an enemy unit to Suppress twice.",
                        id -> com.visitor.sets.MulticolorEffects.suppress(game, id, 2), false)
                .setDepleting().setSlow());
    }

    private boolean commands(Card target) {
        if (zone != Base.Zone.Play || target == this || target.zone != Base.Zone.Play
                || !controller.equals(target.controller) || !target.hasType(CardType.Unit)) return false;
        return game.getAllFrom(controller, Base.Zone.Play, candidate -> candidate instanceof Card
                && ((Card) candidate).hasType(CardType.Unit)
                && !((Card) candidate).isDepleted()).size() >= 3;
    }

    @Override public int getContinuousAttackBonusFor(Card target) { return commands(target) ? 1 : 0; }
    @Override public int getContinuousHealthBonusFor(Card target) { return commands(target) ? 1 : 0; }
}
