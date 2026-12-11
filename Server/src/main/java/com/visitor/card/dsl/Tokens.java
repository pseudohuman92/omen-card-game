package com.visitor.card.dsl;

import com.visitor.card.Card;
import com.visitor.game.parts.Game;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * Uniform token creation helper wrapping {@code token.resolve()}.
 */
public final class Tokens {
    private Tokens() {}

    public static Card create(Game game, UUID controller, BiFunction<Game, UUID, Card> factory) {
        Objects.requireNonNull(game, "game");
        Objects.requireNonNull(controller, "controller");
        Objects.requireNonNull(factory, "factory");
        Card token = factory.apply(game, controller);
        token.resolve();
        return token;
    }

    public static void create(Game game, UUID controller, int count, BiFunction<Game, UUID, Card> factory) {
        for (int i = 0; i < count; i++) {
            if (game.isEnded()) return;
            create(game, controller, factory);
        }
    }
}
