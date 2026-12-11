package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.sets.token.UnitToken;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

public class GravefrontRecruiter extends Unit {
    public GravefrontRecruiter(Game game, UUID owner) {
        super(game, "Gravefront Summoner", 2, new CounterMap<>(RED, 1).add(PURPLE, 2), "Whenever an allied unit with Blitz dies, create a Bat.", 2, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Recruiter);
        addObserver(TypedObserver.on(this, TypedFacts.CardDied.class, e -> Predicates.isAllyUnit(controller).test(game.getCard(e.cardId())) && e.hadCombatAbility(Blitz), e -> UnitToken.Bat_1_1(game, controller).resolve()));
    }
}
