package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.PURPLE;

public final class LedgerAudit extends Ritual {
    public LedgerAudit(Game game, UUID owner) {
        super(game, "Ledger Audit", 2, new CounterMap<>(PURPLE, 2),
                "Look at your opponent's hand and choose a non-Tome card in it. Your opponent discards that card and you lose 2{H}.", owner);
        playable.addResolveEffect(() -> {
            UUID opponentId = game.getOpponentId(controller);
            Arraylist<Targetable> opponentHand = game.getAllFrom(opponentId, Base.Zone.Hand, t -> true);
            Arraylist<Card> handCards = new Arraylist<>();
            Arraylist<Targetable> nonTomes = new Arraylist<>();
            for (Targetable t : opponentHand) {
                if (t instanceof Card) {
                    Card c = (Card) t;
                    handCards.add(c);
                    if (!c.hasType(CardType.Tome)) {
                        nonTomes.add(c);
                    }
                }
            }
            if (!handCards.isEmpty()) {
                game.revealCardsTo(controller, handCards);
            }
            if (!nonTomes.isEmpty()) {
                Arraylist<UUID> pick = game.selectFromList(
                        controller,
                        opponentHand,
                        t -> t instanceof Card && !((Card) t).hasType(CardType.Tome),
                        1,
                        1,
                        "Choose a non-Tome card from your opponent's hand to discard.");
                if (!pick.isEmpty()) {
                    game.discard(opponentId, pick.get(0));
                }
            }
            game.loseHealth(controller, 2);
        });
    }
}
