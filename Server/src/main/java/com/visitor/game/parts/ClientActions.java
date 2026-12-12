package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.AttackerAssignment;
import com.visitor.protocol.Types.BlockerAssignment;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.visitor.game.IllegalGameActionException.parseId;
import static com.visitor.game.IllegalGameActionException.require;
import static com.visitor.protocol.Types.Phase.*;

/**
 * Authoritative entry points for commands from players and AIs. Each method checks identity,
 * initiative, zone, timing, and target legality before mutating match state.
 */
public class ClientActions extends Actions {

    // ── TurnManager Collaborator Delegates ──
    protected final TurnManager turnManager = new TurnManager(this);

    public void changePhase() { turnManager.changePhase(); }
    protected final boolean repayDebtAtTurnStart(UUID player) { return turnManager.repayDebtAtTurnStart(player); }

    private void requirePlayer(UUID playerId) {
        require(!ended, "Match has ended");
        require(playerId != null && players.containsKey(playerId), "Unknown player");
        require(pendingDecision == null && !hasSuspendedParentOperation(),
                "Pending decision must be resolved first");
    }

    private void requireActivePlayer(UUID playerId) {
        requirePlayer(playerId);
        require(playerId.equals(activePlayer), "Player does not have initiative");
    }

    private Card requireOwnedCard(UUID playerId, UUID cardId, Zone zone) {
        requirePlayer(playerId);
        Card card = getCard(cardId);
        require(card != null && playerId.equals(card.controller) && card.zone == zone
                && getZone(playerId, zone).contains(card), "Card is not controlled by this player in " + zone);
        return card;
    }

    /**
     * Validate the full play before extracting a card from hand. withCost=false is reserved for
     * trusted card effects; the wire protocol can request only a paid or credited free play.
     */
    public void playCard(UUID playerId, UUID cardId, boolean withCost, boolean useFreePlay,
                         Arraylist<Types.TargetSelection> targets) {
        if (withCost) {
            requireActivePlayer(playerId);
        }
        Card card = requireOwnedCard(playerId, cardId, Zone.Hand);
        require(card.isPlayable(), "Card has no playable property");
        if (useFreePlay) {
            require(withCost && getPlayer(playerId).hasFreePlayCredit(),
                    "No free play is available");
        } else if (withCost) {
            require(hasEnergy(playerId, card.getCost()), "Not enough essence");
        }
        require(card.canPlay(withCost), "Card cannot be played now");
        card.validatePlayableTargets(targets);
        // All command validation precedes target storage, extraction, costs and events.
        com.visitor.game.Player player = getPlayer(playerId);
        int handIndex = player.hand.indexOf(card);
        int regularBefore = player.getRegularEnergy();
        int turnlyBefore = player.getTurnlyEnergy();
        int essencePaid = withCost && !useFreePlay ? card.getCost() : 0;
        java.util.Map<UUID, java.util.Set<UUID>> visibilityBefore = snapshotCardVisibility();
        try {
            card.setPlayableTargets(targets);
            extractCard(cardId);
            card.play(withCost && !useFreePlay);
        } catch (RuntimeException | Error failure) {
            card.clearPlayableTargets();
            if (!ended && card.zone == Zone.None && !stack.contains(card) && getCard(cardId) == null) {
                if (withCost && !useFreePlay) {
                    if (player.getTurnlyEnergy() < turnlyBefore) {
                        player.addEnergy(turnlyBefore - player.getTurnlyEnergy(), true);
                    }
                    if (player.getRegularEnergy() < regularBefore) {
                        player.addEnergy(regularBefore - player.getRegularEnergy(), false);
                    }
                }
                card.zone = Zone.Hand;
                int bounded = Math.max(0, Math.min(handIndex, player.hand.size()));
                player.hand.add(bounded, card);
                restoreCardVisibility(visibilityBefore);
            }
            throw failure;
        }
        if (useFreePlay) player.useFreePlayCredit();
        card.clearImpulseFlag();
        card.clearCostTax();
        publishFact(new com.visitor.game.events.TypedFacts.CardPlayed(
                com.visitor.game.events.EventId.fresh(),
                new com.visitor.game.events.EventCause(com.visitor.game.events.EventCause.Kind.ACTION, card.getId(), null),
                liveEventCoordinator.nextFactSequence(), card.getId(), card.controller, essencePaid), true);
        activePlayer = getOpponentId(playerId);
    }

