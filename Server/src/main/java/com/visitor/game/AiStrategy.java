package com.visitor.game;

import com.visitor.protocol.ClientGameMessages;
import com.visitor.protocol.ServerGameMessages;
import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chooses match actions strictly from the viewer-visible protobuf snapshot
 * ({@link Types.GameStateP} and decision prompts), never mutating or inspecting
 * hidden rules state. Legality flags and target groups come from the authoritative
 * engine; this class scores legal choices and returns a deterministic client message.
 */
public final class AiStrategy {
    /** Selectable strategy profile for live play and paired-seed benchmarking. */
    public enum StrategyProfile {
        /** Original pre-OMEN-AI-002 heuristic baseline (Novice tier). */
        BASELINE,
        /** Upgraded OMEN-aware strategy (Standard tier, default). */
        IMPROVED,
        /** High-precision tactical strategy (Tactical tier: sharper lethal, threat, and Set 2 keyword evaluation). */
        TACTICAL
    }

    private static final double BASELINE_ACTION_THRESHOLD = 0.35;
    private static final double IMPROVED_ACTION_THRESHOLD = 0.25;
    private static final double TACTICAL_ACTION_THRESHOLD = 0.15;
    private static final Pattern NUMBER = Pattern.compile("\\b(\\d+)\\b");

    private AiStrategy() {}

    /** Default entry point used by {@link AiPlayer} and live matches ({@link StrategyProfile#IMPROVED}). */
    public static ClientGameMessages.ClientGameMessage respond(
            ServerGameMessages.ServerGameMessage message, UUID aiId) {
        return respond(message, aiId, StrategyProfile.IMPROVED);
    }

    /** Pluggable entry point supporting Novice (BASELINE), Standard (IMPROVED), and Tactical tiers. */
    public static ClientGameMessages.ClientGameMessage respond(
            ServerGameMessages.ServerGameMessage message, UUID aiId, StrategyProfile profile) {
        StrategyProfile effective = profile == null ? StrategyProfile.IMPROVED : profile;
        if (effective == StrategyProfile.BASELINE) {
            return BaselinePolicy.respond(message, aiId);
        }
        return ImprovedPolicy.respond(message, aiId, effective == StrategyProfile.TACTICAL);
    }

    // =========================================================================
    // Improved Tactical Policy (OMEN-AI-002)
    // =========================================================================

    private static final class ImprovedPolicy {

        static ClientGameMessages.ClientGameMessage respond(
                ServerGameMessages.ServerGameMessage message, UUID aiId, boolean tactical) {
            switch (message.getPayloadCase()) {
                case UPDATEGAMESTATEP:
                    return respondToState(message.getUpdateGameStateP().getGame(), aiId, tactical);
                case SELECTFROM:
                    return selectFrom(message.getSelectFrom());
                case ASSIGNDAMAGE:
                    return assignDamage(message.getAssignDamage());
                case SELECTXVALUE:
                    return selectX(message.getSelectXValue());
                case SELECTKNOWLEDGE:
                    return selectKnowledge(message.getSelectKnowledge());
                case ORDERCARDS:
                    return orderCards(message.getOrderCards());
                case PICKCARD:
                    return pickCard(message.getPickCard());
                case OPTIONALREPLACEMENTCHOICE:
                    return optionalReplacement(message.getOptionalReplacementChoice());
                default:
                    return null;
            }
        }

        private static ClientGameMessages.ClientGameMessage optionalReplacement(
                ServerGameMessages.OptionalReplacementChoice choice) {
            String text = lower(choice.getAbilityText());
            boolean purePenalty = containsAny(text, "sacrifice all", "discard your hand")
                    && !containsAny(text, "draw", "deal", "destroy", "gain", "heal", "shield", "summon");
            ClientGameMessages.OptionalReplacementAnswer answer = purePenalty
                    ? ClientGameMessages.OptionalReplacementAnswer.OPTIONAL_REPLACEMENT_DECLINE
                    : ClientGameMessages.OptionalReplacementAnswer.OPTIONAL_REPLACEMENT_APPLY;
            return message().setOptionalReplacementChoiceResponse(
                    ClientGameMessages.OptionalReplacementChoiceResponse.newBuilder()
                            .setDecisionId(choice.getDecisionId())
                            .setAbilityId(choice.getAbilityId())
                            .setAnswer(answer))
                    .build();
        }

        private static ClientGameMessages.ClientGameMessage respondToState(
                Types.GameStateP state, UUID aiId, boolean tactical) {
            String id = aiId.toString();
            if (!state.getActivePlayer().equals(id)) return null;
            if (state.getStackCount() > 0) return respondOnStack(state, id);

            if (state.getPhase() == Types.Phase.REDRAW) {
                return openingHandIsKeepable(state.getPlayer())
                        ? message().setKeep(ClientGameMessages.Keep.newBuilder()).build()
                        : message().setRedraw(ClientGameMessages.Redraw.newBuilder()).build();
            }
            if (state.getPhase() == Types.Phase.ATTACK) return declareAttackers(state);
            if (state.getPhase() == Types.Phase.BLOCK) {
                Candidate trick = bestCombatTrick(state, id);
                return trick != null ? trick.message : declareBlockers(state);
            }

            // Smart Study planning: evaluate whether studying improves curve/Knowledge
            // and pick the lowest-opportunity-cost card that best unlocks the rest of hand.
            Candidate study = chooseBestStudy(state, id);
            if (study != null) return study.message;

            double threshold = tactical ? TACTICAL_ACTION_THRESHOLD : IMPROVED_ACTION_THRESHOLD;
            Candidate best = bestAction(state, id);
            if (best != null && best.score >= threshold) return best.message;
            return message().setPass(ClientGameMessages.Pass.newBuilder()).build();
        }

        private static boolean openingHandIsKeepable(Types.Player player) {
            if (player.getHandCount() <= 4 || player.getDeckSize() == 0) return true;
            int cheapPlays = 0;      // cost <= 2
            int earlyPlays = 0;      // cost <= 3
            int units = 0;
            int clunkyCards = 0;     // cost >= 5
            double qualitySum = 0.0;
            Set<Types.Knowledge> handColors = new HashSet<>();

            for (Types.CardP card : player.getHandList()) {
                int cost = cardCost(card);
                qualitySum += cardValue(card);
                if (cost <= 2) cheapPlays++;
                if (cost <= 3) earlyPlays++;
                if (cost >= 5) clunkyCards++;
                if (isUnit(card)) units++;
                for (Types.KnowledgeGroup kg : knowledgeCost(card)) {
                    if (kg.getKnowledge() != Types.Knowledge.NONE && kg.getCount() > 0) {
                        handColors.add(kg.getKnowledge());
                    }
                }
            }

            // Never keep a hand with zero plays <= 3 cost when we can redraw cleanly.
            if (earlyPlays == 0) return false;
            double score = qualitySum * 0.45 + earlyPlays * 2.2 + cheapPlays * 1.4
                    + Math.min(units, 3) * 1.3 - clunkyCards * 1.2;
            if (units == 0) score -= 3.0;
            // Slight penalty for 3+ distinct colors in opening hand (harder Knowledge curve).
            if (handColors.size() >= 3) score -= (handColors.size() - 2) * 1.1;
            return score >= 11.5;
        }

        /**
         * Choose the optimal card to Study (or null if holding gas is better than studying).
         * Respects Knowledge bottlenecks across OTHER cards in hand, unlocks curve plays this
         * turn, sheds duplicates/clunky late cards, and avoids sacrificing our only curve play.
         */
        private static Candidate chooseBestStudy(Types.GameStateP state, String aiId) {
            Types.Player self = state.getPlayer();
            if (self.getStudiesLeft() <= 0) return null;

            List<Types.CardP> hand = self.getHandList();
            List<Types.CardP> studiable = new ArrayList<>();
            for (Types.CardP card : hand) {
                if (canStudy(card)) studiable.add(card);
            }
            if (studiable.isEmpty()) return null;

            // If we have immediate lethal in hand right now with current energy, don't study it away.
            int oppEffectiveLife = effectivePlayerLife(state.getOpponent());
            if (hand.size() == 1 && isImmediateLethalSpell(hand.get(0), oppEffectiveLife)) {
                return null;
            }

            Map<Types.Knowledge, Integer> pool = knowledgePool(self);
            int maxEnergy = self.getMaxEnergy();
            int currentEnergy = self.getEnergy();
            int maxHandCost = 0;
            int currentPlayableCount = 0;
            boolean hasKnowledgeBottleneck = false;
            Map<String, Integer> nameCounts = new HashMap<>();

            for (Types.CardP card : hand) {
                int cost = cardCost(card);
                if (cost > maxHandCost) maxHandCost = cost;
                if (canPlay(card)) currentPlayableCount++;
                nameCounts.merge(card.getName(), 1, Integer::sum);
                if (lacksKnowledge(card, pool)) hasKnowledgeBottleneck = true;
            }

            // Decide whether we should study at all this turn.
            // In OMEN, developing Essence up to 6-7 enables double-spelling and high-curve bombs;
            // once at 6+ Essence with all hand cards castable and low hand size, preserve gas!
            boolean shouldStudy;
            if (maxEnergy < 6) {
                shouldStudy = hand.size() >= 2 || maxHandCost > maxEnergy || hasKnowledgeBottleneck;
            } else {
                shouldStudy = hasKnowledgeBottleneck
                        || (maxHandCost > maxEnergy && hand.size() >= 2)
                        || hand.size() >= 4;
            }
            if (!shouldStudy) return null;

            Candidate best = null;
            for (Types.CardP card : studiable) {
                Types.Knowledge chosenK = bestKnowledgeExcluding(card, hand, state);
                double score = evaluateStudyCandidate(
                        card, chosenK, hand, pool, currentEnergy, maxEnergy,
                        currentPlayableCount, nameCounts, oppEffectiveLife);
                best = better(best, new Candidate(score,
                        message().setStudyCard(ClientGameMessages.StudyCard.newBuilder()
                                .setCardId(card.getId())
                                .setSelectedKnowledge(chosenK)).build()));
            }
            return best;
        }

        private static double evaluateStudyCandidate(
                Types.CardP card,
                Types.Knowledge gainedKnowledge,
                List<Types.CardP> hand,
                Map<Types.Knowledge, Integer> pool,
                int currentEnergy,
                int maxEnergy,
                int currentPlayableCount,
                Map<String, Integer> nameCounts,
                int oppEffectiveLife) {
            double score = 0.0;
            int cost = cardCost(card);

            // 1. Knowledge & curve value unlocked for OTHER cards in hand.
            int newlyPlayableAfterStudy = 0;
            int otherPlayableNextStep = 0;
            for (Types.CardP other : hand) {
                if (other.getId().equals(card.getId())) continue;
                int otherCost = cardCost(other);
                boolean hadKnowledge = !lacksKnowledge(other, pool);
                boolean hasKnowledgeAfter = !lacksKnowledgeWithBonus(other, pool, gainedKnowledge);

                if (!hadKnowledge && hasKnowledgeAfter) {
                    score += 2.8; // Directly resolves a Knowledge bottleneck!
                } else if (gainedKnowledge != Types.Knowledge.NONE) {
                    for (Types.KnowledgeGroup need : knowledgeCost(other)) {
                        if (need.getKnowledge() == gainedKnowledge
                                && pool.getOrDefault(gainedKnowledge, 0) < need.getCount()) {
                            score += 0.8;
                            break;
                        }
                    }
                }
                if (hasKnowledgeAfter && otherCost <= currentEnergy + 1) {
                    otherPlayableNextStep++;
                    if (!hadKnowledge || otherCost > currentEnergy) {
                        newlyPlayableAfterStudy++;
                    }
                }
            }
            score += newlyPlayableAfterStudy * 2.5;
            if (currentPlayableCount == 0 && newlyPlayableAfterStudy > 0) {
                score += 3.2; // Unlocks a turn play out of an otherwise dead turn!
            }

            // 2. Opportunity cost of sacrificing `card`: strongly protect high-value bombs and curve plays!
            double value = cardValue(card);
            score -= value * 1.05;

            // Only give a mild clunkiness preference to studying cards 4+ turns away from castability.
            if (cost > maxEnergy + 3) {
                score += Math.min(2.0, (cost - maxEnergy - 2) * 0.75);
            }

            // Prefer studying duplicates so we retain hand diversity.
            if (nameCounts.getOrDefault(card.getName(), 0) > 1) {
                score += 2.2;
            }

            // Prefer studying Tomes if they don't offer stronger immediate play value.
            if (card.getTypesList().contains("Tome")) {
                score += 1.6;
            }

            // Strongly avoid studying our ONLY playable card for this turn (including Turn 1 1-drops!).
            boolean castableAfterStudy = cost <= currentEnergy + 1
                    && !lacksKnowledgeWithBonus(card, pool, gainedKnowledge);
            if ((canPlay(card) || castableAfterStudy) && otherPlayableNextStep == 0) {
                score -= 4.8;
            }

            // Never study a direct lethal spell!
            if (isImmediateLethalSpell(card, oppEffectiveLife)) {
                score -= 20.0;
            }

            // Protect on-curve early units in turns 1-3.
            if (isUnit(card) && cost <= maxEnergy + 1 && maxEnergy <= 3) {
                score -= 2.2;
            }

            return score;
        }

