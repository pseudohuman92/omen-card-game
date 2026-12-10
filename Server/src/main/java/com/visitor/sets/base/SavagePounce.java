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

public final class SavagePounce extends Cantrip {
    private UUID ally;
    private UUID enemy;
    public SavagePounce(Game game, UUID owner) {
        super(game, "Savage Pounce", 3, new CounterMap<>(GREEN, 2),
                "Target allied unit deals damage equal to its Attack to target enemy unit.\n" +
                "{G}{G}{G} - If that damage kills the enemy unit, give the allied unit +1{A}/+1{H}.", owner);

        playable.addPlay(withCost -> { ally = null; enemy = null; });
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isAllyUnit(controller),
                id -> ally = id, "Choose an allied unit.", false);
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isEnemyUnit(controller),
                id -> enemy = id, "Choose an enemy unit.", false);
        playable.addResolveEffect(() -> {
            Card yourUnit = game.getCard(ally);
            Card theirUnit = game.getCard(enemy);
            if (yourUnit == null || theirUnit == null || yourUnit.zone != Base.Zone.Play
                    || theirUnit.zone != Base.Zone.Play) return;
            game.dealDamage(ally, enemy, new Damage(yourUnit.getAttack(), true, false));
            if (game.getKnowledgeCount(controller, GREEN) >= 3
                    && yourUnit.zone == Base.Zone.Play && theirUnit.zone == Base.Zone.Discard_Pile)
                yourUnit.addAttackAndHealth(1, 1, false);
        });
    }
}
