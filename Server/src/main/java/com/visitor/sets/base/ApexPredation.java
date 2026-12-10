package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.*;
import com.visitor.card.properties.Targetable;
import com.visitor.card.containers.*;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.*;
import com.visitor.protocol.Types;
import java.util.UUID;
import static com.visitor.card.Card.CardSubtype.*;
import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.*;
import static com.visitor.game.IllegalGameActionException.require;

public final class ApexPredation extends Ritual {
    private UUID ally;
    private final Arraylist<UUID> enemies = new Arraylist<>();
    public ApexPredation(Game game, UUID owner) {
        super(game, "Apex Predation", 6, new CounterMap<>(GREEN, 3), "Target allied unit deals damage equal to its Attack to up to two target enemy units.\nHeal all damage from the allied unit.", owner);

        playable.addPlay(withCost -> { ally = null; enemies.clear(); });
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isAllyUnit(controller),
                id -> ally = id, "Choose an allied unit.", false);
        playable.addTargetMultipleCards(Base.Zone.Both_Play, Predicates.isEnemyUnit(controller),
                0, 2, "Choose up to two enemy units.", enemies::add, false);
        playable.addResolveEffect(() -> {
            Card yourUnit = game.getCard(ally);
            if (yourUnit == null || yourUnit.zone != Base.Zone.Play) return;
            int damage = yourUnit.getAttack();
            for (UUID id : enemies) {
                Card enemyUnit = game.getCard(id);
                if (enemyUnit != null && enemyUnit.zone == Base.Zone.Play)
                    game.dealDamage(ally, id, new Damage(damage, true, false));
            }
            yourUnit.heal(yourUnit.damagable.getMaxHealth() - yourUnit.getHealth());
        });
    }
}