    public void playCard(UUID playerId, UUID cardId, Arraylist<Types.TargetSelection> targets) {
        playCard(playerId, cardId, true, false, targets);
    }

    public void playCard(UUID playerId, UUID cardId, boolean useFreePlay, Arraylist<Types.TargetSelection> targets) {
        playCard(playerId, cardId, true, useFreePlay, targets);
    }

    public void playCardWithoutCost(UUID playerId, UUID cardId, Arraylist<Types.TargetSelection> targets) {
        playCard(playerId, cardId, false, false, targets);
    }

    public void activateCard(UUID playerId, UUID cardId, UUID abilityId, Arraylist<Types.TargetSelection> targets) {
        requireActivePlayer(playerId);
        Card card = requireOwnedCard(playerId, cardId, Zone.Play);
        require(card.canActivate(abilityId), "Selected ability cannot be activated now");
        card.validateActivatableTargets(abilityId, targets);
        try {
            card.setActivatableTargets(abilityId, targets);
            card.activate(abilityId);
        } catch (RuntimeException | Error failure) {
            card.clearActivatableTargets();
            throw failure;
        }
        activePlayer = getOpponentId(playerId);
    }

    /** Non-regular studies are reserved for trusted rule effects. */
    public void studyCard(UUID playerId, UUID cardId, boolean regular, CounterMap<Types.Knowledge> knowledge) {
        if (regular) {
            requireActivePlayer(playerId);
        }
        Card card = requireOwnedCard(playerId, cardId, Zone.Hand);
        require(knowledge != null && card.isStudiable() && (!regular || card.canStudy()),
                "Card cannot be studied now");
        CounterMap<Types.Knowledge> effectiveKnowledge = knowledge;
        if (regular) {
            if (card.knowledge.isEmpty()) {
                require(effectiveKnowledge.isEmpty(), "This card does not offer a knowledge choice");
            } else {
                if (effectiveKnowledge.isEmpty() && card.types.contains(Card.CardType.Tome) && card.knowledge.size() == 1) {
                    Types.Knowledge sole = card.knowledge.keySet().iterator().next();
                    effectiveKnowledge = new CounterMap<>(sole, 1);
                }
                require(effectiveKnowledge.size() == 1, "Choose one knowledge offered by the card");
                Types.Knowledge selected = effectiveKnowledge.keySet().iterator().next();
                require(selected != null && card.knowledge.getOrDefault(selected, 0) > 0
                        && Integer.valueOf(1).equals(effectiveKnowledge.get(selected)), "Invalid study knowledge");
            }
        }
        // A voluntary study interrupts consecutive passes, even without a stack item.
        if (regular) passCount = 0;
        card.study(getPlayer(playerId), regular, effectiveKnowledge);
        getPlayer(playerId).registerStudy();
        publishFact(new com.visitor.game.events.TypedFacts.CardStudied(
                com.visitor.game.events.EventId.fresh(),
                new com.visitor.game.events.EventCause(com.visitor.game.events.EventCause.Kind.ACTION, card.getId(), null),
                liveEventCoordinator.nextFactSequence(), playerId, card.getId()), regular);
    }

    public void pass(UUID playerId) {
        requireActivePlayer(playerId);
        require(canPlayFast(playerId), "Cannot pass in this phase");
        // Two consecutive passes either resolve the top stack item or move to the next phase.
        passCount++;
        if (passCount == 2) {
            if (!stack.isEmpty() || hasPendingTypedStackItems()) {
                resolveStack();
            } else {
                changePhase();
            }
        } else {
            activePlayer = getOpponentId(playerId);
        }
    }

