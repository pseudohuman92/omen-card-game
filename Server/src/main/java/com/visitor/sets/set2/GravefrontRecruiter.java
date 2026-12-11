package com.visitor.sets.set2;

import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Tokens;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Predicates;
import com.visitor.sets.token.UnitToken;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;

public class GravefrontRecruiter extends Unit {
    public GravefrontRecruiter(Game game, UUID owner) {
        super(game, "Gravefront Summoner", 2, KnowledgeCost.of(RED, 1, PURPLE, 2),
                "Whenever an allied unit with Blitz dies, create a Bat.", 2, 2, owner);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Occultist);
        TriggerDsl.onDeathInPlay(this,
                e -> Predicates.isAllyUnit(controller).test(game.getCard(e.cardId())) && e.hadCombatAbility(Blitz),
                e -> Tokens.create(game, controller, UnitToken::Bat_1_1));
    }
}
