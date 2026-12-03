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

public final class PredatoryInstinct extends Cantrip {
    private UUID ally;
    private UUID enemy;
    public PredatoryInstinct(Game game, UUID owner) {
        super(game, "Predatory Instinct", 2, new CounterMap<>(GREEN, 1), "Target allied unit and target enemy unit deal damage equal to their Attack to each other.\nIf your unit survives, heal 2 damage from it.", owner);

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
            game.exchangeSpellDamage(ally, enemy);
            if (yourUnit.zone == Base.Zone.Play) yourUnit.heal(2);
        });
    }
}