        private static Candidate bestAction(Types.GameStateP state, String aiId) {
            Types.Player self = state.getPlayer();
            int energy = self.getEnergy();
            int maxEnergy = self.getMaxEnergy();
            boolean isMainBefore = state.getPhase() == Types.Phase.MAIN_BEFORE;
            boolean hasReadyAttackers = countReadyAttackers(self.getPlayList()) > 0;
            boolean hasCommandPlayable = false;
            List<Types.CardP> playableHand = new ArrayList<>();

            for (Types.CardP card : self.getHandList()) {
                if (canPlay(card)) {
                    playableHand.add(card);
                    if (hasKeyword(card, "Command")) hasCommandPlayable = true;
                }
            }
            int playableCardCount = playableHand.size();

            Candidate best = null;

            for (Types.CardP card : playableHand) {
                List<Types.Targeting> groups = playTargets(card);
                if (!canSatisfyRequiredTargets(groups)) continue;
                List<Types.TargetSelection> targets = chooseTargets(groups, state, aiId, card.getDescription());
                if (!targetsSatisfyMinimums(groups, targets)) continue;

                double score = playScore(card, state, aiId, targets, energy, maxEnergy,
                        isMainBefore, hasReadyAttackers, hasCommandPlayable, playableCardCount);

                // 2-card Essence-curve lookahead: reward playing a card that leaves enough Essence
                // to ALSO cast another playable card in hand this turn!
                int remEnergy = energy - cardCost(card);
                if (remEnergy > 0 && playableCardCount >= 2) {
                    int bestFollowUpCost = 0;
                    for (Types.CardP other : playableHand) {
                        if (other.getId().equals(card.getId())) continue;
                        int oc = cardCost(other);
                        if (oc <= remEnergy && oc > bestFollowUpCost) {
                            bestFollowUpCost = oc;
                        }
                    }
                    if (bestFollowUpCost > 0) {
                        score += 1.4 + bestFollowUpCost * 0.25;
                    }
                }

                best = better(best, new Candidate(score,
                        message().setPlayCard(ClientGameMessages.PlayCard.newBuilder()
                                .setCardId(card.getId())
                                .addAllTargets(targets)).build()));
            }

            for (Types.CardP card : self.getPlayList()) {
                if (!canActivate(card)) continue;
                for (Types.TargetingAbility ability : activateTargets(card)) {
                    List<Types.Targeting> groups = ability.getTargetsList();
                    if (!canSatisfyRequiredTargets(groups)) continue;
                    String combinedText = card.getDescription() + " " + ability.getText();
                    List<Types.TargetSelection> targets = chooseTargets(groups, state, aiId, combinedText);
                    if (!targetsSatisfyMinimums(groups, targets)) continue;

                    double score = activateScore(card, ability, targets, state, aiId, isMainBefore);
                    best = better(best, new Candidate(score,
                            message().setActivateCard(ClientGameMessages.ActivateCard.newBuilder()
                                    .setCardId(card.getId())
                                    .setAbilityId(ability.getId())
                                    .addAllTargets(targets)).build()));
                }
            }
            return best;
        }

        private static double playScore(
                Types.CardP card,
                Types.GameStateP state,
                String aiId,
                List<Types.TargetSelection> targets,
                int availableEnergy,
                int maxEnergy,
                boolean isMainBefore,
                boolean hasReadyAttackers,
                boolean hasCommandPlayable,
                int playableCardCount) {
            String text = lower(card.getName() + " " + card.getDescription());
            int cost = cardCost(card);
            boolean isSacrifice = text.contains("sacrifice");
            boolean hostile = isHostileIntent(text) && !isSacrifice;
            double tScore = targetsScore(targets, state, aiId, text);

            // Never cast a targeted hostile spell if its best available targets actively hurt us!
            if (hostile && !targets.isEmpty() && tScore < -0.5) {
                return -10.0;
            }
            // Don't cast a self-sacrifice spell when sacrificing our best available unit is a net loss.
            if (isSacrifice && !targets.isEmpty() && tScore < -1.0) {
                return -6.0;
            }

            int ownUnits = countUnits(state.getPlayer().getPlayList());
            int oppUnits = countUnits(state.getOpponent().getPlayList());

            double score;
            if (isUnit(card)) {
                Types.Combat c = combat(card);
                score = 4.9 + c.getAttack() * 0.88 + c.getHealth() * 0.56 + c.getShield() * 0.38;
                score += combatAbilityValue(card);
                score += Math.max(0.0, 3.0 - ownUnits) * 0.70;
                if (hasKeyword(card, "Blitz") || has(c.getCombatAbilitiesList(), "Haste")) {
                    score += isMainBefore ? 2.8 : 0.8;
                }
                if (hasKeyword(card, "Transform") || card.hasTransforming()) {
                    score += 1.5;
                }
                if (hasKeyword(card, "Command") && playableCardCount >= 2 && cost < availableEnergy) {
                    score += 2.8;
                }
            } else if (card.getTypesList().contains("Asset")) {
                score = 3.3 + effectScore(text);
                if (hasKeyword(card, "Transform") || card.hasTransforming()) {
                    score += 2.2;
                }
            } else {
                score = Math.max(1.4, 1.0 + effectScore(text));
                // Board-wipe / AoE board-state awareness!
                if (containsAny(text, "all units", "each unit")
                        && containsAny(text, "damage", "destroy", "kill", "banish")) {
                    if (oppUnits > ownUnits) score += (oppUnits - ownUnits) * 2.5;
                    else if (ownUnits > oppUnits) score -= (ownUnits - oppUnits) * 3.5;
                } else if (containsAny(text, "each enemy", "all enemy")
                        && containsAny(text, "damage", "destroy", "kill")) {
                    score += oppUnits * 1.8 - (oppUnits == 0 ? 4.0 : 0.0);
                }
                // Card draw bonus when hand is running low.
                if (containsAny(text, "draw") && state.getPlayer().getHandCount() <= 3) {
                    score += 1.8;
                }
            }

            score += tScore;
            if (tScore >= 20.0) score += 20.0; // Guaranteed lethal burn executes immediately!

            // Curve & Essence efficiency: reward spending available Essence cleanly on curve.
            score += Math.min(cost, availableEnergy) * 0.45;
            int debt = numberedKeywordValue(card, "Debt");
            if (debt > 0 && maxEnergy <= 3) {
                score -= debt * 0.35;
            }

            // Pre-combat vs post-combat sequencing:
            boolean isFast = isFastCard(card);
            boolean responseWindow = state.getPhase() == Types.Phase.ATTACK_PLAY
                    || state.getPhase() == Types.Phase.BLOCK
                    || state.getPhase() == Types.Phase.BLOCK_PLAY;

            if (responseWindow && isCombatTrick(text)) {
                if (state.getAttackersCount() > 0) score += 3.8;
                else score -= 3.5;
            } else if (isMainBefore && hasReadyAttackers) {
                if ((hostile || isSacrifice) && targetsIncludeEnemyBlocker(targets, state)) {
                    score += 2.6; // Clear blockers before declaring attackers!
                } else if (isFast && isPureCombatTrick(text)) {
                    score -= 3.5;
                }
            } else if (!responseWindow && isFast && isPureCombatTrick(text)) {
                score -= 3.8;
            }

            if (effectivePlayerLife(state.getPlayer()) <= 7
                    && containsAny(text, "heal", "health", "shield", "prevent", "drain", "lifelink")) {
                score += 2.6;
            }

            if (hasCommandPlayable && !hasKeyword(card, "Command") && cost < availableEnergy) {
                score -= 1.0;
            }

            return score;
        }

        private static double activateScore(
                Types.CardP source,
                Types.TargetingAbility ability,
                List<Types.TargetSelection> targets,
                Types.GameStateP state,
                String aiId,
                boolean isMainBefore) {
            String text = lower(ability.getText());
            String fullText = lower(source.getDescription() + " " + ability.getText());

            // Dedicated Killer evaluation: simulate combat before committing our Killer unit!
            if (text.contains("killer")) {
                return evaluateKillerActivation(source, targets, state, isMainBefore);
            }

            boolean isSacrifice = text.contains("sacrifice");
            boolean hostile = isHostileIntent(text) && !isSacrifice;
            double tScore = targetsScore(targets, state, aiId, fullText);
            if (hostile && !targets.isEmpty() && tScore < -0.5) {
                return -10.0; // Never fire a hostile activated ability at our own units!
            }

            double score = 1.8 + effectScore(text) + tScore;
            if (isSacrifice) {
                if (isMainBefore && sacrificesReadyAttacker(targets, state, aiId)) {
                    // Attack with ready units first, then sacrifice them post-combat in MAIN_AFTER.
                    score -= 4.2;
                }
                if (tScore < -1.0) {
                    // Avoid sacrificing valuable non-fodder units into repeatable minor outlets.
                    score -= 2.2;
                }
            }
            if (isMainBefore && canAttack(source) && hasCombat(source) && text.contains("deplete")) {
                score -= combat(source).getAttack() * 0.35;
            }
            return score;
        }

        private static double evaluateKillerActivation(
                Types.CardP killer,
                List<Types.TargetSelection> targets,
                Types.GameStateP state,
                boolean isMainBefore) {
            if (!hasCombat(killer) || targets.isEmpty()) return -10.0;
            Map<String, Types.CardP> cards = cardsById(state);
            Types.CardP victim = null;
            for (Types.TargetSelection sel : targets) {
                for (String tid : sel.getTargetsList()) {
                    Types.CardP c = cards.get(tid);
                    if (c != null && !c.getController().equals(state.getPlayer().getId())) {
                        victim = c;
                        break;
                    }
                }
            }
            if (victim == null || !hasCombat(victim)) return -10.0;

            boolean victimDies = wouldDieInCombat(victim, killer);
            boolean killerDies = wouldDieInCombat(killer, victim);
            double victimThreat = threatValue(victim);
            double killerVal = cardValue(killer);

            if (victimDies && !killerDies) {
                return 6.5 + victimThreat * 0.8 + (isMainBefore ? 1.5 : 0.0);
            }
            if (victimDies && killerDies) {
                if (victimThreat >= killerVal * 0.90) {
                    return 2.8 + (victimThreat - killerVal * 0.8);
                }
                return -1.5;
            }
            return -5.0;
        }

        private static Candidate bestCombatTrick(Types.GameStateP state, String aiId) {
            Candidate best = null;
            for (Types.CardP card : state.getPlayer().getHandList()) {
                String text = lower(card.getName() + " " + card.getDescription());
                if (!canPlay(card) || !isCombatTrick(text)) continue;
                List<Types.Targeting> groups = playTargets(card);
                if (!canSatisfyRequiredTargets(groups)) continue;
                List<Types.TargetSelection> targets = chooseTargets(groups, state, aiId, text);
                if (!targetsSatisfyMinimums(groups, targets)) continue;
                double score = playScore(card, state, aiId, targets,
                        state.getPlayer().getEnergy(), state.getPlayer().getMaxEnergy(),
                        false, false, false, 1);
                if (score >= 3.2) {
                    best = better(best, new Candidate(score,
                            message().setPlayCard(ClientGameMessages.PlayCard.newBuilder()
                                    .setCardId(card.getId())
                                    .addAllTargets(targets)).build()));
                }
            }
            for (Types.CardP card : state.getPlayer().getPlayList()) {
                if (!canActivate(card)) continue;
                for (Types.TargetingAbility ability : activateTargets(card)) {
                    String text = lower(ability.getText());
                    if (!isCombatTrick(text)) continue;
                    List<Types.Targeting> groups = ability.getTargetsList();
                    if (!canSatisfyRequiredTargets(groups)) continue;
                    List<Types.TargetSelection> targets = chooseTargets(groups, state, aiId, text);
                    if (!targetsSatisfyMinimums(groups, targets)) continue;
                    double score = activateScore(card, ability, targets, state, aiId, false);
                    if (score >= 3.2) {
                        best = better(best, new Candidate(score,
                                message().setActivateCard(ClientGameMessages.ActivateCard.newBuilder()
                                        .setCardId(card.getId())
                                        .setAbilityId(ability.getId())
                                        .addAllTargets(targets)).build()));
                    }
                }
            }
            return best;
        }

        private static ClientGameMessages.ClientGameMessage respondOnStack(Types.GameStateP state, String aiId) {
            boolean opponentOnStack = false;
            for (Types.CardP item : state.getStackList()) {
                if (!aiId.equals(item.getController())) {
                    opponentOnStack = true;
                    break;
                }
            }

            Candidate best = null;
            for (Types.CardP card : state.getPlayer().getHandList()) {
                String text = lower(card.getName() + " " + card.getDescription());
                if (!canPlay(card) || !isStackResponse(text)) continue;
                if (isCounterIntent(text) && !opponentOnStack) continue;
                List<Types.Targeting> groups = playTargets(card);
                if (!canSatisfyRequiredTargets(groups)) continue;
                List<Types.TargetSelection> targets = chooseTargets(groups, state, aiId, text);
                if (!targetsSatisfyMinimums(groups, targets)) continue;
                double score = playScore(card, state, aiId, targets,
                        state.getPlayer().getEnergy(), state.getPlayer().getMaxEnergy(),
                        false, false, false, 1);
                if (score >= 3.0) {
                    best = better(best, new Candidate(score,
                            message().setPlayCard(ClientGameMessages.PlayCard.newBuilder()
                                    .setCardId(card.getId())
                                    .addAllTargets(targets)).build()));
                }
            }
            for (Types.CardP card : state.getPlayer().getPlayList()) {
                if (!canActivate(card)) continue;
                for (Types.TargetingAbility ability : activateTargets(card)) {
                    String text = lower(ability.getText());
                    if (!isStackResponse(text)) continue;
                    if (isCounterIntent(text) && !opponentOnStack) continue;
                    List<Types.Targeting> groups = ability.getTargetsList();
                    if (!canSatisfyRequiredTargets(groups)) continue;
                    List<Types.TargetSelection> targets = chooseTargets(groups, state, aiId, text);
                    if (!targetsSatisfyMinimums(groups, targets)) continue;
                    double score = activateScore(card, ability, targets, state, aiId, false);
                    if (score >= 3.0) {
                        best = better(best, new Candidate(score,
                                message().setActivateCard(ClientGameMessages.ActivateCard.newBuilder()
                                        .setCardId(card.getId())
                                        .setAbilityId(ability.getId())
                                        .addAllTargets(targets)).build()));
                    }
                }
            }
            return best == null
                    ? message().setPass(ClientGameMessages.Pass.newBuilder()).build()
                    : best.message;
        }

