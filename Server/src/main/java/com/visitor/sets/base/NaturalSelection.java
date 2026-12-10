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

public final class NaturalSelection extends Ritual {
    private UUID ally;
    private UUID enemy;
    public NaturalSelection(Game game, UUID owner) {
        super(game, "Natural Selection", 4, new CounterMap<>(GREEN, 2),
                "Destroy target enemy unit with less Attack than target allied unit.\n" +
                "{G}{G}{G}{G} - If the enemy unit is destroyed this way, give the allied unit +1{A}/+1{H}.", owner);

        playable.addPlay(withCost -> { ally = null; enemy = null; });
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isAllyUnit(controller),
                id -> ally = id, "Choose an allied unit.", false);
        playable.addTargetSingleUnit(Base.Zone.Both_Play, Predicates.isEnemyUnit(controller),
                id -> enemy = id, "Choose a weaker enemy unit.", false);
        playable.addPlayAdditionalConditions(() -> game.getAllFrom(controller, Base.Zone.Play,
                Predicates.isAllyUnit(controller)).stream().anyMatch(candidate ->
                game.getAllFrom(controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(controller))
                        .stream().anyMatch(target -> ((Card) candidate).getAttack() > ((Card) target).getAttack())));
        playable.addResolveEffect(() -> {
            Card yourUnit = game.getCard(ally);
            Card theirUnit = game.getCard(enemy);
            if (yourUnit == null || yourUnit.zone != Base.Zone.Play) return;
            boolean destroyed = false;
            if (theirUnit != null && theirUnit.zone == Base.Zone.Play
                    && yourUnit.getAttack() > theirUnit.getAttack()) {
                game.destroy(enemy);
                destroyed = theirUnit.zone != Base.Zone.Play;
            }
            if (destroyed && game.getKnowledgeCount(controller, GREEN) >= 4
                    && yourUnit.zone == Base.Zone.Play) {
                yourUnit.addAttackAndHealth(1, 1, false);
            }
        });
    }

    @Override public void validatePlayableTargets(Arraylist<Types.TargetSelection> targets) {
        super.validatePlayableTargets(targets);
        require(targets.size() == 2 && targets.get(0).getTargetsCount() == 1
                && targets.get(1).getTargetsCount() == 1, "Choose one allied and one enemy unit");
        Card allyTarget = game.getCard(UUID.fromString(targets.get(0).getTargets(0)));
        Card enemyTarget = game.getCard(UUID.fromString(targets.get(1).getTargets(0)));
        require(allyTarget.getAttack() > enemyTarget.getAttack(), "Target enemy must have less Attack");
    }
}
