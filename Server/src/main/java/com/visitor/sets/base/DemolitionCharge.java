package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.RED;

public final class DemolitionCharge extends Cantrip {
    public DemolitionCharge(Game game, UUID owner) {
        super(game, "Demolition Charge", 2, new CounterMap<>(RED, 1),
                "Destroy target enemy Asset. Deal 1 damage to its controller.\n" +
                "{R}{R}{R} - Deal 2 damage instead.", owner);
        playable.addTargetSingleCard(Base.Zone.Both_Play,
                target -> target instanceof Card
                        && Predicates.isEnemy(controller).test(target)
                        && ((Card) target).hasType(CardType.Asset),
                "Choose an enemy Asset.",
                id -> {
                    Card target = game.getCard(id);
                    if (target == null || target.zone != Base.Zone.Play) return;
                    UUID victim = target.controller;
                    game.destroy(id);
                    int dmg = game.getKnowledgeCount(controller, RED) >= 3 ? 2 : 1;
                    game.dealDamage(getId(), victim, dmg);
                }, false);
    }
}
