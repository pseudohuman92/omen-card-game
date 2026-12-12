package com.visitor.game.tutorial;

import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.game.parts.Game;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * Immutable teaching step inside a {@link TutorialScenarioCatalog.ScenarioDefinition}.
 * Holds prompt copy, symbolic target specs, strict action validation predicate, and
 * post-action completion predicate evaluated against authoritative {@link Game} state.
 */
public final class TutorialStep {

    @FunctionalInterface
    public interface ActionPredicate {
        boolean test(Game game, UUID playerId, ClientGameMessage message);
    }

    public final String id;
    public final String promptTitle;
    public final String promptBody;
    public final String hintText;
    public final String feedbackText;
    public final String nudgeText;
    public final String primaryTargetSpec;
    public final List<String> secondaryTargetSpecs;
    public final boolean awaitingAck;
    public final ActionPredicate expectedAction;
    public final BiPredicate<Game, UUID> postCondition;

    public TutorialStep(String id,
                        String promptTitle,
                        String promptBody,
                        String hintText,
                        String feedbackText,
                        String nudgeText,
                        String primaryTargetSpec,
                        List<String> secondaryTargetSpecs,
                        boolean awaitingAck,
                        ActionPredicate expectedAction,
                        BiPredicate<Game, UUID> postCondition) {
        this.id = id;
        this.promptTitle = promptTitle;
        this.promptBody = promptBody;
        this.hintText = hintText;
        this.feedbackText = feedbackText;
        this.nudgeText = nudgeText;
        this.primaryTargetSpec = primaryTargetSpec == null ? "" : primaryTargetSpec;
        this.secondaryTargetSpecs = secondaryTargetSpecs == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(secondaryTargetSpecs);
        this.awaitingAck = awaitingAck;
        this.expectedAction = expectedAction;
        this.postCondition = postCondition;
    }

    /** Resolve a symbolic target spec (e.g. {@code hand:base.CinderMilitant}) against live card UUIDs. */
    public static String resolveTargetSpec(Game game, UUID playerId, String spec) {
        if (spec == null || spec.isEmpty() || game == null || playerId == null) {
            return spec == null ? "" : spec;
        }
        Player player = game.getPlayerView(playerId);
        UUID opponentId = game.getOpponentId(playerId);
        Player opponent = opponentId != null ? game.getPlayerView(opponentId) : null;

        if (spec.startsWith("hand:") && player != null) {
            Card match = findByCanonicalId(player.hand, spec.substring("hand:".length()));
            return match != null ? "card:" + match.getId() : "zone:player_hand";
        }
        if (spec.startsWith("play:") && player != null) {
            Card match = findByCanonicalId(player.playArea, spec.substring("play:".length()));
            return match != null ? "unit:" + match.getId() : "zone:player_zone";
        }
        if (spec.startsWith("opp_play:") && opponent != null) {
            Card match = findByCanonicalId(opponent.playArea, spec.substring("opp_play:".length()));
            return match != null ? "unit:" + match.getId() : "zone:opponent_zone";
        }
        return spec;
    }

    public static Card findByCanonicalId(Iterable<Card> cards, String canonicalId) {
        if (cards == null || canonicalId == null) return null;
        String resolved = com.visitor.helpers.HelperFunctions.resolveCardName(canonicalId);
        int dot = resolved.indexOf('.');
        String suffix = dot > 0 ? resolved.substring(dot + 1) : resolved;
        for (Card c : cards) {
            if (c == null) continue;
            if (c.getTransformProgress() != null && c.getTransformProgress().isTransformed()) {
                String dest = c.toCardMessage().getTransforming().getDestinationFormId();
                if (canonicalId.equals(dest) || resolved.equals(dest) || ("base." + suffix).equals(dest)) {
                    return c;
                }
                continue;
            }
            String simple = c.getClass().getSimpleName();
            if (simple.equals(suffix) || ("base." + simple).equals(canonicalId) || ("set2." + simple).equals(resolved)) {
                return c;
            }
        }
        return null;
    }
}
