package com.visitor.sets.base;

import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

public final class ContainmentLockdown extends Cantrip {
    public ContainmentLockdown(Game game, UUID owner) {
        super(game, "Containment Lockdown", 2, new CounterMap<>(YELLOW, 1),
                "Lockdown target enemy Asset 2. Draw a card.\n" +
                "{Y}{Y}{Y} - Lockdown it 3 instead.", owner);
        playable.addTargetSingleCard(Base.Zone.Both_Play,
                target -> target instanceof com.visitor.card.Card
                        && Predicates.isEnemy(controller).test(target)
                        && ((com.visitor.card.Card) target).hasType(CardType.Asset),
                "Choose an enemy Asset.",
                id -> {
                    int turns = game.getKnowledgeCount(controller, YELLOW) >= 3 ? 3 : 2;
                    game.lockdown(id, turns);
                }, false);
        playable.addResolveEffect(() -> game.draw(controller, 1));
    }
}
