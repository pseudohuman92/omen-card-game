package com.visitor.card.types;

import com.visitor.card.properties.Studiable;
import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.Knowledge;
import org.apache.commons.lang3.function.TriConsumer;

import java.util.UUID;

/**
 * A study-only card. Studying purges it from the hand, invokes its optional
 * extra study effect, then applies normal study bookkeeping and resource gain.
 */
public abstract class Tome extends Card {

    public Tome(Game game, String name, String text, UUID owner) {
        super(game, name, new CounterMap<>(), CardType.Tome, text, owner);

        studiable = new Studiable(game, this, (a,b,c) ->{}, true);
    }

    public Tome(Game game, String name, String text, UUID owner, TriConsumer<Player, Boolean, CounterMap<Knowledge>> additionalStudy) {
        this(game, name, text, owner);

        studiable.addStudyEffect(additionalStudy);
    }

    public Tome(Game game, String name, String text, UUID owner, CounterMap<Knowledge> studyKnowledgeType) {
        this(game, name, text, owner);

        studiable.addStudyEffect((a, b, c) -> game.addKnowledge(owner, studyKnowledgeType, true));
    }

    @Override
    public Types.CardP.Builder toCardMessage() {
        Types.CardP.Builder message = super.toCardMessage();
        if (message.hasPlayable()) message.setPlayable(message.getPlayable().toBuilder().setCost(""));
        return message;
    }
}
