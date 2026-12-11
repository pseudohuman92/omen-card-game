package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public final class ComplianceHold extends Cantrip {
    public ComplianceHold(Game game, UUID owner) {
        super(game, "Compliance Hold", 2, new CounterMap<>(BLUE, 1),
                "Look at your opponent's hand and choose a non-Tome card in it. That card costs {2} more to play until the end of your opponent's next turn.", owner);
        addIntrinsicPrintedKeyword(Keyword.Forecast, 1);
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
                        "Choose a non-Tome card from your opponent's hand to tax by {2}.");
                if (!pick.isEmpty()) {
                    Card chosen = game.getCard(pick.get(0));
                    if (chosen != null && chosen.zone == Base.Zone.Hand) {
                        int turnEnds = game.isControllerTurn(opponentId) ? 2 : 1;
                        chosen.applyCostTax(2, turnEnds);
                    }
                }
            }
        });
    }
}
