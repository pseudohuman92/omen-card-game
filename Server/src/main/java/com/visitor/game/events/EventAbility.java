package com.visitor.game.events;

import java.util.Objects;
import java.util.UUID;

/** Definition of a typed event ability, distinct from its active registration. */
public interface EventAbility {
    UUID id();
    UUID sourceCardId();
    SourcePolicy sourcePolicy();

    enum SourcePolicy { WHILE_IN_PLAY, WHILE_IN_SOURCE_ZONE, UNTIL_TURN_END }
    static void validate(EventAbility ability) {
        Objects.requireNonNull(ability, "ability");
        Objects.requireNonNull(ability.id(), "ability id");
        Objects.requireNonNull(ability.sourceCardId(), "source");
        Objects.requireNonNull(ability.sourcePolicy(), "source policy");
    }
}