        private static ClientGameMessages.ClientGameMessage declareAttackers(Types.GameStateP state) {
            List<Types.CardP> legalAttackers = new ArrayList<>();
            for (Types.CardP unit : state.getPlayer().getPlayList()) {
                if (canAttack(unit) && hasCombat(unit) && combat(unit).getAttack() > 0) {
                    legalAttackers.add(unit);
                }
            }
            ClientGameMessages.SelectAttackers.Builder attacks = ClientGameMessages.SelectAttackers.newBuilder();
            if (legalAttackers.isEmpty()) {
                return message().setSelectAttackers(attacks).build();
            }

            List<Types.CardP> untappedDefenders = new ArrayList<>();
            int oppBoardAttack = 0;
            for (Types.CardP oppUnit : state.getOpponent().getPlayList()) {
                if (!hasCombat(oppUnit)) continue;
                if (!hasKeyword(oppUnit, "Defender")) {
                    oppBoardAttack += Math.max(0, combat(oppUnit).getAttack());
                }
                if (!oppUnit.getDepleted()) {
                    untappedDefenders.add(oppUnit);
                }
            }

            int oppEffectiveLife = effectivePlayerLife(state.getOpponent());
            int selfEffectiveLife = effectivePlayerLife(state.getPlayer());
            String oppId = state.getOpponent().getId();

            // 1. Guaranteed Team-Lethal Alpha Strike check!
            int guaranteedDamage = computeGuaranteedAlphaStrikeDamage(legalAttackers, untappedDefenders);
            if (guaranteedDamage >= oppEffectiveLife) {
                for (Types.CardP attacker : legalAttackers) {
                    attacks.addAttackers(Types.AttackerAssignment.newBuilder()
                            .setAttackerId(attacker.getId())
                            .setAttacksTo(oppId));
                }
                return message().setSelectAttackers(attacks).build();
            }

            // 2. Crack-back danger: only hold back non-Vigilance units if opponent threatens lethal
            // AND we are not ahead in the race.
            boolean crackBackLethal = oppBoardAttack >= selfEffectiveLife && oppBoardAttack > 0;
            int wideAdvantage = legalAttackers.size() - untappedDefenders.size();

            // 3. Evaluate each attacker using accurate OMEN combat math.
            int heldBackForDefense = 0;
            for (Types.CardP attacker : legalAttackers) {
                Types.Combat ac = combat(attacker);
                int atk = ac.getAttack();
                boolean vigilance = hasKeyword(attacker, "Vigilance");
                boolean drain = hasKeyword(attacker, "Drain") || hasKeyword(attacker, "Lifelink");
                boolean trample = hasKeyword(attacker, "Trample");
                boolean firstStrike = hasKeyword(attacker, "FirstStrike");

                List<Types.CardP> eligibleBlockers = new ArrayList<>();
                for (Types.CardP def : untappedDefenders) {
                    if (canPotentiallyBlock(def, attacker)) {
                        eligibleBlockers.add(def);
                    }
                }

                double attackValue = atk * 1.05;
                if (oppEffectiveLife <= atk) attackValue += 14.0;
                else if (oppEffectiveLife <= atk * 2) attackValue += 2.5;
                if (vigilance) attackValue += 1.6;
                if (drain && state.getPlayer().getHealth() < 20) attackValue += atk * 0.6;
                if (trample) attackValue += 0.9;
                if (firstStrike) attackValue += 0.9;
                if (eligibleBlockers.isEmpty()) attackValue += 3.0;
                if (wideAdvantage >= 1) attackValue += wideAdvantage * 1.2;

                double worstTradePenalty = 0.0;
                for (Types.CardP defender : eligibleBlockers) {
                    boolean attackerDies = wouldDieInCombat(attacker, defender);
                    boolean defenderDies = wouldDieInCombat(defender, attacker);
                    double aVal = cardValue(attacker);
                    double dVal = threatValue(defender);

                    if (attackerDies && !defenderDies) {
                        worstTradePenalty = Math.max(worstTradePenalty, aVal * 0.90 + 1.0);
                    } else if (attackerDies && defenderDies) {
                        double tradeDelta = aVal - dVal;
                        worstTradePenalty = Math.max(worstTradePenalty, Math.max(0.0, tradeDelta * 0.65));
                    } else if (!attackerDies && !defenderDies) {
                        double bouncePenalty = hasKeyword(defender, "Retaliate") ? 2.2 : 0.2;
                        if (trample) {
                            int overflow = Math.max(0, atk - effectiveHealth(defender));
                            bouncePenalty -= overflow * 0.7;
                        }
                        worstTradePenalty = Math.max(worstTradePenalty, bouncePenalty);
                    }
                }

                if (crackBackLethal && !vigilance && heldBackForDefense < 2) {
                    boolean drainSavesUs = drain && (selfEffectiveLife + atk > oppBoardAttack);
                    if (!drainSavesUs && eligibleBlockers.size() > 0) {
                        worstTradePenalty += 3.5;
                        heldBackForDefense++;
                    }
                }

                if (attackValue - worstTradePenalty > 0.35) {
                    attacks.addAttackers(Types.AttackerAssignment.newBuilder()
                            .setAttackerId(attacker.getId())
                            .setAttacksTo(oppId));
                }
            }
            return message().setSelectAttackers(attacks).build();
        }

        private static int computeGuaranteedAlphaStrikeDamage(
                List<Types.CardP> attackers, List<Types.CardP> untappedDefenders) {
            int guaranteed = 0;
            List<Types.CardP> blockable = new ArrayList<>();
            for (Types.CardP a : attackers) {
                boolean canBeBlocked = false;
                for (Types.CardP d : untappedDefenders) {
                    if (canPotentiallyBlock(d, a)) {
                        canBeBlocked = true;
                        break;
                    }
                }
                if (!canBeBlocked) {
                    guaranteed += combat(a).getAttack();
                } else {
                    blockable.add(a);
                }
            }
            blockable.sort(Comparator.comparingInt((Types.CardP c) -> combat(c).getAttack()).reversed());
            List<Types.CardP> defsByHealth = new ArrayList<>(untappedDefenders);
            defsByHealth.sort(Comparator.comparingInt(AiStrategy::effectiveHealth).reversed());

            int blockedCount = Math.min(blockable.size(), defsByHealth.size());
            for (int i = 0; i < blockedCount; i++) {
                Types.CardP a = blockable.get(i);
                if (hasKeyword(a, "Trample")) {
                    int maxDefHp = effectiveHealth(defsByHealth.get(0));
                    guaranteed += Math.max(0, combat(a).getAttack() - maxDefHp);
                }
            }
            for (int i = blockedCount; i < blockable.size(); i++) {
                guaranteed += combat(blockable.get(i)).getAttack();
            }
            return guaranteed;
        }

        /**
         * Strictly 1-to-1 blocking (OMEN rule: each blocker blocks at most 1 attacker and each
         * attacker is blocked by at most 1 blocker). Uses exact optimal matching for small boards
         * (<= 6 blockers & <= 6 attackers) and sorted greedy + anti-lethal chump pass otherwise.
         */
        private static ClientGameMessages.ClientGameMessage declareBlockers(Types.GameStateP state) {
            List<Types.CardP> attackers = new ArrayList<>();
            for (String atkId : state.getAttackersList()) {
                Types.CardP atk = findCard(state.getOpponent().getPlayList(), atkId);
                if (atk != null && hasCombat(atk)) attackers.add(atk);
            }
            if (attackers.isEmpty()) {
                return message().setSelectBlockers(ClientGameMessages.SelectBlockers.newBuilder()).build();
            }

            List<Types.CardP> blockers = new ArrayList<>();
            for (Types.CardP b : state.getPlayer().getPlayList()) {
                if (canBlock(b) && hasCombat(b) && combat(b).getPossibleBlockTargetsCount() > 0) {
                    blockers.add(b);
                }
            }
            if (blockers.isEmpty()) {
                return message().setSelectBlockers(ClientGameMessages.SelectBlockers.newBuilder()).build();
            }

            int selfLife = effectivePlayerLife(state.getPlayer());
            int totalIncoming = 0;
            for (Types.CardP a : attackers) totalIncoming += Math.max(0, combat(a).getAttack());
            boolean facingLethal = totalIncoming >= selfLife;

            // Compute legal 1-to-1 edge scores.
            int nB = blockers.size();
            int nA = attackers.size();
            boolean[][] legal = new boolean[nB][nA];
            double[][] edgeScore = new double[nB][nA];
            int[][] savedDmg = new int[nB][nA];
            for (int b = 0; b < nB; b++) {
                List<String> allowed = combat(blockers.get(b)).getPossibleBlockTargetsList();
                for (int a = 0; a < nA; a++) {
                    if (allowed.contains(attackers.get(a).getId())) {
                        legal[b][a] = true;
                        edgeScore[b][a] = blockScore(blockers.get(b), attackers.get(a), state, facingLethal);
                        savedDmg[b][a] = damageSavedByBlock(blockers.get(b), attackers.get(a));
                    }
                }
            }

            int[] chosenAttackerForBlocker = new int[nB];
            for (int b = 0; b < nB; b++) chosenAttackerForBlocker[b] = -1;

            if (nB <= 6 && nA <= 6) {
                // Exact optimal 1-to-1 matching maximizing total tactical score + survival bonus!
                int[] current = new int[nB];
                for (int b = 0; b < nB; b++) current[b] = -1;
                double[] bestVal = {Double.NEGATIVE_INFINITY};
                searchOptimalBlocks(0, 0, 0.0, 0, totalIncoming, selfLife,
                        nB, nA, legal, edgeScore, savedDmg, current, chosenAttackerForBlocker, bestVal);
            } else {
                // Fast greedy 1-to-1 matching + anti-lethal chump-block pass for very large boards.
                List<Pair> pairs = new ArrayList<>();
                for (int b = 0; b < nB; b++) {
                    for (int a = 0; a < nA; a++) {
                        if (legal[b][a]) {
                            pairs.add(new Pair(blockers.get(b), attackers.get(a), edgeScore[b][a]));
                        }
                    }
                }
                pairs.sort(Comparator.comparingDouble((Pair p) -> p.score).reversed()
                        .thenComparing(p -> p.blocker.getId())
                        .thenComparing(p -> p.attacker.getId()));
                boolean[] usedA = new boolean[nA];
                int remainingDamage = totalIncoming;
                for (Pair pair : pairs) {
                    if (pair.score <= 0.1) continue;
                    int bIdx = blockers.indexOf(pair.blocker);
                    int aIdx = attackers.indexOf(pair.attacker);
                    if (chosenAttackerForBlocker[bIdx] != -1 || usedA[aIdx]) continue;
                    chosenAttackerForBlocker[bIdx] = aIdx;
                    usedA[aIdx] = true;
                    remainingDamage -= savedDmg[bIdx][aIdx];
                }
                while (remainingDamage >= selfLife) {
                    int bestB = -1, bestA = -1;
                    double bestSurv = Double.NEGATIVE_INFINITY;
                    for (int a = 0; a < nA; a++) {
                        if (usedA[a]) continue;
                        for (int b = 0; b < nB; b++) {
                            if (chosenAttackerForBlocker[b] != -1 || !legal[b][a] || savedDmg[b][a] <= 0) continue;
                            double s = savedDmg[b][a] * 4.0 - cardValue(blockers.get(b)) * 0.5;
                            if (s > bestSurv) {
                                bestSurv = s;
                                bestB = b;
                                bestA = a;
                            }
                        }
                    }
                    if (bestB == -1) break;
                    chosenAttackerForBlocker[bestB] = bestA;
                    usedA[bestA] = true;
                    remainingDamage -= savedDmg[bestB][bestA];
                }
            }

            ClientGameMessages.SelectBlockers.Builder blocks = ClientGameMessages.SelectBlockers.newBuilder();
            for (int b = 0; b < nB; b++) {
                if (chosenAttackerForBlocker[b] >= 0) {
                    blocks.addBlockers(Types.BlockerAssignment.newBuilder()
                            .setBlockerId(blockers.get(b).getId())
                            .setBlockedBy(attackers.get(chosenAttackerForBlocker[b]).getId()));
                }
            }
            return message().setSelectBlockers(blocks).build();
        }

