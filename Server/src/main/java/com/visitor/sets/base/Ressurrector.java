package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.properties.Damagable;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.sets.token.UnitToken;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import static com.visitor.helpers.Predicates.isUnit;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

public class Ressurrector extends Unit {
    private final Set<String> observedZeroHealthExitKeys = new HashSet<>();
    private boolean evaluatingHealthSnapshot;

    public Ressurrector(Game game, UUID owner) {
        super(game, "Mortuary Reanimator",
                5, new CounterMap<>(PURPLE, 3),
                "Whenever an allied non-Zombie unit dies, if it has more than 0{H}, create a Zombie.",
                1, 8,
                owner, Card.Keyword.Deadly);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Necromancer);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,
                event -> {
                    Card dead = (Card) event.data.get(0);
                    if (dead == null) return false;
                    String exitKey = dead.getId() + "#" + dead.getBattlefieldGeneration();
                    return (zone == Base.Zone.Play || dead == this)
                            && isUnit(dead)
                            && controller.equals(dead.controller)
                            && !dead.hasSubtype(CardSubtype.Zombie)
                            && !observedZeroHealthExitKeys.contains(exitKey);
                },
                event -> UnitToken.Zombie_2_2(game, controller).resolve()));
    }

    @Override
    public int getContinuousHealthBonusFor(Card target) {
        if (!evaluatingHealthSnapshot && zone == Base.Zone.Play && target != null
                && target.zone == Base.Zone.Play && target.damagable != null
                && controller.equals(target.controller)) {
            evaluatingHealthSnapshot = true;
            try {
                Damagable.TransformCombatSnapshot snap = target.damagable.transformCombatSnapshot();
                int otherBonuses = 0;
                for (Targetable src : game.getAllFrom(target.controller, Base.Zone.Play,
                        c -> c instanceof Card && c != this)) {
                    otherBonuses += ((Card) src).getContinuousHealthBonusFor(target);
                }
                if (snap.health() + snap.temporaryHealth() + otherBonuses <= 0) {
                    observedZeroHealthExitKeys.add(target.getId() + "#" + (target.getBattlefieldGeneration() + 1));
                }
            } finally {
                evaluatingHealthSnapshot = false;
            }
        }
        return 0;
    }

    @Override
    public void leavePlay() {
        observedZeroHealthExitKeys.clear();
        super.leavePlay();
    }
}