    public void redraw(UUID playerId) {
        requireActivePlayer(playerId);
        require(phase == REDRAW, "Redraw is only allowed during opening-hand selection");
        getPlayer(playerId).redraw();
    }

    public void keep(UUID playerId) {
        requireActivePlayer(playerId);
        require(phase == REDRAW, "Keep is only allowed during opening-hand selection");
        passCount++;
        if (passCount == 2) {
            changePhase();
        } else {
            activePlayer = getOpponentId(playerId);
        }
    }

    public void selectAttackers(UUID playerId, AttackerAssignment[] assignments) {
        requireActivePlayer(playerId);
        require(canAttack(playerId) && assignments != null, "Cannot declare attackers now");
        // Build and validate the entire declaration before marking any attacker as committed.
        Map<Card, UUID> declared = new LinkedHashMap<>();
        for (AttackerAssignment assignment : assignments) {
            require(assignment != null, "Invalid attacker assignment");
            Card attacker = requireOwnedCard(playerId, parseId(assignment.getAttackerId()), Zone.Play);
            UUID targetId = parseId(assignment.getAttacksTo());
            // Ordinary declarations target the opposing player; Killer is a separate ability.
            boolean enemyTarget = getOpponentId(playerId).equals(targetId);
            require(attacker.canAttack() && !declared.containsKey(attacker) && enemyTarget,
                    "Illegal or repeated attacker/attack target");
            declared.put(attacker, targetId);
        }
        java.util.List<UUID> attackingIds = new java.util.ArrayList<>();
        declared.forEach((card, target) -> {
            card.setAttacking(target);
            card.markAttackedThisTurn();
            recordUnitAttack(playerId);
            attackers.add(card.getId());
            attackingIds.add(card.getId());
        });
        publishFact(new com.visitor.game.events.TypedFacts.AttackersDeclared(
                com.visitor.game.events.EventId.fresh(),
                new com.visitor.game.events.EventCause(com.visitor.game.events.EventCause.Kind.COMBAT, null, null),
                liveEventCoordinator.nextFactSequence(), attackingIds), true);
        changePhase();
    }

    public void selectBlockers(UUID playerId, BlockerAssignment[] assignments) {
        requireActivePlayer(playerId);
        require(canBlock(playerId) && assignments != null, "Cannot declare blockers now");
        // Duplicate blockers and duplicate blocked attackers are rejected as one atomic command.
        Map<Card, Card> declared = new LinkedHashMap<>();
        Set<UUID> blockedAttackers = new HashSet<>();
        for (BlockerAssignment assignment : assignments) {
            require(assignment != null, "Invalid blocker assignment");
            Card blocker = requireOwnedCard(playerId, parseId(assignment.getBlockerId()), Zone.Play);
            UUID attackerId = parseId(assignment.getBlockedBy());
            Card attacker = getCard(attackerId);
            require(attacker != null && attacker.zone == Zone.Play && attackers.contains(attackerId)
                    && getOpponentId(playerId).equals(attacker.controller) && attacker.isAttacking(),
                    "Block target is not an attacking enemy");
            require(blocker.canBlock() && blocker.canBlock(attacker) && !declared.containsKey(blocker)
                    && blockedAttackers.add(attackerId), "Illegal or repeated blocker assignment");
            declared.put(blocker, attacker);
        }
        declared.forEach((blocker, attacker) -> {
            attacker.addBlocker(blocker.getId());
            blocker.setBlocking(attacker.getId());
            blockers.add(blocker.getId());
        });
        // Shrapnel N: when blocked, deal N damage to the defending player.
        for (Map.Entry<Card, Card> entry : declared.entrySet()) {
            if (ended) break;
            Card attacker = entry.getValue();
            int shrapnel = attacker.getKeywordValue(Card.Keyword.Shrapnel);
            if (shrapnel > 0 && attacker.zone == Zone.Play) {
                dealDamage(attacker.getId(), playerId, shrapnel);
            }
        }
        if (!ended) changePhase();
    }
}