        private static void searchOptimalBlocks(
                int bIdx,
                int usedAttackerMask,
                double currentScore,
                int currentSavedDamage,
                int totalIncoming,
                int selfLife,
                int nB,
                int nA,
                boolean[][] legal,
                double[][] edgeScore,
                int[][] savedDmg,
                int[] current,
                int[] bestAssignment,
                double[] bestVal) {
            if (bIdx == nB) {
                int remaining = totalIncoming - currentSavedDamage;
                double total = currentScore + (remaining >= selfLife ? -100.0 : 0.0);
                if (total > bestVal[0]) {
                    bestVal[0] = total;
                    System.arraycopy(current, 0, bestAssignment, 0, nB);
                }
                return;
            }
            // Option 1: blocker does not block.
            current[bIdx] = -1;
            searchOptimalBlocks(bIdx + 1, usedAttackerMask, currentScore, currentSavedDamage,
                    totalIncoming, selfLife, nB, nA, legal, edgeScore, savedDmg,
                    current, bestAssignment, bestVal);
            // Option 2: blocker blocks one unused legal attacker.
            for (int a = 0; a < nA; a++) {
                if ((usedAttackerMask & (1 << a)) != 0 || !legal[bIdx][a]) continue;
                current[bIdx] = a;
                searchOptimalBlocks(bIdx + 1, usedAttackerMask | (1 << a),
                        currentScore + edgeScore[bIdx][a],
                        currentSavedDamage + savedDmg[bIdx][a],
                        totalIncoming, selfLife, nB, nA, legal, edgeScore, savedDmg,
                        current, bestAssignment, bestVal);
            }
            current[bIdx] = -1;
        }

        private static double blockScore(
                Types.CardP blocker, Types.CardP attacker, Types.GameStateP state, boolean facingLethal) {
            boolean attackerDies = wouldDieInCombat(attacker, blocker);
            boolean blockerDies = wouldDieInCombat(blocker, attacker);
            int damageSaved = damageSavedByBlock(blocker, attacker);
            int selfLife = effectivePlayerLife(state.getPlayer());

            double lifeWeight = facingLethal ? 1.8 : (selfLife <= 7 ? 1.45 : (selfLife <= 13 ? 0.90 : 0.55));
            double score = damageSaved * lifeWeight;

            if (attackerDies) score += threatValue(attacker) * 1.15;
            if (blockerDies) score -= cardValue(blocker) * 0.92;

            if (!blockerDies && hasKeyword(blocker, "Retaliate")) score += 2.4;
            if (hasKeyword(blocker, "Drain") || hasKeyword(blocker, "Lifelink")) {
                score += combat(blocker).getAttack() * 0.55;
            }
            if (!blockerDies && combat(blocker).getShield() >= combat(attacker).getAttack()) {
                score += 1.0;
            }
            if (!attackerDies && !blockerDies) {
                score += Math.min(combat(blocker).getAttack(), effectiveHealth(attacker)) * 0.18;
            }
            return score;
        }

        private static int damageSavedByBlock(Types.CardP blocker, Types.CardP attacker) {
            int atk = Math.max(0, combat(attacker).getAttack());
            if (hasKeyword(attacker, "Trample")) {
                return Math.min(atk, Math.max(0, effectiveHealth(blocker)));
            }
            return atk;
        }

        /**
         * Smart multi-target & Trample damage assignment: assigns exact lethal to highest-value
         * enemy blockers first, then routes overflow to the opponent when Trample is active.
         */
        private static ClientGameMessages.ClientGameMessage assignDamage(ServerGameMessages.AssignDamage request) {
            int remaining = Math.max(0, request.getTotalDamage());
            Types.GameStateP state = request.getGame();
            Map<String, Types.CardP> cards = cardsById(state);
            String selfId = state.getPlayer().getId();
            String oppId = state.getOpponent().getId();

            List<String> unitTargets = new ArrayList<>();
            boolean oppAvailable = false;
            for (String tid : request.getPossibleTargetsList()) {
                if (tid.equals(oppId)) {
                    oppAvailable = true;
                } else {
                    unitTargets.add(tid);
                }
            }

            // Sort unit targets by value-per-lethal-damage descending so we maximize kills.
            unitTargets.sort(Comparator.comparingDouble((String id) -> {
                Types.CardP c = cards.get(id);
                if (c == null) return 0.0;
                if (selfId.equals(c.getController())) return -100.0;
                int hp = Math.max(1, effectiveHealth(c));
                return threatValue(c) / hp;
            }).reversed().thenComparing(id -> id));

            Map<String, Integer> assignments = new LinkedHashMap<>();

            // If Trample is active and opponent is already in lethal range without needing kills,
            // check if opponent is directly targetable alongside blockers: note in OMEN AssignDamage
            // allows splitting freely among possibleTargets summing to totalDamage.
            for (String tid : unitTargets) {
                if (remaining <= 0) break;
                Types.CardP c = cards.get(tid);
                if (c == null || selfId.equals(c.getController())) continue;
                int lethal = Math.max(1, effectiveHealth(c));
                if (remaining >= lethal) {
                    assignments.put(tid, lethal);
                    remaining -= lethal;
                }
            }

            if (remaining > 0) {
                if (request.getTrample() && oppAvailable) {
                    assignments.merge(oppId, remaining, Integer::sum);
                    remaining = 0;
                } else if (!unitTargets.isEmpty()) {
                    // Put remaining damage on the highest-priority enemy unit target.
                    String fallback = unitTargets.get(0);
                    assignments.merge(fallback, remaining, Integer::sum);
                    remaining = 0;
                } else if (oppAvailable) {
                    assignments.merge(oppId, remaining, Integer::sum);
                    remaining = 0;
                } else if (!request.getPossibleTargetsList().isEmpty()) {
                    assignments.merge(request.getPossibleTargetsList().get(0), remaining, Integer::sum);
                    remaining = 0;
                }
            }

            ClientGameMessages.AssignDamageResponse.Builder response =
                    ClientGameMessages.AssignDamageResponse.newBuilder()
                            .setDecisionId(request.getDecisionId());
            for (Map.Entry<String, Integer> entry : assignments.entrySet()) {
                response.addDamageAssignments(Types.DamageAssignment.newBuilder()
                        .setTargetId(entry.getKey())
                        .setDamage(entry.getValue()));
            }
            return message().setAssignDamageResponse(response).build();
        }

        private static List<Types.TargetSelection> chooseTargets(
                List<Types.Targeting> groups, Types.GameStateP state, String actorId, String sourceText) {
            List<Types.TargetSelection> result = new ArrayList<>();
            Map<String, Types.CardP> cards = cardsById(state);

            // Handle pairwise "less attack" constraint (e.g. Natural Selection: ally + weaker enemy).
            // Playable.getTargetingBuilder() also emits 0-target resolveEffects, so filter to required groups.
            String lowerSource = lower(sourceText);
            if (lowerSource.contains("less attack")) {
                List<Types.Targeting> req = new ArrayList<>();
                for (Types.Targeting g : groups) {
                    if (g.getMinTargets() == 1) req.add(g);
                }
                if (req.size() == 2) {
                    Types.Targeting allyGroup = req.get(0);
                    Types.Targeting enemyGroup = req.get(1);
                    String bestFirst = null;
                    String bestSecond = null;
                    double bestPairScore = Double.NEGATIVE_INFINITY;
                    for (String t1 : allyGroup.getPossibleTargetsList()) {
                        Types.CardP c1 = cards.get(t1);
                        if (c1 == null || !hasCombat(c1)) continue;
                        for (String t2 : enemyGroup.getPossibleTargetsList()) {
                            Types.CardP c2 = cards.get(t2);
                            if (c2 == null || !hasCombat(c2)) continue;
                            if (combat(c1).getAttack() > combat(c2).getAttack()) {
                                double pairScore = threatValue(c2) + combat(c1).getAttack() * 0.2;
                                if (pairScore > bestPairScore) {
                                    bestPairScore = pairScore;
                                    bestFirst = t1;
                                    bestSecond = t2;
                                }
                            }
                        }
                    }
                    if (bestFirst != null && bestSecond != null) {
                        result.add(Types.TargetSelection.newBuilder()
                                .setId(allyGroup.getId()).addTargets(bestFirst).build());
                        result.add(Types.TargetSelection.newBuilder()
                                .setId(enemyGroup.getId()).addTargets(bestSecond).build());
                    }
                    return result;
                }
            }

            for (Types.Targeting group : groups) {
                String fullIntent = sourceText + " " + group.getTargetMessage();
                List<String> choices = new ArrayList<>(group.getPossibleTargetsList());
                choices.sort(Comparator.comparingDouble((String target) ->
                        targetScore(target, cards, state, actorId, fullIntent)).reversed()
                        .thenComparing(t -> t));

                int min = Math.max(0, group.getMinTargets());
                int max = Math.max(min, group.getMaxTargets());
                int count = Math.min(min, choices.size());
                for (int i = count; i < Math.min(max, choices.size()); i++) {
                    double score = targetScore(choices.get(i), cards, state, actorId, fullIntent);
                    if (score <= 0.0) break;
                    count++;
                }
                if (count == 0) continue;

                Types.TargetSelection.Builder selection = Types.TargetSelection.newBuilder().setId(group.getId());
                for (int i = 0; i < count; i++) selection.addTargets(choices.get(i));
                result.add(selection.build());
            }
            return result;
        }

        private static double targetsScore(
                List<Types.TargetSelection> selections, Types.GameStateP state, String actorId, String sourceText) {
            Map<String, Types.CardP> cards = cardsById(state);
            double total = 0.0;
            for (Types.TargetSelection selection : selections) {
                for (String id : selection.getTargetsList()) {
                    total += targetScore(id, cards, state, actorId, sourceText);
                }
            }
            return total;
        }

        private static double targetScore(
                String id, Map<String, Types.CardP> cards, Types.GameStateP state, String actorId, String sourceText) {
            String intent = lower(sourceText);
            boolean hostile = isHostileIntent(intent);
            boolean supportive = isSupportiveIntent(intent);
            boolean sacrifice = intent.contains("sacrifice");
            String selfId = state.getPlayer().getId();
            String opponentId = state.getOpponent().getId();

            if (id.equals(selfId) || id.equals(opponentId)) {
                if (hostile) {
                    if (id.equals(opponentId)) {
                        int dmg = knownDamage(intent);
                        int oppLife = effectivePlayerLife(state.getOpponent());
                        if (dmg > 0 && dmg >= oppLife) return 25.0; // Lethal burn to face!
                        return oppLife <= 6 ? 6.5 : 4.2;
                    }
                    return -8.0;
                }
                if (supportive) return id.equals(selfId) ? 4.8 : -6.0;
                return id.equals(opponentId) ? 0.3 : 0.0;
            }

            Types.CardP target = cards.get(id);
            if (target == null) return 0.0;
            boolean friendly = actorId.equals(target.getController());
            double value = friendly ? cardValue(target) : threatValue(target);
            boolean combatParticipant = hasCombat(target)
                    && (!combat(target).getAttackTarget().isEmpty()
                    || !combat(target).getBlockedAttacker().isEmpty());

            if (sacrifice) {
                if (friendly) {
                    return sacrificeCandidateScore(target, state);
                }
                if (!hostile) {
                    return -6.0;
                }
                // Fall through to hostile evaluation for sacrifice+removal spells (e.g. A Soul for a Soul).
            }
            if (hostile) {
                if (friendly) return -6.5 - value * 0.5;
                int dmg = knownDamage(intent);
                double bonus = 0.0;
                if (dmg > 0 && hasCombat(target)) {
                    int shield = Math.max(0, combat(target).getShield());
                    int effHp = effectiveHealth(target);
                    if (dmg >= effHp) {
                        bonus += 3.2; // Clean kill!
                    } else if (dmg <= shield) {
                        bonus -= 2.5; // Shield absorbs all damage — poor value!
                    }
                }
                if (combatParticipant) bonus += 2.2;
                if (hasKeyword(target, "Transform") || target.hasTransforming()) bonus += 1.4;
                return 3.0 + value * 0.32 + bonus;
            }
            if (supportive) {
                if (!friendly) return -4.0;
                double score = 2.2 + value * 0.16;
                if (combatParticipant) score += 3.2;
                if (hasCombat(target) && combat(target).getHealth() <= 2) score += 1.0;
                if (hasKeyword(target, "Evasive") || hasKeyword(target, "FirstStrike")
                        || hasKeyword(target, "Trample") || hasKeyword(target, "Drain")) {
                    score += 1.1; // Buffing evasive/combat-keyword units scales better!
                }
                return score;
            }
            return friendly ? value * 0.12 : value * 0.16;
        }

        private static double sacrificeCandidateScore(Types.CardP target, Types.GameStateP state) {
            double value = cardValue(target);
            double score = 3.2 - value * 0.85;
            String desc = lower(target.getDescription());
            if (desc.contains("when this unit dies") || hasKeyword(target, "Decay")) {
                score += 2.6; // Death-trigger / Decay units are premier sacrifice fodder.
            }
            if (hasCombat(target)) {
                Types.Combat c = combat(target);
                if (c.getAttack() <= 1 && c.getHealth() <= 2) {
                    score += 1.2; // Cheap chump/token body.
                }
                if (state.getPhase() == Types.Phase.MAIN_BEFORE
                        && canAttack(target) && c.getAttack() >= 1) {
                    score -= 2.4 + c.getAttack() * 0.35; // Attack first, sacrifice in MAIN_AFTER.
                }
            }
            int deathPayoffs = 0;
            for (Types.CardP permanent : state.getPlayer().getPlayList()) {
                if (permanent.getId().equals(target.getId())) continue;
                String pdesc = lower(permanent.getDescription());
                if (containsAny(pdesc,
                        "whenever another allied unit dies",
                        "whenever an allied unit dies",
                        "whenever you sacrifice",
                        "whenever a unit dies",
                        "soul counter")) {
                    deathPayoffs++;
                }
            }
            score += Math.min(2, deathPayoffs) * 1.35;
            return score;
        }

