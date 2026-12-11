package com.visitor.card.dsl;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.game.parts.Base;
import com.visitor.helpers.Predicates;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Dynamic, controller-aware targeting specifications. Unlike constructor-time
 * {@code Predicates.isAllyUnit(controller)} captures, every {@link TargetSpec}
 * evaluates {@code source.controller} dynamically at legality-check and
 * resolution time and separates cost targeting from effect targeting explicitly.
 */
public final class Targets {
    private Targets() {}

    public static final class TargetSpec {
        public final Base.Zone zone;
        public final int min;
        public final int max;
        public final String prompt;
        private final BiPredicate<Card, Targetable> filter;

        TargetSpec(Base.Zone zone, int min, int max, String prompt, BiPredicate<Card, Targetable> filter) {
            this.zone = Objects.requireNonNull(zone, "zone");
            this.min = min;
            this.max = max;
            this.prompt = prompt != null ? prompt : "";
            this.filter = Objects.requireNonNull(filter, "filter");
        }

        public boolean test(Card source, Targetable candidate) {
            return source != null && candidate != null && filter.test(source, candidate);
        }

        public TargetSpec count(int min, int max) {
            return new TargetSpec(zone, min, max, prompt, filter);
        }

        public TargetSpec upTo(int max) {
            return new TargetSpec(zone, 0, max, prompt, filter);
        }

        public TargetSpec where(Predicate<Card> extra) {
            Objects.requireNonNull(extra, "extra");
            return new TargetSpec(zone, min, max, prompt,
                    (src, target) -> filter.test(src, target)
                            && target instanceof Card
                            && extra.test((Card) target));
        }

        public TargetSpec whereTarget(BiPredicate<Card, Targetable> extra) {
            Objects.requireNonNull(extra, "extra");
            return new TargetSpec(zone, min, max, prompt,
                    (src, target) -> filter.test(src, target) && extra.test(src, target));
        }

        public void registerAsCost(Card card, Consumer<UUID> action) {
            boolean withPlayers = zone == Base.Zone.Both_Play_With_Players
                    || zone == Base.Zone.Play_With_Player
                    || zone == Base.Zone.Players;
            card.getPlayable().addTargetMultipleCardsOrPlayers(
                    zone, target -> test(card, target), min, max, prompt, action, withPlayers, true);
        }

        public void registerAsEffect(Card card, Consumer<UUID> action) {
            boolean withPlayers = zone == Base.Zone.Both_Play_With_Players
                    || zone == Base.Zone.Play_With_Player
                    || zone == Base.Zone.Players;
            card.getPlayable().addTargetMultipleCardsOrPlayers(
                    zone, target -> test(card, target), min, max, prompt, action, withPlayers, false);
        }
    }

    public static TargetSpec allyUnit(String prompt) {
        return new TargetSpec(Base.Zone.Play, 1, 1, prompt,
                (src, t) -> Predicates.isAllyUnit(src.controller).test(t));
    }

    public static TargetSpec otherAllyUnit(String prompt) {
        return new TargetSpec(Base.Zone.Play, 1, 1, prompt,
                (src, t) -> t != src && Predicates.isAllyUnit(src.controller).test(t));
    }

    public static TargetSpec enemyUnit(String prompt) {
        return new TargetSpec(Base.Zone.Both_Play, 1, 1, prompt,
                (src, t) -> Predicates.isEnemyUnit(src.controller).test(t));
    }

    public static TargetSpec anyUnit(String prompt) {
        return new TargetSpec(Base.Zone.Both_Play, 1, 1, prompt,
                (src, t) -> Predicates.isUnit(t));
    }

    public static TargetSpec allyAsset(String prompt) {
        return new TargetSpec(Base.Zone.Play, 1, 1, prompt,
                (src, t) -> t instanceof Card
                        && ((Card) t).hasType(Card.CardType.Asset)
                        && src.controller.equals(((Card) t).controller));
    }

    public static TargetSpec enemyAsset(String prompt) {
        return new TargetSpec(Base.Zone.Both_Play, 1, 1, prompt,
                (src, t) -> t instanceof Card
                        && ((Card) t).hasType(Card.CardType.Asset)
                        && !src.controller.equals(((Card) t).controller));
    }

    public static TargetSpec anyAsset(String prompt) {
        return new TargetSpec(Base.Zone.Both_Play, 1, 1, prompt,
                (src, t) -> t instanceof Card && ((Card) t).hasType(Card.CardType.Asset));
    }

    public static TargetSpec allyPermanent(String prompt) {
        return new TargetSpec(Base.Zone.Play, 1, 1, prompt,
                (src, t) -> t instanceof Card && src.controller.equals(((Card) t).controller));
    }

    public static TargetSpec enemyPermanent(String prompt) {
        return new TargetSpec(Base.Zone.Both_Play, 1, 1, prompt,
                (src, t) -> t instanceof Card && !src.controller.equals(((Card) t).controller));
    }

    public static TargetSpec anyPermanent(String prompt) {
        return new TargetSpec(Base.Zone.Both_Play, 1, 1, prompt,
                (src, t) -> t instanceof Card);
    }

    public static TargetSpec unitOrPlayer(String prompt) {
        return new TargetSpec(Base.Zone.Both_Play_With_Players, 1, 1, prompt,
                (src, t) -> Predicates.isUnit(t) || Predicates.isPlayer(t));
    }

    public static TargetSpec enemyUnitOrPlayer(String prompt) {
        return new TargetSpec(Base.Zone.Both_Play_With_Players, 1, 1, prompt,
                (src, t) -> Predicates.isEnemyUnit(src.controller).test(t)
                        || (Predicates.isPlayer(t) && !src.controller.equals(t.getId())));
    }

    public static TargetSpec inZone(Base.Zone zone, String prompt, BiPredicate<Card, Targetable> filter) {
        return new TargetSpec(zone, 1, 1, prompt, filter);
    }

    public static void addCost(Card card, TargetSpec spec, Consumer<UUID> action) {
        spec.registerAsCost(card, action);
    }

    public static void addEffect(Card card, TargetSpec spec, Consumer<UUID> action) {
        spec.registerAsEffect(card, action);
    }
}
