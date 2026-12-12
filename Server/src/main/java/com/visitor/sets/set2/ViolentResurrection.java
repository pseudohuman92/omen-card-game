package com.visitor.sets.set2;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.card.Card.Keyword.Decay;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Targets;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public class ViolentResurrection extends Ritual {
    public ViolentResurrection(Game game, UUID owner) {
        super(game, "Violent Resurrection", 2, KnowledgeCost.of(RED, 1, PURPLE, 2),
                "Purge target unit card from your discard pile. Create a copy of that card. Give it Blitz and Decay.", owner);
        Targets.addEffect(
                this,
                Targets.inZone(Base.Zone.Discard_Pile, "Purge a unit from your discard pile.",
                        (src, t) -> Predicates.isUnit(t)),
                id -> {
                    Card source = game.getCard(id);
                    if (source == null || source.zone != Base.Zone.Discard_Pile) return;
                    Card copy = source.freshCopy(controller);
                    game.purge(id);
                    copy.addCombatAbility(Blitz, false);
                    copy.addCombatAbility(Decay, false);
                    copy.resolve();
                });
    }
}