        private static boolean sacrificesReadyAttacker(
                List<Types.TargetSelection> targets, Types.GameStateP state, String aiId) {
            Map<String, Types.CardP> cards = cardsById(state);
            for (Types.TargetSelection sel : targets) {
                for (String tid : sel.getTargetsList()) {
                    Types.CardP c = cards.get(tid);
                    if (c != null && aiId.equals(c.getController()) && hasCombat(c)
                            && canAttack(c) && combat(c).getAttack() >= 1) {
                        return true;
                    }
                }
            }
            return false;
        }

        private static ClientGameMessages.ClientGameMessage selectFrom(ServerGameMessages.SelectFrom request) {
            Types.GameStateP state = request.getGame();
            Types.Targeting targets = request.getTargets();
            Map<String, Types.CardP> cards = cardsById(state);
            addCards(cards, request.getCandidatesList());
            List<String> choices = new ArrayList<>(targets.getPossibleTargetsList());
            String intent = lower(targets.getTargetMessage());
            choices.sort(Comparator.comparingDouble((String id) ->
                    selectValue(id, cards, state, intent)).reversed()
                    .thenComparing(id -> id));

            int min = Math.max(0, targets.getMinTargets());
            int max = Math.max(min, targets.getMaxTargets());
            int count = Math.min(min, choices.size());
            for (int i = count; i < Math.min(max, choices.size()); i++) {
                if (selectValue(choices.get(i), cards, state, intent) <= 0.0) break;
                count++;
            }
            List<String> selected = new ArrayList<>(choices.subList(0, Math.min(count, choices.size())));
            return message().setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                    .setDecisionId(request.getDecisionId())
                    .setMessageType(request.getMessageType())
                    .addAllSelected(selected)).build();
        }

        private static double selectValue(
                String id, Map<String, Types.CardP> cards, Types.GameStateP state, String intent) {
            Types.CardP card = cards.get(id);
            if (card == null) {
                if (id.equals(state.getOpponent().getId())) return intent.contains("damage") ? 6.0 : 0.5;
                if (id.equals(state.getPlayer().getId())) return intent.contains("heal") ? 6.0 : 0.0;
                return 0.0;
            }
            boolean friendly = state.getPlayer().getId().equals(card.getController());
            double value = friendly ? cardValue(card) : threatValue(card);
            if (intent.contains("sacrifice")) {
                return friendly ? sacrificeCandidateScore(card, state) : -6.0;
            }
            if (containsAny(intent, "discard", "purge")) {
                return friendly ? 7.0 - value : -6.0;
            }
            if (containsAny(intent, "destroy", "damage", "kill", "remove", "banish", "exile")) {
                return friendly ? -6.0 - value : 3.5 + value;
            }
            if (containsAny(intent, "return to hand", "bounce")) {
                return friendly ? -3.5 : 3.5 + value;
            }
            if (containsAny(intent, "top of", "draw", "choose a card")) {
                return friendly ? value : value * 0.45;
            }
            return friendly ? value * 0.2 : value * 0.25;
        }

        private static ClientGameMessages.ClientGameMessage selectX(ServerGameMessages.SelectXValue request) {
            return message().setSelectXValueResponse(ClientGameMessages.SelectXValueResponse.newBuilder()
                    .setDecisionId(request.getDecisionId())
                    .setSelectedXValue(Math.max(0, request.getMaxXValue()))).build();
        }

        private static ClientGameMessages.ClientGameMessage selectKnowledge(ServerGameMessages.SelectKnowledge request) {
            Types.Knowledge selected = bestKnowledge(request.getKnowledgeListList(), request.getGame(), null);
            return message().setSelectKnowledgeResponse(ClientGameMessages.SelectKnowledgeResponse.newBuilder()
                    .setDecisionId(request.getDecisionId())
                    .setSelectedKnowledge(selected)).build();
        }

        private static Types.Knowledge bestKnowledgeExcluding(
                Types.CardP studiedCard, List<Types.CardP> hand, Types.GameStateP state) {
            List<Types.Knowledge> options = new ArrayList<>();
            for (Types.KnowledgeGroup option : knowledgeCost(studiedCard)) {
                if (option.getKnowledge() != Types.Knowledge.NONE && option.getCount() > 0) {
                    options.add(option.getKnowledge());
                }
            }
            if (options.isEmpty() && studiedCard.getTypesList().contains("Tome")) {
                String desc = studiedCard.getDescription();
                String lowerDesc = desc == null ? "" : desc.toLowerCase(Locale.ROOT);
                if (desc != null && (lowerDesc.contains(" or ") || lowerDesc.contains("any "))) {
                    if (desc.contains("{P}")) options.add(Types.Knowledge.PURPLE);
                    if (desc.contains("{G}")) options.add(Types.Knowledge.GREEN);
                    if (desc.contains("{R}")) options.add(Types.Knowledge.RED);
                    if (desc.contains("{B}")) options.add(Types.Knowledge.BLUE);
                    if (desc.contains("{Y}")) options.add(Types.Knowledge.YELLOW);
                    if (options.isEmpty() && lowerDesc.contains("any ")) {
                        options.add(Types.Knowledge.PURPLE);
                        options.add(Types.Knowledge.GREEN);
                        options.add(Types.Knowledge.RED);
                        options.add(Types.Knowledge.BLUE);
                        options.add(Types.Knowledge.YELLOW);
                    }
                }
            }
            if (options.isEmpty()) return Types.Knowledge.NONE;
            return bestKnowledge(options, state, studiedCard.getId());
        }

        private static Types.Knowledge bestKnowledge(
                List<Types.Knowledge> options, Types.GameStateP state, String excludeCardId) {
            if (options.isEmpty()) return Types.Knowledge.NONE;
            Types.Knowledge best = options.get(0);
            double bestScore = Double.NEGATIVE_INFINITY;
            Map<Types.Knowledge, Integer> pool = knowledgePool(state.getPlayer());
            int currentEnergy = state.getPlayer().getEnergy();

            for (Types.Knowledge option : options) {
                double score = 0.0;
                int have = pool.getOrDefault(option, 0);
                for (Types.CardP card : state.getPlayer().getHandList()) {
                    if (excludeCardId != null && excludeCardId.equals(card.getId())) continue;
                    for (Types.KnowledgeGroup need : knowledgeCost(card)) {
                        if (need.getKnowledge() == option && have < need.getCount()) {
                            boolean completes = have + 1 >= need.getCount();
                            boolean playableSoon = cardCost(card) <= currentEnergy + 2;
                            score += cardValue(card) * (completes ? (playableSoon ? 1.5 : 1.0) : 0.35);
                        }
                    }
                }
                for (Types.KnowledgeGroup color : state.getPlayer().getDeckColorsList()) {
                    if (color.getKnowledge() == option) {
                        // Prefer colors underrepresented in our current pool relative to deck composition.
                        score += color.getCount() * (have == 0 ? 0.18 : 0.08);
                    }
                }
                if (score > bestScore) {
                    best = option;
                    bestScore = score;
                }
            }
            return best;
        }

