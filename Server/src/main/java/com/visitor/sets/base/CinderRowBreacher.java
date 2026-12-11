package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.RED;

public final class CinderRowBreacher extends Unit {
    public CinderRowBreacher(Game game, UUID owner) {
        super(game, "Cinder Row Breacher", 3, new CounterMap<>(RED, 2),
                "When this unit enters play, deal 1 damage to target enemy unit. If that unit has Shield, remove 1{S} from it before dealing damage.",
                3, 3, 0, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Sapper);
        addIntrinsicPrintedKeyword(Keyword.Shrapnel, 2);
        addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class,
                event -> zone == Base.Zone.Play && event.cardId().equals(getId()),
                event -> {
                    if (game.getAllFrom(controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(controller)).isEmpty()) return;
                    UUID targetId = game.selectFromZone(controller, Base.Zone.Both_Play,
                            Predicates.isEnemyUnit(controller), 1, 1,
                            "Choose an enemy unit for Cinder Row Breacher.").get(0);
                    Card target = game.getCard(targetId);
                    if (target == null || target.zone != Base.Zone.Play) return;
                    if (target.getShields() > 0) {
                        target.removeShields(1);
                    }
                    game.dealDamage(getId(), targetId, 1);
                }));
    }
}
