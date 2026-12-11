package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.game.events.PendingOptionalReplacement;
import com.visitor.helpers.Arraylist;
import com.visitor.protocol.Types;

import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Explicit authoritative match-state and player-perspective privacy invariants for {@link Game}.
 *
 * <p>Validates global card identity uniqueness, container-to-zone and container-to-controller
 * consistency, bidirectional battlefield attachment integrity, trigger-registry consistency,
 * unified stack ordering, resource/counter/stat non-negativity, initiative and pending-decision
 * legality, combat roster validity, and perspective information hiding.
 */
public final class MatchStateInvariants {

    private MatchStateInvariants() {
    }

    /**
     * Validate structural, identity, zone, ownership/controller, attachment, resource, initiative,
     * pending-decision, stack, and combat-roster invariants on {@code game}.
     *
     * @throws IllegalStateException if any match-state invariant is violated
     */
    public static void validate(Game game) {
        require(game != null, "Game instance is null");
        require(game.id != null, "Match ID is null");
        require(game.players != null, "Players map is null");
        require(game.stack != null, "Stack container is null");
        require(game.liveEventCoordinator != null, "LiveEventCoordinator is null");
        require(game.attackers != null, "Attackers list is null");
        require(game.blockers != null, "Blockers list is null");
        require(game.history != null, "History list is null");
        require(game.connections != null, "Connections map is null");
        require(game.lastMessages != null, "Last messages map is null");
        require(game.getCostPaymentDepth() >= 0, "Negative cost payment depth");

        if (game.players.isEmpty()) {
            require(game.stack.isEmpty(), "Pre-setup match has non-empty stack");
            require(game.currentlyResolving == null, "Pre-setup match has resolving card");
            require(game.pendingDecision == null, "Pre-setup match has pending decision");
            require(game.attackers.isEmpty() && game.blockers.isEmpty(),
                    "Pre-setup match has combat participants");
            require(game.passCount == 0 && game.turnCount == 0,
                    "Pre-setup match has non-zero pass or turn count");
            require(game.liveEventCoordinator.observerBucketsView().isEmpty()
                    && game.liveEventCoordinator.pendingDeregisterView().isEmpty(),
                    "Pre-setup match has registered observers");
            return;
        }

        require(game.players.size() == 2,
                "Initialized match must have exactly 2 players, found " + game.players.size());

        Set<Player> seenPlayerInstances = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Map.Entry<UUID, Player> entry : game.players.entrySet()) {
            UUID key = entry.getKey();
            Player player = entry.getValue();
            require(key != null, "Null player UUID key");
            require(player != null, "Null Player instance for " + key);
            require(seenPlayerInstances.add(player), "Duplicate Player reference in players map");
            require(key.equals(player.getId()), "Player map key does not match Player.getId()");
            require(player.game == game, "Player belongs to a different Game instance");
            require(player.username != null, "Player username is null");
            require(player.deck != null, "Player deck is null");
            require(player.hand != null, "Player hand is null");
            require(player.playArea != null, "Player playArea is null");
            require(player.discardPile != null, "Player discardPile is null");
            require(player.knowledgePool != null, "Player knowledgePool is null");
            require(player.damagable != null, "Player damagable is null");
            require(player.clock != null, "Player clock is null");
        }

        // Turn, initiative, phase, and pending-decision invariants.
        require(game.turnPlayer != null && game.players.containsKey(game.turnPlayer),
                "Invalid or missing turnPlayer");
        require(game.activePlayer != null && game.players.containsKey(game.activePlayer),
                "Invalid or missing activePlayer");
        require(game.phase != null
                        && game.phase != Types.Phase.NOPHASE
                        && game.phase != Types.Phase.UNRECOGNIZED,
                "Invalid match phase: " + game.phase);
        require(game.turnCount >= 0, "Negative turnCount: " + game.turnCount);
        require(game.passCount >= 0 && game.passCount <= 2,
                "Out-of-range passCount: " + game.passCount);

