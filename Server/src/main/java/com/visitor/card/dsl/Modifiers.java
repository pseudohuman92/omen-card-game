package com.visitor.card.dsl;

import com.visitor.card.Card;
import com.visitor.game.parts.Game;

import java.util.UUID;

/**
 * Explicit-duration stat, shield, and keyword modifiers replacing opaque
 * {@code boolean turnly} flags.
 */
public final class Modifiers {
    private Modifiers() {}

    public enum Duration {
        UNTIL_END_OF_TURN,
        PERMANENT;

        public boolean isTurnly() {
            return this == UNTIL_END_OF_TURN;
        }
    }

    public static void buff(Game game, UUID targetId, int attack, int health, Duration duration) {
        game.addAttackAndHealth(targetId, attack, health, duration.isTurnly());
    }

    public static void grantKeyword(Game game, UUID targetId, Card.Keyword keyword, Duration duration) {
        game.addCombatAbility(targetId, keyword, duration.isTurnly());
    }

    public static void addShield(Game game, UUID targetId, int amount, Duration duration) {
        game.addShield(targetId, amount, duration.isTurnly());
    }
}
