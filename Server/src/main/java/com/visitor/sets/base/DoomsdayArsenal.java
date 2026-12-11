package com.visitor.sets.base;

import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.RED;

/** Generated-only Transform destination. */
public final class DoomsdayArsenal extends Asset {
    public DoomsdayArsenal(Game game, UUID owner) {
        super(game, "Doomsday Arsenal", 2, new CounterMap<>(RED, 2), "At the start of your turn, create an Explosive Shot in your hand.\nWhenever an allied unit attacks, deal 1 damage to your opponent.\n{2}, {Use}: Deal 3 damage to any enemy.", owner);
        addObserver(TypedObserver.onTurnStart(this, game, true, () -> game.draw(controller, new ExplosiveShot(game, controller))));
        addObserver(TypedObserver.onAttack(this, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); return zone == Base.Zone.Play && attackers.stream().anyMatch(card -> card.controller.equals(controller)); }, fact -> { com.visitor.helpers.Arraylist<Card> attackers = game.getAllCardsById(new com.visitor.helpers.Arraylist<>(fact.attackerIds())); for (Card attacker : attackers) {
                        if (attacker.controller.equals(controller)) {
                            game.dealDamage(getId(), game.getOpponentId(controller), 1);
                        }
                    } }));
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 2, "{2}, {Use}: Deal 3 damage to any enemy.")
                .addTargeting(Base.Zone.Both_Play_With_Players,
                        target -> Predicates.isEnemyDamagable(controller).test(target),
                        1, 1, "Choose an enemy unit or player.",
                        id -> game.dealDamage(getId(), id, 3), false)
                .setDepleting().setSlow());
    }
}
