package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Modifiers;
import com.visitor.card.dsl.Queries;
import com.visitor.card.dsl.Tokens;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.events.TypedFacts;
import com.visitor.game.parts.Game;
import com.visitor.sets.token.UnitToken;

import java.util.UUID;

import static com.visitor.card.Card.CardSubtype.Collector;
import static com.visitor.card.Card.CardSubtype.Demon;

public final class InfernalAccountant extends Unit {
    public InfernalAccountant(Game game, UUID owner) {
        super(game, "Infernal Accountant", 3, KnowledgeCost.purple(2),
                "Whenever you incur Debt, create a Bat.\n"
                        + "Whenever you repay Debt, give each allied Bat +1{A}/+1{H}.",
                2, 3, owner);
        subtypes.add(Demon);
        subtypes.add(Collector);
        TriggerDsl.onWhenInPlay(this, TypedFacts.DebtIncurred.class,
                event -> controller.equals(event.playerId()),
                event -> Tokens.create(game, controller, UnitToken::Bat_1_1));
        TriggerDsl.onWhenInPlay(this, TypedFacts.DebtRepaid.class,
                event -> controller.equals(event.playerId()),
                event -> Queries.allyUnits(game, this).stream()
                        .filter(bat -> bat.hasSubtype(Card.CardSubtype.Bat))
                        .forEach(bat -> Modifiers.buff(game, bat.getId(), 1, 1, Modifiers.Duration.PERMANENT)));
    }
}
