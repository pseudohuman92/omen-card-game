package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.GREEN;

public final class StructuralReclamation extends Ritual {
    public StructuralReclamation(Game game, UUID owner) {
        super(game, "Structural Reclamation", 3, new CounterMap<>(GREEN, 2),
                "Destroy target enemy Asset. Heal 2{H} from target allied unit.\n" +
                "{G}{G}{G} - Also give that allied unit +1{A}/+1{H}.", owner);
        playable.addTargetSingleCard(Base.Zone.Both_Play,
                target -> target instanceof Card
                        && Predicates.isEnemy(controller).test(target)
                        && ((Card) target).hasType(CardType.Asset),
                "Choose an enemy Asset.",
                game::destroy, false);
        playable.addTargetSingleUnit(Base.Zone.Play,
                Predicates.isAllyUnit(controller),
                id -> {
                    Card ally = game.getCard(id);
                    if (ally == null || ally.zone != Base.Zone.Play) return;
                    game.heal(id, 2);
                    if (game.getKnowledgeCount(controller, GREEN) >= 3) {
                        ally.addAttackAndHealth(1, 1, false);
                    }
                }, "Choose an allied unit.", false);
    }
}
