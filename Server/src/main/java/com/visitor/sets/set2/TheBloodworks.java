package com.visitor.sets.set2;

import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;
import static com.visitor.sets.MulticolorEffects.*;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Tokens;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import java.util.UUID;

public class TheBloodworks extends Asset {
    public TheBloodworks(Game game, UUID owner) {
        super(game, "The Bloodworks", 3, KnowledgeCost.of(RED, 1, PURPLE, 2),
                "The first time each turn an allied unit dies, create a Bloodrunner.\nWhenever you "
                        + "sacrifice an allied unit, deal 1 damage to your opponent.", owner);
        registerOncePerTurnReset(game, this);
        TriggerDsl.onDeathInPlay(
                this,
                e -> canClaimOncePerTurn(game, this)
                        && Predicates.isAllyUnit(controller).test(game.getCard(e.cardId())),
                e -> {
                    claimOncePerTurn(game, this);
                    Tokens.create(game, controller, Bloodrunner::new);
                }).asLifecycle();
        TriggerDsl.onWhenInPlay(
                this, TypedFacts.CardSacrificed.class,
                e -> Predicates.isAllyUnit(controller).test(game.getCard(e.cardId())),
                e -> game.dealDamage(getId(), game.getOpponentId(controller), 1));
    }
}
