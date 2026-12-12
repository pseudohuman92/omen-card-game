package com.visitor.sets.set2;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Tokens;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.events.TypedObserver;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import com.visitor.sets.base.CinderMilitant;
import java.util.UUID;

public class CrimsonWarmonger extends Unit {
    public CrimsonWarmonger(Game game, UUID owner) {
        super(game, "Crimson Warmonger", 6, KnowledgeCost.of(RED, 3, PURPLE, 2),
                "Whenever another allied unit dies, deal 1 damage to your opponent.\nWhen this unit dies, "
                        + "create 2 Cinder Militants.", 5, 5, owner, Blitz);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Warmonger);
        addObserver(TypedObserver.onDeath(this,
                e -> Predicates.isAllyUnit(controller).test(game.getCard(e.cardId())) && !e.cardId().equals(getId()),
                e -> game.dealDamage(getId(), game.getOpponentId(controller), 1)));
        TriggerDsl.onSelfDeath(this, () -> Tokens.create(game, controller, 2, CinderMilitant::new));
    }
}
