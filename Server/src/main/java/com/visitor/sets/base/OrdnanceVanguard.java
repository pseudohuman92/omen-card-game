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

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.RED;

public final class OrdnanceVanguard extends Unit {
    public OrdnanceVanguard(Game game, UUID owner) {
        super(game, "Ordnance Vanguard", 4, new CounterMap<>(RED, 2),
                "When this unit enters play, deal 2 damage to target enemy unit.",
                4, 3, 0, owner, Blitz);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Gunner);
        addIntrinsicPrintedKeyword(Keyword.Shrapnel, 2);
        addObserver(TypedObserver.on(this, TypedFacts.CardEnteredPlay.class,
                event -> zone == Base.Zone.Play && event.cardId().equals(getId()),
                event -> {
                    if (game.getAllFrom(controller, Base.Zone.Both_Play, Predicates.isEnemyUnit(controller)).isEmpty()) return;
                    UUID targetId = game.selectFromZone(controller, Base.Zone.Both_Play,
                            Predicates.isEnemyUnit(controller), 1, 1,
                            "Choose an enemy unit for Ordnance Vanguard.").get(0);
                    Card target = game.getCard(targetId);
                    if (target != null && target.zone == Base.Zone.Play) {
                        game.dealDamage(getId(), targetId, 2);
                    }
                }));
    }
}
