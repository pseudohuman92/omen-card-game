package com.visitor.sets.base;

import com.visitor.card.Card;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.types.Unit;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Generated-only concrete destination for HitTeam. */
public final class VeteranBreachCell extends Unit {
    public VeteranBreachCell(Game game, UUID owner) {
        super(game, "Veteran Breach Cell", 2, new CounterMap<>(RED, 1), "Whenever this unit attacks, deal 2 damage to your opponent.", 3, 3, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Operative);
        addIntrinsicKeyword(Keyword.FirstStrike, false);
        addObserver(TypedObserver.onAttack(this, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); return zone == com.visitor.game.parts.Base.Zone.Play
                        && attackers.stream().anyMatch(attacker -> attacker.getId().equals(getId())); }, fact -> game.dealDamage(getId(), game.getOpponentId(controller), 2)));
    }
}