        private static ClientGameMessages.ClientGameMessage orderCards(ServerGameMessages.OrderCards request) {
            List<Types.CardP> cards = new ArrayList<>(request.getCardsToOrderList());
            cards.sort(Comparator.comparingDouble(AiStrategy::cardValue).reversed()
                    .thenComparing(Types.CardP::getId));
            List<String> order = new ArrayList<>();
            for (Types.CardP card : cards) order.add(card.getId());
            return message().setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                    .setDecisionId(request.getDecisionId())
                    .addAllOrderedCards(order)).build();
        }

        private static ClientGameMessages.ClientGameMessage pickCard(ServerGameMessages.PickCard request) {
            Types.CardP best = null;
            double bestScore = Double.NEGATIVE_INFINITY;
            for (Types.CardP card : request.getCandidatesList()) {
                double score = cardValue(card) + effectScore(card.getDescription());
                if (score > bestScore) {
                    best = card;
                    bestScore = score;
                }
            }
            return best == null ? null : message().setPickCardResponse(
                    ClientGameMessages.PickCardResponse.newBuilder()
                            .setDecisionId(request.getDecisionId())
                            .setPickedCard(best.getId())).build();
        }
    }

    // =========================================================================
    // Baseline Policy (Exact pre-OMEN-AI-002 logic for paired-seed benchmarks)
    // =========================================================================

    private static final class BaselinePolicy {

        static ClientGameMessages.ClientGameMessage respond(
                ServerGameMessages.ServerGameMessage message, UUID aiId) {
            switch (message.getPayloadCase()) {
                case UPDATEGAMESTATEP:
                    return respondToState(message.getUpdateGameStateP().getGame(), aiId);
                case SELECTFROM:
                    return selectFrom(message.getSelectFrom());
                case ASSIGNDAMAGE:
                    return assignDamage(message.getAssignDamage());
                case SELECTXVALUE:
                    return message().setSelectXValueResponse(ClientGameMessages.SelectXValueResponse.newBuilder()
                            .setDecisionId(message.getSelectXValue().getDecisionId())
                            .setSelectedXValue(Math.max(0, message.getSelectXValue().getMaxXValue()))).build();
                case SELECTKNOWLEDGE:
                    return message().setSelectKnowledgeResponse(ClientGameMessages.SelectKnowledgeResponse.newBuilder()
                            .setDecisionId(message.getSelectKnowledge().getDecisionId())
                            .setSelectedKnowledge(bestKnowledge(
                                    message.getSelectKnowledge().getKnowledgeListList(),
                                    message.getSelectKnowledge().getGame()))).build();
                case ORDERCARDS:
                    return orderCards(message.getOrderCards());
                case PICKCARD:
                    return pickCard(message.getPickCard());
                case OPTIONALREPLACEMENTCHOICE:
                    return message().setOptionalReplacementChoiceResponse(
                            ClientGameMessages.OptionalReplacementChoiceResponse.newBuilder()
                                    .setDecisionId(message.getOptionalReplacementChoice().getDecisionId())
                                    .setAbilityId(message.getOptionalReplacementChoice().getAbilityId())
                                    .setAnswer(ClientGameMessages.OptionalReplacementAnswer.OPTIONAL_REPLACEMENT_APPLY))
                            .build();
                default:
                    return null;
            }
        }

        private static ClientGameMessages.ClientGameMessage respondToState(Types.GameStateP state, UUID aiId) {
            String id = aiId.toString();
            if (!state.getActivePlayer().equals(id)) return null;
            if (state.getStackCount() > 0) return respondOnStack(state, id);

            if (state.getPhase() == Types.Phase.REDRAW) {
                return openingHandIsKeepable(state.getPlayer())
                        ? message().setKeep(ClientGameMessages.Keep.newBuilder()).build()
                        : message().setRedraw(ClientGameMessages.Redraw.newBuilder()).build();
            }
            if (state.getPhase() == Types.Phase.ATTACK) return declareAttackers(state);
            if (state.getPhase() == Types.Phase.BLOCK) {
                Candidate trick = bestCombatTrick(state, id);
                return trick != null ? trick.message : declareBlockers(state);
            }

            Candidate study = bestStudy(state);
            if (study != null) return study.message;

            Candidate best = bestAction(state, id);
            if (best != null && best.score >= BASELINE_ACTION_THRESHOLD) return best.message;
            return message().setPass(ClientGameMessages.Pass.newBuilder()).build();
        }

        private static boolean openingHandIsKeepable(Types.Player player) {
            if (player.getHandCount() <= 4 || player.getDeckSize() == 0) return true;
            double score = 0.0;
            int units = 0;
            for (Types.CardP card : player.getHandList()) {
                score += baselineCardValue(card);
                if (isUnit(card)) units++;
                int cost = cardCost(card);
                if (cost > 5) score -= (cost - 5) * 0.65;
            }
            if (units == 0) score -= 2.5;
            return score >= 11.0;
        }

        private static Candidate bestAction(Types.GameStateP state, String aiId) {
            Candidate best = null;
            for (Types.CardP card : state.getPlayer().getHandList()) {
                if (canPlay(card)) {
                    List<Types.TargetSelection> targets = chooseTargets(
                            playTargets(card), state, aiId, card.getDescription());
                    double score = playScore(card, state, aiId, targets);
                    best = better(best, new Candidate(score,
                            message().setPlayCard(ClientGameMessages.PlayCard.newBuilder()
                                    .setCardId(card.getId()).addAllTargets(targets)).build()));
                }
                if (canStudy(card)) {
                    Types.Knowledge knowledge = bestKnowledgeFromGroups(knowledgeCost(card), state);
                    double score = studyScore(card, state);
                    best = better(best, new Candidate(score,
                            message().setStudyCard(ClientGameMessages.StudyCard.newBuilder()
                                    .setCardId(card.getId()).setSelectedKnowledge(knowledge)).build()));
                }
            }
            for (Types.CardP card : state.getPlayer().getPlayList()) {
                if (!canActivate(card)) continue;
                for (Types.TargetingAbility ability : activateTargets(card)) {
                    List<Types.TargetSelection> targets = chooseTargets(
                            ability.getTargetsList(), state, aiId,
                            card.getDescription() + " " + ability.getText());
                    double score = 1.8 + effectScore(ability.getText())
                            + targetsScore(targets, state, aiId, card.getDescription() + " " + ability.getText());
                    best = better(best, new Candidate(score,
                            message().setActivateCard(ClientGameMessages.ActivateCard.newBuilder()
                                    .setCardId(card.getId()).setAbilityId(ability.getId())
                                    .addAllTargets(targets)).build()));
                }
            }
            return best;
        }

        private static Candidate bestStudy(Types.GameStateP state) {
            for (Types.CardP card : state.getPlayer().getHandList()) {
                if (!canStudy(card)) continue;
                Types.Knowledge knowledge = bestKnowledgeFromGroups(knowledgeCost(card), state);
                return new Candidate(Double.POSITIVE_INFINITY,
                        message().setStudyCard(ClientGameMessages.StudyCard.newBuilder()
                                .setCardId(card.getId()).setSelectedKnowledge(knowledge)).build());
            }
            return null;
        }

        private static Candidate bestCombatTrick(Types.GameStateP state, String aiId) {
            Candidate best = null;
            for (Types.CardP card : state.getPlayer().getHandList()) {
                String text = card.getName() + " " + card.getDescription();
                if (!canPlay(card) || !isCombatTrick(lower(text))) continue;
                List<Types.TargetSelection> targets = chooseTargets(
                        playTargets(card), state, aiId, card.getDescription());
                double score = playScore(card, state, aiId, targets);
                if (score >= 3.0) {
                    best = better(best, new Candidate(score,
                            message().setPlayCard(ClientGameMessages.PlayCard.newBuilder()
                                    .setCardId(card.getId()).addAllTargets(targets)).build()));
                }
            }
            for (Types.CardP card : state.getPlayer().getPlayList()) {
                if (!canActivate(card)) continue;
                for (Types.TargetingAbility ability : activateTargets(card)) {
                    if (!isCombatTrick(lower(ability.getText()))) continue;
                    List<Types.TargetSelection> targets = chooseTargets(ability.getTargetsList(), state,
                            aiId, ability.getText());
                    double score = 1.8 + effectScore(ability.getText())
                            + targetsScore(targets, state, aiId, ability.getText());
                    if (score >= 3.0) {
                        best = better(best, new Candidate(score,
                                message().setActivateCard(ClientGameMessages.ActivateCard.newBuilder()
                                        .setCardId(card.getId()).setAbilityId(ability.getId())
                                        .addAllTargets(targets)).build()));
                    }
                }
            }
            return best;
        }

        private static ClientGameMessages.ClientGameMessage respondOnStack(Types.GameStateP state, String aiId) {
            Candidate best = null;
            for (Types.CardP card : state.getPlayer().getHandList()) {
                String text = lower(card.getName() + " " + card.getDescription());
                if (!canPlay(card) || !isStackResponse(text)) continue;
                List<Types.TargetSelection> targets = chooseTargets(playTargets(card), state, aiId, text);
                double score = playScore(card, state, aiId, targets);
                if (score >= 3.2) {
                    best = better(best, new Candidate(score,
                            message().setPlayCard(ClientGameMessages.PlayCard.newBuilder()
                                    .setCardId(card.getId()).addAllTargets(targets)).build()));
                }
            }
            for (Types.CardP card : state.getPlayer().getPlayList()) {
                if (!canActivate(card)) continue;
                for (Types.TargetingAbility ability : activateTargets(card)) {
                    String text = lower(ability.getText());
                    if (!isStackResponse(text)) continue;
                    List<Types.TargetSelection> targets = chooseTargets(ability.getTargetsList(), state, aiId, text);
                    double score = 1.8 + effectScore(text) + targetsScore(targets, state, aiId, text);
                    if (score >= 3.2) {
                        best = better(best, new Candidate(score,
                                message().setActivateCard(ClientGameMessages.ActivateCard.newBuilder()
                                        .setCardId(card.getId()).setAbilityId(ability.getId())
                                        .addAllTargets(targets)).build()));
                    }
                }
            }
            return best == null ? message().setPass(ClientGameMessages.Pass.newBuilder()).build() : best.message;
        }

        private static double studyScore(Types.CardP card, Types.GameStateP state) {
            int maxEnergy = state.getPlayer().getMaxEnergy();
            double acceleration = Math.max(0, 7 - maxEnergy) * 0.72;
            double colorDemand = 0.0;
            Map<Types.Knowledge, Integer> pool = knowledgePool(state.getPlayer());
            for (Types.CardP held : state.getPlayer().getHandList()) {
                for (Types.KnowledgeGroup need : knowledgeCost(held)) {
                    if (pool.getOrDefault(need.getKnowledge(), 0) < need.getCount()) {
                        colorDemand += 0.45;
                        break;
                    }
                }
            }
            return 1.2 + acceleration + colorDemand - baselineCardValue(card) * 0.55;
        }

        private static double playScore(Types.CardP card, Types.GameStateP state, String aiId,
                                        List<Types.TargetSelection> targets) {
            String text = lower(card.getName() + " " + card.getDescription());
            double score;
            if (isUnit(card)) {
                Types.Combat combat = combat(card);
                score = 4.4 + combat.getAttack() * 0.72 + combat.getHealth() * 0.48
                        + combat.getShield() * 0.24;
                score += baselineCombatAbilityValue(combat.getCombatAbilitiesList());
                int ownUnits = countUnits(state.getPlayer().getPlayList());
                score += Math.max(0.0, 3.0 - ownUnits) * 0.55;
                if (has(combat.getCombatAbilitiesList(), "Blitz")
                        || has(combat.getCombatAbilitiesList(), "Haste")) score += 1.4;
            } else {
                score = Math.max(1.4, 1.0 + effectScore(text));
            }
            score += targetsScore(targets, state, aiId, text);
            score -= Math.max(0, cardCost(card)) * 0.33;

            boolean responseWindow = state.getPhase() == Types.Phase.ATTACK_PLAY
                    || state.getPhase() == Types.Phase.BLOCK
                    || state.getPhase() == Types.Phase.BLOCK_PLAY;
            if (responseWindow && isCombatTrick(text)) {
                if (state.getAttackersCount() > 0) score += 3.8;
                else score -= 2.8;
            } else if (responseWindow && state.getAttackersCount() > 0
                    && (containsAny(text, "damage", "destroy", "kill", "remove", "prevent"))) {
                score += 1.7;
            }
            if (state.getPlayer().getHealth() <= 6 && containsAny(text, "heal", "health", "shield", "prevent")) {
                score += 2.0;
            }
            return score;
        }

        private static List<Types.TargetSelection> chooseTargets(
                List<Types.Targeting> groups, Types.GameStateP state, String actorId, String sourceText) {
            List<Types.TargetSelection> result = new ArrayList<>();
            Map<String, Types.CardP> cards = cardsById(state);
            for (Types.Targeting group : groups) {
                List<String> choices = new ArrayList<>(group.getPossibleTargetsList());
                choices.sort(Comparator.comparingDouble((String target) ->
                        targetScore(target, cards, state, actorId,
                                sourceText + " " + group.getTargetMessage())).reversed());
                int min = Math.max(0, group.getMinTargets());
                int max = Math.max(min, group.getMaxTargets());
                int count = Math.min(min, choices.size());
                for (int i = count; i < Math.min(max, choices.size()); i++) {
                    double score = targetScore(choices.get(i), cards, state, actorId,
                            sourceText + " " + group.getTargetMessage());
                    if (score <= 0.0) break;
                    count++;
                }
                if (count == 0) continue;
                Types.TargetSelection.Builder selection = Types.TargetSelection.newBuilder().setId(group.getId());
                for (int i = 0; i < count; i++) selection.addTargets(choices.get(i));
                result.add(selection.build());
            }
            return result;
        }

        private static double targetsScore(List<Types.TargetSelection> selections, Types.GameStateP state,
                                           String actorId, String sourceText) {
            Map<String, Types.CardP> cards = cardsById(state);
            double total = 0.0;
            for (Types.TargetSelection selection : selections) {
                for (String id : selection.getTargetsList()) {
                    total += targetScore(id, cards, state, actorId, sourceText);
                }
            }
            return total;
        }

        private static double targetScore(String id, Map<String, Types.CardP> cards,
                                          Types.GameStateP state, String actorId, String sourceText) {
            String intent = lower(sourceText);
            boolean hostile = isHostileIntent(intent);
            boolean supportive = isSupportiveIntent(intent);
            boolean sacrifice = intent.contains("sacrifice");
            String selfId = state.getPlayer().getId();
            String opponentId = state.getOpponent().getId();

            if (id.equals(selfId) || id.equals(opponentId)) {
                if (hostile) return id.equals(opponentId) ? 5.0 : -6.0;
                if (supportive) return id.equals(selfId) ? 4.5 : -5.0;
                return id.equals(opponentId) ? 0.3 : 0.0;
            }
            Types.CardP target = cards.get(id);
            if (target == null) return 0.0;
            boolean friendly = actorId.equals(target.getController());
            double value = baselineCardValue(target);
            boolean combatParticipant = hasCombat(target)
                    && (!combat(target).getAttackTarget().isEmpty()
                    || !combat(target).getBlockedAttacker().isEmpty());
            if (sacrifice) return friendly ? Math.max(0.2, 5.0 - value) : -5.0;
            if (hostile) {
                if (friendly) return -4.5 - value * 0.35;
                double lethalBonus = knownDamage(intent) >= effectiveHealth(target) ? 2.0 : 0.0;
                return 3.0 + value * 0.24 + lethalBonus + (combatParticipant ? 2.1 : 0.0);
            }
            if (supportive) {
                if (!friendly) return -3.0;
                double score = 2.2 + value * 0.12;
                if (combatParticipant) score += 3.0;
                if (hasCombat(target) && combat(target).getHealth() <= 2) score += 1.0;
                return score;
            }
            return friendly ? value * 0.12 : value * 0.16;
        }

        private static ClientGameMessages.ClientGameMessage selectFrom(ServerGameMessages.SelectFrom request) {
            Types.GameStateP state = request.getGame();
            Types.Targeting targets = request.getTargets();
            Map<String, Types.CardP> cards = cardsById(state);
            addCards(cards, request.getCandidatesList());
            List<String> choices = new ArrayList<>(targets.getPossibleTargetsList());
            String intent = lower(targets.getTargetMessage());
            choices.sort(Comparator.comparingDouble((String id) ->
                    selectValue(id, cards, state, intent)).reversed());
            int min = Math.max(0, targets.getMinTargets());
            int max = Math.max(min, targets.getMaxTargets());
            int count = Math.min(min, choices.size());
            for (int i = count; i < Math.min(max, choices.size()); i++) {
                if (selectValue(choices.get(i), cards, state, intent) <= 0.0) break;
                count++;
            }
            List<String> selected = new ArrayList<>(choices.subList(0, Math.min(count, choices.size())));
            return message().setSelectFromResponse(ClientGameMessages.SelectFromResponse.newBuilder()
                    .setDecisionId(request.getDecisionId())
                    .setMessageType(request.getMessageType()).addAllSelected(selected)).build();
        }

        private static double selectValue(String id, Map<String, Types.CardP> cards,
                                          Types.GameStateP state, String intent) {
            Types.CardP card = cards.get(id);
            if (card == null) {
                if (id.equals(state.getOpponent().getId())) return intent.contains("damage") ? 5.0 : 0.5;
                if (id.equals(state.getPlayer().getId())) return intent.contains("heal") ? 5.0 : 0.0;
                return 0.0;
            }
            double value = baselineCardValue(card);
            boolean friendly = state.getPlayer().getId().equals(card.getController());
            if (containsAny(intent, "discard", "sacrifice", "purge")) return friendly ? 5.0 - value : -5.0;
            if (containsAny(intent, "destroy", "damage", "kill", "remove", "banish", "exile")) {
                return friendly ? -5.0 - value : 3.0 + value + (hasCombat(card) ? combat(card).getAttack() * 0.4 : 0.0);
            }
            if (containsAny(intent, "return to hand", "bounce")) return friendly ? -3.0 : 3.0 + value;
            if (containsAny(intent, "top of", "draw", "choose a card")) return friendly ? value : value * 0.45;
            return friendly ? value * 0.2 : value * 0.25;
        }

        private static ClientGameMessages.ClientGameMessage assignDamage(ServerGameMessages.AssignDamage request) {
            List<String> targets = new ArrayList<>(request.getPossibleTargetsList());
            Types.GameStateP state = request.getGame();
            Map<String, Types.CardP> cards = cardsById(state);
            targets.sort(Comparator.comparingDouble((String id) ->
                    targetScore(id, cards, state, state.getPlayer().getId(), "deal combat damage")).reversed());
            String chosen = null;
            if (request.getTrample()) {
                for (String id : targets) {
                    if (cards.containsKey(id)) {
                        Types.CardP candidate = cards.get(id);
                        if (!candidate.getController().equals(state.getPlayer().getId())
                                && effectiveHealth(candidate) <= request.getTotalDamage()) {
                            chosen = id;
                            break;
                        }
                    }
                }
                if (chosen == null && targets.contains(state.getOpponent().getId())) chosen = state.getOpponent().getId();
            }
            if (chosen == null && !targets.isEmpty()) chosen = targets.get(0);
            ClientGameMessages.AssignDamageResponse.Builder response =
                    ClientGameMessages.AssignDamageResponse.newBuilder()
                            .setDecisionId(request.getDecisionId());
            if (chosen != null) {
                response.addDamageAssignments(Types.DamageAssignment.newBuilder()
                        .setTargetId(chosen).setDamage(Math.max(0, request.getTotalDamage())));
            }
            return message().setAssignDamageResponse(response).build();
        }

        private static Types.Knowledge bestKnowledge(List<Types.Knowledge> options, Types.GameStateP state) {
            Types.Knowledge best = options.isEmpty() ? Types.Knowledge.NONE : options.get(0);
            double bestScore = Double.NEGATIVE_INFINITY;
            Map<Types.Knowledge, Integer> pool = knowledgePool(state.getPlayer());
            for (Types.Knowledge option : options) {
                double score = 0.0;
                for (Types.CardP card : state.getPlayer().getHandList()) {
                    for (Types.KnowledgeGroup need : knowledgeCost(card)) {
                        if (need.getKnowledge() == option && pool.getOrDefault(option, 0) < need.getCount()) {
                            score += baselineCardValue(card) * (pool.getOrDefault(option, 0) + 1 >= need.getCount() ? 1.0 : 0.28);
                        }
                    }
                }
                for (Types.KnowledgeGroup color : state.getPlayer().getDeckColorsList()) {
                    if (color.getKnowledge() == option) score += color.getCount() * 0.08;
                }
                if (score > bestScore) {
                    best = option;
                    bestScore = score;
                }
            }
            return best;
        }

        private static Types.Knowledge bestKnowledgeFromGroups(List<Types.KnowledgeGroup> options,
                                                                Types.GameStateP state) {
            List<Types.Knowledge> colors = new ArrayList<>();
            for (Types.KnowledgeGroup option : options) colors.add(option.getKnowledge());
            return bestKnowledge(colors, state);
        }

        private static ClientGameMessages.ClientGameMessage orderCards(ServerGameMessages.OrderCards request) {
            List<Types.CardP> cards = new ArrayList<>(request.getCardsToOrderList());
            cards.sort(Comparator.comparingDouble(BaselinePolicy::baselineCardValue).reversed());
            List<String> order = new ArrayList<>();
            for (Types.CardP card : cards) order.add(card.getId());
            return message().setOrderCardsResponse(ClientGameMessages.OrderCardsResponse.newBuilder()
                    .setDecisionId(request.getDecisionId()).addAllOrderedCards(order)).build();
        }

        private static ClientGameMessages.ClientGameMessage pickCard(ServerGameMessages.PickCard request) {
            Types.CardP best = null;
            double bestScore = Double.NEGATIVE_INFINITY;
            for (Types.CardP card : request.getCandidatesList()) {
                double score = baselineCardValue(card) + effectScore(card.getDescription());
                if (score > bestScore) {
                    best = card;
                    bestScore = score;
                }
            }
            return best == null ? null : message().setPickCardResponse(
                    ClientGameMessages.PickCardResponse.newBuilder()
                            .setDecisionId(request.getDecisionId()).setPickedCard(best.getId())).build();
        }

        private static ClientGameMessages.ClientGameMessage declareAttackers(Types.GameStateP state) {
            List<Types.CardP> defenders = state.getOpponent().getPlayList();
            ClientGameMessages.SelectAttackers.Builder attacks = ClientGameMessages.SelectAttackers.newBuilder();
            for (Types.CardP attacker : state.getPlayer().getPlayList()) {
                if (!canAttack(attacker) || !hasCombat(attacker)) continue;
                double pressure = combat(attacker).getAttack() * 0.8;
                if (state.getOpponent().getHealth() <= combat(attacker).getAttack()) pressure += 10.0;
                if (has(combat(attacker).getCombatAbilitiesList(), "Trample")) pressure += 0.7;
                if (has(combat(attacker).getCombatAbilitiesList(), "FirstStrike")) pressure += 0.7;

                double worstTrade = 0.0;
                for (Types.CardP defender : defenders) {
                    if (!canPotentiallyBlock(defender, attacker)) continue;
                    boolean attackerDies = baselineWouldDieInCombat(attacker, defender);
                    boolean defenderDies = baselineWouldDieInCombat(defender, attacker);
                    if (attackerDies && !defenderDies) {
                        worstTrade = Math.max(worstTrade, baselineCardValue(attacker) * 0.75);
                    } else if (attackerDies) {
                        worstTrade = Math.max(worstTrade,
                                (baselineCardValue(attacker) - baselineCardValue(defender)) * 0.45);
                    }
                }
                if (pressure - worstTrade > 0.4) {
                    attacks.addAttackers(Types.AttackerAssignment.newBuilder()
                            .setAttackerId(attacker.getId())
                            .setAttacksTo(state.getOpponent().getId()));
                }
            }
            return message().setSelectAttackers(attacks).build();
        }

        private static ClientGameMessages.ClientGameMessage declareBlockers(Types.GameStateP state) {
            List<Pair> pairs = new ArrayList<>();
            for (Types.CardP blocker : state.getPlayer().getPlayList()) {
                if (!canBlock(blocker) || !hasCombat(blocker)) continue;
                for (String attackerId : combat(blocker).getPossibleBlockTargetsList()) {
                    Types.CardP attacker = findCard(state.getOpponent().getPlayList(), attackerId);
                    if (attacker == null || !hasCombat(attacker)) continue;
                    pairs.add(new Pair(blocker, attacker, blockScore(blocker, attacker, state)));
                }
            }
            pairs.sort(Comparator.comparingDouble((Pair pair) -> pair.score).reversed());
            Set<String> usedBlockers = new HashSet<>();
            Set<String> blockedAttackers = new HashSet<>();
            ClientGameMessages.SelectBlockers.Builder blocks = ClientGameMessages.SelectBlockers.newBuilder();
            for (Pair pair : pairs) {
                if (pair.score <= 0.0 || usedBlockers.contains(pair.blocker.getId())
                        || blockedAttackers.contains(pair.attacker.getId())) continue;
                usedBlockers.add(pair.blocker.getId());
                blockedAttackers.add(pair.attacker.getId());
                blocks.addBlockers(Types.BlockerAssignment.newBuilder()
                        .setBlockerId(pair.blocker.getId()).setBlockedBy(pair.attacker.getId()));
            }
            return message().setSelectBlockers(blocks).build();
        }

        private static double blockScore(Types.CardP blocker, Types.CardP attacker, Types.GameStateP state) {
            boolean attackerDies = baselineWouldDieInCombat(attacker, blocker);
            boolean blockerDies = baselineWouldDieInCombat(blocker, attacker);
            double score = combat(attacker).getAttack() * 0.65;
            if (has(combat(attacker).getCombatAbilitiesList(), "Trample")) {
                score = Math.max(0.0, combat(attacker).getAttack() - effectiveHealth(blocker)) * 0.45;
            }
            if (state.getPlayer().getHealth() <= combat(attacker).getAttack()) score += 6.0;
            if (attackerDies) score += baselineCardValue(attacker) * 0.72;
            if (blockerDies) score -= baselineCardValue(blocker) * 0.78;
            if (!attackerDies && !blockerDies) {
                score += Math.min(combat(blocker).getAttack(), effectiveHealth(attacker)) * 0.15;
            }
            return score;
        }

        private static boolean baselineWouldDieInCombat(Types.CardP target, Types.CardP source) {
            if (!hasCombat(target) || !hasCombat(source)) return false;
            int targetHealth = effectiveHealth(target);
            int sourceHealth = effectiveHealth(source);
            int targetDamage = combat(source).getAttack();
            int sourceDamage = combat(target).getAttack();
            boolean targetDead = false;
            boolean sourceDead = false;
            boolean targetFirst = has(combat(target).getCombatAbilitiesList(), "FirstStrike");
            boolean sourceFirst = has(combat(source).getCombatAbilitiesList(), "FirstStrike");

            if (targetFirst && sourceFirst) {
                targetDead = baselineDiesFrom(source, targetHealth, targetDamage);
                sourceDead = baselineDiesFrom(target, sourceHealth, sourceDamage);
            } else if (targetFirst) {
                sourceDead = baselineDiesFrom(target, sourceHealth, sourceDamage);
                if (!sourceDead) targetDead = baselineDiesFrom(source, targetHealth, targetDamage);
            } else if (sourceFirst) {
                targetDead = baselineDiesFrom(source, targetHealth, targetDamage);
                if (!targetDead) sourceDead = baselineDiesFrom(target, sourceHealth, sourceDamage);
            }
            if (!targetDead && !sourceDead) {
                targetDead = baselineDiesFrom(source, targetHealth, targetDamage);
                sourceDead = baselineDiesFrom(target, sourceHealth, sourceDamage);
            }
            return targetDead;
        }

        private static boolean baselineDiesFrom(Types.CardP source, int health, int damage) {
            return (has(combat(source).getCombatAbilitiesList(), "Deadly") && damage > 0) || damage >= health;
        }

        private static double baselineCardValue(Types.CardP card) {
            double value = 1.6 + effectScore(card.getDescription()) * 0.48 + cardCost(card) * 0.24;
            if (isUnit(card) && hasCombat(card)) {
                value += combat(card).getAttack() * 0.72 + combat(card).getHealth() * 0.52
                        + combat(card).getShield() * 0.28
                        + baselineCombatAbilityValue(combat(card).getCombatAbilitiesList());
            }
            if (card.getTypesList().contains("Asset")) value += 1.2;
            return value;
        }

        private static double baselineCombatAbilityValue(List<String> abilities) {
            double value = 0.0;
            if (has(abilities, "Evasive")) value += 1.5;
            if (has(abilities, "Trample")) value += 1.1;
            if (has(abilities, "FirstStrike")) value += 1.0;
            if (has(abilities, "Deadly")) value += 1.5;
            if (has(abilities, "Lifelink") || has(abilities, "Drain")) value += 1.0;
            if (has(abilities, "Vigilance")) value += 0.8;
            if (has(abilities, "Blitz")) value += 0.5;
            return value;
        }
    }

    // =========================================================================
    // Shared OMEN Mechanics & Evaluation Helpers (Pure Snapshot Functions)
    // =========================================================================

    static double cardValue(Types.CardP card) {
        double value = 1.5 + effectScore(card.getDescription()) * 0.50 + cardCost(card) * 0.20;
        if (isUnit(card) && hasCombat(card)) {
            value += combat(card).getAttack() * 0.80 + combat(card).getHealth() * 0.54
                    + combat(card).getShield() * 0.36
                    + combatAbilityValue(card);
        }
        if (card.getTypesList().contains("Asset")) {
            value += 1.4;
            if (hasKeyword(card, "Transform") || card.hasTransforming()) value += 1.4;
        }
        // Dual-color Set 2 hybrid cards carry slightly higher intrinsic payoff value
        int distinctColors = 0;
        for (Types.KnowledgeGroup kg : knowledgeCost(card)) {
            if (kg.getKnowledge() != Types.Knowledge.NONE && kg.getCount() > 0) distinctColors++;
        }
        if (distinctColors >= 2) {
            value += 0.75;
        }
        return value;
    }

    static double threatValue(Types.CardP card) {
        double value = cardValue(card);
        if (isUnit(card) && hasCombat(card)) {
            value += combat(card).getAttack() * 0.25;
            if (hasKeyword(card, "Evasive") || hasKeyword(card, "Unblockable")) value += 1.2;
            if (hasKeyword(card, "Deadly")) value += 0.9;
            if (hasKeyword(card, "Command")) value += 1.4;
            if (hasKeyword(card, "Transform") || card.hasTransforming()) value += 1.3;
            if (hasKeyword(card, "Shrapnel")) value += 1.1;
        }
        return value;
    }

    private static double combatAbilityValue(Types.CardP card) {
        double value = 0.0;
        if (hasKeyword(card, "Evasive")) value += 1.8;
        if (hasKeyword(card, "Unblockable")) value += 2.2;
        if (hasKeyword(card, "Trample")) value += 1.2;
        if (hasKeyword(card, "FirstStrike")) value += 1.25;
        if (hasKeyword(card, "Deadly")) value += 1.75;
        if (hasKeyword(card, "Lifelink") || hasKeyword(card, "Drain")) value += 1.25;
        if (hasKeyword(card, "Vigilance")) value += 1.05;
        if (hasKeyword(card, "Blitz")) value += 0.75;
        if (hasKeyword(card, "Retaliate")) value += 1.2;
        if (hasKeyword(card, "Killer")) value += 1.5;
        if (hasKeyword(card, "Command")) value += 1.4;
        if (hasKeyword(card, "Transform") || card.hasTransforming()) value += 1.1;
        if (hasKeyword(card, "Shrapnel")) value += 1.35;
        for (Types.KeywordP kw : card.getNumberedKeywordsList()) {
            if ("Shrapnel".equalsIgnoreCase(kw.getName())) {
                value += 0.95 + kw.getValue() * 0.45;
            }
        }
        return value;
    }

    public static double effectScore(String text) {
        String value = lower(text);
        double score = 0.0;
        if (containsAny(value, "draw", "look at the top", "search your deck", "forecast", "insight")) score += 3.1;
        if (containsAny(value, "destroy", "kill", "banish", "exile", "remove from play")) score += 3.4;
        if (containsAny(value, "counter", "cancel", "negate")) score += 3.2;
        if (containsAny(value, "deal damage", "deals damage", "damage to", "shrapnel")) score += 2.6;
        if (containsAny(value, "return to hand", "put on top of", "discard", "displace")) score += 2.3;
        if (containsAny(value, "lockdown", "lien")) score += 2.2;
        if (containsAny(value, "summon", "create a", "put a unit", "mobilize")) score += 2.8;
        if (containsAny(value, "gain essence", "add essence", "max essence",
                "gain energy", "add energy", "max energy")) score += 2.1;
        if (containsAny(value, "shield", "prevent", "heal", "health")) score += 1.6;
        if (containsAny(value, "attack", "first strike", "trample", "evasive", "deadly",
                "buff", "boost", "strengthen", "until end of turn", "gets +", "gains +", "adapt")) score += 1.5;
        if (containsAny(value, "for each", "all units", "each unit", "each enemy")) score += 1.4;
        return score;
    }

    /**
     * Accurate OMEN combat mortality check:
     * - Shield absorbs damage BEFORE health.
     * - Deadly ONLY kills when damage actually penetrates Shield (damage > target.shield).
     * - FirstStrike resolves before regular combat damage.
     */
    static boolean wouldDieInCombat(Types.CardP target, Types.CardP source) {
        if (!hasCombat(target) || !hasCombat(source)) return false;
        int targetDamage = Math.max(0, combat(source).getAttack());
        int sourceDamage = Math.max(0, combat(target).getAttack());
        boolean targetDead = false;
        boolean sourceDead = false;
        boolean targetFirst = hasKeyword(target, "FirstStrike");
        boolean sourceFirst = hasKeyword(source, "FirstStrike");

        if (targetFirst && sourceFirst) {
            targetDead = diesFrom(target, source, targetDamage);
            sourceDead = diesFrom(source, target, sourceDamage);
        } else if (targetFirst) {
            sourceDead = diesFrom(source, target, sourceDamage);
            if (!sourceDead) targetDead = diesFrom(target, source, targetDamage);
        } else if (sourceFirst) {
            targetDead = diesFrom(target, source, targetDamage);
            if (!targetDead) sourceDead = diesFrom(source, target, sourceDamage);
        } else {
            targetDead = diesFrom(target, source, targetDamage);
            sourceDead = diesFrom(source, target, sourceDamage);
        }
        return targetDead;
    }

    static boolean diesFrom(Types.CardP target, Types.CardP source, int damage) {
        if (damage <= 0 || !hasCombat(target)) return false;
        int shield = Math.max(0, combat(target).getShield());
        int health = Math.max(0, combat(target).getHealth());
        int damageAfterShield = Math.max(0, damage - shield);
        if (damageAfterShield <= 0) return false;
        return hasKeyword(source, "Deadly") || damageAfterShield >= health;
    }

    private static boolean canPotentiallyBlock(Types.CardP blocker, Types.CardP attacker) {
        if (blocker.getDepleted() || !hasCombat(blocker) || !hasCombat(attacker)) return false;
        if (hasKeyword(attacker, "Unblockable")) return false;
        return !hasKeyword(attacker, "Evasive")
                || hasKeyword(blocker, "Evasive")
                || hasKeyword(blocker, "Reach");
    }

    private static boolean hasKeyword(Types.CardP card, String keyword) {
        if (card.getAbilityKeywordsList().contains(keyword)) return true;
        if (hasCombat(card) && combat(card).getCombatAbilitiesList().contains(keyword)) return true;
        for (Types.KeywordP nk : card.getNumberedKeywordsList()) {
            if (nk.getName().equals(keyword)) return true;
        }
        return false;
    }

    private static int numberedKeywordValue(Types.CardP card, String keyword) {
        for (Types.KeywordP nk : card.getNumberedKeywordsList()) {
            if (nk.getName().equals(keyword)) return Math.max(0, nk.getValue());
        }
        return 0;
    }

    private static boolean isFastCard(Types.CardP card) {
        return card.getTypesList().contains("Fast")
                || card.getSubtypesList().contains("Fast")
                || lower(card.getDescription()).contains("fast");
    }

    private static boolean hasPlayableFastCard(List<Types.CardP> hand) {
        for (Types.CardP c : hand) {
            if (canPlay(c) && isFastCard(c)) return true;
        }
        return false;
    }

    private static boolean isImmediateLethalSpell(Types.CardP card, int oppEffectiveLife) {
        if (!canPlay(card) || isUnit(card)) return false;
        String text = lower(card.getDescription());
        if (!containsAny(text, "damage")) return false;
        int dmg = knownDamage(text);
        if (dmg < oppEffectiveLife) return false;
        for (Types.Targeting group : playTargets(card)) {
            for (String tid : group.getPossibleTargetsList()) {
                // Player IDs are not card IDs, or any burn hitting opponent directly.
                if (tid != null && !tid.isEmpty()) return true;
            }
        }
        return false;
    }

    private static boolean targetsIncludeEnemyBlocker(List<Types.TargetSelection> selections, Types.GameStateP state) {
        Map<String, Types.CardP> oppPlay = new HashMap<>();
        for (Types.CardP c : state.getOpponent().getPlayList()) oppPlay.put(c.getId(), c);
        for (Types.TargetSelection sel : selections) {
            for (String tid : sel.getTargetsList()) {
                Types.CardP c = oppPlay.get(tid);
                if (c != null && isUnit(c) && !c.getDepleted()) return true;
            }
        }
        return false;
    }

    private static boolean canSatisfyRequiredTargets(List<Types.Targeting> groups) {
        for (Types.Targeting g : groups) {
            if (g.getMinTargets() > g.getPossibleTargetsCount()) return false;
        }
        return true;
    }

    private static boolean targetsSatisfyMinimums(
            List<Types.Targeting> groups, List<Types.TargetSelection> selections) {
        Map<String, Integer> chosenByGroup = new HashMap<>();
        for (Types.TargetSelection sel : selections) {
            chosenByGroup.put(sel.getId(), sel.getTargetsCount());
        }
        for (Types.Targeting g : groups) {
            int count = chosenByGroup.getOrDefault(g.getId(), 0);
            if (count < g.getMinTargets() || (g.getMaxTargets() > 0 && count > g.getMaxTargets())) {
                return false;
            }
        }
        return true;
    }

    private static boolean lacksKnowledge(Types.CardP card, Map<Types.Knowledge, Integer> pool) {
        for (Types.KnowledgeGroup need : knowledgeCost(card)) {
            if (need.getKnowledge() != Types.Knowledge.NONE
                    && pool.getOrDefault(need.getKnowledge(), 0) < need.getCount()) {
                return true;
            }
        }
        return false;
    }

    private static boolean lacksKnowledgeWithBonus(
            Types.CardP card, Map<Types.Knowledge, Integer> pool, Types.Knowledge bonus) {
        for (Types.KnowledgeGroup need : knowledgeCost(card)) {
            if (need.getKnowledge() == Types.Knowledge.NONE) continue;
            int have = pool.getOrDefault(need.getKnowledge(), 0)
                    + (need.getKnowledge() == bonus ? 1 : 0);
            if (have < need.getCount()) return true;
        }
        return false;
    }

    private static int countReadyAttackers(List<Types.CardP> playList) {
        int count = 0;
        for (Types.CardP card : playList) {
            if (isUnit(card) && hasCombat(card) && !card.getDepleted()
                    && !combat(card).getDeploying() && !hasKeyword(card, "Defender")
                    && combat(card).getAttack() > 0) {
                count++;
            }
        }
        return count;
    }

    private static int effectivePlayerLife(Types.Player player) {
        return Math.max(0, player.getHealth()) + Math.max(0, player.getShield());
    }

    private static Candidate better(Candidate current, Candidate next) {
        return current == null || next.score > current.score ? next : current;
    }

    private static int knownDamage(String text) {
        Matcher matcher = NUMBER.matcher(text);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    private static boolean isUnit(Types.CardP card) {
        return card.getTypesList().contains("Unit");
    }

    private static boolean canPlay(Types.CardP card) {
        return card.hasPlayable() && card.getPlayable().getCanPlay();
    }

    private static boolean canStudy(Types.CardP card) {
        return card.hasStudiable() && card.getStudiable().getCanStudy();
    }

    private static boolean canActivate(Types.CardP card) {
        return card.hasActivatable() && card.getActivatable().getCanActivate();
    }

    private static boolean canAttack(Types.CardP card) {
        return card.hasDamagable() && card.getDamagable().getCanAttack();
    }

    private static boolean canBlock(Types.CardP card) {
        return card.hasDamagable() && card.getDamagable().getCanBlock();
    }

    private static boolean hasCombat(Types.CardP card) {
        return card.hasDamagable() && card.getDamagable().hasCombat();
    }

    private static Types.Combat combat(Types.CardP card) {
        return card.getDamagable().getCombat();
    }

    private static String playableCost(Types.CardP card) {
        return card.getPlayable().getCost();
    }

    private static List<Types.KnowledgeGroup> knowledgeCost(Types.CardP card) {
        return card.getPlayable().getKnowledgeCostList();
    }

    private static List<Types.Targeting> playTargets(Types.CardP card) {
        return card.getPlayable().getPlayTargetsList();
    }

    private static List<Types.TargetingAbility> activateTargets(Types.CardP card) {
        return card.getActivatable().getActivateTargetsList();
    }

    private static int cardCost(Types.CardP card) {
        try {
            return Math.max(0, Integer.parseInt(playableCost(card)));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    static int effectiveHealth(Types.CardP card) {
        return hasCombat(card)
                ? Math.max(0, combat(card).getHealth()) + Math.max(0, combat(card).getShield())
                : Integer.MAX_VALUE;
    }

    private static int countUnits(List<Types.CardP> cards) {
        int count = 0;
        for (Types.CardP card : cards) if (isUnit(card)) count++;
        return count;
    }

    private static Map<Types.Knowledge, Integer> knowledgePool(Types.Player player) {
        Map<Types.Knowledge, Integer> result = new HashMap<>();
        for (Types.KnowledgeGroup group : player.getKnowledgePoolList()) {
            result.put(group.getKnowledge(), group.getCount());
        }
        return result;
    }

    /**
     * Indexes ONLY viewer-visible cards from the authoritative {@link Types.GameStateP} snapshot.
     * {@code state.getOpponent().getHandList()} is already filtered by the engine to ONLY
     * OMEN-REVEAL-001 authorized reveals and never contains hidden cards.
     */
    private static Map<String, Types.CardP> cardsById(Types.GameStateP state) {
        Map<String, Types.CardP> result = new HashMap<>();
        addCards(result, state.getPlayer().getHandList());
        addCards(result, state.getPlayer().getPlayList());
        addCards(result, state.getPlayer().getDiscardPileList());
        addCards(result, state.getOpponent().getHandList());
        addCards(result, state.getOpponent().getPlayList());
        addCards(result, state.getOpponent().getDiscardPileList());
        addCards(result, state.getStackList());
        return result;
    }

    private static void addCards(Map<String, Types.CardP> map, List<Types.CardP> cards) {
        for (Types.CardP card : cards) map.put(card.getId(), card);
    }

    private static Types.CardP findCard(List<Types.CardP> cards, String id) {
        for (Types.CardP card : cards) if (card.getId().equals(id)) return card;
        return null;
    }

    private static boolean has(List<String> values, String expected) {
        return values.contains(expected);
    }

    private static boolean isHostileIntent(String intent) {
        return containsAny(intent, "damage", "destroy", "kill", "banish", "exile",
                "discard", "weaken", "return to hand", "remove", "sacrifice", "counter", "cancel", "negate");
    }

    private static boolean isSupportiveIntent(String intent) {
        return containsAny(intent, "heal", "gain health", "give", "add", "increase",
                "protect", "shield", "prevent", "buff", "ready", "strengthen", "gains +",
                "gets +", "boost", "power");
    }

    private static boolean isCounterIntent(String intent) {
        return containsAny(intent, "counter", "cancel", "negate");
    }

    private static boolean isCombatTrick(String text) {
        return containsAny(text, "combat", "attack", "block", "first strike", "trample",
                "evasive", "deadly", "prevent", "shield", "damage", "heal", "health",
                "buff", "boost", "strengthen", "until end of turn", "gets +", "gain +", "gains +");
    }

    private static boolean isPureCombatTrick(String text) {
        return containsAny(text, "until end of turn", "prevent")
                && !containsAny(text, "draw", "summon", "create a", "destroy", "kill", "banish", "damage");
    }

    private static boolean isStackResponse(String text) {
        return containsAny(text, "counter", "cancel", "negate", "destroy", "damage", "kill",
                "banish", "exile", "remove", "prevent", "return to hand", "bounce", "shield",
                "heal", "combat", "attack", "block", "first strike", "trample", "evasive",
                "deadly", "buff", "boost", "strengthen", "until end of turn", "gets +", "gain +", "gains +");
    }

    private static boolean containsAny(String text, String... terms) {
        for (String term : terms) if (text.contains(term)) return true;
        return false;
    }

    private static String lower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }

    private static ClientGameMessages.ClientGameMessage.Builder message() {
        return ClientGameMessages.ClientGameMessage.newBuilder();
    }

    private static final class Candidate {
        private final double score;
        private final ClientGameMessages.ClientGameMessage message;

        private Candidate(double score, ClientGameMessages.ClientGameMessage message) {
            this.score = score;
            this.message = message;
        }
    }

    private static final class Pair {
        private final Types.CardP blocker;
        private final Types.CardP attacker;
        private final double score;

        private Pair(Types.CardP blocker, Types.CardP attacker, double score) {
            this.blocker = blocker;
            this.attacker = attacker;
            this.score = score;
        }
    }
}
