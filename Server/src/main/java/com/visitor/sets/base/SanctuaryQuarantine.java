package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.YELLOW;

public final class SanctuaryQuarantine extends Cantrip {
    public SanctuaryQuarantine(Game game, UUID owner) {
        super(game, "Sanctuary Quarantine", 1, new CounterMap<>(YELLOW, 1),
                "Purge up to 3 target cards from your opponent's discard pile. Give target allied unit 1{S} until end of turn.\n" +
                "{Y}{Y}{Y} - Draw a card.", owner);
        playable.addTargetMultipleCards(Base.Zone.Opponent_Discard_Pile,
                t -> true,
                0,
                3,
                "Choose up to 3 cards from your opponent's discard pile to purge.",
                id -> {
                    Card target = game.getCard(id);
                    if (target != null && target.zone == Base.Zone.Discard_Pile) {
                        game.purge(id);
                    }
                }, false);
        playable.addTargetSingleUnit(Base.Zone.Play,
                Predicates.isAllyUnit(controller),
                id -> MulticolorEffects.grantShield(game, controller, id, 1, true),
                "Choose an allied unit.", false);
        playable.addResolveEffect(() -> {
            if (game.getKnowledgeCount(controller, YELLOW) >= 3) {
                game.draw(controller, 1);
            }
        });
    }
}
