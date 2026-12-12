package com.visitor.game;

import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.Types;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

public class ForecastDecisionTest {
    @Test public void forecastIsAVisibleNumberedKeyword() throws Exception {
        try (com.visitor.game.parts.GameTestFixture fixture = new com.visitor.game.parts.GameTestFixture()) {
            com.visitor.card.Card card = fixture.hand(
                    new com.visitor.sets.base.CinderMilitant(fixture.game, fixture.player.getId()), fixture.player);
            card.addKeyword(com.visitor.card.Card.Keyword.Forecast, 2, false);
            assertEquals(2, card.getKeywordValue(com.visitor.card.Card.Keyword.Forecast));
            assertTrue(card.toCardMessage().getNumberedKeywordsList().stream().anyMatch(
                    keyword -> keyword.getName().equals("Forecast") && keyword.getValue() == 2));
        }
    }

    @Test public void privateForecastAcceptsOnlyCompleteDisjointOrderedPartition() {
        UUID owner = UUID.randomUUID(), opponent = UUID.randomUUID();
        String decisionId = UUID.randomUUID().toString();
        String a = UUID.randomUUID().toString(), b = UUID.randomUUID().toString(),
                c = UUID.randomUUID().toString(), outside = UUID.randomUUID().toString();
        ServerGameMessages.OrderCards request = ServerGameMessages.OrderCards.newBuilder()
                .setDecisionId(decisionId)
                .setForecast(true)
                .addCardsToOrder(Types.CardP.newBuilder().setId(a))
                .addCardsToOrder(Types.CardP.newBuilder().setId(b))
                .addCardsToOrder(Types.CardP.newBuilder().setId(c)).build();
        PendingDecision decision = new PendingDecision(owner,
                ServerGameMessages.ServerGameMessage.newBuilder().setOrderCards(request).build());
        assertFalse(decision.accept(owner, reply("", new String[]{c,a}, new String[]{b})));
        assertFalse(decision.accept(owner, reply(UUID.randomUUID().toString(), new String[]{c,a}, new String[]{b})));
        assertFalse(decision.accept(opponent, reply(decisionId, new String[]{c,a}, new String[]{b})));
        assertFalse(decision.accept(owner, reply(decisionId, new String[]{a,a}, new String[]{b})));
        assertFalse(decision.accept(owner, reply(decisionId, new String[]{a}, new String[]{b})));
        assertFalse(decision.accept(owner, reply(decisionId, new String[]{a,b}, new String[]{outside})));
        assertFalse(decision.accept(owner, reply(decisionId, new String[]{a,b}, new String[]{b})));
        assertFalse(decision.answer.isDone());
        assertTrue(decision.accept(owner, reply(decisionId, new String[]{c,a}, new String[]{b})));
        String[][] selected = (String[][]) decision.answer.join();
        assertArrayEquals(new String[]{c,a}, selected[0]);
        assertArrayEquals(new String[]{b}, selected[1]);
        assertFalse(decision.accept(owner, reply(decisionId, new String[]{a,b,c}, new String[]{})));
    }

    private static ClientGameMessages.ClientGameMessage reply(String decisionId, String[] top, String[] bottom) {
        ClientGameMessages.OrderCardsResponse.Builder partition =
                ClientGameMessages.OrderCardsResponse.newBuilder().setDecisionId(decisionId);
        for (String id : top) partition.addOrderedCards(id);
        for (String id : bottom) partition.addBottomCards(id);
        return ClientGameMessages.ClientGameMessage.newBuilder()
                .setOrderCardsResponse(partition).build();
    }
}
