package com.visitor.card.dsl;

import com.visitor.card.Card;
import com.visitor.game.parts.Base;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;

/**
 * Declarative continuous aura registration replacing bespoke
 * {@code getContinuousAttackBonusFor}/{@code getContinuousHealthBonusFor}/
 * {@code getContinuousKeywordBonus} overrides.
 */
public final class Auras {
    private Auras() {}

    public interface ContinuousAura {
        default int attackBonusFor(Card source, Card target) { return 0; }
        default int healthBonusFor(Card source, Card target) { return 0; }
        default int keywordBonusFor(Card source, Card target, Card.Keyword keyword) { return 0; }
    }

    public static BiPredicate<Card, Card> otherAllyUnits() {
        return (src, target) -> target != src
                && src.controller.equals(target.controller)
                && target.hasType(Card.CardType.Unit);
    }

    public static BiPredicate<Card, Card> allyUnits() {
        return (src, target) -> src.controller.equals(target.controller)
                && target.hasType(Card.CardType.Unit);
    }

    public static BiPredicate<Card, Card> allyUnitsWithSubtype(Card.CardSubtype subtype) {
        return (src, target) -> src.controller.equals(target.controller)
                && target.hasType(Card.CardType.Unit)
                && target.subtypes.contains(subtype);
    }

    public static void continuousStatBonus(
            Card source,
            BooleanSupplier activeCondition,
            BiPredicate<Card, Card> targetFilter,
            int attackBonus,
            int healthBonus) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(activeCondition, "activeCondition");
        Objects.requireNonNull(targetFilter, "targetFilter");
        source.addContinuousAura(new ContinuousAura() {
            private boolean applies(Card src, Card target) {
                return src.zone == Base.Zone.Play
                        && target != null
                        && target.zone == Base.Zone.Play
                        && targetFilter.test(src, target)
                        && activeCondition.getAsBoolean();
            }

            @Override
            public int attackBonusFor(Card src, Card target) {
                return applies(src, target) ? attackBonus : 0;
            }

            @Override
            public int healthBonusFor(Card src, Card target) {
                return applies(src, target) ? healthBonus : 0;
            }
        });
    }

    public static void continuousStatBonus(
            Card source,
            BiPredicate<Card, Card> targetFilter,
            int attackBonus,
            int healthBonus) {
        continuousStatBonus(source, () -> true, targetFilter, attackBonus, healthBonus);
    }

    public static void continuousKeyword(
            Card source,
            BooleanSupplier activeCondition,
            BiPredicate<Card, Card> targetFilter,
            Card.Keyword keyword,
            int value) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(activeCondition, "activeCondition");
        Objects.requireNonNull(targetFilter, "targetFilter");
        Objects.requireNonNull(keyword, "keyword");
        source.addContinuousAura(new ContinuousAura() {
            @Override
            public int keywordBonusFor(Card src, Card target, Card.Keyword queried) {
                if (queried != keyword) return 0;
                if (src.zone == Base.Zone.Play
                        && target != null
                        && target.zone == Base.Zone.Play
                        && targetFilter.test(src, target)
                        && activeCondition.getAsBoolean()) {
                    return value;
                }
                return 0;
            }
        });
    }
}
