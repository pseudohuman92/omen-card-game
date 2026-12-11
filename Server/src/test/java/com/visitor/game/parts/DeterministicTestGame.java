package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.game.Deck;
import com.visitor.helpers.Arraylist;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import static org.junit.Assert.assertTrue;

/**
 * Shared deterministic {@link Game} test subclass that auto-resolves interactive zone/list/forecast
 * prompts without blocking on client responses, replacing duplicated per-file ChoosingGame /
 * DeterministicGame inner subclasses.
 */
public class DeterministicTestGame extends Game {
    private boolean deterministicForecast = true;

    public DeterministicTestGame withDeterministicForecast(boolean enabled) {
        this.deterministicForecast = enabled;
        return this;
    }

    @Override
    public Arraylist<UUID> selectFromZone(
            UUID player,
            Base.Zone zone,
            Predicate<Targetable> valid,
            int min,
            int max,
            String message) {
        Arraylist<UUID> result = new Arraylist<>();
        for (Targetable candidate : getAllFrom(player, zone, valid)) {
            if (result.size() >= max) break;
            result.add(candidate.getId());
        }
        assertTrue("Insufficient valid targets for prompt: " + message, result.size() >= min);
        return result;
    }

    @Override
    public Arraylist<UUID> selectFromList(
            UUID player,
            Arraylist<Targetable> choices,
            Predicate<Targetable> valid,
            int min,
            int max,
            String message) {
        Arraylist<UUID> result = new Arraylist<>();
        for (Targetable candidate : choices) {
            if (result.size() >= max) break;
            if (valid.test(candidate)) {
                result.add(candidate.getId());
            }
        }
        assertTrue("Insufficient valid list choices for prompt: " + message, result.size() >= min);
        return result;
    }

    @Override
    public void forecast(UUID playerId, int count) {
        if (!deterministicForecast) {
            super.forecast(playerId, count);
            return;
        }
        if (count < 0) throw new IllegalArgumentException("Negative Forecast count");
        Deck deck = getPlayer(playerId).deck;
        Arraylist<Card> inspected = deck.getFromTop(count);
        if (inspected.isEmpty()) return;
        List<UUID> top = new ArrayList<>();
        for (Card card : inspected) top.add(card.getId());
        deck.reorderForecast(inspected.size(), top, Collections.emptyList());
        onForecastCompleted(playerId, inspected.size(), 0);
    }
}
