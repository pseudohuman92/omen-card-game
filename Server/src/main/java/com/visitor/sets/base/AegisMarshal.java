package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.sets.MulticolorEffects;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/** Generated-only Transform destination. */
public final class AegisMarshal extends Unit {
    private final Set<String> grantedBlockShieldKeys = new HashSet<>();

    public AegisMarshal(Game game, UUID owner) {
        super(game, "Aegis Marshal", 2, new CounterMap<>(YELLOW, 1), "Retaliate: Whenever this unit survives combat as a blocker, Mobilize 2.\nWhenever another allied unit blocks, give it 1{S} until end of turn.", 3, 4, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Guardian);
        addIntrinsicKeyword(Keyword.Reach, false);
        addIntrinsicKeyword(Keyword.Retaliate, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Blocker_Combat_Survived,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> game.mobilize(controller, getId(), 2)));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,
                event -> true,
                event -> grantedBlockShieldKeys.clear()));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> true,
                event -> grantedBlockShieldKeys.clear()));
    }

    @Override public int getContinuousKeywordBonus(Card target, Keyword keyword) {
        if (zone == Base.Zone.Play && target != null && target != this
                && target.zone == Base.Zone.Play && controller.equals(target.controller)
                && target.hasType(CardType.Unit) && target.damagable != null
                && target.damagable.transformCombatSnapshot().blockedAttacker() != null) {
            String key = game.currentGlobalTurn() + ":" + target.getId() + ":" + target.getBattlefieldGeneration();
            if (grantedBlockShieldKeys.add(key)) {
                MulticolorEffects.grantShield(game, controller, target.getId(), 1, true);
            }
        }
        return 0;
    }

    @Override public void leavePlay() {
        grantedBlockShieldKeys.clear();
        super.leavePlay();
    }
}