        if (game.pendingDecision != null) {
            require(game.players.containsKey(game.pendingDecision.getPlayerId()),
                    "PendingDecision targets unknown player " + game.pendingDecision.getPlayerId());
        }
        if (game.isMatchThread()) {
            PendingOptionalReplacement pendingOptional = game.pendingRegisteredOptionalDecision();
            if (pendingOptional != null) {
                require(!game.isEnded(), "Ended match retains suspended optional replacement");
                require(game.players.containsKey(pendingOptional.controllerId()),
                        "Suspended optional replacement targets unknown controller");
                require(game.pendingDecision == null,
                        "Concurrent legacy PendingDecision and suspended optional replacement");
            }
        }

        // Unified observer registry invariants.
        Map<UUID, java.util.List<Card>> buckets = game.liveEventCoordinator.observerBucketsView();
        for (UUID regController : buckets.keySet()) {
            require(regController != null && game.players.containsKey(regController),
                    "Observer registry contains unknown controller key");
        }
        Set<UUID> registeredObserverCardIds = new HashSet<>();
        for (UUID playerId : game.players.keySet()) {
            java.util.List<Card> registered = buckets.get(playerId);
            require(registered != null, "Missing observer bucket for player " + playerId);
            Set<Card> bucketInstances = Collections.newSetFromMap(new IdentityHashMap<>());
            for (Card observerCard : registered) {
                require(observerCard != null && observerCard.getId() != null,
                        "Null card or UUID in observer registry");
                require(bucketInstances.add(observerCard),
                        "Duplicate card instance in single player's observer bucket");
                require(registeredObserverCardIds.add(observerCard.getId()),
                        "Card UUID registered in observer buckets multiple times or across controllers");
            }
        }
        Set<Card> deregisterInstances = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Card dereg : game.liveEventCoordinator.pendingDeregisterView()) {
            require(dereg != null, "Null card in pendingDeregister");
            require(deregisterInstances.add(dereg), "Duplicate card instance in pendingDeregister");
        }

        // Card identity, zone, controller, counter, stat, and attachment invariants.
        Set<UUID> seenCardIds = new HashSet<>();
        Set<Card> seenCardInstances = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Player player : game.players.values()) {
            UUID playerId = player.getId();
            validatePlayerZone(game, playerId, player.deck, Base.Zone.Deck, seenCardIds, seenCardInstances);
            validatePlayerZone(game, playerId, player.hand, Base.Zone.Hand, seenCardIds, seenCardInstances);
            validatePlayerZone(game, playerId, player.playArea, Base.Zone.Play, seenCardIds, seenCardInstances);
            validatePlayerZone(game, playerId, player.discardPile, Base.Zone.Discard_Pile, seenCardIds, seenCardInstances);
        }

        game.assertUnifiedStackOrderInvariant();
        for (Card stackCard : game.stack) {
            require(stackCard != null, "Null card on stack");
            UUID cardId = stackCard.getId();
            require(cardId != null, "Stack card has null UUID");
            require(!game.players.containsKey(cardId), "Stack card UUID collides with player UUID");
            require(seenCardInstances.add(stackCard), "Card instance on stack also present in another zone");
            require(seenCardIds.add(cardId), "Duplicate live card UUID on stack: " + cardId);
            require(stackCard.zone == Base.Zone.Stack,
                    "Stack card has mismatched zone: " + stackCard.zone);
            require(stackCard.controller != null && game.players.containsKey(stackCard.controller),
                    "Stack card has unknown controller: " + stackCard.controller);
            require(game.getCard(cardId) == stackCard,
                    "Game.getCard did not resolve stack card " + cardId);
            validateCardInternals(stackCard, Base.Zone.Stack);
        }

        // Bidirectional attachment integrity on the battlefield.
        for (Player player : game.players.values()) {
            for (Card card : player.playArea) {
                Set<UUID> seenHosted = new HashSet<>();
                for (UUID attachmentId : card.attachments) {
                    require(attachmentId != null, "Null attachment UUID hosted on " + card.getId());
                    require(!attachmentId.equals(card.getId()), "Self-attachment on " + card.getId());
                    require(seenHosted.add(attachmentId),
                            "Duplicate attachment UUID " + attachmentId + " hosted on " + card.getId());
                    Card attachment = game.getCard(attachmentId);
                    require(attachment != null && attachment.zone == Base.Zone.Play,
                            "Hosted attachment " + attachmentId + " is missing or not in Play");
                    Player attachmentController = game.players.get(attachment.controller);
                    require(attachmentController != null && attachmentController.playArea.contains(attachment),
                            "Hosted attachment " + attachmentId + " not in controller playArea");
                    require(card.getId().equals(attachment.getAttachmentTarget()),
                            "Hosted attachment " + attachmentId + " does not point back to host " + card.getId());
                }

                UUID hostId = card.getAttachmentTarget();
                if (hostId != null) {
                    require(!hostId.equals(card.getId()), "Card attached to itself: " + card.getId());
                    Card host = game.getCard(hostId);
                    require(host != null && host.zone == Base.Zone.Play,
                            "Attachment target " + hostId + " is missing or not in Play");
                    Player hostController = game.players.get(host.controller);
                    require(hostController != null && hostController.playArea.contains(host),
                            "Attachment host " + hostId + " not in controller playArea");
                    require(host.attachments.contains(card.getId()),
                            "Attachment host " + hostId + " does not list attached card " + card.getId());
                }
            }
        }

        if (game.currentlyResolving != null) {
            Card resolving = game.currentlyResolving;
            require(resolving.getId() != null, "currentlyResolving has null UUID");
            require(!game.players.containsKey(resolving.getId()),
                    "currentlyResolving UUID collides with player UUID");
            require(resolving.controller != null && game.players.containsKey(resolving.controller),
                    "currentlyResolving has invalid controller");
            require(resolving.zone != null, "currentlyResolving has null zone");
            require(!game.stack.contains(resolving), "currentlyResolving is still on stack");
            if (seenCardIds.contains(resolving.getId())) {
                require(game.getCard(resolving.getId()) == resolving,
                        "currentlyResolving UUID collides with a different live card instance");
            }
            long enumerated = game.getAllCards(t -> true).stream()
                    .filter(c -> resolving.getId().equals(c.getId()))
                    .count();
            require(enumerated <= 1,
                    "currentlyResolving enumerated more than once by getAllCards: " + enumerated);
        }

        // Player resource, debt, health/shield, and knowledge invariants.
        for (Player player : game.players.values()) {
            int regular = player.getRegularEnergy();
            int turnly = player.getTurnlyEnergy();
            require(regular >= 0, "Negative regular energy: " + regular);
            require(turnly >= 0, "Negative turnly energy: " + turnly);
            require((long) regular + turnly <= Integer.MAX_VALUE, "Combined energy overflow");
            require(player.getEnergy() == regular + turnly, "Player.getEnergy mismatch");
            require(player.getMaxEnergy() >= 0, "Negative maxEnergy: " + player.getMaxEnergy());
            require(player.getStudiesLeft() >= 0, "Negative studiesLeft: " + player.getStudiesLeft());
            require(player.getStudiesThisTurn() >= 0,
                    "Negative studiesThisTurn: " + player.getStudiesThisTurn());
            require(player.getFreePlayCredits() >= 0,
                    "Negative freePlayCredits: " + player.getFreePlayCredits());
            require(game.getDebtDue(player.getId()) >= 0,
                    "Negative debt due for player " + player.getId());
            require(player.damagable.getShield() >= 0,
                    "Negative player shield: " + player.damagable.getShield());
            require(player.damagable.getMaxHealth() >= 0,
                    "Negative player maxHealth: " + player.damagable.getMaxHealth());

            player.knowledgePool.forEach((color, count) -> {
                require(color != null
                                && color != Types.Knowledge.NONE
                                && color != Types.Knowledge.UNRECOGNIZED,
                        "Invalid knowledge color in player knowledgePool: " + color);
                require(count != null && count >= 0,
                        "Negative or null knowledge count for " + color + ": " + count);
            });
        }

        // Combat roster invariants.
        Set<UUID> seenAttackers = new HashSet<>();
        for (UUID attackerId : game.attackers) {
            require(attackerId != null, "Null UUID in attackers");
            require(seenAttackers.add(attackerId), "Duplicate UUID in attackers: " + attackerId);
        }
        Set<UUID> seenBlockers = new HashSet<>();
        for (UUID blockerId : game.blockers) {
            require(blockerId != null, "Null UUID in blockers");
            require(seenBlockers.add(blockerId), "Duplicate UUID in blockers: " + blockerId);
            require(!seenAttackers.contains(blockerId),
                    "Card UUID simultaneously in attackers and blockers: " + blockerId);
        }
        if (!game.isEnded()) {
            if (!isCombatPhase(game.phase)) {
                require(game.attackers.isEmpty() && game.blockers.isEmpty(),
                        "Non-empty combat rosters outside combat phases in " + game.phase);
            }
            for (UUID attackerId : game.attackers) {
                Card attacker = game.getCard(attackerId);
                require(attacker != null && attacker.zone == Base.Zone.Play && attacker.damagable != null,
                        "Declared attacker is missing, non-damageable, or not in Play: " + attackerId);
                require(attacker.isAttacking(),
                        "Declared attacker does not have active attackTarget: " + attackerId);
            }
            for (UUID blockerId : game.blockers) {
                Card blocker = game.getCard(blockerId);
                require(blocker != null && blocker.zone == Base.Zone.Play && blocker.damagable != null,
                        "Declared blocker is missing, non-damageable, or not in Play: " + blockerId);
            }
        }
    }

    /**
     * Validate that serialized player-perspective snapshots redact opponent hand identities,
     * opponent remaining deck-color counts, and all hidden card IDs from prospective target lists.
     *
     * @throws IllegalStateException if any perspective privacy invariant is violated
     */
    public static void validatePerspectivePrivacy(Game game) {
        require(game != null && game.players != null && game.players.size() == 2,
                "Perspective privacy validation requires an initialized 2-player match");

        for (UUID viewerId : game.players.keySet()) {
            UUID opponentId = game.getOpponentId(viewerId);
            require(opponentId != null && !opponentId.equals(viewerId),
                    "Invalid opponent lookup for viewer " + viewerId);
            Player viewer = game.getPlayer(viewerId);
            Player opponent = game.getPlayer(opponentId);
            Types.GameStateP view = game.toGameState(viewerId, false).build();

            require(viewerId.toString().equals(view.getPlayer().getId()),
                    "Viewer player snapshot ID mismatch");
            require(view.getPlayer().getHandCount() == viewer.hand.size(),
                    "Viewer own hand cards omitted or mismatched");
            require(view.getPlayer().getHandSize() == viewer.hand.size(),
                    "Viewer handSize mismatch");
            require(view.getPlayer().getDeckSize() == viewer.deck.size(),
                    "Viewer deckSize mismatch");

            require(opponentId.toString().equals(view.getOpponent().getId()),
                    "Opponent player snapshot ID mismatch");
            java.util.List<String> expectedRevealedOpponentHand = new java.util.ArrayList<>();
            for (Card card : opponent.hand) {
                if (game.isCardRevealedTo(viewerId, card.getId())) {
                    expectedRevealedOpponentHand.add(card.getId().toString());
                }
            }
            require(view.getOpponent().getHandCount() == expectedRevealedOpponentHand.size(),
                    "Opponent hand card contents mismatch with authorized revealed state: expected "
                            + expectedRevealedOpponentHand.size() + " got " + view.getOpponent().getHandCount());
            java.util.Set<String> seenRevealedIds = new HashSet<>();
            for (int i = 0; i < view.getOpponent().getHandCount(); i++) {
                Types.CardP revealedCard = view.getOpponent().getHand(i);
                require(expectedRevealedOpponentHand.get(i).equals(revealedCard.getId()),
                        "Unauthorized or misordered opponent hand card serialized: " + revealedCard.getId());
                require(seenRevealedIds.add(revealedCard.getId()),
                        "Duplicate revealed opponent hand card serialized: " + revealedCard.getId());
                if (revealedCard.hasPlayable()) {
                    require(!revealedCard.getPlayable().getCanPlay(),
                            "Revealed opponent hand card exposes playable canPlay flag: " + revealedCard.getId());
                }
                if (revealedCard.hasStudiable()) {
                    require(!revealedCard.getStudiable().getCanStudy(),
                            "Revealed opponent hand card exposes studiable canStudy flag: " + revealedCard.getId());
                }
                if (revealedCard.hasActivatable()) {
                    require(!revealedCard.getActivatable().getCanActivate(),
                            "Revealed opponent hand card exposes activatable canActivate flag: " + revealedCard.getId());
                }
            }
            require(view.getOpponent().getHandSize() == opponent.hand.size(),
                    "Opponent public handSize mismatch");
            require(view.getOpponent().getDeckSize() == opponent.deck.size(),
                    "Opponent public deckSize mismatch");
            require(view.getOpponent().getDeckColorsCount() == 0,
                    "Opponent remaining deck color breakdown leaked in player perspective");

            Set<String> hiddenCardIds = new HashSet<>();
            opponent.hand.forEach(card -> hiddenCardIds.add(card.getId().toString()));
            viewer.deck.forEach(card -> hiddenCardIds.add(card.getId().toString()));
            opponent.deck.forEach(card -> hiddenCardIds.add(card.getId().toString()));

            for (Types.CardP card : view.getPlayer().getHandList()) {
                assertNoHiddenLeak(card, hiddenCardIds, false);
            }
            for (Types.CardP card : view.getOpponent().getHandList()) {
                assertNoHiddenLeak(card, hiddenCardIds, false);
            }
            for (Types.CardP card : view.getPlayer().getPlayList()) {
                assertNoHiddenLeak(card, hiddenCardIds, true);
            }
            for (Types.CardP card : view.getPlayer().getDiscardPileList()) {
                assertNoHiddenLeak(card, hiddenCardIds, true);
            }
            for (Types.CardP card : view.getOpponent().getPlayList()) {
                assertNoHiddenLeak(card, hiddenCardIds, true);
            }
            for (Types.CardP card : view.getOpponent().getDiscardPileList()) {
                assertNoHiddenLeak(card, hiddenCardIds, true);
            }
            for (Types.CardP card : view.getStackList()) {
                assertNoHiddenLeak(card, hiddenCardIds, true);
            }
        }
        validateSpectatorPrivacy(game);
    }

    /**
     * Validate that serialized read-only spectator snapshots strictly hide BOTH seats' unrevealed
     * hands, BOTH seats' remaining deck orders/color breakdowns, all actionable player flags, and
     * all hidden card IDs from targeting/attachment metadata.
     *
     * @throws IllegalStateException if any spectator privacy invariant is violated
     */
    public static void validateSpectatorPrivacy(Game game) {
        require(game != null && game.players != null && game.players.size() == 2,
                "Spectator privacy validation requires an initialized 2-player match");

        Types.GameStateP view = game.toSpectatorGameState().build();
        UUID seat1Id = game.getPrimarySpectatorSeatId();
        UUID seat2Id = game.getSecondarySpectatorSeatId();
        require(seat1Id != null && seat2Id != null && !seat1Id.equals(seat2Id),
                "Spectator perspective requires two distinct seats");

        Player seat1 = game.getPlayer(seat1Id);
        Player seat2 = game.getPlayer(seat2Id);
        require(seat1 != null && seat2 != null, "Spectator seat lookup failed");

        require(seat1Id.toString().equals(view.getPlayer().getId()),
                "Spectator seat1 ID mismatch");
        require(seat2Id.toString().equals(view.getOpponent().getId()),
                "Spectator seat2 ID mismatch");

        Set<String> allHiddenCardIds = new HashSet<>();
        seat1.deck.forEach(card -> allHiddenCardIds.add(card.getId().toString()));
        seat2.deck.forEach(card -> allHiddenCardIds.add(card.getId().toString()));
        for (Card card : seat1.hand) {
            if (!game.isCardPubliclyRevealed(card.getId())) {
                allHiddenCardIds.add(card.getId().toString());
            }
        }
        for (Card card : seat2.hand) {
            if (!game.isCardPubliclyRevealed(card.getId())) {
                allHiddenCardIds.add(card.getId().toString());
            }
        }

        validateSpectatorSeat(game, seat1, view.getPlayer(), allHiddenCardIds, "seat1");
        validateSpectatorSeat(game, seat2, view.getOpponent(), allHiddenCardIds, "seat2");

        for (Types.CardP card : view.getStackList()) {
            assertNoHiddenLeak(card, allHiddenCardIds, true);
            assertSpectatorCardNonActionable(card, allHiddenCardIds);
        }
    }

    private static void validateSpectatorSeat(
            Game game,
            Player actual,
            Types.Player serialized,
            Set<String> allHiddenCardIds,
            String seatLabel) {
        require(serialized.getHandSize() == actual.hand.size(),
                "Spectator " + seatLabel + " public handSize mismatch");
        require(serialized.getDeckSize() == actual.deck.size(),
                "Spectator " + seatLabel + " public deckSize mismatch");
        require(serialized.getDeckColorsCount() == 0,
                "Spectator " + seatLabel + " deck color breakdown leaked");

        java.util.List<String> expectedPublicHand = new java.util.ArrayList<>();
        for (Card card : actual.hand) {
            if (game.isCardPubliclyRevealed(card.getId())) {
                expectedPublicHand.add(card.getId().toString());
            }
        }
        require(serialized.getHandCount() == expectedPublicHand.size(),
                "Spectator " + seatLabel + " hand count mismatch with publicly revealed cards: expected "
                        + expectedPublicHand.size() + " got " + serialized.getHandCount());

        Set<String> seenHandIds = new HashSet<>();
        for (int i = 0; i < serialized.getHandCount(); i++) {
            Types.CardP card = serialized.getHand(i);
            require(expectedPublicHand.get(i).equals(card.getId()),
                    "Spectator " + seatLabel + " serialized unauthorized or misordered hand card: " + card.getId());
            require(seenHandIds.add(card.getId()),
                    "Spectator " + seatLabel + " serialized duplicate revealed hand card: " + card.getId());
            assertNoHiddenLeak(card, allHiddenCardIds, true);
            assertSpectatorCardNonActionable(card, allHiddenCardIds);
        }
        for (Types.CardP card : serialized.getPlayList()) {
            assertNoHiddenLeak(card, allHiddenCardIds, true);
            assertSpectatorCardNonActionable(card, allHiddenCardIds);
        }
        for (Types.CardP card : serialized.getDiscardPileList()) {
            assertNoHiddenLeak(card, allHiddenCardIds, true);
            assertSpectatorCardNonActionable(card, allHiddenCardIds);
        }
    }

    private static void assertSpectatorCardNonActionable(Types.CardP card, Set<String> allHiddenCardIds) {
        if (card.hasPlayable()) {
            require(!card.getPlayable().getCanPlay(),
                    "Spectator card exposes playable canPlay flag: " + card.getId());
            require(card.getPlayable().getPlayTargetsCount() == 0,
                    "Spectator card exposes playable playTargets: " + card.getId());
        }
        if (card.hasStudiable()) {
            require(!card.getStudiable().getCanStudy(),
                    "Spectator card exposes studiable canStudy flag: " + card.getId());
        }
        if (card.hasActivatable()) {
            require(!card.getActivatable().getCanActivate(),
                    "Spectator card exposes activatable canActivate flag: " + card.getId());
            require(card.getActivatable().getActivateTargetsCount() == 0,
                    "Spectator card exposes activatable activateTargets: " + card.getId());
        }
        if (card.hasDamagable()) {
            require(!card.getDamagable().getCanAttack(),
                    "Spectator card exposes damagable canAttack flag: " + card.getId());
            require(!card.getDamagable().getCanBlock(),
                    "Spectator card exposes damagable canBlock flag: " + card.getId());
            if (card.getDamagable().hasCombat()) {
                require(card.getDamagable().getCombat().getPossibleBlockTargetsCount() == 0,
                        "Spectator card exposes possibleBlockTargets: " + card.getId());
            }
        }
        for (String targetId : card.getTargetsList()) {
            require(!allHiddenCardIds.contains(targetId),
                    "Spectator card targets leaks hidden card ID: " + targetId);
        }
        for (String attachmentId : card.getAttachmentsList()) {
            require(!allHiddenCardIds.contains(attachmentId),
                    "Spectator card attachments leaks hidden card ID: " + attachmentId);
        }
    }

    private static void validatePlayerZone(
            Game game,
            UUID expectedController,
            Iterable<Card> container,
            Base.Zone expectedZone,
            Set<UUID> seenCardIds,
            Set<Card> seenCardInstances) {
        for (Card card : container) {
            require(card != null, "Null card in " + expectedZone + " of player " + expectedController);
            UUID cardId = card.getId();
            require(cardId != null, "Card with null UUID in " + expectedZone);
            require(!game.players.containsKey(cardId),
                    "Card UUID collides with player UUID: " + cardId);
            require(seenCardInstances.add(card),
                    "Physical Card instance appears in multiple zone slots: " + cardId);
            require(seenCardIds.add(cardId),
                    "Duplicate live card UUID across zones: " + cardId);
            require(card.zone == expectedZone,
                    "Card " + cardId + " in container " + expectedZone + " has zone " + card.zone);
            require(expectedController.equals(card.controller),
                    "Card " + cardId + " in zone " + expectedZone + " of " + expectedController
                            + " has mismatched controller " + card.controller);
            require(game.getCard(cardId) == card,
                    "Game.getCard(" + cardId + ") did not return container instance");
            validateCardInternals(card, expectedZone);
        }
    }

    private static void validateCardInternals(Card card, Base.Zone zone) {
        require(card.types != null, "Card types list is null on " + card.getId());
        require(card.subtypes != null, "Card subtypes list is null on " + card.getId());
        require(card.knowledge != null, "Card knowledge map is null on " + card.getId());
        require(card.attachments != null, "Card attachments list is null on " + card.getId());

        card.knowledge.forEach((color, count) -> {
            require(color != null && count != null && count >= 0,
                    "Invalid knowledge requirement on card " + card.getId());
            if (count > 0) {
                require(color != Types.Knowledge.NONE && color != Types.Knowledge.UNRECOGNIZED,
                        "Card has positive requirement for invalid knowledge color: " + color);
            }
        });

        for (Map.Entry<String, Integer> counter : card.getCountersSnapshot().entrySet()) {
            require(counter.getKey() != null && !counter.getKey().trim().isEmpty(),
                    "Blank or null counter name on card " + card.getId());
            require(counter.getValue() != null && counter.getValue() > 0,
                    "Non-positive stored counter " + counter.getKey() + " on card " + card.getId());
        }

        if (card.damagable != null) {
            require(card.damagable.getAttack() >= 0,
                    "Negative computed attack on card " + card.getId());
            require(card.damagable.getShield() >= 0,
                    "Negative computed shield on card " + card.getId());
        }

        if (zone != Base.Zone.Play) {
            require(card.attachments.isEmpty(),
                    "Off-battlefield card retains hosted attachments in " + zone + ": " + card.getId());
            require(card.getAttachmentTarget() == null,
                    "Off-battlefield card retains attachment target in " + zone + ": " + card.getId());
        }
    }

    private static void assertNoHiddenLeak(
            Types.CardP card,
            Set<String> hiddenCardIds,
            boolean checkCardOwnId) {
        if (checkCardOwnId) {
            require(!hiddenCardIds.contains(card.getId()),
                    "Hidden card ID serialized into public zone: " + card.getId());
        }
        if (card.hasPlayable()) {
            for (Types.Targeting group : card.getPlayable().getPlayTargetsList()) {
                for (String candidate : group.getPossibleTargetsList()) {
                    require(!hiddenCardIds.contains(candidate),
                            "Hidden card ID leaked in playable possibleTargets: " + candidate);
                }
            }
        }
        if (card.hasActivatable()) {
            for (Types.TargetingAbility ability : card.getActivatable().getActivateTargetsList()) {
                for (Types.Targeting group : ability.getTargetsList()) {
                    for (String candidate : group.getPossibleTargetsList()) {
                        require(!hiddenCardIds.contains(candidate),
                                "Hidden card ID leaked in activatable possibleTargets: " + candidate);
                    }
                }
            }
        }
    }

    private static boolean isCombatPhase(Types.Phase phase) {
        return phase == Types.Phase.ATTACK
                || phase == Types.Phase.ATTACK_PLAY
                || phase == Types.Phase.BLOCK
                || phase == Types.Phase.BLOCK_PLAY;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
