package com.visitor.sets.base;

import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

public final class ForeclosureWrit extends Ritual {
    public ForeclosureWrit(Game game, UUID owner) {
        super(game, "Foreclosure Writ", 2, new CounterMap<>(PURPLE, 2),
                "Lien target enemy unit or Asset 2.\n" +
                "{P}{P}{P} - Lien it 3 instead.", owner);
        addIntrinsicPrintedKeyword(Keyword.Forecast, 1);
        playable.addTargetSingleCard(Base.Zone.Both_Play,
                target -> target instanceof com.visitor.card.Card
                        && Predicates.isEnemy(controller).test(target)
                        && (((com.visitor.card.Card) target).hasType(CardType.Unit)
                        || ((com.visitor.card.Card) target).hasType(CardType.Asset)),
                "Choose an enemy unit or Asset.",
                id -> {
                    int amount = game.getKnowledgeCount(controller, PURPLE) >= 3 ? 3 : 2;
                    game.lien(id, amount);
                }, false);
    }
}
