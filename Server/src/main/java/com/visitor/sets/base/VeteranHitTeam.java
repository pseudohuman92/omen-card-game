package com.visitor.sets.base;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Generated-only concrete destination for HitTeam. */
public final class VeteranHitTeam extends Unit {
    public VeteranHitTeam(Game game, UUID owner) {
        super(game, "Veteran Hit Team", 2, new CounterMap<>(RED, 1), "Whenever this unit attacks, deal 2 damage to your opponent.", 3, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Operative);
        addIntrinsicKeyword(Keyword.FirstStrike, false);
        triggering.addEventChecker(EventChecker.attackChecker(game, this,
                attackers -> zone == com.visitor.game.parts.Base.Zone.Play
                        && attackers.stream().anyMatch(attacker -> attacker.getId().equals(getId())),
                attackers -> game.dealDamage(getId(), game.getOpponentId(controller), 2)));
    }
}
