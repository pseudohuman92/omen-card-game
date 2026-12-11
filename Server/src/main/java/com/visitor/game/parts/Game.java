package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.helpers.Arraylist;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static com.visitor.protocol.Types.Phase.REDRAW;


/**
 * Concrete match assembled from the rule layers in game.parts. The inheritance
 * chain adds zone access, legality checks, messaging, events, combat, turn flow,
 * and validated client actions to the shared state in Base. Endpoints use Game
 * as the single entry point for a running match.
 */
public class Game extends ClientActions {
    private static final Logger LOG = Logger.getLogger(Game.class.getName());

    private volatile boolean clocksDisabled;

    /** Create a deterministic match whose RNG and entity UUIDs derive from {@code seed}. */
    public Game(long seed) {
        this();
        reseed(seed);
    }

    /** Create a match reusing a stable match UUID (used for in-place tutorial chapter resets). */
    public Game(UUID fixedId) {
        this();
        if (fixedId != null) {
            this.id = fixedId;
        }
    }

    public void disableClocks() {
        this.clocksDisabled = true;
        if (players != null) {
            players.values().forEach(player -> {
                if (player != null && player.clock != null) {
                    player.clock.pause();
                }
            });
        }
    }

    public boolean areClocksDisabled() {
        return clocksDisabled;
    }

    public boolean awaitExecutorTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return eventStagingExecutor().awaitTermination(timeout, unit);
    }

    private java.util.function.BiFunction<Card, String, com.visitor.game.TransformFormDefinition> transformCopyFactory;
    // Match-owned replay identity gate for isolated typed card batches.
    // This in-memory set is not persisted and does not authorize legacy gameplay.
    private final java.util.Set<com.visitor.game.events.EventId> committedStagedCardAttemptIds =
            new java.util.HashSet<>();

    public boolean hasActiveLiveReplacements() {
        return liveEventCoordinator.hasActiveReplacements();
    }

    public com.visitor.game.events.EventAbilities.RulesView liveRulesView() {
        return cardId -> {
            Card card = getCard(cardId);
            if (card == null || card.controller == null) return null;
            return new com.visitor.game.events.SourceSnapshot(
                    card.getId(), card.controller, card.zone.name(), card.getBattlefieldGeneration());
        };
    }

    public void registerLiveMandatoryReplacement(Card source,
            com.visitor.game.events.EventAbilities.Replacement<?> replacement) {
        if (source == null || source.controller == null)
            throw new IllegalArgumentException("Invalid replacement source card");
        com.visitor.game.events.SourceSnapshot snap = new com.visitor.game.events.SourceSnapshot(
                source.getId(), source.controller, source.zone.name(), source.getBattlefieldGeneration());
        liveEventCoordinator.registerMandatoryReplacement(snap, replacement);
    }

    public void registerLiveOptionalReplacement(Card source,
            com.visitor.game.events.EventAbilities.Replacement<?> replacement, String approvedText) {
        if (source == null || source.controller == null)
            throw new IllegalArgumentException("Invalid replacement source card");
        com.visitor.game.events.SourceSnapshot snap = new com.visitor.game.events.SourceSnapshot(
                source.getId(), source.controller, source.zone.name(), source.getBattlefieldGeneration());
        liveEventCoordinator.registerOptionalReplacement(snap, replacement, approvedText);
    }

    public void setLiveOptionalPreference(UUID actor, UUID abilityId,
            com.visitor.game.events.OptionalReplacementPreferences.Choice choice) {
        if (isEnded()) throw new IllegalStateException("Ended match");
        liveEventCoordinator.setPreference(actor, abilityId, choice, liveRulesView());
    }

    public int unregisterLiveReplacementsForSource(UUID cardId, long battlefieldGeneration) {
        if (cardId == null || battlefieldGeneration < 0) return 0;
        return liveEventCoordinator.unregisterForSource(cardId, battlefieldGeneration);
    }

    public int rebindLiveReplacementController(UUID cardId, long battlefieldGeneration, UUID newControllerId) {
        if (cardId == null || newControllerId == null || battlefieldGeneration < 0) return 0;
        return liveEventCoordinator.rebindController(cardId, battlefieldGeneration, newControllerId);
    }

    public int resetLiveReplacementPreferences(UUID cardId) {
        if (cardId == null) return 0;
        return liveEventCoordinator.resetPreferencesForSource(cardId);
    }

    /** Build an isolated full-Game declarative rules view over all zones, units, and player resources. */
    public com.visitor.game.events.StagedGamePlan beginStagedGamePlan() {
        if (!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        java.util.Map<UUID, com.visitor.game.events.StagedGamePlan.CardState> cardStates =
                new java.util.LinkedHashMap<>();
        java.util.Map<UUID, java.util.Map<Zone, java.util.List<UUID>>> playerZones =
                new java.util.LinkedHashMap<>();
        java.util.List<UUID> stackIds = new java.util.ArrayList<>();
        java.util.Map<UUID, com.visitor.game.events.StagedGamePlan.PlayerResourceState> resMap =
                new java.util.LinkedHashMap<>();
        java.util.Map<UUID, com.visitor.game.events.StagedDamagePlan.UnitSnapshot> unitSnaps =
                new java.util.LinkedHashMap<>();
        java.util.Map<UUID, com.visitor.game.events.StagedDamagePlan.PlayerSnapshot> playerSnaps =
                new java.util.LinkedHashMap<>();

        java.util.List<UUID> playerOrder = new java.util.ArrayList<>(players.keySet());
        java.util.Collections.sort(playerOrder);
        for (UUID playerId : playerOrder) {
            com.visitor.game.Player p = players.get(playerId);
            java.util.Map<Zone, java.util.List<UUID>> zm = new java.util.EnumMap<>(Zone.class);
            for (Zone z : new Zone[]{Zone.Deck, Zone.Hand, Zone.Play, Zone.Discard_Pile}) {
                java.util.List<UUID> ids = new java.util.ArrayList<>();
                java.util.List<Card> src = z == Zone.Deck ? p.deck
                        : z == Zone.Hand ? p.hand
                        : z == Zone.Play ? p.playArea
                        : p.discardPile;
                for (Card c : src) {
                    ids.add(c.getId());
                    cardStates.put(c.getId(), new com.visitor.game.events.StagedGamePlan.CardState(
                            c.getId(), c.controller, c.zone, c.getBattlefieldGeneration(),
                            c.hasType(Card.CardType.Unit)));
                    if (z == Zone.Play && c.damagable != null) {
                        unitSnaps.put(c.getId(), new com.visitor.game.events.StagedDamagePlan.UnitSnapshot(
                                c.getId(), c.controller, c.getBattlefieldGeneration(),
                                c.damagable.transformCombatSnapshot(), c.getContinuousHealthBonus(),
                                c.hasType(Card.CardType.Unit), c.hasType(Card.CardType.Spell),
                                c.isAttacking(),
                                c.hasCombatAbility(Card.Keyword.Trample),
                                c.hasCombatAbility(Card.Keyword.Lifelink),
                                c.hasCombatAbility(Card.Keyword.Drain),
                                c.hasCombatAbility(Card.Keyword.Deadly)));
                    }
                }
                zm.put(z, ids);
            }
            playerZones.put(playerId, zm);
            java.util.Map<com.visitor.protocol.Types.Knowledge, Integer> km =
                    new java.util.EnumMap<>(com.visitor.protocol.Types.Knowledge.class);
            for (com.visitor.protocol.Types.Knowledge k : com.visitor.protocol.Types.Knowledge.values()) {
                if (k != com.visitor.protocol.Types.Knowledge.NONE
                        && k != com.visitor.protocol.Types.Knowledge.UNRECOGNIZED) {
                    int cnt = p.getKnowledgeCount(k);
                    if (cnt > 0) km.put(k, cnt);
                }
            }
            resMap.put(playerId, new com.visitor.game.events.StagedGamePlan.PlayerResourceState(
                    playerId, p.damagable.getHealth(), p.getRegularEnergy(), p.getTurnlyEnergy(),
                    p.getMaxEnergy(), getDebtDue(playerId), km));
            playerSnaps.put(playerId, new com.visitor.game.events.StagedDamagePlan.PlayerSnapshot(
                    playerId, p.damagable.getHealth(), p.damagable.getShield(), 0));
        }
        for (Card c : stack) {
            stackIds.add(c.getId());
            cardStates.put(c.getId(), new com.visitor.game.events.StagedGamePlan.CardState(
                    c.getId(), c.controller, c.zone, c.getBattlefieldGeneration(),
                    c.hasType(Card.CardType.Unit)));
        }
        com.visitor.game.events.StagedDamagePlan dmgPlan =
                new com.visitor.game.events.StagedDamagePlan(unitSnaps, playerSnaps);
        return new com.visitor.game.events.StagedGamePlan(
                cardStates, playerZones, stackIds, resMap, dmgPlan);
    }

    /** Single match-owner commit boundary for a validated declarative StagedGamePlan.CommitLog. */
    public void commitStagedGamePlan(com.visitor.game.events.StagedGamePlan.CommitLog log) {
        if (!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        java.util.Objects.requireNonNull(log, "log");

        // Pre-validate every referenced card and player before mutating live state.
        for (com.visitor.game.events.StagedGamePlan.ZoneMoveOp op : log.zoneMoves) {
            Card card = getCard(op.cardId);
            if (card == null) throw new IllegalStateException("Staged move card missing: " + op.cardId);
            if (op.toZone != Zone.None && op.toZone != Zone.Stack && getPlayer(op.toController) == null)
                throw new IllegalStateException("Staged move controller missing: " + op.toController);
        }
        for (com.visitor.game.events.StagedGamePlan.ResourceOp op : log.resourceOps) {
            if (getPlayer(op.playerId) == null)
                throw new IllegalStateException("Staged resource player missing: " + op.playerId);
        }

        beginBufferedFactPublication();
        beginBufferedOutboundMessages();
        boolean committed = false;
        try {
            // 1. Apply damage packets in explicit causal order before resulting zone moves/deaths.
            for (com.visitor.game.events.StagedDamagePlan.Packet packet : log.damageResult.packets) {
                if (packet.requested <= 0) continue;
                Card source = packet.sourceId == null ? null : getCard(packet.sourceId);
                com.visitor.card.containers.Damage dmg = new com.visitor.card.containers.Damage(
                        packet.requested, false, packet.combat);
                if (packet.targetIsPlayer) {
                    com.visitor.game.Player targetPlayer = getPlayer(packet.targetId);
                    if (targetPlayer != null) {
                        targetPlayer.damagable.receiveDamage(dmg, source);
                    }
                } else {
                    Card targetCard = getCard(packet.targetId);
                    if (targetCard != null && targetCard.damagable != null) {
                        targetCard.damagable.receiveDamage(dmg, source);
                    }
                }
            }

            // 2. Apply zone moves (single departure cleanup, controller rebinds, death/sacrifice facts).
            for (com.visitor.game.events.StagedGamePlan.ZoneMoveOp op : log.zoneMoves) {
                Card card = getCard(op.cardId);
                if (card == null) continue;
                com.visitor.game.events.SourceSnapshot preExit = op.preMoveSnapshot;
                if (op.sacrifice) {
                    publishFact(new com.visitor.game.events.TypedFacts.CardSacrificed(
                            com.visitor.game.events.EventId.fresh(), op.cause,
                            liveEventCoordinator.nextFactSequence(), card.getId(), preExit,
                            card.hasType(Card.CardType.Unit)));
                }
                if (op.death) {
                    if (card.hasType(Card.CardType.Unit)) recordUnitDeath(op.fromController);
                    java.util.EnumSet<Card.Keyword> keywordsAtDeath = java.util.EnumSet.noneOf(Card.Keyword.class);
                    card.getCombatKeywords().keySet().forEach(keywordsAtDeath::add);
                    java.util.EnumSet<Card.CardType> typesAtDeath = java.util.EnumSet.noneOf(Card.CardType.class);
                    typesAtDeath.addAll(card.types);
                    publishFact(new com.visitor.game.events.TypedFacts.CardDied(
                            com.visitor.game.events.EventId.fresh(), op.cause,
                            liveEventCoordinator.nextFactSequence(), card.getId(), preExit,
                            op.combatKillerId, keywordsAtDeath, typesAtDeath));
                }
                if (op.leftPlay) card.leavePlay();
                extractCard(op.cardId);
                if (op.toZone == Zone.None) {
                    card.zone = Zone.None;
                } else if (op.toZone == Zone.Deck && op.toTopOfDeck) {
                    card.controller = op.toController;
                    getPlayer(op.toController).putToTopOfDeck(card);
                } else {
                    putTo(op.toController, card, op.toZone);
                }
                if (op.controllerChangedInPlay) {
                    clearCombatParticipationOnControlChange(card);
                    if (liveEventCoordinator.isCardRegistered(card))
                        registerObserverCard(op.toController, card);
                    rebindLiveReplacementController(card.getId(), card.getBattlefieldGeneration(), op.toController);
                    rebindTypedDrawTriggerController(card.getId(), card.getBattlefieldGeneration(), op.toController);
                }
                if (op.enteredPlay) card.enterPlay();
            }

            // 3. Apply player resource deltas.
            for (com.visitor.game.events.StagedGamePlan.ResourceOp op : log.resourceOps) {
                com.visitor.game.Player p = getPlayer(op.playerId);
                switch (op.kind) {
                    case HEALTH_DELTA:
                        if (op.amount > 0) p.addHealth(op.amount);
                        else if (op.amount < 0) p.damagable.loseHealth(-op.amount);
                        break;
                    case ENERGY_DELTA:
                        if (op.amount > 0) p.addEnergy(op.amount, false);
                        else if (op.amount < 0) p.removeEnergy(-op.amount);
                        break;
                    case TURNLY_ENERGY_DELTA:
                        p.addEnergy(op.amount, true);
                        break;
                    case MAX_ENERGY_DELTA:
                        if (op.amount > 0) p.addMaxEnergy(op.amount);
                        else if (op.amount < 0) p.removeMaxEnergy(-op.amount);
                        break;
                    case DEBT_DELTA:
                        if (op.amount > 0) incurDebt(op.playerId, op.amount);
                        break;
                    case KNOWLEDGE_ADD:
                        if (op.amount > 0 && op.knowledgeColor != null) {
                            p.addKnowledge(new com.visitor.helpers.CounterMap<>(op.knowledgeColor, op.amount));
                        }
                        break;
                }
            }

            // 4. Record committed facts, buffer triggers, and outbound messages.
            liveEventCoordinator.recordCommittedFacts(log.facts);
            if (!log.capturedTriggers.isEmpty()) {
                pendingTypedDrawTriggers.addAll(log.capturedTriggers);
            }
            for (com.visitor.game.events.StagedGamePlan.OutboundMessage msg : log.outboundMessages) {
                send(msg.playerId, msg.message.toBuilder());
            }
            committed = true;
        } finally {
            if (!committed) {
                abortBufferedFactPublication();
                abortBufferedOutboundMessages();
            }
        }
        commitBufferedFactPublication();
        commitBufferedOutboundMessages();

        // 5. Settle terminal claims after buffers have flushed.
        for (com.visitor.game.events.StagedGamePlan.TerminalClaim claim : log.terminalClaims) {
            if (isEnded()) break;
            if (claim.win) claimAlternateVictory(claim.playerId);
            else gameEnd(claim.playerId, false);
        }
        for (UUID lethalPlayer : log.damageResult.lethalPlayers) {
            if (isEnded()) break;
            com.visitor.game.Player lp = getPlayer(lethalPlayer);
            if (lp != null && lp.damagable.getHealth() <= 0) gameEnd(lethalPlayer, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_HEALTH);
        }
    }

    /** Route live draws through the match-owned replacement coordinator. */
    public Arraylist<UUID> executeLiveDrawThroughCoordinator(UUID playerId, int count) {
        Arraylist<UUID> drawn = new Arraylist<>();
        if (ended || count <= 0 || getPlayer(playerId) == null) return drawn;
        com.visitor.game.Player player = getPlayer(playerId);
        com.visitor.game.events.EventCause cause = new com.visitor.game.events.EventCause(
                com.visitor.game.events.EventCause.Kind.RULE, null, null);
        for (int i = 0; i < count; i++) {
            if (ended) break;
            com.visitor.game.events.TypedAttempts.DrawOne root =
                    new com.visitor.game.events.TypedAttempts.DrawOne(
                            com.visitor.game.events.EventId.fresh(), null, cause, playerId);
            com.visitor.game.events.ReplacementChildContinuation.State state =
                    liveEventCoordinator.evaluateSingleAttempt(root, liveRulesView());
            if (!state.complete())
                throw new IllegalStateException("Optional draw replacement requires interactive session");
            for (com.visitor.game.events.EventAttempt finalAttempt : state.committedAttempts()) {
                if (ended) break;
                if (finalAttempt instanceof com.visitor.game.events.TypedAttempts.DrawOne) {
                    UUID drawPlayerId = ((com.visitor.game.events.TypedAttempts.DrawOne) finalAttempt).playerId();
                    com.visitor.game.Player targetPlayer = getPlayer(drawPlayerId);
                    if (targetPlayer == null) continue;
                    if (targetPlayer.deck.isEmpty()) {
                        gameEnd(drawPlayerId, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_DECK_OUT);
                        break;
                    }
                    UUID topCardId = targetPlayer.deck.get(0).getId();
                    if (isMatchThread()) {
                        transferDeckCardsAtomically(drawPlayerId, java.util.Collections.singletonList(topCardId));
                    } else {
                        targetPlayer.draw(1);
                    }
                    liveEventCoordinator.recordCommittedFact(new com.visitor.game.events.TypedFacts.CardDrawn(
                            finalAttempt.id(), finalAttempt.cause(),
                            liveEventCoordinator.committedFacts().size(), drawPlayerId, topCardId));
                    drawn.add(topCardId);
                    if (targetPlayer.deck.isEmpty()) {
                        gameEnd(drawPlayerId, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_DECK_OUT);
                    }
                }
            }
        }
        return drawn;
    }

    /** Route live damage through the match-owned replacement coordinator. */
    public void executeLiveDamageThroughCoordinator(UUID sourceId, UUID targetId,
            com.visitor.card.containers.Damage damage) {
        if (ended || damage == null || targetId == null || damage.amount <= 0) return;
        UUID affected = isPlayer(targetId) ? targetId
                : (getCard(targetId) != null ? getCard(targetId).controller : null);
        com.visitor.game.events.EventCause cause = new com.visitor.game.events.EventCause(
                damage.combat ? com.visitor.game.events.EventCause.Kind.COMBAT
                        : com.visitor.game.events.EventCause.Kind.ACTION,
                sourceId, null);
        com.visitor.game.events.TypedAttempts.DealDamage root =
                new com.visitor.game.events.TypedAttempts.DealDamage(
                        com.visitor.game.events.EventId.fresh(), null, cause, affected,
                        sourceId, targetId, damage.amount, damage.combat);
        com.visitor.game.events.ReplacementChildContinuation.State state =
                liveEventCoordinator.evaluateSingleAttempt(root, liveRulesView());
        if (!state.complete())
            throw new IllegalStateException("Optional damage replacement requires interactive session");
        for (com.visitor.game.events.EventAttempt finalAttempt : state.committedAttempts()) {
            if (ended) break;
            if (finalAttempt instanceof com.visitor.game.events.TypedAttempts.DealDamage) {
                com.visitor.game.events.TypedAttempts.DealDamage resolved =
                        (com.visitor.game.events.TypedAttempts.DealDamage) finalAttempt;
                if (resolved.amount() <= 0) continue;
                com.visitor.card.containers.Damage finalDamage = new com.visitor.card.containers.Damage(
                        resolved.amount(), damage.mayKill, resolved.combat());
                Card source = resolved.sourceId() == null ? null : getCard(resolved.sourceId());
                if (isPlayer(resolved.targetId())) {
                    com.visitor.game.Player tp = getPlayer(resolved.targetId());
                    int before = tp.damagable.getHealth();
                    tp.receiveDamage(finalDamage, source);
                    int actual = Math.max(0, before - tp.damagable.getHealth());
                    if (actual > 0) {
                        liveEventCoordinator.recordCommittedFact(
                                new com.visitor.game.events.TypedFacts.DamageDealt(
                                        resolved.id(), resolved.cause(),
                                        liveEventCoordinator.committedFacts().size(),
                                        resolved.targetId(), actual, resolved.combat(),
                                        source == null ? null : liveRulesView().source(source.getId())));
                    }
                } else {
                    Card tc = getCard(resolved.targetId());
                    if (tc != null && tc.damagable != null) {
                        int before = tc.getHealth();
                        tc.receiveDamage(finalDamage, source);
                        int actual = Math.max(0, before - tc.getHealth());
                        if (actual > 0) {
                            liveEventCoordinator.recordCommittedFact(
                                    new com.visitor.game.events.TypedFacts.DamageDealt(
                                            resolved.id(), resolved.cause(),
                                            liveEventCoordinator.committedFacts().size(),
                                            resolved.targetId(), actual, resolved.combat(),
                                            source == null ? null : liveRulesView().source(source.getId())));
                        }
                    }
                }
            }
        }
    }

    /** Route live destruction through the match-owned replacement coordinator. */
    public boolean executeLiveDestroyThroughCoordinator(Card card, UUID combatKillerId, boolean sacrifice) {
        if (ended || card == null || card.zone != Zone.Play) return false;
        com.visitor.game.events.EventCause cause = new com.visitor.game.events.EventCause(
                sacrifice ? com.visitor.game.events.EventCause.Kind.COST
                        : (combatKillerId != null ? com.visitor.game.events.EventCause.Kind.COMBAT
                        : com.visitor.game.events.EventCause.Kind.RULE),
                combatKillerId, null);
        com.visitor.game.events.TypedAttempts.MoveCard root =
                new com.visitor.game.events.TypedAttempts.MoveCard(
                        com.visitor.game.events.EventId.fresh(), null, cause, card.controller,
                        card.getId(), Zone.Play.name(), Zone.Discard_Pile.name());
        com.visitor.game.events.ReplacementChildContinuation.State state =
                liveEventCoordinator.evaluateSingleAttempt(root, liveRulesView());
        if (!state.complete())
            throw new IllegalStateException("Optional zone replacement requires interactive session");
        if (state.committedAttempts().isEmpty()) {
            // Prevented destruction: card remains in Play with zero cleanup or death fact.
            return false;
        }
        for (com.visitor.game.events.EventAttempt finalAttempt : state.committedAttempts()) {
            if (ended) break;
            if (finalAttempt instanceof com.visitor.game.events.TypedAttempts.MoveCard) {
                com.visitor.game.events.TypedAttempts.MoveCard move =
                        (com.visitor.game.events.TypedAttempts.MoveCard) finalAttempt;
                Card live = getCard(move.cardId());
                if (live == null || live.zone != Zone.Play) continue;
                com.visitor.game.events.SourceSnapshot preExit =
                        new com.visitor.game.events.SourceSnapshot(
                                live.getId(), live.controller, live.zone.name(),
                                live.getBattlefieldGeneration());
                Zone dest = Zone.valueOf(move.toZone());
                if (dest == Zone.Discard_Pile) {
                    PreparedDeath prepared = isMatchThread()
                            ? prepareDeathObservation(live.getId(), combatKillerId) : null;
                    java.util.EnumSet<Card.Keyword> keywordsAtDeath = java.util.EnumSet.noneOf(Card.Keyword.class);
                    live.getCombatKeywords().keySet().forEach(keywordsAtDeath::add);
                    java.util.EnumSet<Card.CardType> typesAtDeath = java.util.EnumSet.noneOf(Card.CardType.class);
                    typesAtDeath.addAll(live.types);
                    if (sacrifice) {
                        publishFact(new com.visitor.game.events.TypedFacts.CardSacrificed(
                                com.visitor.game.events.EventId.fresh(), move.cause(),
                                liveEventCoordinator.nextFactSequence(), live.getId(), preExit,
                                live.hasType(Card.CardType.Unit)));
                    }
                    if (live.hasType(Card.CardType.Unit)) recordUnitDeath(live.controller);
                    com.visitor.game.events.TypedFacts.CardDied diedFact =
                            new com.visitor.game.events.TypedFacts.CardDied(
                                    com.visitor.game.events.EventId.fresh(), move.cause(),
                                    liveEventCoordinator.nextFactSequence(),
                                    live.getId(), preExit, combatKillerId, keywordsAtDeath, typesAtDeath);
                    publishFact(diedFact);
                    live.destroy();
                    if (prepared != null) publishDeathObservation(prepared);
                    liveEventCoordinator.recordCommittedFact(new com.visitor.game.events.TypedFacts.CardMoved(
                            move.id(), move.cause(), liveEventCoordinator.committedFacts().size(),
                            live.getId(), Zone.Play.name(), Zone.Discard_Pile.name(), preExit));
                    liveEventCoordinator.recordCommittedFact(new com.visitor.game.events.TypedFacts.CardDied(
                            com.visitor.game.events.EventId.fresh(), move.cause(),
                            liveEventCoordinator.committedFacts().size(),
                            live.getId(), preExit, combatKillerId, keywordsAtDeath, typesAtDeath));
                } else if (dest == Zone.None) {
                    // Redirected to Purge/Exile: leaves play once, NO CardDied.
                    purge(live.getId());
                    liveEventCoordinator.recordCommittedFact(new com.visitor.game.events.TypedFacts.CardMoved(
                            move.id(), move.cause(), liveEventCoordinator.committedFacts().size(),
                            live.getId(), Zone.Play.name(), Zone.None.name(), preExit));
                } else {
                    // Redirected to Hand/Deck: leaves play once, NO CardDied.
                    live.moveToZone(dest);
                    liveEventCoordinator.recordCommittedFact(new com.visitor.game.events.TypedFacts.CardMoved(
                            move.id(), move.cause(), liveEventCoordinator.committedFacts().size(),
                            live.getId(), Zone.Play.name(), dest.name(), preExit));
                }
            }
        }
        return true;
    }


    /** Begin an isolated event value transaction on this match's owner worker.
     * This does not yet stage or commit legacy mutable Game fields. */
    public com.visitor.game.events.StagedMatchTransaction beginEventStaging() {
        if (!isMatchThread()) throw new IllegalStateException("Match owner required");
        if (isEnded()) throw new IllegalStateException("Ended match");
        return new com.visitor.game.events.StagedMatchTransaction(eventStagingExecutor(), eventStagingRoot().get());
    }

    /** Publish only the isolated immutable event value root, not live gameplay state. */
    public com.visitor.game.events.StagedMatchTransaction.Snapshot publishEventStaging(
            com.visitor.game.events.StagedMatchTransaction transaction,
            com.visitor.game.events.StagedMatchTransaction.Validator validator) {
        if (!isMatchThread()) throw new IllegalStateException("Match owner required");
        if (isEnded()) throw new IllegalStateException("Ended match");
        return java.util.Objects.requireNonNull(transaction, "transaction").commitAtomic(
                java.util.Objects.requireNonNull(validator, "validator"), eventStagingRoot());
    }

    /** Immutable event staging view for diagnostics; not a gameplay snapshot. */
    public com.visitor.game.events.StagedMatchTransaction.Snapshot eventStagingSnapshot() {
        return eventStagingRoot().get();
    }



    /**
     * Execute a complete isolated typed value-operation on the real match worker.
     * The caller stages children in approved depth-first order and validates all
     * changes before one immutable-root publication. No legacy Game mutations,
     * replay records or outward facts are emitted by this restricted bridge.
     */
    public java.util.concurrent.CompletableFuture<Void> executeStagedEvent(
            java.util.function.Consumer<com.visitor.game.events.StagedMatchTransaction> stage,
            com.visitor.game.events.StagedMatchTransaction.Validator validator) {
        java.util.Objects.requireNonNull(stage, "stage");
        java.util.Objects.requireNonNull(validator, "validator");
        return executeAction(() -> {
            com.visitor.game.events.StagedMatchTransaction tx = beginEventStaging();
            try {
                stage.accept(tx);
                if (isEnded()) {
                    tx.abort();
                    throw new java.util.concurrent.CancellationException("Match ended during staging");
                }
                publishEventStaging(tx, validator);
            } catch (RuntimeException | Error failure) {
                try { tx.abort(); } catch (IllegalStateException alreadyClosed) {
                    // Validation failure and failed publication close the transaction.
                }
                throw failure;
            }
        });
    }


    /**
     * Detached snapshot of actual match-owned card containers. This validates
     * pre-state identity and membership but does not publish live mutations.
     */
    public com.visitor.game.events.StagedCardState.Snapshot snapshotLiveCardPreState() {
        if (!isMatchThread() || isEnded()) throw new IllegalStateException("Active match owner required");
        java.util.Map<UUID,com.visitor.game.events.StagedCardState.CardValue> values =
                new java.util.LinkedHashMap<>();
        java.util.List<UUID> playerOrder = new java.util.ArrayList<>(players.keySet());
        java.util.Collections.sort(playerOrder);
        for (UUID playerId : playerOrder) {
            com.visitor.game.Player player=players.get(playerId);
            captureLiveZone(values, player, player.deck, Zone.Deck);
            captureLiveZone(values, player, player.hand, Zone.Hand);
            captureLiveZone(values, player, player.playArea, Zone.Play);
            captureLiveZone(values, player, player.discardPile, Zone.Discard_Pile);
        }
        for (Card card : stack) {
            if (card == null || card.getId() == null || card.zone != Zone.Stack
                    || card.controller == null || !players.containsKey(card.controller))
                throw new IllegalStateException("Invalid stack card membership");
            if (values.putIfAbsent(card.getId(),new com.visitor.game.events.StagedCardState.CardValue(
                    card.controller,Zone.Stack.name(),card.damagable == null ? 0 :
                            Math.max(0,card.getHealth()))) != null)
                throw new IllegalStateException("Duplicate live card identity");
        }
        return new com.visitor.game.events.StagedCardState.Snapshot(values);
    }

    private void captureLiveZone(
            java.util.Map<UUID,com.visitor.game.events.StagedCardState.CardValue> values,
            com.visitor.game.Player player, java.lang.Iterable<Card> cards, Zone zone) {
        for (Card card : cards) {
            if (card == null || card.getId() == null || !player.getId().equals(card.controller)
                    || card.zone != zone)
                throw new IllegalStateException("Invalid live card zone/controller");
            if (values.putIfAbsent(card.getId(),new com.visitor.game.events.StagedCardState.CardValue(
                    card.controller,zone.name(),card.damagable == null ? 0 :
                            Math.max(0,card.getHealth()))) != null)
                throw new IllegalStateException("Duplicate live card identity");
        }
    }

    /** Ordered inactive-zone rules view for declarative child evaluation. */
    private com.visitor.game.events.StagedInactiveZonePlan beginInactiveZonePlan() {
        if (!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        java.util.Map<UUID,java.util.Map<Zone,java.util.List<UUID>>> snapshot =
                new java.util.LinkedHashMap<>();
        java.util.List<UUID> playerOrder = new java.util.ArrayList<>(players.keySet());
        java.util.Collections.sort(playerOrder);
        for (UUID playerId : playerOrder) {
            com.visitor.game.Player player=players.get(playerId);
            java.util.Map<Zone,java.util.List<UUID>> zones = new java.util.EnumMap<>(Zone.class);
            for (Zone zone : new Zone[]{Zone.Deck,Zone.Hand,Zone.Discard_Pile}) {
                java.util.List<UUID> cards = new java.util.ArrayList<>();
                for (Card card : inactiveZone(player,zone)) cards.add(card.getId());
                zones.put(zone,cards);
            }
            snapshot.put(player.getId(),zones);
        }
        return new com.visitor.game.events.StagedInactiveZonePlan(snapshot);
    }

    /** Deck order is state even when the card remains in Deck. */
    public void reorderDeckCardAtomically(UUID playerId,UUID cardId,boolean top) {
        if(!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        com.visitor.game.Player player=players.get(playerId);
        Card card=getCard(cardId);
        if(player==null || card==null || card.zone!=Zone.Deck
                || !playerId.equals(card.controller)
                || java.util.Collections.frequency(player.deck,card)!=1)
            throw new IllegalArgumentException("Invalid deck reorder card");
        com.visitor.game.events.StagedInactiveZonePlan plan=beginInactiveZonePlan();
        plan.reorderDeck(playerId,cardId,top);
        java.util.List<com.visitor.game.events.StagedInactiveZonePlan.Move> log=plan.seal();
        if(log.size()!=1 || !cardId.equals(log.get(0).cardId))
            throw new IllegalStateException("Staged deck reorder changed");
        int priorIndex=player.deck.indexOf(card);
        try {
            if(!player.deck.remove(card))throw new IllegalStateException("Stale deck reorder");
            player.deck.add(log.get(0).destinationIndex,card);
        } catch(RuntimeException | Error failure) {
            player.deck.remove(card);
            player.deck.add(priorIndex,card);
            throw failure;
        }
    }

    /** Install a generated card in Hand without treating creation as a draw. */
    public void createCardInHandAtomically(UUID playerId,Card card) {
        if(!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        com.visitor.game.Player player=players.get(playerId);
        if(player==null || card==null || card.getId()==null
                || card.zone!=Zone.None || !playerId.equals(card.controller)
                || getCard(card.getId())!=null)
            throw new IllegalArgumentException("Invalid generated Hand card");
        com.visitor.game.events.StagedInactiveZonePlan plan=beginInactiveZonePlan();
        plan.createInHand(playerId,card.getId());
        java.util.List<com.visitor.game.events.StagedInactiveZonePlan.Move> log=plan.seal();
        if(log.size()!=1 || !card.getId().equals(log.get(0).cardId))
            throw new IllegalStateException("Staged creation log changed");
        player.hand.ensureCapacity(player.hand.size()+1);
        try {
            player.hand.add(card);
            card.zone=Zone.Hand;
        } catch(RuntimeException | Error failure) {
            player.hand.remove(card);
            card.zone=Zone.None;
            throw failure;
        }
    }

    /**
     * Restricted authoritative Deck-to-Hand transaction. Validate every child
     * against real membership before changing any card; rollback on failure.
     * Typed trigger captures remain pending until the enclosing checkpoint.
     */
    public static final class DrawChild {
        public final UUID playerId;
        public final UUID cardId;
        public DrawChild(UUID playerId,UUID cardId) {
            this.playerId=java.util.Objects.requireNonNull(playerId,"playerId");
            this.cardId=java.util.Objects.requireNonNull(cardId,"cardId");
        }
    }

    public void transferDeckCardsAtomically(UUID playerId, java.util.List<UUID> ids) {
        if(!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(ids,"ids");
        if(!players.containsKey(playerId))throw new IllegalArgumentException("Unknown player");
        java.util.List<DrawChild> children=new java.util.ArrayList<>();
        for(UUID id:ids)children.add(new DrawChild(playerId,id));
        transferDrawChildrenAtomically(children);
    }

    /** One explicit causal order may contain draws for several players. */
    public void transferDrawChildrenAtomically(java.util.List<DrawChild> orderedChildren) {
        if (!isMatchThread() || isEnded()) throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        java.util.Objects.requireNonNull(orderedChildren,"orderedChildren");
        if(orderedChildren.isEmpty())return;
        java.util.List<Card> cards=new java.util.ArrayList<>();
        java.util.List<com.visitor.game.Player> owners=new java.util.ArrayList<>();
        java.util.Set<UUID> seen=new java.util.HashSet<>();
        for(DrawChild child:orderedChildren) {
            if(child==null || !seen.add(child.cardId))
                throw new IllegalArgumentException("Duplicate/null draw child");
            com.visitor.game.Player player=players.get(child.playerId);
            Card card=getCard(child.cardId);
            if(player==null || card==null || card.zone!=Zone.Deck
                    || !child.playerId.equals(card.controller)
                    || java.util.Collections.frequency(player.deck,card)!=1
                    || player.hand.contains(card) || player.playArea.contains(card)
                    || player.discardPile.contains(card) || stack.contains(card))
                throw new IllegalArgumentException("Invalid draw child");
            cards.add(card);
            owners.add(player);
        }
        // Evaluate the complete explicit child order against an isolated zone
        // view. A later invalid child cannot publish an earlier draw.
        com.visitor.game.events.StagedInactiveZonePlan zonePlan=beginInactiveZonePlan();
        for(DrawChild child:orderedChildren)
            zonePlan.move(child.playerId,child.cardId,Zone.Deck,Zone.Hand);
        java.util.List<com.visitor.game.events.StagedInactiveZonePlan.Move> zoneMoves=zonePlan.seal();
        // Prepare immutable facts before changing authoritative containers.
        // Failed children never advance the sequence or publish observations.
        java.util.List<com.visitor.game.events.EventFact> pendingFacts =
                new java.util.ArrayList<>();
        com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                com.visitor.game.events.EventCause.Kind.RULE,null,null);
        for(int i=0;i<cards.size();i++)pendingFacts.add(
                new com.visitor.game.events.TypedFacts.CardDrawn(
                        com.visitor.game.events.EventId.fresh(),cause,
                        committedDrawSequence+i,owners.get(i).getId(),cards.get(i).getId()));
        // Prepare a complete coordinator frame before touching the live zones.
        // It remains private until the entire batch has committed.
        com.visitor.game.events.EventCoordinator.ActionFrame frame =
                new com.visitor.game.events.EventCoordinator().newFrame();
        for (int i=0;i<cards.size();i++) {
            com.visitor.game.events.EventId attemptId =
                    pendingFacts.get(i).id();
            com.visitor.game.events.EventFact localFact =
                    new com.visitor.game.events.TypedFacts.CardDrawn(
                            attemptId,cause,i,owners.get(i).getId(),cards.get(i).getId());
            frame.record(com.visitor.game.events.CommittedOutcome.committed(
                    attemptId,java.util.Collections.singletonList(localFact)));
        }
        frame.close();
        // Snapshot the complete authoritative card pre-state before invoking
        // user-defined trigger predicates/capture callbacks.
        com.visitor.game.events.StagedCardState.Snapshot capturePreState =
                snapshotLiveCardPreState();
        // Capture matching observers before live mutation. A rejected capture
        // must not publish a partial frame, fact, or zone transition.
        // Captures are buffered match-lifetime values, not legacy stack entries.
        java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures =
                new java.util.ArrayList<>();
        for(com.visitor.game.events.EventFact fact:frame.facts()) {
            for(com.visitor.game.events.EventFoundation.Registration registration:
                    typedDrawTriggerRegistry.snapshot()) {
                if(registration.replacement())continue;
                com.visitor.game.events.SourceSnapshot observer=registration.source();
                Card liveObserver=getCard(observer.cardId());
                com.visitor.game.Player observerController=players.get(observer.controllerId());
                if(liveObserver==null || observerController==null
                        || !Zone.Play.name().equals(observer.zone())
                        || liveObserver.zone!=Zone.Play
                        || liveObserver.getBattlefieldGeneration()!=observer.battlefieldGeneration()
                        || !observer.controllerId().equals(liveObserver.controller)
                        || java.util.Collections.frequency(observerController.playArea,liveObserver)!=1)
                    continue;
                com.visitor.game.events.EventAbilities.Trigger<?> ability=
                        typedDrawTriggerBindings.get(registration.abilityId());
                if(ability==null || !ability.factType().isInstance(fact))continue;
                com.visitor.game.events.EventAbilities.CapturedTrigger captured =
                        captureTypedDrawTrigger(ability,fact,registration.source());
                if(captured!=null) {
                    // A callback may not invalidate its own source while
                    // observations are prepared for an authoritative commit.
                    Card afterCapture=getCard(observer.cardId());
                    com.visitor.game.Player currentController=players.get(observer.controllerId());
                    if(afterCapture!=liveObserver || currentController==null
                            || afterCapture.zone!=Zone.Play
                            || afterCapture.getBattlefieldGeneration()!=observer.battlefieldGeneration()
                            || !observer.controllerId().equals(afterCapture.controller)
                            || java.util.Collections.frequency(currentController.playArea,afterCapture)!=1)
                        throw new IllegalStateException("Typed trigger capture changed its source");
                    captures.add(captured);
                }
            }
        }
        com.visitor.game.events.StagedCardState.Snapshot capturePostState =
                snapshotLiveCardPreState();
        if(!zonePlan.initial().equals(beginInactiveZonePlan().initial()))
            throw new IllegalStateException("Typed capture changed live inactive-zone order");
        if(capturePreState.cards().size()!=capturePostState.cards().size())
            throw new IllegalStateException("Typed capture changed live card inventory");
        for(java.util.Map.Entry<UUID,com.visitor.game.events.StagedCardState.CardValue> entry:
                capturePreState.cards().entrySet()) {
            com.visitor.game.events.StagedCardState.CardValue after =
                    capturePostState.cards().get(entry.getKey());
            com.visitor.game.events.StagedCardState.CardValue before = entry.getValue();
            if(after==null || !before.controller.equals(after.controller)
                    || !before.zone.equals(after.zone) || before.health!=after.health)
                throw new IllegalStateException("Typed capture changed live card state");
        }
        // Pure trigger capture must not change the draw pre-state. A callback
        // that removes, duplicates, or relocates a child invalidates the whole
        // proposed batch before any authoritative transfer begins.
        for(int i=0;i<cards.size();i++) {
            Card card=cards.get(i);
            com.visitor.game.Player player=owners.get(i);
            if(card.zone!=Zone.Deck || !player.getId().equals(card.controller)
                    || java.util.Collections.frequency(player.deck,card)!=1
                    || player.hand.contains(card) || player.playArea.contains(card)
                    || player.discardPile.contains(card) || stack.contains(card))
                throw new IllegalStateException("Draw child changed during trigger capture");
        }
        // Reserve every append-only observation buffer before mutating live zones.
        // Allocation failure must not leave a committed draw with missing facts,
        // captures, or replay-visible sequence history.
        committedDrawFacts.ensureCapacity(committedDrawFacts.size()+pendingFacts.size());
        committedDrawFrames.ensureCapacity(committedDrawFrames.size()+1);
        committedDrawTriggerCaptures.ensureCapacity(
                committedDrawTriggerCaptures.size()+captures.size());
        pendingTypedDrawTriggers.ensureCapacity(pendingTypedDrawTriggers.size()+captures.size());
        // Preserve complete ordered zone containers, not only the removed
        // children: a failure in a later transfer step restores the exact
        // pre-transaction Deck and Hand ordering.
        java.util.Map<com.visitor.game.Player,java.util.List<Card>> decksBefore=
                new java.util.LinkedHashMap<>();
        java.util.Map<com.visitor.game.Player,java.util.List<Card>> handsBefore=
                new java.util.LinkedHashMap<>();
        for(com.visitor.game.Player owner:owners) {
            decksBefore.computeIfAbsent(owner,p -> new java.util.ArrayList<>(p.deck));
            handsBefore.computeIfAbsent(owner,p -> new java.util.ArrayList<>(p.hand));
        }
        try {
            for(int i=0;i<zoneMoves.size();i++) {
                com.visitor.game.events.StagedInactiveZonePlan.Move move=zoneMoves.get(i);
                Card card=cards.get(i);
                com.visitor.game.Player owner=owners.get(i);
                if(!move.cardId.equals(card.getId()) || !move.playerId.equals(owner.getId()))
                    throw new IllegalStateException("Staged draw log changed");
                if(!owner.deck.remove(card))throw new IllegalStateException("Stale deck child");
                owner.hand.add(card);
                card.zone=Zone.Hand;
            }
        } catch(RuntimeException | Error failure) {
            restoreDrawContainers(decksBefore,handsBefore,cards);
            throw failure;
        }
        // Keep the authoritative zone move and its committed observation
        // histories inside one rollback boundary. A failed history publication
        // must not leave the Deck/Hand mutation visible without its facts.
        int factCount=committedDrawFacts.size();
        int frameCount=committedDrawFrames.size();
        int captureCount=committedDrawTriggerCaptures.size();
        int pendingCount=pendingTypedDrawTriggers.size();
        try {
            committedDrawFacts.addAll(pendingFacts);
            committedDrawFrames.add(frame);
            committedDrawTriggerCaptures.addAll(captures);
            pendingTypedDrawTriggers.addAll(captures);
            committedDrawSequence+=pendingFacts.size();
        } catch(RuntimeException | Error failure) {
            while(committedDrawFacts.size()>factCount)
                committedDrawFacts.remove(committedDrawFacts.size()-1);
            while(committedDrawFrames.size()>frameCount)
                committedDrawFrames.remove(committedDrawFrames.size()-1);
            while(committedDrawTriggerCaptures.size()>captureCount)
                committedDrawTriggerCaptures.remove(committedDrawTriggerCaptures.size()-1);
            while(pendingTypedDrawTriggers.size()>pendingCount)
                pendingTypedDrawTriggers.remove(pendingTypedDrawTriggers.size()-1);
            restoreDrawContainers(decksBefore,handsBefore,cards);
            throw failure;
        }
    }

    private static void restoreDrawContainers(
            java.util.Map<com.visitor.game.Player,java.util.List<Card>> decksBefore,
            java.util.Map<com.visitor.game.Player,java.util.List<Card>> handsBefore,
            java.util.List<Card> cards) {
        for(com.visitor.game.Player player:decksBefore.keySet()) {
            player.deck.clear();
            player.deck.addAll(decksBefore.get(player));
            player.hand.clear();
            player.hand.addAll(handsBefore.get(player));
        }
        for(Card card:cards)card.zone=Zone.Deck;
    }

    // Match-lifetime committed facts for the restricted authoritative draw batch.
    // Not a durable replay journal and not yet dispatched to typed triggers.
    private final java.util.ArrayList<com.visitor.game.events.EventFact> committedDrawFacts =
            new java.util.ArrayList<>();
    private long committedDrawSequence;
    private final java.util.ArrayList<com.visitor.game.events.EventCoordinator.ActionFrame>
            committedDrawFrames = new java.util.ArrayList<>();

    /** Complete committed batch frames, never speculative replacement proposals. */
    public java.util.List<com.visitor.game.events.EventCoordinator.ActionFrame> committedDrawFrames() {
        if (!isMatchThread()) throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(
                new java.util.ArrayList<>(committedDrawFrames));
    }


    public java.util.List<com.visitor.game.events.EventFact> committedDrawFacts() {
        if (!isMatchThread()) throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(
                new java.util.ArrayList<>(committedDrawFacts));
    }

    /**
     * Restricted draw-only replacement continuation on the real match owner.
     * Evaluates all descendants depth-first before any live Deck/Hand mutation.
     * Pending optional choices and non-draw attempts fail closed.
     */
    public void executeExpandedDrawAtomically(
            com.visitor.game.events.TypedAttempts.DrawOne root,
            com.visitor.game.events.ReplacementChildContinuation.Evaluator evaluator) {
        executeExpandedDrawWithBufferedEffects(root,evaluator,
                java.util.Collections.emptyList(),java.util.Collections.emptyMap());
    }

    /**
     * Evaluate replacement descendants depth-first before staging outward
     * effects. No event or player message is exposed for rejected descendants.
     * Existing restricted Deck-to-Hand publication remains the only live
     * mutation in this transaction.
     */
    public void executeExpandedDrawWithBufferedEffects(
            com.visitor.game.events.TypedAttempts.DrawOne root,
            com.visitor.game.events.ReplacementChildContinuation.Evaluator evaluator,
            java.util.List<com.visitor.game.events.EventFact> events,
            java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(root,"root");
        java.util.Objects.requireNonNull(evaluator,"evaluator");
        com.visitor.game.events.ReplacementChildContinuation.State state =
                new com.visitor.game.events.ReplacementChildContinuation().start(
                        root,new com.visitor.game.events.EventFoundation.Lineage(root.id()),evaluator);
        if(!state.complete())throw new IllegalStateException("Optional draw replacement is pending");
        java.util.List<com.visitor.game.events.EventAttempt> attempts=state.committedAttempts();
        // Validate root and every descendant against the match-lifetime replay
        // gate before touching any authoritative card container or fact stream.
        java.util.Set<com.visitor.game.events.EventId> identities=new java.util.HashSet<>();
        identities.add(root.id());
        if(committedExpandedDrawIds.contains(root.id()))
            throw new IllegalStateException("Expanded draw root already committed");
        for(com.visitor.game.events.EventAttempt attempt:attempts) {
            if(!(attempt instanceof com.visitor.game.events.TypedAttempts.DrawOne)
                    || !root.playerId().equals(attempt.affectedPlayer())
                    || (attempt.id().equals(root.id()) ? !attempts.equals(
                            java.util.Collections.singletonList(root)) : !identities.add(attempt.id())))
                throw new IllegalArgumentException("Unsupported expanded draw child");
        }
        if(!java.util.Collections.disjoint(committedExpandedDrawIds,identities))
            throw new IllegalStateException("Previously committed expanded draw descendant");
        com.visitor.game.Player player=players.get(root.playerId());
        if(player==null || attempts.size()>player.deck.size())
            throw new IllegalArgumentException("Insufficient deck for expanded draw");
        java.util.List<UUID> cards=new java.util.ArrayList<>();
        for(int i=0;i<attempts.size();i++)cards.add(player.deck.get(i).getId());
        java.util.Set<com.visitor.game.events.EventId> publishedIds =
                new java.util.HashSet<>(committedExpandedDrawIds);
        publishedIds.addAll(identities);
        transferDeckCardsWithBufferedEffects(root.playerId(),cards,events,messages);
        committedExpandedDrawIds=publishedIds;
    }

    // Match-lifetime idempotency for accepted expanded draw attempts.
    private java.util.Set<com.visitor.game.events.EventId> committedExpandedDrawIds =
            new java.util.HashSet<>();

    /**
     * Apply registered replacements in deterministic registration order before
     * the restricted authoritative draw batch. Pending choices fail closed:
     * they must be resolved through the approved authenticated decision path.
     */
    public void executeRegisteredDrawAtomically(
            com.visitor.game.events.TypedAttempts.DrawOne root,
            com.visitor.game.events.EventFoundation.Registry registry,
            java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings,
            com.visitor.game.events.OptionalReplacementPreferences preferences,
            com.visitor.game.events.EventAbilities.RulesView view) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(root,"root");
        java.util.Objects.requireNonNull(registry,"registry");
        java.util.Objects.requireNonNull(bindings,"bindings");
        java.util.Objects.requireNonNull(preferences,"preferences");
        java.util.Objects.requireNonNull(view,"view");
        com.visitor.game.events.MixedReplacementResolver resolver =
                new com.visitor.game.events.MixedReplacementResolver();
        executeExpandedDrawAtomically(root,(attempt,lineage)->{
            com.visitor.game.events.MixedReplacementResolver.Step step =
                    resolver.evaluate(attempt,lineage,registry,bindings,preferences,view);
            if(step.awaitingChoice())return com.visitor.game.events.ReplacementChildContinuation.Outcome.pending(
                    step.attempt(),step.lineage(),step.pendingAbility());
            if(step.expanded())return com.visitor.game.events.ReplacementChildContinuation.Outcome.expand(
                    step.children(),step.lineage());
            if(step.prevented())return com.visitor.game.events.ReplacementChildContinuation.Outcome.prevent(
                    step.lineage());
            return com.visitor.game.events.ReplacementChildContinuation.Outcome.commit(
                    step.attempt(),step.lineage());
        });
    }

    /**
     * Match-owner optional replacement preference mutation. Source identity,
     * controller, zone and battlefield generation are checked against live
     * cards before the preference is changed. Pending manual choices are
     * independent and are never answered by this operation.
     */
    public void setLiveOptionalReplacementPreference(UUID actor, UUID abilityId,
            com.visitor.game.events.OptionalReplacementPreferences.Choice choice,
            com.visitor.game.events.OptionalReplacementPreferences preferences) {
        if(!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(preferences,"preferences");
        preferences.setValidated(actor,abilityId,choice,cardId -> {
            Card card=getCard(cardId);
            if(card==null || card.controller==null)return null;
            return new com.visitor.game.events.SourceSnapshot(
                    card.getId(),card.controller,card.zone.name(),card.getBattlefieldGeneration());
        });
    }

    /**
     * Full depth-first draw replacement continuation. A manual decision
     * suspends the complete operation without transferring a single card.
     * Only the completed ordered transcript is committed to live Deck/Hand.
     */
    @Override
    protected boolean hasSuspendedParentOperation() {
        return pendingDrawOperation!=null || pendingZoneParent!=null || pendingDamageParent!=null;
    }

    @Override
    protected void afterStackItemResolved() {
        if(!isMatchThread() || isEnded() || hasSuspendedParentOperation()
                || hasActiveRecordedActionTransaction() || isDispatchingFacts())
            return;
        if(!pendingTypedDrawTriggers.isEmpty())
            placePendingTypedDrawTriggersAtCheckpoint();
    }

    @Override
    public java.util.concurrent.CompletableFuture<Void> executeAction(Runnable action) {
        java.util.Objects.requireNonNull(action,"action");
        return super.executeAction(() -> {
            if(hasSuspendedParentOperation())
                throw new IllegalStateException("Parent draw replacement is suspended");
            enclosingActionDepth++;
            try { action.run(); }
            finally { enclosingActionDepth--; }
            // The complete enclosing command, including legacy callbacks,
            // must finish before any committed typed capture is placed.
            if(enclosingActionDepth==0 && !isEnded() && !hasSuspendedParentOperation()
                    && !hasActiveRecordedActionTransaction()
                    && !isDispatchingFacts()
                    && !pendingTypedDrawTriggers.isEmpty())
                placePendingTypedDrawTriggersAtCheckpoint();
        });
    }

    private int enclosingActionDepth;

    private void requireApprovedOptionalText(
            java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings) {
        for(com.visitor.game.events.MixedReplacementResolver.Binding binding:
                java.util.Objects.requireNonNull(bindings,"bindings")) {
            if(binding==null)throw new IllegalArgumentException("Null replacement binding");
            if(binding.optional && (binding.approvedText==null || binding.approvedText.trim().isEmpty()))
                throw new IllegalArgumentException("Live optional replacement requires approved ability text");
        }
    }

    /** Place committed captures before the command's outward state snapshot. */
    public void placeCompletedTriggersAtCheckpoint() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        if(enclosingActionDepth<=1 && !isEnded() && !hasSuspendedParentOperation()
                && !hasActiveRecordedActionTransaction() && !isDispatchingFacts()
                && !pendingTypedDrawTriggers.isEmpty())
            placePendingTypedDrawTriggersAtCheckpoint();
    }

    public boolean hasEnclosingActionInProgress() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return enclosingActionDepth!=0;
    }

    private com.visitor.game.events.ReplacementBatchSession pendingDamageParent;
    private UUID pendingDamageSource;
    private int pendingDamageAmount;
    private com.visitor.game.events.StagedCardState.Snapshot pendingDamageBefore;
    private java.util.List<UUID> pendingDamageTargets;

    public com.visitor.game.events.PendingOptionalReplacement beginRegisteredDamageParent(
            UUID sourceId,java.util.List<UUID> targetIds,int amount,
            com.visitor.game.events.EventFoundation.Registry registry,
            java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings,
            com.visitor.game.events.OptionalReplacementPreferences preferences,
            com.visitor.game.events.EventAbilities.RulesView view) {
        if(!isMatchThread() || isEnded() || hasSuspendedParentOperation()
                || hasActiveRecordedActionTransaction() || isDispatchingFacts())
            throw new IllegalStateException("Active unsuspended match owner required");
        requireApprovedOptionalText(bindings);
        java.util.Objects.requireNonNull(targetIds,"targets");
        if(sourceId==null || amount<=0 || targetIds.contains(null)
                || new java.util.HashSet<>(targetIds).size()!=targetIds.size())
            throw new IllegalArgumentException("Invalid damage parent");
        Card source=getCard(sourceId);
        if(source==null)throw new IllegalArgumentException("Unknown damage source");
        java.util.List<UUID> targets=new java.util.ArrayList<>(targetIds);
        com.visitor.game.events.StagedCardState.Snapshot before=snapshotLiveCardPreState();
        java.util.List<com.visitor.game.events.EventAttempt> roots=new java.util.ArrayList<>();
        com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                com.visitor.game.events.EventCause.Kind.ACTION,sourceId,null);
        for(UUID target:targets)roots.add(new com.visitor.game.events.TypedAttempts.DealDamage(
                com.visitor.game.events.EventId.fresh(),null,cause,null,
                sourceId,target,amount,false));
        com.visitor.game.events.ReplacementBatchSession parent=
                new com.visitor.game.events.ReplacementBatchSession(
                        roots,registry,bindings,preferences,view,this::nextUuid);
        parent.start();
        if(!sameLiveCardState(before,snapshotLiveCardPreState()))
            throw new IllegalStateException("Damage evaluation changed authoritative pre-state");
        pendingDamageParent=parent;
        pendingDamageSource=sourceId;
        pendingDamageAmount=amount;
        pendingDamageBefore=before;
        pendingDamageTargets=targets;
        if(parent.complete()) {
            try { commitPendingDamageParent(); }
            catch(RuntimeException | Error failure) {
                cancelRegisteredDamageParent();
                throw failure;
            }
            return null;
        }
        com.visitor.game.events.PendingOptionalReplacement pending=parent.pendingDecision();
        try { publishOptionalReplacementChoice(pending); }
        catch(RuntimeException | Error failure) {
            cancelRegisteredDamageParent();
            throw failure;
        }
        return pending;
    }

    private void commitPendingDamageParent() {
        if(pendingDamageParent==null || !pendingDamageParent.complete())
            throw new IllegalStateException("Damage parent incomplete");
        if(!sameLiveCardState(pendingDamageBefore,snapshotLiveCardPreState()))
            throw new IllegalStateException("Stale damage parent");
        java.util.List<UUID> targets=new java.util.ArrayList<>();
        java.util.List<Integer> amounts=new java.util.ArrayList<>();
        java.util.Set<UUID> seen=new java.util.HashSet<>();
        for(com.visitor.game.events.EventAttempt child:pendingDamageParent.committedAttempts()) {
            if(!(child instanceof com.visitor.game.events.TypedAttempts.DealDamage))
                throw new IllegalStateException("Unsupported damage child");
            com.visitor.game.events.TypedAttempts.DealDamage damage=
                    (com.visitor.game.events.TypedAttempts.DealDamage)child;
            if(damage.combat() || !pendingDamageSource.equals(damage.sourceId())
                    || !seen.add(damage.targetId()))
                throw new IllegalStateException("Damage child requires general committer");
            // Zero rewritten damage is a prevented mutation, not a damage
            // occurrence, and must not generate a fact or a legacy callback.
            if(damage.amount()==0)continue;
            targets.add(damage.targetId());
            amounts.add(damage.amount());
        }
        Card source=getCard(pendingDamageSource);
        if(source==null)throw new IllegalStateException("Damage source disappeared");
        java.util.List<Card> liveTargets=new java.util.ArrayList<>();
        for(UUID id:targets) {
            Card card=getCard(id);
            if(card==null || card.zone!=Zone.Play || card.damagable==null)
                throw new IllegalStateException("Damage target left battlefield");
            liveTargets.add(card);
        }
        stageNonlethalPackets(liveTargets,amounts);
        committingSuspendedDamage=true;
        try {
            if(!targets.isEmpty())
                dealNonlethalDamagePacketsWithBufferedEffects(pendingDamageSource,targets,amounts,
                        java.util.Collections.emptyMap());
            cancelRegisteredDamageParent();
        } finally { committingSuspendedDamage=false; }
    }

    public com.visitor.game.events.PendingOptionalReplacement answerRegisteredDamageParent(
            UUID actor,UUID decisionId,com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        if(!isMatchThread() || isEnded() || pendingDamageParent==null)
            throw new IllegalStateException("No pending damage parent");
        com.visitor.game.events.PendingOptionalReplacement pending=pendingDamageParent.pendingDecision();
        if(pending==null || !pending.decisionId().equals(decisionId))
            throw new IllegalArgumentException("Unknown damage decision");
        if(!pending.controllerId().equals(actor))throw new SecurityException("Wrong controller");
        if(!sameLiveCardState(pendingDamageBefore,snapshotLiveCardPreState())) {
            cancelRegisteredDamageParent();
            throw new IllegalStateException("Suspended damage pre-state changed");
        }
        try {
            pendingDamageParent.answer(actor,decisionId,answer);
            if(!sameLiveCardState(pendingDamageBefore,snapshotLiveCardPreState())) {
                cancelRegisteredDamageParent();
                throw new IllegalStateException("Damage response mutated authoritative parent");
            }
            if(!pendingDamageParent.complete())return pendingDamageParent.pendingDecision();
            commitPendingDamageParent();
            return null;
        } catch(RuntimeException | Error failure) {
            if(pendingDamageParent!=null && (pendingDamageParent.pendingAnswerConsumed()
                    || pendingDamageParent.complete()))
                cancelRegisteredDamageParent();
            throw failure;
        }
    }

    public com.visitor.game.events.PendingOptionalReplacement pendingRegisteredDamageDecision() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return pendingDamageParent==null?null:pendingDamageParent.pendingDecision();
    }

    public java.util.concurrent.CompletableFuture<
            com.visitor.game.events.PendingOptionalReplacement> submitRegisteredDamageDecision(
            UUID actor,UUID decisionId,com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        java.util.Objects.requireNonNull(actor,"actor");
        java.util.Objects.requireNonNull(decisionId,"decisionId");
        java.util.Objects.requireNonNull(answer,"answer");
        java.util.concurrent.CompletableFuture<
                com.visitor.game.events.PendingOptionalReplacement> result=
                new java.util.concurrent.CompletableFuture<>();
        java.util.concurrent.CompletableFuture<Void> scheduled=executeControl(() -> {
            try { result.complete(answerRegisteredDamageParent(actor,decisionId,answer)); }
            catch(RuntimeException | Error failure) {
                result.completeExceptionally(failure);
                throw failure;
            }
        });
        scheduled.whenComplete((ignored,failure) -> {
            if(failure!=null)result.completeExceptionally(failure);
        });
        return result;
    }

    public java.util.concurrent.CompletableFuture<Boolean> cancelRegisteredDamageDecision(
            UUID controller,UUID decisionId) {
        java.util.Objects.requireNonNull(controller,"controller");
        java.util.Objects.requireNonNull(decisionId,"decisionId");
        java.util.concurrent.CompletableFuture<Boolean> result=
                new java.util.concurrent.CompletableFuture<>();
        java.util.concurrent.CompletableFuture<Void> scheduled=executeControl(() -> {
            try {
                if(pendingDamageParent==null) { result.complete(false); return; }
                com.visitor.game.events.PendingOptionalReplacement pending=
                        pendingDamageParent.pendingDecision();
                if(pending==null || !pending.decisionId().equals(decisionId))
                    throw new IllegalArgumentException("Unknown damage decision");
                if(!pending.controllerId().equals(controller))
                    throw new SecurityException("Wrong decision controller");
                cancelRegisteredDamageParent();
                result.complete(true);
            } catch(RuntimeException | Error failure) {
                result.completeExceptionally(failure);
                throw failure;
            }
        });
        scheduled.whenComplete((ignored,failure) -> {
            if(failure!=null)result.completeExceptionally(failure);
        });
        return result;
    }

    public void cancelRegisteredDamageParent() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        pendingDamageParent=null;
        pendingDamageSource=null;
        pendingDamageBefore=null;
        pendingDamageTargets=null;
        pendingDamageAmount=0;
    }

    private boolean committingSuspendedDamage;

    private com.visitor.game.events.ReplacementBatchSession pendingZoneParent;
    private UUID pendingZonePlayer;
    private Zone pendingZoneFrom, pendingZoneTo;
    private com.visitor.game.events.StagedCardState.Snapshot pendingZoneBefore;
    private java.util.Map<UUID,java.util.Map<Zone,java.util.List<UUID>>> pendingZoneOrder;
    private boolean committingSuspendedZone;

    public com.visitor.game.events.PendingOptionalReplacement beginRegisteredZoneParent(
            UUID playerId,java.util.List<UUID> ids,Zone from,Zone to,
            com.visitor.game.events.EventFoundation.Registry registry,
            java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings,
            com.visitor.game.events.OptionalReplacementPreferences preferences,
            com.visitor.game.events.EventAbilities.RulesView view) {
        if(!isMatchThread() || isEnded() || hasSuspendedParentOperation()
                || hasActiveRecordedActionTransaction() || isDispatchingFacts())
            throw new IllegalStateException("Active unsuspended match owner required");
        requireApprovedOptionalText(bindings);
        java.util.Objects.requireNonNull(ids,"ids");
        if(playerId==null || from==null || to==null || from==to)
            throw new IllegalArgumentException("Invalid zone parent");
        if(from!=Zone.Deck && from!=Zone.Hand && from!=Zone.Discard_Pile)
            throw new IllegalArgumentException("Active source zone");
        if(to!=Zone.Deck && to!=Zone.Hand && to!=Zone.Discard_Pile)
            throw new IllegalArgumentException("Active destination zone");
        com.visitor.game.Player player=players.get(playerId);
        if(player==null)throw new IllegalArgumentException("Unknown player");
        java.util.List<UUID> selected=new java.util.ArrayList<>(ids);
        if(selected.contains(null) || new java.util.HashSet<>(selected).size()!=selected.size())
            throw new IllegalArgumentException("Duplicate zone child");
        com.visitor.game.events.StagedCardState.Snapshot before=snapshotLiveCardPreState();
        java.util.Map<UUID,java.util.Map<Zone,java.util.List<UUID>>> allZoneOrder=
                beginInactiveZonePlan().initial();
        java.util.List<com.visitor.game.events.EventAttempt> roots=new java.util.ArrayList<>();
        com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                com.visitor.game.events.EventCause.Kind.RULE,null,null);
        for(UUID cardId:selected)roots.add(new com.visitor.game.events.TypedAttempts.MoveCard(
                com.visitor.game.events.EventId.fresh(),null,cause,playerId,
                cardId,from.name(),to.name()));
        com.visitor.game.events.ReplacementBatchSession parent=
                new com.visitor.game.events.ReplacementBatchSession(
                        roots,registry,bindings,preferences,view,this::nextUuid);
        parent.start();
        if(!sameLiveCardState(before,snapshotLiveCardPreState())
                || !allZoneOrder.equals(beginInactiveZonePlan().initial()))
            throw new IllegalStateException("Replacement callback changed zone pre-state");
        pendingZoneParent=parent;
        pendingZonePlayer=playerId;
        pendingZoneFrom=from;
        pendingZoneTo=to;
        pendingZoneBefore=before;
        pendingZoneOrder=allZoneOrder;
        if(parent.complete()) {
            try {
                commitPendingZoneParent();
            } catch(RuntimeException | Error failure) {
                cancelRegisteredZoneParent();
                throw failure;
            }
            return null;
        }
        com.visitor.game.events.PendingOptionalReplacement pending=parent.pendingDecision();
        try { publishOptionalReplacementChoice(pending); }
        catch(RuntimeException | Error failure) {
            cancelRegisteredZoneParent();
            throw failure;
        }
        return pending;
    }

    private void commitPendingZoneParent() {
        if(pendingZoneParent==null || !pendingZoneParent.complete())
            throw new IllegalStateException("Zone parent incomplete");
        com.visitor.game.Player player=players.get(pendingZonePlayer);
        if(player==null || !sameLiveCardState(pendingZoneBefore,snapshotLiveCardPreState())
                || !pendingZoneOrder.equals(beginInactiveZonePlan().initial()))
            throw new IllegalStateException("Stale suspended zone parent");
        java.util.List<UUID> cards=new java.util.ArrayList<>();
        java.util.Set<UUID> seen=new java.util.HashSet<>();
        for(com.visitor.game.events.EventAttempt attempt:pendingZoneParent.committedAttempts()) {
            if(!(attempt instanceof com.visitor.game.events.TypedAttempts.MoveCard))
                throw new IllegalStateException("Unsupported replacement child");
            com.visitor.game.events.TypedAttempts.MoveCard move=
                    (com.visitor.game.events.TypedAttempts.MoveCard)attempt;
            if(!pendingZonePlayer.equals(move.affectedPlayer())
                    || !pendingZoneFrom.name().equals(move.fromZone())
                    || !pendingZoneTo.name().equals(move.toZone())
                    || !seen.add(move.cardId()))
                throw new IllegalStateException("Unsupported redirected zone child");
            cards.add(move.cardId());
        }
        com.visitor.game.events.StagedInactiveZonePlan staged=beginInactiveZonePlan();
        for(UUID id:cards)
            staged.move(pendingZonePlayer,id,pendingZoneFrom,pendingZoneTo);
        staged.seal();
        committingSuspendedZone=true;
        try {
            if(!cards.isEmpty())
                transferInactiveCardsAtomically(pendingZonePlayer,cards,pendingZoneFrom,pendingZoneTo);
            cancelRegisteredZoneParent();
        } finally {
            committingSuspendedZone=false;
        }
    }

    public com.visitor.game.events.PendingOptionalReplacement answerRegisteredZoneParent(
            UUID actor,UUID decisionId,com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        if(!isMatchThread() || isEnded() || pendingZoneParent==null)
            throw new IllegalStateException("No pending zone parent");
        com.visitor.game.events.PendingOptionalReplacement pending=pendingZoneParent.pendingDecision();
        if(pending==null || !pending.decisionId().equals(decisionId))
            throw new IllegalArgumentException("Unknown zone decision");
        if(!pending.controllerId().equals(actor))throw new SecurityException("Wrong controller");
        com.visitor.game.Player zonePlayer=players.get(pendingZonePlayer);
        if(zonePlayer==null || !sameLiveCardState(pendingZoneBefore,snapshotLiveCardPreState())
                || !pendingZoneOrder.equals(beginInactiveZonePlan().initial())) {
            cancelRegisteredZoneParent();
            throw new IllegalStateException("Suspended zone pre-state changed");
        }
        try {
            pendingZoneParent.answer(actor,decisionId,answer);
            if(!pendingZoneParent.complete())return pendingZoneParent.pendingDecision();
            commitPendingZoneParent();
            return null;
        } catch(RuntimeException | Error failure) {
            if(pendingZoneParent!=null && (pendingZoneParent.pendingAnswerConsumed()
                    || pendingZoneParent.complete()))
                cancelRegisteredZoneParent();
            throw failure;
        }
    }

    /** Route authenticated zone-choice responses onto the match control lane. */
    public java.util.concurrent.CompletableFuture<
            com.visitor.game.events.PendingOptionalReplacement>
            submitRegisteredZoneDecision(UUID actor,UUID decisionId,
                    com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        java.util.Objects.requireNonNull(actor,"actor");
        java.util.Objects.requireNonNull(decisionId,"decisionId");
        java.util.Objects.requireNonNull(answer,"answer");
        java.util.concurrent.CompletableFuture<
                com.visitor.game.events.PendingOptionalReplacement> result=
                new java.util.concurrent.CompletableFuture<>();
        java.util.concurrent.CompletableFuture<Void> scheduled=executeControl(() -> {
            try {
                result.complete(answerRegisteredZoneParent(actor,decisionId,answer));
            } catch(RuntimeException | Error failure) {
                result.completeExceptionally(failure);
                throw failure;
            }
        });
        scheduled.whenComplete((ignored,failure) -> {
            if(failure!=null)result.completeExceptionally(failure);
        });
        return result;
    }

    public com.visitor.game.events.PendingOptionalReplacement pendingRegisteredZoneDecision() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return pendingZoneParent==null?null:pendingZoneParent.pendingDecision();
    }

    /** Timeout/disconnect cancellation never fabricates an Apply/Decline. */
    public java.util.concurrent.CompletableFuture<Boolean> cancelRegisteredZoneDecision(
            UUID controller,UUID decisionId) {
        java.util.Objects.requireNonNull(controller,"controller");
        java.util.Objects.requireNonNull(decisionId,"decisionId");
        java.util.concurrent.CompletableFuture<Boolean> result=
                new java.util.concurrent.CompletableFuture<>();
        java.util.concurrent.CompletableFuture<Void> scheduled=executeControl(() -> {
            try {
                if(pendingZoneParent==null) {
                    result.complete(false);
                    return;
                }
                com.visitor.game.events.PendingOptionalReplacement pending=
                        pendingZoneParent.pendingDecision();
                if(pending==null || !pending.decisionId().equals(decisionId))
                    throw new IllegalArgumentException("Unknown pending zone decision");
                if(!pending.controllerId().equals(controller))
                    throw new SecurityException("Wrong pending decision controller");
                cancelRegisteredZoneParent();
                result.complete(true);
            } catch(RuntimeException | Error failure) {
                result.completeExceptionally(failure);
                throw failure;
            }
        });
        scheduled.whenComplete((ignored,failure) -> {
            if(failure!=null)result.completeExceptionally(failure);
        });
        return result;
    }

    public void cancelRegisteredZoneParent() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        pendingZoneParent=null;
        pendingZonePlayer=null;
        pendingZoneFrom=null;
        pendingZoneTo=null;
        pendingZoneBefore=null;
        pendingZoneOrder=null;
    }

    private boolean committingSuspendedDraw;
    private void requireNoSuspendedParentMutation() {
        if((pendingDrawOperation!=null && !committingSuspendedDraw)
                || (pendingZoneParent!=null && !committingSuspendedZone)
                || (pendingDamageParent!=null && !committingSuspendedDamage))
            throw new IllegalStateException("Authoritative parent draw operation suspended");
    }
    private com.visitor.game.events.MixedReplacementOperation pendingDrawOperation;
    private com.visitor.game.events.TypedAttempts.DrawOne pendingDrawRoot;
    private com.visitor.game.events.StagedCardState.Snapshot pendingDrawPreState;
    private java.util.Map<UUID,java.util.Map<Zone,java.util.List<UUID>>> pendingDrawZoneOrder;

    public com.visitor.game.events.PendingOptionalReplacement beginRegisteredDrawOperation(
            com.visitor.game.events.TypedAttempts.DrawOne root,
            com.visitor.game.events.EventFoundation.Registry registry,
            java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings,
            com.visitor.game.events.OptionalReplacementPreferences preferences,
            com.visitor.game.events.EventAbilities.RulesView view) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        if(hasSuspendedParentOperation())
            throw new IllegalStateException("Another authoritative parent is suspended");
        requireApprovedOptionalText(bindings);
        java.util.Objects.requireNonNull(root,"root");
        // The pre-state must be captured before replacement predicates run.
        // Predicates are read-only; a callback that changes authoritative
        // card membership or health cannot issue a pending prompt.
        com.visitor.game.events.StagedCardState.Snapshot preState=snapshotLiveCardPreState();
        java.util.Map<UUID,java.util.Map<Zone,java.util.List<UUID>>> zoneOrder=
                beginInactiveZonePlan().initial();
        com.visitor.game.events.MixedReplacementOperation operation =
                new com.visitor.game.events.MixedReplacementOperation(registry,bindings,preferences,view);
        operation.start(root);
        if(!sameLiveCardState(preState,snapshotLiveCardPreState()))
            throw new IllegalStateException("Replacement evaluation changed live card state");
        if(!zoneOrder.equals(beginInactiveZonePlan().initial()))
            throw new IllegalStateException("Replacement evaluation changed live zone order");
        if(operation.complete()) {
            commitCompletedDrawOperation(root,operation);
            return null;
        }
        if(!players.containsKey(root.playerId()))
            throw new IllegalArgumentException("Unknown draw player");
        pendingDrawOperation=operation;
        pendingDrawRoot=root;
        pendingDrawPreState=preState;
        pendingDrawZoneOrder=zoneOrder;
        com.visitor.game.events.PendingOptionalReplacement pending=operation.pendingDecision();
        try { publishOptionalReplacementChoice(pending); }
        catch(RuntimeException | Error failure) {
            cancelRegisteredDrawOperation();
            throw failure;
        }
        return pending;
    }

    public com.visitor.game.events.PendingOptionalReplacement answerRegisteredDrawOperation(
            UUID actor,UUID decisionId,
            com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        if(pendingDrawOperation==null)throw new IllegalStateException("No pending draw operation");
        if(!sameLiveCardState(pendingDrawPreState,snapshotLiveCardPreState()))
            throw new IllegalStateException("Pending draw pre-state changed");
        if(!pendingDrawZoneOrder.equals(beginInactiveZonePlan().initial()))
            throw new IllegalStateException("Pending draw zone order changed");
        try {
            pendingDrawOperation.answer(actor,decisionId,answer);
        } catch(RuntimeException | Error failure) {
            // Preserve the prompt for an invalid/unauthorized answer, but
            // cancel a consumed one-shot token if continuation later fails.
            if(pendingDrawOperation!=null && pendingDrawOperation.pendingAnswerConsumed())
                cancelRegisteredDrawOperation();
            throw failure;
        }
        if(!sameLiveCardState(pendingDrawPreState,snapshotLiveCardPreState())) {
            cancelRegisteredDrawOperation();
            throw new IllegalStateException("Optional response mutated authoritative pre-state");
        }
        if(!pendingDrawZoneOrder.equals(beginInactiveZonePlan().initial())) {
            cancelRegisteredDrawOperation();
            throw new IllegalStateException("Optional response changed pending zone order");
        }
        if(!pendingDrawOperation.complete())return pendingDrawOperation.pendingDecision();
        try {
            commitCompletedDrawOperation(pendingDrawRoot,pendingDrawOperation);
        } catch(RuntimeException | Error failure) {
            // The response has been consumed. Do not leave a completed parent
            // eligible for a duplicate commit on a replayed decision.
            cancelRegisteredDrawOperation();
            throw failure;
        }
        cancelRegisteredDrawOperation();
        return null;
    }

    /** Route authenticated optional responses onto the authoritative match worker. */
    public java.util.concurrent.CompletableFuture<
            com.visitor.game.events.PendingOptionalReplacement>
            submitRegisteredDrawDecision(UUID actor,UUID decisionId,
                    com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        java.util.Objects.requireNonNull(actor,"actor");
        java.util.Objects.requireNonNull(decisionId,"decision");
        java.util.Objects.requireNonNull(answer,"answer");
        java.util.concurrent.CompletableFuture<
                com.visitor.game.events.PendingOptionalReplacement> result =
                new java.util.concurrent.CompletableFuture<>();
        java.util.concurrent.CompletableFuture<Void> scheduled=executeControl(() -> {
            try {
                result.complete(answerRegisteredDrawOperation(actor,decisionId,answer));
            } catch(RuntimeException | Error failure) {
                result.completeExceptionally(failure);
                throw failure;
            }
        });
        scheduled.whenComplete((ignored,failure) -> {
            if(failure!=null)result.completeExceptionally(failure);
        });
        return result;
    }

    /**
     * Timeout/disconnect cancellation is not a replacement choice. It
     * invalidates the suspended operation without applying any pending child.
     * The decision identity and controller are checked on the match owner.
     */
    public java.util.concurrent.CompletableFuture<Boolean>
            cancelRegisteredDrawDecision(UUID controller,UUID decisionId) {
        java.util.Objects.requireNonNull(controller,"controller");
        java.util.Objects.requireNonNull(decisionId,"decision");
        java.util.concurrent.CompletableFuture<Boolean> result=
                new java.util.concurrent.CompletableFuture<>();
        java.util.concurrent.CompletableFuture<Void> scheduled=executeControl(() -> {
            try {
                if(pendingDrawOperation==null) {
                    result.complete(false);
                    return;
                }
                com.visitor.game.events.PendingOptionalReplacement pending=
                        pendingDrawOperation.pendingDecision();
                if(pending==null || !pending.decisionId().equals(decisionId))
                    throw new IllegalArgumentException("Unknown pending draw decision");
                if(!controller.equals(pending.controllerId()))
                    throw new SecurityException("Wrong pending decision controller");
                cancelRegisteredDrawOperation();
                result.complete(true);
            } catch(RuntimeException | Error failure) {
                result.completeExceptionally(failure);
                throw failure;
            }
        });
        scheduled.whenComplete((ignored,failure) -> {
            if(failure!=null)result.completeExceptionally(failure);
        });
        return result;
    }

    /** Reconnect-safe read of the currently issued draw choice on its owner. */
    public com.visitor.game.events.PendingOptionalReplacement
            pendingRegisteredDrawDecision() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return pendingDrawOperation==null?null:pendingDrawOperation.pendingDecision();
    }

    /** Exactly one replacement parent may be suspended on the match owner. */
    public com.visitor.game.events.PendingOptionalReplacement pendingRegisteredOptionalDecision() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        com.visitor.game.events.PendingOptionalReplacement draw=pendingRegisteredDrawDecision();
        com.visitor.game.events.PendingOptionalReplacement zone=pendingRegisteredZoneDecision();
        com.visitor.game.events.PendingOptionalReplacement damage=pendingRegisteredDamageDecision();
        int count=(draw==null?0:1)+(zone==null?0:1)+(damage==null?0:1);
        if(count>1)throw new IllegalStateException("Multiple suspended replacement parents");
        return draw!=null?draw:zone!=null?zone:damage;
    }

    /** The wire reply must match the issued decision, ability and controller. */
    public com.visitor.game.events.PendingOptionalReplacement answerRegisteredOptionalReplacement(
            UUID actor,UUID decisionId,UUID abilityId,
            com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        com.visitor.game.events.PendingOptionalReplacement pending=pendingRegisteredOptionalDecision();
        if(pending==null || !pending.decisionId().equals(decisionId)
                || !pending.abilityId().equals(abilityId))
            throw new IllegalArgumentException("Unknown optional replacement choice");
        if(!pending.controllerId().equals(actor))throw new SecurityException("Wrong controller");
        if(pendingDrawOperation!=null)return answerRegisteredDrawOperation(actor,decisionId,answer);
        if(pendingZoneParent!=null)return answerRegisteredZoneParent(actor,decisionId,answer);
        return answerRegisteredDamageParent(actor,decisionId,answer);
    }

    public void publishOptionalReplacementChoice(
            com.visitor.game.events.PendingOptionalReplacement pending) {
        if(!isMatchThread() || pending==null
                || pending!=pendingRegisteredOptionalDecision())
            throw new IllegalArgumentException("Choice is no longer pending");
        sendOptionalReplacementChoice(pending);
    }

    public void cancelRegisteredDrawOperation() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        pendingDrawOperation=null;
        pendingDrawRoot=null;
        pendingDrawPreState=null;
        pendingDrawZoneOrder=null;
    }

    private static boolean sameLiveCardState(
            com.visitor.game.events.StagedCardState.Snapshot before,
            com.visitor.game.events.StagedCardState.Snapshot after) {
        if(before==null || after==null || before.cards().size()!=after.cards().size())
            return false;
        for(java.util.Map.Entry<UUID,com.visitor.game.events.StagedCardState.CardValue> entry:
                before.cards().entrySet()) {
            com.visitor.game.events.StagedCardState.CardValue current=after.cards().get(entry.getKey());
            com.visitor.game.events.StagedCardState.CardValue expected=entry.getValue();
            if(current==null || !expected.controller.equals(current.controller)
                    || !expected.zone.equals(current.zone) || expected.health!=current.health)
                return false;
        }
        return true;
    }

    private void commitCompletedDrawOperation(
            com.visitor.game.events.TypedAttempts.DrawOne root,
            com.visitor.game.events.MixedReplacementOperation operation) {
        java.util.List<com.visitor.game.events.EventAttempt> attempts=operation.committedAttempts();
        java.util.Set<com.visitor.game.events.EventId> seen=new java.util.HashSet<>();
        for(com.visitor.game.events.EventAttempt attempt:attempts)
            if(!(attempt instanceof com.visitor.game.events.TypedAttempts.DrawOne)
                    || !root.playerId().equals(attempt.affectedPlayer())
                    || !seen.add(attempt.id()))
                throw new IllegalArgumentException("Invalid replacement draw transcript");
        if(committedExpandedDrawIds.contains(root.id())
                || !java.util.Collections.disjoint(committedExpandedDrawIds,seen))
            throw new IllegalStateException("Draw replacement already committed");
        com.visitor.game.Player player=players.get(root.playerId());
        if(player==null || attempts.size()>player.deck.size())
            throw new IllegalArgumentException("Insufficient deck for draw replacement");
        java.util.List<UUID> ids=new java.util.ArrayList<>();
        for(int i=0;i<attempts.size();i++)ids.add(player.deck.get(i).getId());
        java.util.Set<com.visitor.game.events.EventId> reserved =
                new java.util.HashSet<>(seen);
        reserved.add(root.id());
        if(!java.util.Collections.disjoint(committedExpandedDrawIds,reserved))
            throw new IllegalStateException("Draw replacement already committed");
        java.util.Set<com.visitor.game.events.EventId> publishedIds =
                new java.util.HashSet<>(committedExpandedDrawIds);
        publishedIds.addAll(reserved);
        committingSuspendedDraw=true;
        try {
            if(!ids.isEmpty())transferDeckCardsAtomically(root.playerId(),ids);
            committedExpandedDrawIds=publishedIds;
        } finally {
            committingSuspendedDraw=false;
        }
    }

    // Match-owned optional decision suspension. This does not authorize a
    // gameplay commit while the enclosing replacement operation is pending.
    private final java.util.Map<UUID,com.visitor.game.events.OptionalReplacementSession>
            pendingOptionalReplacementSessions = new java.util.LinkedHashMap<>();

    public com.visitor.game.events.PendingOptionalReplacement suspendOptionalReplacement(
            com.visitor.game.events.MixedReplacementResolver resolver,
            com.visitor.game.events.MixedReplacementResolver.Step step,
            com.visitor.game.events.EventFoundation.Registry registry,
            java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings,
            com.visitor.game.events.EventAbilities.RulesView view) {
        if(!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        requireApprovedOptionalText(bindings);
        com.visitor.game.events.OptionalReplacementSession session =
                new com.visitor.game.events.OptionalReplacementSession(
                        resolver,step,registry,bindings,view);
        com.visitor.game.events.PendingOptionalReplacement decision=session.decision();
        pendingOptionalReplacementSessions.put(decision.decisionId(),session);
        return decision;
    }

    /** Terminal/concession cancellation does not apply a default answer. */
    public int cancelPendingOptionalReplacements() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        int count=pendingOptionalReplacementSessions.size();
        pendingOptionalReplacementSessions.clear();
        return count;
    }

    /** Reconnect-safe immutable pending-decision snapshot, without live views. */
    public java.util.List<com.visitor.game.events.PendingOptionalReplacement>
            pendingOptionalReplacementDecisions() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        java.util.List<com.visitor.game.events.PendingOptionalReplacement> result =
                new java.util.ArrayList<>();
        for(com.visitor.game.events.OptionalReplacementSession session:
                pendingOptionalReplacementSessions.values())
            result.add(session.decision());
        return java.util.Collections.unmodifiableList(result);
    }

    /** Authenticated match-owner response; the caller must resume the enclosing
     * operation and commit only after all replacement children finish. */
    public com.visitor.game.events.MixedReplacementResolver.Step answerOptionalReplacement(
            UUID actor,UUID decisionId,
            com.visitor.game.events.PendingOptionalReplacement.Answer answer) {
        if(!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        com.visitor.game.events.OptionalReplacementSession session =
                pendingOptionalReplacementSessions.get(decisionId);
        if(session==null)throw new IllegalArgumentException("Unknown optional decision");
        com.visitor.game.events.MixedReplacementResolver.Step resolved =
                session.answer(actor,decisionId,answer);
        pendingOptionalReplacementSessions.remove(decisionId);
        return resolved;
    }

    private final com.visitor.game.events.EventFoundation.Registry typedDrawTriggerRegistry =
            new com.visitor.game.events.EventFoundation.Registry();
    // Legacy setup may move cards directly before any typed registration exists.
    // Once typed observation has begun, direct off-owner legacy mutation
    // cannot bypass source cleanup or pending captured work.
    private volatile boolean typedEventOwnershipRequired;
    // Preserve registration order after source departure: already-captured
    // death triggers must retain their original deterministic stack ordering.
    private final java.util.Map<UUID,Long> typedTriggerHistoricalOrder =
            new java.util.HashMap<>();
    private final java.util.Map<UUID,com.visitor.game.events.EventAbilities.Trigger<?>>
            typedDrawTriggerBindings = new java.util.HashMap<>();
    private final java.util.ArrayList<com.visitor.game.events.EventAbilities.CapturedTrigger>
            committedDrawTriggerCaptures = new java.util.ArrayList<>();
    // Typed captures remain immutable until an explicit placement checkpoint.
    // This is a typed pending queue, not a legacy stack card or callback.
    private final java.util.ArrayList<com.visitor.game.events.EventAbilities.CapturedTrigger>
            pendingTypedDrawTriggers = new java.util.ArrayList<>();
    private final java.util.ArrayList<com.visitor.game.events.EventAbilities.CapturedTrigger>
            placedTypedDrawTriggers = new java.util.ArrayList<>();

    // Preserve effect resolvers for already-captured last-known-source triggers.
    private final java.util.Map<UUID,java.util.function.Consumer<
            com.visitor.game.events.EventAbilities.CapturedTrigger>>
            typedDrawTriggerResolvers = new java.util.HashMap<>();
    private boolean typedDrawExecutorBound;

    @Override
    protected boolean typedStackStateRequiresOwner() {
        return super.typedStackStateRequiresOwner() || typedEventOwnershipRequired;
    }

    /** Legacy fixture calls are synchronous until typed observation starts. */
    public void requireOwnerForTypedMutation() {
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed mutation");
    }

    public void registerTypedDrawTriggerResolver(UUID abilityId,
            java.util.function.Consumer<com.visitor.game.events.EventAbilities.CapturedTrigger> resolver) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(abilityId,"abilityId");
        java.util.Objects.requireNonNull(resolver,"resolver");
        if(!typedDrawTriggerBindings.containsKey(abilityId))
            throw new IllegalArgumentException("Unknown typed draw ability");
        if(typedDrawTriggerResolvers.containsKey(abilityId))
            throw new IllegalArgumentException("Duplicate typed draw resolver");
        if(!typedDrawExecutorBound) {
            bindTypedTriggerExecutor(trigger -> {
                java.util.function.Consumer<com.visitor.game.events.EventAbilities.CapturedTrigger>
                        effect=typedDrawTriggerResolvers.get(trigger.abilityId());
                if(effect==null)throw new IllegalStateException("Missing typed draw effect resolver");
                effect.accept(trigger);
            });
            typedDrawExecutorBound=true;
        }
        typedDrawTriggerResolvers.put(abilityId,resolver);
    }

    /** Event-family-neutral typed observer registration for draw, move and damage facts. */
    public void registerTypedEventTrigger(com.visitor.game.events.EventAbilities.Trigger<?> ability,
            com.visitor.game.events.SourceSnapshot source,
            java.util.function.Consumer<com.visitor.game.events.EventAbilities.CapturedTrigger> effect) {
        if(!isMatchThread() || isEnded() || hasSuspendedParentOperation())
            throw new IllegalStateException("Active unsuspended match owner required");
        java.util.Objects.requireNonNull(effect,"effect");
        registerLiveTypedDrawTrigger(ability,source);
        registerTypedDrawTriggerResolver(ability.id(),effect);
    }

    public void registerTypedDrawTrigger(com.visitor.game.events.EventAbilities.Trigger<?> ability,
            com.visitor.game.events.SourceSnapshot source) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        com.visitor.game.events.EventAbility.validate(ability);
        java.util.Objects.requireNonNull(source,"source");
        if(!ability.sourceCardId().equals(source.cardId()))
            throw new IllegalArgumentException("Source mismatch");
        typedDrawTriggerRegistry.register(ability.id(),source,false);
        typedEventOwnershipRequired=true;
        for(com.visitor.game.events.EventFoundation.Registration registration:
                typedDrawTriggerRegistry.snapshot())
            if(registration.abilityId().equals(ability.id())) {
                typedTriggerHistoricalOrder.put(ability.id(),registration.order());
                break;
            }
        typedDrawTriggerBindings.put(ability.id(),ability);
    }

    /** Strict live-source registration for migrated battlefield draw triggers. */
    public void registerLiveTypedDrawTrigger(com.visitor.game.events.EventAbilities.Trigger<?> ability,
            com.visitor.game.events.SourceSnapshot source) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(ability,"ability");
        java.util.Objects.requireNonNull(source,"source");
        Card card=getCard(source.cardId());
        com.visitor.game.Player controller=players.get(source.controllerId());
        if(card==null || controller==null || card.zone!=Zone.Play
                || !Zone.Play.name().equals(source.zone())
                || !source.controllerId().equals(card.controller)
                || source.battlefieldGeneration()!=card.getBattlefieldGeneration()
                || java.util.Collections.frequency(controller.playArea,card)!=1)
            throw new IllegalArgumentException("Stale typed draw source");
        registerTypedDrawTrigger(ability,source);
    }

    /** Capture-only typed trigger checkpoint; never invokes legacy event callbacks. */
    public java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger>
            placePendingTypedDrawTriggersAtCheckpoint() {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        if(hasActiveRecordedActionTransaction())
            throw new IllegalStateException("Typed trigger placement during staged transaction");
        if(isDispatchingFacts())
            throw new IllegalStateException("Typed trigger placement during nested legacy dispatch");
        // Keep committed captures immutable until the enclosing placement boundary.
        // Registration order is stable within each controller's group; occurrence
        // order remains stable when an ability observes several committed facts.
        java.util.Map<UUID,Long> registrationOrder=
                new java.util.HashMap<>(typedTriggerHistoricalOrder);
        for(com.visitor.game.events.EventFoundation.Registration registration:
                typedDrawTriggerRegistry.snapshot())
            registrationOrder.put(registration.abilityId(),registration.order());
        java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> ordered=
                new java.util.ArrayList<>(pendingTypedDrawTriggers);
        ordered.sort(java.util.Comparator
                .comparingInt((com.visitor.game.events.EventAbilities.CapturedTrigger trigger) ->
                        java.util.Objects.equals(turnPlayer,trigger.source().controllerId()) ? 0 : 1)
                .thenComparingLong(trigger -> registrationOrder.getOrDefault(
                        trigger.abilityId(),Long.MAX_VALUE)));
        java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> placed=
                java.util.Collections.unmodifiableList(new java.util.ArrayList<>(ordered));
        placedTypedDrawTriggers.ensureCapacity(placedTypedDrawTriggers.size()+ordered.size());
        // Stack insertion is LIFO: last placed resolves first.
        placeTypedTriggersOnStack(ordered);
        placedTypedDrawTriggers.addAll(ordered);
        pendingTypedDrawTriggers.clear();
        return placed;
    }

    /** Pending immutable captures are observable without triggering placement. */
    public java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger>
            pendingTypedDrawTriggersSnapshot() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(
                new java.util.ArrayList<>(pendingTypedDrawTriggers));
    }

    /** Typed placement history, separate from legacy card stack entries. */
    public java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger>
            placedTypedDrawTriggers() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(new java.util.ArrayList<>(placedTypedDrawTriggers));
    }

    /** Card lifecycle bridge for legacy setup before typed registration begins. */
    public void retireTypedDrawTriggersOnCardExit(UUID cardId,long battlefieldGeneration) {
        if(!isMatchThread() && !typedEventOwnershipRequired)return;
        unregisterTypedDrawTriggersForSource(cardId,battlefieldGeneration);
    }

    /** Remove a typed draw observer when its source battlefield incarnation expires. */
    public int unregisterTypedDrawTriggersForSource(UUID cardId,long battlefieldGeneration) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(cardId,"cardId");
        if(battlefieldGeneration<0)throw new IllegalArgumentException("Negative generation");
        java.util.List<UUID> expired=new java.util.ArrayList<>();
        for(com.visitor.game.events.EventFoundation.Registration registration:
                typedDrawTriggerRegistry.snapshot()) {
            com.visitor.game.events.SourceSnapshot source=registration.source();
            if(source.cardId().equals(cardId)
                    && source.battlefieldGeneration()==battlefieldGeneration)
                expired.add(registration.abilityId());
        }
        for(UUID abilityId:expired) {
            typedDrawTriggerRegistry.unregister(abilityId);
            typedDrawTriggerBindings.remove(abilityId);
        }
        return expired.size();
    }

    /** Preserve registration IDs while explicitly rebinding an incarnation's controller. */
    public int rebindTypedDrawTriggerController(UUID cardId,long battlefieldGeneration,UUID controllerId) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(cardId,"cardId");
        java.util.Objects.requireNonNull(controllerId,"controllerId");
        if(battlefieldGeneration<0)throw new IllegalArgumentException("Negative generation");
        Card source=getCard(cardId);
        com.visitor.game.Player controller=players.get(controllerId);
        if(source==null || source.zone!=Zone.Play
                || source.getBattlefieldGeneration()!=battlefieldGeneration
                || !controllerId.equals(source.controller) || controller==null
                || java.util.Collections.frequency(controller.playArea,source)!=1)
            throw new IllegalArgumentException("Stale or unauthorized typed trigger controller");
        return typedDrawTriggerRegistry.rebindController(cardId,battlefieldGeneration,controllerId);
    }

    public java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger>
            committedDrawTriggerCaptures() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(
                new java.util.ArrayList<>(committedDrawTriggerCaptures));
    }

    private static <F extends com.visitor.game.events.EventFact>
            com.visitor.game.events.EventAbilities.CapturedTrigger captureTypedDrawTrigger(
            com.visitor.game.events.EventAbilities.Trigger<F> ability,
            com.visitor.game.events.EventFact fact,
            com.visitor.game.events.SourceSnapshot source) {
        F typed=ability.factType().cast(fact);
        if(!ability.matches(typed,source))return null;
        com.visitor.game.events.EventAbilities.CapturedTrigger captured=
                java.util.Objects.requireNonNull(ability.capture(typed,source),"trigger capture");
        if(!ability.id().equals(captured.abilityId())
                || !source.cardId().equals(captured.source().cardId())
                || !source.controllerId().equals(captured.source().controllerId())
                || source.battlefieldGeneration()!=captured.source().battlefieldGeneration()
                || !source.zone().equals(captured.source().zone())
                || captured.fact()!=fact)
            throw new IllegalStateException("Captured trigger attribution mismatch");
        return captured;
    }

    /**
     * One authoritative draw batch with a caller-supplied immutable legacy event
     * transcript. No callback is executed during staging; failed validation
     * aborts the event outbox and cannot expose queued legacy events.
     */
    public void transferDeckCardsWithBufferedFacts(UUID playerId, java.util.List<UUID> ids,
            java.util.List<com.visitor.game.events.EventFact> events, boolean processAtCommit) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(events,"events");
        java.util.List<com.visitor.game.events.EventFact> copied=new java.util.ArrayList<>(events);
        if(copied.contains(null))throw new IllegalArgumentException("Null event");
        beginBufferedFactPublication();
        try {
            beginRecordedActionTransaction();
        } catch(RuntimeException | Error failure) {
            abortBufferedFactPublication();
            throw failure;
        }
        boolean transferred=false;
        try {
            for(int i=0;i<copied.size();i++)
                publishFact(copied.get(i),processAtCommit && i==copied.size()-1);
            transferDeckCardsAtomically(playerId,ids);
            transferred=true;
        } finally {
            if(!transferred) {
                abortRecordedActionTransaction();
                abortBufferedFactPublication();
            }
        }
        // Legacy dispatch runs only after the authoritative transfer committed.
        commitBufferedFactPublication();
        commitRecordedActionTransaction();
    }

    /**
     * Restricted draw transaction with both legacy event and outward message
     * buffers. A failed child discards both before any publication. Messages
     * are supplied as immutable protocol values and only delivered after the
     * authoritative batch and event-queue publication succeed.
     */
    public void transferDeckCardsWithBufferedEffects(UUID playerId, java.util.List<UUID> ids,
            java.util.List<com.visitor.game.events.EventFact> events,
            java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(events,"events");
        java.util.Objects.requireNonNull(messages,"messages");
        java.util.List<com.visitor.game.events.EventFact> eventCopy=new java.util.ArrayList<>(events);
        java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messageCopy=
                new java.util.LinkedHashMap<>(messages);
        if(eventCopy.contains(null) || messageCopy.containsKey(null) || messageCopy.containsValue(null))
            throw new IllegalArgumentException("Invalid buffered effect");
        // Reject unknown recipients before authoritative zone/fact publication.
        for(UUID recipient:messageCopy.keySet())
            if(!players.containsKey(recipient))throw new IllegalArgumentException("Unknown message recipient");
        beginBufferedFactPublication();
        try {
            beginBufferedOutboundMessages();
            try {
                beginRecordedActionTransaction();
            } catch(RuntimeException | Error failure) {
                abortBufferedOutboundMessages();
                throw failure;
            }
        } catch(RuntimeException | Error failure) {
            abortBufferedFactPublication();
            throw failure;
        }
        boolean committed=false;
        try {
            for(com.visitor.game.events.EventFact event:eventCopy)publishFact(event,false);
            transferDeckCardsAtomically(playerId,ids);
            committed=true;
        } finally {
            if(!committed) {
                abortRecordedActionTransaction();
                abortBufferedFactPublication();
                abortBufferedOutboundMessages();
            }
        }
        // No callback is executed during the live transfer. The event queue is
        // published first; no legacy dispatch is requested by this restricted
        // boundary. Outbound messages are released after event publication.
        commitBufferedFactPublication();
        commitRecordedActionTransaction();
        for(java.util.Map.Entry<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> entry:
                messageCopy.entrySet()) {
            bufferCommittedOutboundMessage(entry.getKey(),entry.getValue());
        }
        commitBufferedOutboundMessages();
    }

    /**
     * Authoritative inactive-zone batch transaction, without trigger or
     * outward-effect dispatch. Battlefield and Stack are excluded because
     * they require registration and terminal checkpoint handling.
     */
    private final java.util.ArrayList<com.visitor.game.events.TypedFacts.CardMoved>
            committedInactiveMoveFacts = new java.util.ArrayList<>();
    private long committedInactiveMoveSequence;
    private final java.util.ArrayList<com.visitor.game.events.EventCoordinator.ActionFrame>
            committedInactiveMoveFrames = new java.util.ArrayList<>();
    public java.util.List<com.visitor.game.events.EventCoordinator.ActionFrame>
            committedInactiveMoveFrames() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(
                new java.util.ArrayList<>(committedInactiveMoveFrames));
    }

    public java.util.List<com.visitor.game.events.TypedFacts.CardMoved> committedInactiveMoveFacts() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(
                new java.util.ArrayList<>(committedInactiveMoveFacts));
    }

    /**
     * Restricted registered replacement bridge for inactive-zone movement.
     * Resolve each ordered proposed child before any authoritative transfer.
     * The committer supports prevention and identity-preserving rewrites;
     * redirected/expanded moves require the general staged zone committer.
     */
    public void transferRegisteredInactiveCardsAtomically(
            UUID playerId,java.util.List<UUID> ids,Zone from,Zone to,
            com.visitor.game.events.EventFoundation.Registry registry,
            java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings,
            com.visitor.game.events.OptionalReplacementPreferences preferences,
            com.visitor.game.events.EventAbilities.RulesView view) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        java.util.Objects.requireNonNull(ids,"ids");
        java.util.Objects.requireNonNull(registry,"registry");
        java.util.Objects.requireNonNull(bindings,"bindings");
        java.util.Objects.requireNonNull(preferences,"preferences");
        java.util.Objects.requireNonNull(view,"view");
        if(playerId==null || from==null || to==null || from==to)
            throw new IllegalArgumentException("Invalid inactive-zone parent");
        if(from!=Zone.Deck && from!=Zone.Hand && from!=Zone.Discard_Pile)
            throw new IllegalArgumentException("Active source zone");
        if(to!=Zone.Deck && to!=Zone.Hand && to!=Zone.Discard_Pile)
            throw new IllegalArgumentException("Active destination zone");
        java.util.List<UUID> selected=new java.util.ArrayList<>(ids);
        if(selected.contains(null) || new java.util.HashSet<>(selected).size()!=selected.size())
            throw new IllegalArgumentException("Duplicate/null zone child");
        com.visitor.game.events.StagedCardState.Snapshot beforeEvaluation=
                snapshotLiveCardPreState();
        java.util.List<com.visitor.game.events.EventAttempt> proposed=new java.util.ArrayList<>();
        com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                com.visitor.game.events.EventCause.Kind.RULE,null,null);
        for(UUID cardId:selected)
            proposed.add(new com.visitor.game.events.TypedAttempts.MoveCard(
                    com.visitor.game.events.EventId.fresh(),null,cause,playerId,
                    cardId,from.name(),to.name()));
        java.util.List<com.visitor.game.events.EventAttempt> resolved=
                com.visitor.game.events.ReplacementBatchEvaluator.evaluateComplete(
                        proposed,registry,bindings,preferences,view);
        java.util.List<UUID> committed=new java.util.ArrayList<>();
        java.util.Set<UUID> uniqueCards=new java.util.HashSet<>();
        for(com.visitor.game.events.EventAttempt outcome:resolved) {
            if(!(outcome instanceof com.visitor.game.events.TypedAttempts.MoveCard))
                throw new IllegalStateException("Replacement changed zone event family");
            com.visitor.game.events.TypedAttempts.MoveCard move=
                    (com.visitor.game.events.TypedAttempts.MoveCard)outcome;
            if(!from.name().equals(move.fromZone())
                    || !to.name().equals(move.toZone())
                    || !playerId.equals(move.affectedPlayer())
                    || !uniqueCards.add(move.cardId()))
                throw new IllegalStateException("Redirected zone move requires general committer");
            committed.add(move.cardId());
        }
        if(!sameLiveCardState(beforeEvaluation,snapshotLiveCardPreState()))
            throw new IllegalStateException("Zone replacement evaluation mutated parent pre-state");
        com.visitor.game.events.StagedCardState stagedZone=
                new com.visitor.game.events.StagedCardState(
                        eventStagingExecutor(),beforeEvaluation);
        try {
            for(UUID cardId:committed)stagedZone.move(cardId,from.name(),to.name());
            stagedZone.preview();
        } finally {
            stagedZone.abort();
        }
        if(!committed.isEmpty())transferInactiveCardsAtomically(playerId,committed,from,to);
    }

    private boolean suppressNestedInactiveCapture;
    private java.util.Map<UUID,com.visitor.game.events.TypedFacts.CardMoved> plannedInactiveMoveFacts;

    /** Prepared pre-exit death observation; no authoritative mutation occurs here. */
    public static final class PreparedDeath {
        private final com.visitor.game.events.TypedFacts.CardDied fact;
        private final com.visitor.game.events.EventCoordinator.ActionFrame frame;
        private final java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures;
        private PreparedDeath(com.visitor.game.events.TypedFacts.CardDied fact,
                com.visitor.game.events.EventCoordinator.ActionFrame frame,
                java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures) {
            this.fact=fact;
            this.frame=frame;
            this.captures=captures;
        }
    }

    private final java.util.ArrayList<com.visitor.game.events.TypedFacts.CardDied>
            committedDeathFacts=new java.util.ArrayList<>();
    private final java.util.ArrayList<com.visitor.game.events.EventCoordinator.ActionFrame>
            committedDeathFrames=new java.util.ArrayList<>();
    private final java.util.Set<String> committedDeathIncarnations=new java.util.HashSet<>();

    public java.util.List<com.visitor.game.events.TypedFacts.CardDied> committedDeathFacts() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(new java.util.ArrayList<>(committedDeathFacts));
    }

    /** Capture self-death observers while the departing incarnation is live. */
    public PreparedDeath prepareDeathObservation(UUID cardId,UUID combatKillerId) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        Card card=getCard(cardId);
        if(card==null || card.zone!=Zone.Play)
            throw new IllegalArgumentException("Death source not on battlefield");
        com.visitor.game.Player owner=players.get(card.controller);
        if(owner==null || java.util.Collections.frequency(owner.playArea,card)!=1)
            throw new IllegalStateException("Invalid death source membership");
        if(committedDeathIncarnations.contains(cardId+":"+card.getBattlefieldGeneration()))
            throw new IllegalStateException("Death incarnation already published");
        com.visitor.game.events.SourceSnapshot before=
                new com.visitor.game.events.SourceSnapshot(cardId,card.controller,
                        Zone.Play.name(),card.getBattlefieldGeneration());
        com.visitor.game.events.EventId factId=com.visitor.game.events.EventId.fresh();
        com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                com.visitor.game.events.EventCause.Kind.RULE,combatKillerId,null);
        com.visitor.game.events.TypedFacts.CardDied fact=
                new com.visitor.game.events.TypedFacts.CardDied(
                        factId,cause,0,cardId,before,combatKillerId);
        com.visitor.game.events.EventCoordinator.ActionFrame frame=
                new com.visitor.game.events.EventCoordinator().newFrame();
        frame.record(com.visitor.game.events.CommittedOutcome.committed(
                factId,java.util.Collections.singletonList(fact)));
        frame.close();
        // Typed callbacks are observers, never permission to mutate the parent.
        // Validate the complete pre-exit card state after capture, including
        // unrelated battlefield sources and prospective simultaneous victims.
        com.visitor.game.events.StagedCardState.Snapshot preCapture=snapshotLiveCardPreState();
        java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures=
                captureRegisteredTypedFacts(frame);
        if(!sameLiveCardState(preCapture,snapshotLiveCardPreState()))
            throw new IllegalStateException("Death trigger capture mutated live match cards");
        committedDeathFacts.ensureCapacity(committedDeathFacts.size()+1);
        committedDeathFrames.ensureCapacity(committedDeathFrames.size()+1);
        committedDrawTriggerCaptures.ensureCapacity(committedDrawTriggerCaptures.size()+captures.size());
        pendingTypedDrawTriggers.ensureCapacity(pendingTypedDrawTriggers.size()+captures.size());
        return new PreparedDeath(fact,frame,captures);
    }

    /**
     * One ordered pre-exit observation checkpoint for simultaneous deaths.
     * All source incarnations and observers are captured before any departure.
     * This stages observations only; legacy zone mutation still requires the
     * separate whole-parent transaction coordinator.
     */
    public java.util.List<PreparedDeath> prepareSimultaneousDeathObservations(
            java.util.List<UUID> victims) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(victims,"victims");
        if(victims.contains(null) || new java.util.HashSet<>(victims).size()!=victims.size())
            throw new IllegalArgumentException("Duplicate/null simultaneous victim");
        com.visitor.game.events.EventCoordinator.ActionFrame frame=
                new com.visitor.game.events.EventCoordinator().newFrame();
        java.util.List<com.visitor.game.events.TypedFacts.CardDied> facts=new java.util.ArrayList<>();
        java.util.Set<String> incarnations=new java.util.HashSet<>();
        for(UUID id:victims) {
            Card card=getCard(id);
            com.visitor.game.Player controller=card==null?null:players.get(card.controller);
            if(card==null || card.zone!=Zone.Play || controller==null
                    || java.util.Collections.frequency(controller.playArea,card)!=1)
                throw new IllegalArgumentException("Invalid simultaneous death source");
            String incarnation=id+":"+card.getBattlefieldGeneration();
            if(committedDeathIncarnations.contains(incarnation) || !incarnations.add(incarnation))
                throw new IllegalStateException("Already committed death incarnation");
            com.visitor.game.events.EventId factId=com.visitor.game.events.EventId.fresh();
            com.visitor.game.events.TypedFacts.CardDied fact=
                    new com.visitor.game.events.TypedFacts.CardDied(factId,
                            new com.visitor.game.events.EventCause(
                                    com.visitor.game.events.EventCause.Kind.RULE,null,null),
                            facts.size(),id,
                            new com.visitor.game.events.SourceSnapshot(
                                    id,card.controller,Zone.Play.name(),card.getBattlefieldGeneration()),
                            null);
            facts.add(fact);
            frame.record(com.visitor.game.events.CommittedOutcome.committed(
                    factId,java.util.Collections.singletonList(fact)));
        }
        frame.close();
        // The complete simultaneous pre-exit source state must survive
        // observer evaluation unchanged. A callback may not alter a sibling
        // victim, unrelated card or zone before the parent commits.
        com.visitor.game.events.StagedCardState.Snapshot beforeCapture=snapshotLiveCardPreState();
        java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures=
                captureRegisteredTypedFacts(frame);
        if(!sameLiveCardState(beforeCapture,snapshotLiveCardPreState()))
            throw new IllegalStateException("Simultaneous death capture mutated parent pre-state");
        committedDeathFacts.ensureCapacity(committedDeathFacts.size()+facts.size());
        committedDeathFrames.ensureCapacity(committedDeathFrames.size()+1);
        committedDrawTriggerCaptures.ensureCapacity(committedDrawTriggerCaptures.size()+captures.size());
        pendingTypedDrawTriggers.ensureCapacity(pendingTypedDrawTriggers.size()+captures.size());
        java.util.List<PreparedDeath> prepared=new java.util.ArrayList<>();
        for(int i=0;i<facts.size();i++)
            prepared.add(new PreparedDeath(facts.get(i),frame,
                    i==0?captures:java.util.Collections.emptyList()));
        return java.util.Collections.unmodifiableList(prepared);
    }

    /** Publish one shared frame and all death facts after every departure. */
    public void publishSimultaneousDeathObservations(java.util.List<PreparedDeath> prepared) {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        java.util.Objects.requireNonNull(prepared,"prepared");
        if(prepared.isEmpty())return;
        com.visitor.game.events.EventCoordinator.ActionFrame frame=prepared.get(0).frame;
        java.util.Set<String> incarnations=new java.util.HashSet<>();
        for(PreparedDeath death:prepared) {
            if(death==null || death.frame!=frame)
                throw new IllegalArgumentException("Mixed simultaneous death frames");
            com.visitor.game.events.SourceSnapshot before=death.fact.before();
            Card card=getCard(before.cardId());
            String incarnation=before.cardId()+":"+before.battlefieldGeneration();
            if(card!=null && (card.zone==Zone.Play
                    || card.getBattlefieldGeneration()<=before.battlefieldGeneration()))
                throw new IllegalStateException("Simultaneous death departure not committed");
            if(committedDeathIncarnations.contains(incarnation) || !incarnations.add(incarnation))
                throw new IllegalStateException("Duplicate simultaneous death incarnation");
        }
        // Preallocate the complete observation transcript before publishing any
        // fact, frame or capture. All identities were validated above.
        java.util.List<com.visitor.game.events.TypedFacts.CardDied> facts=
                new java.util.ArrayList<>(prepared.size());
        java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures=
                new java.util.ArrayList<>();
        for(PreparedDeath death:prepared) {
            facts.add(death.fact);
            captures.addAll(death.captures);
        }
        committedDeathFacts.ensureCapacity(committedDeathFacts.size()+facts.size());
        committedDeathFrames.ensureCapacity(committedDeathFrames.size()+1);
        committedDrawTriggerCaptures.ensureCapacity(committedDrawTriggerCaptures.size()+captures.size());
        pendingTypedDrawTriggers.ensureCapacity(pendingTypedDrawTriggers.size()+captures.size());
        java.util.Set<String> nextIncarnations=new java.util.HashSet<>(committedDeathIncarnations);
        nextIncarnations.addAll(incarnations);
        // Publication contains no callbacks or additional validation. Preserve
        // one shared frame and one ordered capture batch for this parent.
        java.util.Set<String> priorIncarnations=new java.util.HashSet<>(committedDeathIncarnations);
        int factStart=committedDeathFacts.size();
        int frameStart=committedDeathFrames.size();
        int captureStart=committedDrawTriggerCaptures.size();
        int pendingStart=pendingTypedDrawTriggers.size();
        try {
            committedDeathFacts.addAll(facts);
            committedDeathFrames.add(frame);
            committedDrawTriggerCaptures.addAll(captures);
            pendingTypedDrawTriggers.addAll(captures);
            committedDeathIncarnations.clear();
            committedDeathIncarnations.addAll(nextIncarnations);
        } catch(RuntimeException | Error failure) {
            while(committedDeathFacts.size()>factStart)
                committedDeathFacts.remove(committedDeathFacts.size()-1);
            while(committedDeathFrames.size()>frameStart)
                committedDeathFrames.remove(committedDeathFrames.size()-1);
            while(committedDrawTriggerCaptures.size()>captureStart)
                committedDrawTriggerCaptures.remove(committedDrawTriggerCaptures.size()-1);
            while(pendingTypedDrawTriggers.size()>pendingStart)
                pendingTypedDrawTriggers.remove(pendingTypedDrawTriggers.size()-1);
            committedDeathIncarnations.clear();
            committedDeathIncarnations.addAll(priorIncarnations);
            throw failure;
        }
    }

    /** Publish only after the legacy departure has actually completed. */
    public void publishDeathObservation(PreparedDeath prepared) {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        java.util.Objects.requireNonNull(prepared,"prepared");
        com.visitor.game.events.SourceSnapshot before=prepared.fact.before();
        Card card=getCard(before.cardId());
        if(card!=null && (card.zone==Zone.Play
                || card.getBattlefieldGeneration()<=before.battlefieldGeneration()))
            throw new IllegalStateException("Death departure did not commit");
        String incarnation=before.cardId()+":"+before.battlefieldGeneration();
        if(committedDeathIncarnations.contains(incarnation))
            throw new IllegalStateException("Death incarnation already published");
        // Card.leavePlay owns once-per-incarnation registration retirement.
        // Preserve the captured last-known-source trigger and resolver here;
        // publication must not repeat lifecycle cleanup after the zone change.
        committedDeathFacts.ensureCapacity(committedDeathFacts.size()+1);
        committedDeathFrames.ensureCapacity(committedDeathFrames.size()+1);
        committedDrawTriggerCaptures.ensureCapacity(
                committedDrawTriggerCaptures.size()+prepared.captures.size());
        pendingTypedDrawTriggers.ensureCapacity(
                pendingTypedDrawTriggers.size()+prepared.captures.size());
        int factsBefore=committedDeathFacts.size();
        int framesBefore=committedDeathFrames.size();
        int capturesBefore=committedDrawTriggerCaptures.size();
        int pendingBefore=pendingTypedDrawTriggers.size();
        try {
            committedDeathFacts.add(prepared.fact);
            committedDeathFrames.add(prepared.frame);
            committedDrawTriggerCaptures.addAll(prepared.captures);
            pendingTypedDrawTriggers.addAll(prepared.captures);
            committedDeathIncarnations.add(incarnation);
        } catch(RuntimeException | Error failure) {
            while(committedDeathFacts.size()>factsBefore)
                committedDeathFacts.remove(committedDeathFacts.size()-1);
            while(committedDeathFrames.size()>framesBefore)
                committedDeathFrames.remove(committedDeathFrames.size()-1);
            while(committedDrawTriggerCaptures.size()>capturesBefore)
                committedDrawTriggerCaptures.remove(committedDrawTriggerCaptures.size()-1);
            while(pendingTypedDrawTriggers.size()>pendingBefore)
                pendingTypedDrawTriggers.remove(pendingTypedDrawTriggers.size()-1);
            committedDeathIncarnations.remove(incarnation);
            throw failure;
        }
    }

    /** Capture typed observers before an inactive-zone parent publishes. */
    private java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger>
            captureRegisteredTypedFacts(com.visitor.game.events.EventCoordinator.ActionFrame frame) {
        com.visitor.game.events.StagedCardState.Snapshot before=snapshotLiveCardPreState();
        java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures=
                new java.util.ArrayList<>();
        for(com.visitor.game.events.EventFact fact:frame.facts())
            for(com.visitor.game.events.EventFoundation.Registration registration:
                    typedDrawTriggerRegistry.snapshot()) {
                if(registration.replacement())continue;
                com.visitor.game.events.SourceSnapshot observer=registration.source();
                Card card=getCard(observer.cardId());
                com.visitor.game.Player controller=players.get(observer.controllerId());
                if(card==null || controller==null || card.zone!=Zone.Play
                        || !Zone.Play.name().equals(observer.zone())
                        || !observer.controllerId().equals(card.controller)
                        || observer.battlefieldGeneration()!=card.getBattlefieldGeneration()
                        || java.util.Collections.frequency(controller.playArea,card)!=1)
                    continue;
                com.visitor.game.events.EventAbilities.Trigger<?> ability=
                        typedDrawTriggerBindings.get(registration.abilityId());
                if(ability==null || !ability.factType().isInstance(fact))continue;
                com.visitor.game.events.EventAbilities.CapturedTrigger capture=
                        captureTypedDrawTrigger(ability,fact,observer);
                if(capture!=null)captures.add(capture);
            }
        if(!sameLiveCardState(before,snapshotLiveCardPreState()))
            throw new IllegalStateException("Typed observer changed parent pre-state");
        return captures;
    }

    public void transferInactiveCardsAtomically(UUID playerId, java.util.List<UUID> ids,
            Zone sourceZone, Zone destinationZone) {
        transferInactiveCardsAtomically(playerId,ids,sourceZone,destinationZone,false);
    }

    /** A single inactive card may be inserted at the top of Deck in one commit. */
    public void transferInactiveCardToDeckAtomically(UUID playerId,UUID cardId,
            Zone sourceZone,boolean top) {
        if(sourceZone==Zone.Deck) {
            reorderDeckCardAtomically(playerId,cardId,top);
            return;
        }
        transferInactiveCardsAtomically(playerId,
                java.util.Collections.singletonList(cardId),sourceZone,Zone.Deck,top);
    }

    private void transferInactiveCardsAtomically(UUID playerId, java.util.List<UUID> ids,
            Zone sourceZone, Zone destinationZone,boolean topDeck) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        java.util.Objects.requireNonNull(ids,"ids");
        if(topDeck && (destinationZone!=Zone.Deck || ids.size()!=1))
            throw new IllegalArgumentException("Top-of-deck transfer requires one card");
        com.visitor.game.Player player=players.get(playerId);
        if(player==null)throw new IllegalArgumentException("Unknown player");
        java.util.List<Card> source=inactiveZone(player,sourceZone);
        java.util.List<Card> destination=inactiveZone(player,destinationZone);
        if(sourceZone==destinationZone)throw new IllegalArgumentException("Identical zones");
        java.util.Set<UUID> seen=new java.util.HashSet<>();
        java.util.List<Card> selected=new java.util.ArrayList<>();
        for(UUID id:ids) {
            if(id==null || !seen.add(id))throw new IllegalArgumentException("Duplicate/null card");
            Card card=getCard(id);
            if(card==null || card.zone!=sourceZone || !playerId.equals(card.controller)
                    || java.util.Collections.frequency(source,card)!=1 || destination.contains(card))
                throw new IllegalArgumentException("Invalid inactive-zone child");
            selected.add(card);
        }
        com.visitor.game.events.StagedInactiveZonePlan zonePlan=beginInactiveZonePlan();
        for(UUID id:ids) {
            if(topDeck)zonePlan.moveToTopOfDeck(playerId,id,sourceZone);
            else zonePlan.move(playerId,id,sourceZone,destinationZone);
        }
        java.util.List<com.visitor.game.events.StagedInactiveZonePlan.Move> zoneMoves=zonePlan.seal();
        java.util.List<com.visitor.game.events.TypedFacts.CardMoved> moveFacts=
                new java.util.ArrayList<>();
        com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                com.visitor.game.events.EventCause.Kind.RULE,null,null);
        for(int i=0;i<selected.size();i++) {
            Card card=selected.get(i);
            com.visitor.game.events.TypedFacts.CardMoved planned=
                    plannedInactiveMoveFacts==null?null:plannedInactiveMoveFacts.get(card.getId());
            if(planned!=null) {
                if(planned.sequence()!=committedInactiveMoveSequence+i
                        || !sourceZone.name().equals(planned.fromZone())
                        || !destinationZone.name().equals(planned.toZone()))
                    throw new IllegalStateException("Planned simultaneous fact mismatch");
                moveFacts.add(planned);
            } else {
                moveFacts.add(new com.visitor.game.events.TypedFacts.CardMoved(
                        com.visitor.game.events.EventId.fresh(),cause,
                        committedInactiveMoveSequence+i,card.getId(),
                        sourceZone.name(),destinationZone.name(),
                        new com.visitor.game.events.SourceSnapshot(
                                card.getId(),card.controller,sourceZone.name(),
                                card.getBattlefieldGeneration())));
            }
        }
        com.visitor.game.events.EventCoordinator.ActionFrame moveFrame =
                new com.visitor.game.events.EventCoordinator().newFrame();
        for(int i=0;i<moveFacts.size();i++) {
            com.visitor.game.events.TypedFacts.CardMoved fact=moveFacts.get(i);
            com.visitor.game.events.TypedFacts.CardMoved local=
                    new com.visitor.game.events.TypedFacts.CardMoved(
                            fact.id(),cause,i,fact.cardId(),fact.fromZone(),fact.toZone(),fact.before());
            moveFrame.record(com.visitor.game.events.CommittedOutcome.committed(
                    fact.id(),java.util.Collections.singletonList(local)));
        }
        moveFrame.close();
        java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures=
                suppressNestedInactiveCapture
                        ? java.util.Collections.emptyList()
                        : captureRegisteredTypedFacts(moveFrame);
        if(!zonePlan.initial().equals(beginInactiveZonePlan().initial()))
            throw new IllegalStateException("Typed capture changed live inactive-zone order");
        pendingTypedDrawTriggers.ensureCapacity(pendingTypedDrawTriggers.size()+captures.size());
        committedDrawTriggerCaptures.ensureCapacity(
                committedDrawTriggerCaptures.size()+captures.size());
        int priorPendingCaptures=pendingTypedDrawTriggers.size();
        int priorCommittedCaptures=committedDrawTriggerCaptures.size();
        committedInactiveMoveFrames.ensureCapacity(committedInactiveMoveFrames.size()+1);
        committedInactiveMoveFacts.ensureCapacity(committedInactiveMoveFacts.size()+moveFacts.size());
        int priorFactCount=committedInactiveMoveFacts.size();
        int priorFrameCount=committedInactiveMoveFrames.size();
        // Preserve both complete ordered containers, not only the selected
        // children. Prepare all storage before the first live zone mutation.
        java.util.List<Card> sourceBefore=new java.util.ArrayList<>(source);
        java.util.List<Card> destinationBefore=new java.util.ArrayList<>(destination);
        java.util.Map<Card,com.visitor.card.properties.Damagable.TransformCombatSnapshot>
                healthBefore=new java.util.LinkedHashMap<>();
        if(destinationZone==Zone.Discard_Pile)
            for(Card card:selected)
                if(card.damagable!=null)
                    healthBefore.put(card,card.damagable.transformCombatSnapshot());
        java.util.Map<UUID, java.util.Set<UUID>> visibilityBefore = snapshotCardVisibility();
        if(destination instanceof java.util.ArrayList)
            ((java.util.ArrayList<Card>)destination).ensureCapacity(destination.size()+selected.size());
        try {
            for(int i=0;i<zoneMoves.size();i++) {
                if(!zoneMoves.get(i).cardId.equals(selected.get(i).getId()))
                    throw new IllegalStateException("Staged zone log changed");
                if(!source.remove(selected.get(i)))
                    throw new IllegalStateException("Stale source membership");
            }
            if(topDeck)destination.addAll(0,selected);
            else destination.addAll(selected);
            for(Card card:selected)card.zone=destinationZone;
            for(Card card:healthBefore.keySet())card.damagable.restoreHealthToMax();
            for(Card card:selected)onCardExitedZone(playerId,card,sourceZone,destinationZone);
            committedInactiveMoveFacts.addAll(moveFacts);
            committedInactiveMoveFrames.add(moveFrame);
            committedDrawTriggerCaptures.addAll(captures);
            pendingTypedDrawTriggers.addAll(captures);
            committedInactiveMoveSequence+=moveFacts.size();
        } catch(RuntimeException | Error failure) {
            restoreCardVisibility(visibilityBefore);
            while(pendingTypedDrawTriggers.size()>priorPendingCaptures)
                pendingTypedDrawTriggers.remove(pendingTypedDrawTriggers.size()-1);
            while(committedDrawTriggerCaptures.size()>priorCommittedCaptures)
                committedDrawTriggerCaptures.remove(committedDrawTriggerCaptures.size()-1);
            while(committedInactiveMoveFacts.size()>priorFactCount)
                committedInactiveMoveFacts.remove(committedInactiveMoveFacts.size()-1);
            while(committedInactiveMoveFrames.size()>priorFrameCount)
                committedInactiveMoveFrames.remove(committedInactiveMoveFrames.size()-1);
            source.clear();
            source.addAll(sourceBefore);
            destination.clear();
            destination.addAll(destinationBefore);
            for(Card card:selected)card.zone=sourceZone;
            for(java.util.Map.Entry<Card,com.visitor.card.properties.Damagable.TransformCombatSnapshot>
                    entry:healthBefore.entrySet())
                entry.getKey().damagable.restoreTransformCombatSnapshot(entry.getValue());
            throw failure;
        }
    }

    private java.util.List<Card> inactiveZone(com.visitor.game.Player player,Zone zone) {
        if(zone==Zone.Deck)return player.deck;
        if(zone==Zone.Hand)return player.hand;
        if(zone==Zone.Discard_Pile)return player.discardPile;
        throw new IllegalArgumentException("Active zone requires trigger checkpoints");
    }

    /**
     * Commit an inactive-zone transfer and its predeclared legacy events as
     * one restricted authoritative publication. No callbacks are invoked
     * before the live container transaction succeeds.
     */
    public void transferInactiveCardsWithBufferedFacts(UUID playerId,java.util.List<UUID> ids,
            Zone from,Zone to,java.util.List<com.visitor.game.events.EventFact> events) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(events,"events");
        java.util.List<com.visitor.game.events.EventFact> copied=new java.util.ArrayList<>(events);
        if(copied.contains(null))throw new IllegalArgumentException("Null event");
        beginBufferedFactPublication();
        try {
            beginRecordedActionTransaction();
        } catch(RuntimeException | Error failure) {
            abortBufferedFactPublication();
            throw failure;
        }
        boolean committed=false;
        try {
            for(com.visitor.game.events.EventFact event:copied)publishFact(event,false);
            transferInactiveCardsAtomically(playerId,ids,from,to);
            committed=true;
        } finally {
            if(!committed) {
                abortRecordedActionTransaction();
                abortBufferedFactPublication();
            }
        }
        commitBufferedFactPublication();
        commitRecordedActionTransaction();
    }

    /**
     * Restricted authoritative inactive-zone transfer with both legacy event
     * and immutable outbound-message outboxes. No legacy dispatch or callbacks
     * occur before the actual container transaction commits.
     */
    public void transferInactiveCardsWithBufferedEffects(UUID playerId,java.util.List<UUID> ids,
            Zone from,Zone to,java.util.List<com.visitor.game.events.EventFact> events,
            java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(events,"events");
        java.util.Objects.requireNonNull(messages,"messages");
        java.util.List<com.visitor.game.events.EventFact> eventCopy=new java.util.ArrayList<>(events);
        java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messageCopy=
                new java.util.LinkedHashMap<>(messages);
        if(eventCopy.contains(null) || messageCopy.containsKey(null) || messageCopy.containsValue(null))
            throw new IllegalArgumentException("Invalid buffered effect");
        // Reject unknown recipients before authoritative zone/fact publication.
        for(UUID recipient:messageCopy.keySet())
            if(!players.containsKey(recipient))throw new IllegalArgumentException("Unknown message recipient");
        beginBufferedFactPublication();
        try {
            beginBufferedOutboundMessages();
            try {
                beginRecordedActionTransaction();
            } catch(RuntimeException | Error failure) {
                abortBufferedOutboundMessages();
                throw failure;
            }
        } catch(RuntimeException | Error failure) {
            abortBufferedFactPublication();
            throw failure;
        }
        boolean transferred=false;
        try {
            for(com.visitor.game.events.EventFact event:eventCopy)publishFact(event,false);
            transferInactiveCardsAtomically(playerId,ids,from,to);
            transferred=true;
        } finally {
            if(!transferred) {
                abortRecordedActionTransaction();
                abortBufferedFactPublication();
                abortBufferedOutboundMessages();
            }
        }
        commitBufferedFactPublication();
        commitRecordedActionTransaction();
        for(java.util.Map.Entry<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> entry:
                messageCopy.entrySet())bufferCommittedOutboundMessage(entry.getKey(),entry.getValue());
        commitBufferedOutboundMessages();
    }

    /**
     * Restricted authoritative nonlethal, noncombat card-damage batch. Validate
     * every target before touching live Health/Shield; do not permit nested
     * Trample, lethal, source-derived healing or terminal side effects here.
     * The general recursive damage transaction remains a separate acceptance gate.
     */
    private final java.util.ArrayList<com.visitor.game.events.TypedFacts.DamageDealt>
            committedNonlethalDamageFacts=new java.util.ArrayList<>();
    private long committedNonlethalDamageSequence;
    private final java.util.ArrayList<com.visitor.game.events.EventCoordinator.ActionFrame>
            committedNonlethalDamageFrames=new java.util.ArrayList<>();
    public java.util.List<com.visitor.game.events.EventCoordinator.ActionFrame>
            committedNonlethalDamageFrames() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(
                new java.util.ArrayList<>(committedNonlethalDamageFrames));
    }

    public java.util.List<com.visitor.game.events.TypedFacts.DamageDealt>
            committedNonlethalDamageFacts() {
        if(!isMatchThread())throw new IllegalStateException("Match owner required");
        return java.util.Collections.unmodifiableList(
                new java.util.ArrayList<>(committedNonlethalDamageFacts));
    }

    /**
     * Restricted replacement-aware nonlethal damage parent. Every target's
     * attempt is evaluated before any damage is applied. The existing damage
     * committer then processes the complete surviving group atomically.
     * Interactive choices and rewritten/expanded packet shapes not representable
     * by this restricted committer fail closed without a partial mutation.
     */
    public void dealRegisteredNonlethalCardDamageAtomically(
            UUID sourceId,java.util.List<UUID> targetIds,int amount,
            com.visitor.game.events.EventFoundation.Registry registry,
            java.util.List<com.visitor.game.events.MixedReplacementResolver.Binding> bindings,
            com.visitor.game.events.OptionalReplacementPreferences preferences,
            com.visitor.game.events.EventAbilities.RulesView view) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        java.util.Objects.requireNonNull(targetIds,"targets");
        java.util.Objects.requireNonNull(registry,"registry");
        java.util.Objects.requireNonNull(bindings,"bindings");
        java.util.Objects.requireNonNull(preferences,"preferences");
        java.util.Objects.requireNonNull(view,"view");
        if(amount<=0 || sourceId==null)throw new IllegalArgumentException("Invalid damage packet");
        java.util.List<UUID> targets=new java.util.ArrayList<>(targetIds);
        if(targets.contains(null) || new java.util.HashSet<>(targets).size()!=targets.size())
            throw new IllegalArgumentException("Duplicate or null damage target");
        // Pure replacement predicates may inspect but never mutate the live
        // parent. Capture the entire authoritative card pre-state first.
        com.visitor.game.events.StagedCardState.Snapshot beforeEvaluation=
                snapshotLiveCardPreState();
        java.util.List<com.visitor.game.events.EventAttempt> proposed=new java.util.ArrayList<>();
        com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                com.visitor.game.events.EventCause.Kind.ACTION,sourceId,null);
        for(UUID targetId:targets)
            proposed.add(new com.visitor.game.events.TypedAttempts.DealDamage(
                    com.visitor.game.events.EventId.fresh(),null,cause,null,
                    sourceId,targetId,amount,false));
        java.util.List<com.visitor.game.events.EventAttempt> resolved=
                com.visitor.game.events.ReplacementBatchEvaluator.evaluateComplete(
                        proposed,registry,bindings,preferences,view);
        java.util.List<UUID> committedTargets=new java.util.ArrayList<>();
        java.util.List<Integer> committedAmounts=new java.util.ArrayList<>();
        java.util.Set<UUID> uniqueTargets=new java.util.HashSet<>();
        for(com.visitor.game.events.EventAttempt outcome:resolved) {
            if(!(outcome instanceof com.visitor.game.events.TypedAttempts.DealDamage))
                throw new IllegalStateException("Replacement changed damage event family");
            com.visitor.game.events.TypedAttempts.DealDamage damage=
                    (com.visitor.game.events.TypedAttempts.DealDamage)outcome;
            if(damage.combat() || !sourceId.equals(damage.sourceId())
                    || !uniqueTargets.add(damage.targetId()))
                throw new IllegalStateException("Replacement requires general damage committer");
            if(damage.amount()==0)continue;
            committedTargets.add(damage.targetId());
            committedAmounts.add(damage.amount());
        }
        if(!sameLiveCardState(beforeEvaluation,snapshotLiveCardPreState()))
            throw new IllegalStateException("Damage replacement evaluation mutated parent pre-state");
        com.visitor.game.events.StagedCardState stagedDamage=
                new com.visitor.game.events.StagedCardState(
                        eventStagingExecutor(),beforeEvaluation);
        try {
            for(int packetIndex=0;packetIndex<committedTargets.size();packetIndex++) {
                UUID targetId=committedTargets.get(packetIndex);
                Card target=getCard(targetId);
                if(target==null || target.zone!=Zone.Play)
                    throw new IllegalStateException("Resolved damage target is no longer live");
                stagedDamage.damage(targetId,Math.max(0,committedAmounts.get(packetIndex)-target.getShield()));
            }
            stagedDamage.preview();
        } finally {
            stagedDamage.abort();
        }
        if(!committedTargets.isEmpty())
            dealNonlethalDamagePacketsWithBufferedEffects(sourceId,committedTargets,committedAmounts,
                    java.util.Collections.emptyMap());
    }

    public void dealNonlethalCardDamageAtomically(UUID sourceId,java.util.List<UUID> targets,int amount) {
        dealNonlethalCardDamageWithBufferedEffects(sourceId,targets,amount,java.util.Collections.emptyMap());
    }

    private java.util.List<com.visitor.game.events.StagedNonlethalDamagePlan.Packet>
            stageNonlethalPackets(java.util.List<Card> cards,java.util.List<Integer> amounts) {
        if(cards.size()!=amounts.size())throw new IllegalArgumentException("Damage packet count mismatch");
        java.util.Map<UUID,com.visitor.card.properties.Damagable.TransformCombatSnapshot> states=
                new java.util.LinkedHashMap<>();
        java.util.Map<UUID,Integer> bonuses=new java.util.LinkedHashMap<>();
        for(Card card:cards) {
            com.visitor.card.properties.Damagable.TransformCombatSnapshot state=
                    card.damagable.transformCombatSnapshot();
            states.put(card.getId(),state);
            bonuses.put(card.getId(),card.getHealth()-state.health()-state.temporaryHealth());
        }
        com.visitor.game.events.StagedNonlethalDamagePlan plan=
                new com.visitor.game.events.StagedNonlethalDamagePlan(states,bonuses);
        for(int i=0;i<cards.size();i++)plan.damage(cards.get(i).getId(),amounts.get(i));
        return plan.seal();
    }

    /** Restricted nonlethal card-damage transaction with a postcommit immutable message outbox. */
    public void dealNonlethalCardDamageWithBufferedEffects(UUID sourceId,java.util.List<UUID> targets,
            int amount,java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        java.util.Objects.requireNonNull(targets,"targets");
        java.util.List<Integer> amounts=new java.util.ArrayList<>();
        for(int i=0;i<targets.size();i++)amounts.add(amount);
        dealNonlethalDamagePacketsWithBufferedEffects(sourceId,targets,amounts,messages);
    }

    /** One rollback boundary for independently rewritten nonlethal damage packets. */
    public void dealNonlethalDamagePacketsWithBufferedEffects(UUID sourceId,java.util.List<UUID> targets,
            java.util.List<Integer> amounts,
            java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        java.util.Objects.requireNonNull(messages,"messages");
        java.util.Objects.requireNonNull(targets,"targets");
        java.util.Objects.requireNonNull(amounts,"amounts");
        java.util.List<Integer> packetAmounts=new java.util.ArrayList<>(amounts);
        if(packetAmounts.size()!=targets.size() || packetAmounts.contains(null))
            throw new IllegalArgumentException("Damage packet cardinality mismatch");
        // Freeze the caller's effect transcript before any authoritative mutation.
        java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messageCopy=
                new java.util.LinkedHashMap<>(messages);
        if(messageCopy.containsKey(null) || messageCopy.containsValue(null))
            throw new IllegalArgumentException("Invalid outbound effect");
        for(UUID recipient:messageCopy.keySet())
            if(!players.containsKey(recipient))throw new IllegalArgumentException("Unknown message recipient");
        if(sourceId==null || packetAmounts.stream().anyMatch(value -> value<=0))
            throw new IllegalArgumentException("Invalid damage");
        Card source=getCard(sourceId);
        if(source==null || source.zone!=Zone.Play || players.get(source.controller)==null
                || java.util.Collections.frequency(players.get(source.controller).playArea,source)!=1
                || source.hasCombatAbility(Card.Keyword.Lifelink)
                || source.hasCombatAbility(Card.Keyword.Drain))
            throw new IllegalArgumentException("Unsupported damage source");
        com.visitor.game.events.SourceSnapshot damageSourceAtOccurrence=
                new com.visitor.game.events.SourceSnapshot(
                        source.getId(),source.controller,source.zone.name(),
                        source.getBattlefieldGeneration());
        // Source-side combat state can be changed by nested damage effects.
        // Snapshot it alongside targets so a rejected child restores the
        // complete restricted packet, including source-derived bookkeeping.
        com.visitor.card.properties.Damagable.TransformCombatSnapshot sourceCombatBefore=
                source.damagable==null?null:source.damagable.transformCombatSnapshot();
        java.util.Set<UUID> seen=new java.util.HashSet<>();
        java.util.List<Card> cards=new java.util.ArrayList<>();
        java.util.List<com.visitor.card.properties.Damagable.TransformCombatSnapshot> snapshots=
                new java.util.ArrayList<>();
        for(int packetIndex=0;packetIndex<targets.size();packetIndex++) {
            UUID id=targets.get(packetIndex);
            int packetAmount=packetAmounts.get(packetIndex);
            if(id==null || !seen.add(id))throw new IllegalArgumentException("Duplicate/null target");
            Card target=getCard(id);
            if(target==null || target.zone!=Zone.Play || target.damagable==null
                    || players.get(target.controller)==null
                    || java.util.Collections.frequency(players.get(target.controller).playArea,target)!=1
                    || target.getHealth()<=Math.max(0,packetAmount-target.getShield()))
                throw new IllegalArgumentException("Invalid or potentially lethal target");
            cards.add(target);
            snapshots.add(target.damagable.transformCombatSnapshot());
        }
        java.util.List<com.visitor.game.events.StagedNonlethalDamagePlan.Packet> plannedPackets=
                stageNonlethalPackets(cards,packetAmounts);
        // The damage fact transcript is constructed from actual post-shield
        // Health changes only. A completely shielded packet has no damage fact.
        committedNonlethalDamageFacts.ensureCapacity(
                committedNonlethalDamageFacts.size()+cards.size());
        committedNonlethalDamageFrames.ensureCapacity(committedNonlethalDamageFrames.size()+1);
        int priorDamagePendingCaptures=pendingTypedDrawTriggers.size();
        int priorDamageCommittedCaptures=committedDrawTriggerCaptures.size();
        int priorDamageFrameCount=committedNonlethalDamageFrames.size();
        int priorDamageFactCount=committedNonlethalDamageFacts.size();
        long priorDamageSequence=committedNonlethalDamageSequence;
        java.util.Map<UUID,Integer> healthHistoryBefore=snapshotPlayerHealthLossHistory();
        beginBufferedFactPublication();
        try {
            beginBufferedOutboundMessages();
            try {
                beginRecordedActionTransaction();
            } catch(RuntimeException | Error failure) {
                abortBufferedOutboundMessages();
                throw failure;
            }
        } catch(RuntimeException | Error failure) {
            abortBufferedFactPublication();
            throw failure;
        }
        boolean success=false;
        try {
            for(int i=0;i<cards.size();i++)
                dealDamage(sourceId,cards.get(i).getId(),
                        new com.visitor.card.containers.Damage(packetAmounts.get(i),false,false));
            for(int i=0;i<cards.size();i++)
                if(cards.get(i).getHealth()!=plannedPackets.get(i).healthAfter)
                    throw new IllegalStateException("Committed damage differs from staged packet");
            com.visitor.game.events.EventCause cause=new com.visitor.game.events.EventCause(
                    com.visitor.game.events.EventCause.Kind.ACTION,sourceId,null);
            java.util.List<com.visitor.game.events.TypedFacts.DamageDealt> facts=
                    new java.util.ArrayList<>();
            for(int i=0;i<cards.size();i++) {
                int actual=plannedPackets.get(i).dealt;
                if(actual>0)facts.add(new com.visitor.game.events.TypedFacts.DamageDealt(
                        com.visitor.game.events.EventId.fresh(),cause,
                        priorDamageSequence+facts.size(),cards.get(i).getId(),actual,false,
                        damageSourceAtOccurrence));
            }
            com.visitor.game.events.EventCoordinator.ActionFrame damageFrame=
                    new com.visitor.game.events.EventCoordinator().newFrame();
            for(int i=0;i<facts.size();i++) {
                com.visitor.game.events.TypedFacts.DamageDealt fact=facts.get(i);
                com.visitor.game.events.TypedFacts.DamageDealt local=
                        new com.visitor.game.events.TypedFacts.DamageDealt(
                                fact.id(),cause,i,fact.targetId(),fact.actualAmount(),fact.combat(),
                                fact.sourceAtOccurrence());
                damageFrame.record(com.visitor.game.events.CommittedOutcome.committed(
                        fact.id(),java.util.Collections.singletonList(local)));
            }
            damageFrame.close();
            java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> captures=
                    captureRegisteredTypedFacts(damageFrame);
            pendingTypedDrawTriggers.ensureCapacity(pendingTypedDrawTriggers.size()+captures.size());
            committedDrawTriggerCaptures.ensureCapacity(
                    committedDrawTriggerCaptures.size()+captures.size());
            committedNonlethalDamageFacts.addAll(facts);
            committedNonlethalDamageFrames.add(damageFrame);
            committedDrawTriggerCaptures.addAll(captures);
            pendingTypedDrawTriggers.addAll(captures);
            committedNonlethalDamageSequence+=facts.size();
            success=true;
        } finally {
            if(!success) {
                while(pendingTypedDrawTriggers.size()>priorDamagePendingCaptures)
                    pendingTypedDrawTriggers.remove(pendingTypedDrawTriggers.size()-1);
                while(committedDrawTriggerCaptures.size()>priorDamageCommittedCaptures)
                    committedDrawTriggerCaptures.remove(committedDrawTriggerCaptures.size()-1);
                while(committedNonlethalDamageFacts.size()>priorDamageFactCount)
                    committedNonlethalDamageFacts.remove(committedNonlethalDamageFacts.size()-1);
                while(committedNonlethalDamageFrames.size()>priorDamageFrameCount)
                    committedNonlethalDamageFrames.remove(committedNonlethalDamageFrames.size()-1);
                committedNonlethalDamageSequence=priorDamageSequence;
                restorePlayerHealthLossHistory(healthHistoryBefore);
                if(sourceCombatBefore!=null)
                    source.damagable.restoreTransformCombatSnapshot(sourceCombatBefore);
                for(int i=0;i<cards.size();i++)
                    cards.get(i).damagable.restoreTransformCombatSnapshot(snapshots.get(i));
                abortRecordedActionTransaction();
                abortBufferedFactPublication();
                abortBufferedOutboundMessages();
            }
        }
        commitBufferedFactPublication();
        commitRecordedActionTransaction();
        for(java.util.Map.Entry<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> entry:
                messageCopy.entrySet())bufferCommittedOutboundMessage(entry.getKey(),entry.getValue());
        commitBufferedOutboundMessages();
    }

    /**
     * Restricted authoritative combat Trample packet. All affected Health/Shield
     * values and health-loss bookkeeping are restored if a nested child rejects.
     * No lethal player outcome, card destruction, recorder or trigger dispatch
     * is permitted in this boundary.
     */
    public void dealNonterminalTrampleAtomically(UUID sourceId,UUID blockerId,int amount) {
        dealNonterminalTrampleWithBufferedEffects(sourceId,blockerId,amount,java.util.Collections.emptyMap());
    }

    /** Restricted Trample parent rollback with immutable postcommit outbound messages. */
    public void dealNonterminalTrampleWithBufferedEffects(UUID sourceId,UUID blockerId,int amount,
            java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        if(amount<=0 || sourceId==null || blockerId==null || sourceId.equals(blockerId))
            throw new IllegalArgumentException("Invalid Trample packet");
        java.util.Objects.requireNonNull(messages,"messages");
        java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messageCopy=
                new java.util.LinkedHashMap<>(messages);
        if(messageCopy.containsKey(null) || messageCopy.containsValue(null))
            throw new IllegalArgumentException("Invalid outbound effect");
        for(UUID recipient:messageCopy.keySet())
            if(!players.containsKey(recipient))throw new IllegalArgumentException("Unknown message recipient");
        Card source=getCard(sourceId),blocker=getCard(blockerId);
        if(source==null || blocker==null || source.zone!=Zone.Play || blocker.zone!=Zone.Play
                || source.damagable==null || blocker.damagable==null
                || !source.isAttacking() || !source.hasCombatAbility(Card.Keyword.Trample)
                || source.hasCombatAbility(Card.Keyword.Lifelink)
                || source.hasCombatAbility(Card.Keyword.Drain)
                || players.get(source.controller)==null || players.get(blocker.controller)==null
                || java.util.Collections.frequency(players.get(source.controller).playArea,source)!=1
                || java.util.Collections.frequency(players.get(blocker.controller).playArea,blocker)!=1)
            throw new IllegalArgumentException("Unsupported Trample participants");
        int afterShield=Math.max(0,amount-blocker.getShield());
        int overflow=Math.max(0,afterShield-blocker.getHealth());
        if(overflow<=0 || players.get(blocker.controller).damagable.getHealth()<=overflow)
            throw new IllegalArgumentException("Trample requires nonterminal overflow");
        com.visitor.game.Player defendingPlayer=players.get(blocker.controller);
        // Snapshot every mutable participant before the parent damage packet.
        com.visitor.card.properties.Damagable.TransformCombatSnapshot sourceBefore=
                source.damagable.transformCombatSnapshot();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot blockerBefore=
                blocker.damagable.transformCombatSnapshot();
        com.visitor.card.properties.Damagable.TransformCombatSnapshot playerBefore=
                defendingPlayer.damagable.transformCombatSnapshot();
        java.util.Map<UUID,Integer> historyBefore=snapshotPlayerHealthLossHistory();
        beginBufferedFactPublication();
        try {
            beginBufferedOutboundMessages();
            try {
                beginRecordedActionTransaction();
            } catch(RuntimeException | Error failure) {
                abortBufferedOutboundMessages();
                throw failure;
            }
        } catch(RuntimeException | Error failure) {
            abortBufferedFactPublication();
            throw failure;
        }
        boolean success=false;
        try {
            // Bypass an overriding outer dispatch while nested Trample uses the
            // normal virtual damage route, permitting rejection propagation.
            super.dealDamage(sourceId,blockerId,
                    new com.visitor.card.containers.Damage(amount,false,true));
            success=true;
        } finally {
            if(!success) {
                source.damagable.restoreTransformCombatSnapshot(sourceBefore);
                blocker.damagable.restoreTransformCombatSnapshot(blockerBefore);
                defendingPlayer.damagable.restoreTransformCombatSnapshot(playerBefore);
                restorePlayerHealthLossHistory(historyBefore);
                abortRecordedActionTransaction();
                abortBufferedFactPublication();
                abortBufferedOutboundMessages();
            }
        }
        commitBufferedFactPublication();
        commitRecordedActionTransaction();
        for(java.util.Map.Entry<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> entry:
                messageCopy.entrySet())bufferCommittedOutboundMessage(entry.getKey(),entry.getValue());
        commitBufferedOutboundMessages();
    }

    /**
     * Restricted authoritative cross-player inactive-zone transaction. Validate
     * every child against its owner and zone before changing either container.
     * The operation is deliberately nonbattlefield and does not dispatch triggers.
     */
    public static final class OrderedInactiveZoneBatch {
        public final UUID playerId;
        public final java.util.List<UUID> cardIds;
        public OrderedInactiveZoneBatch(UUID playerId,java.util.List<UUID> cardIds) {
            this.playerId=java.util.Objects.requireNonNull(playerId,"playerId");
            this.cardIds=java.util.Collections.unmodifiableList(new java.util.ArrayList<>(
                    java.util.Objects.requireNonNull(cardIds,"cardIds")));
        }
    }

    public void transferInactiveCardsAcrossPlayersAtomically(
            java.util.List<OrderedInactiveZoneBatch> orderedBatches,Zone from,Zone to) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        java.util.Objects.requireNonNull(orderedBatches,"orderedBatches");
        if(from==to)throw new IllegalArgumentException("Identical zones");
        // Reject active zones before iterating any participant or observing card state.
        if(from!=Zone.Deck && from!=Zone.Hand && from!=Zone.Discard_Pile)
            throw new IllegalArgumentException("Active source zone");
        if(to!=Zone.Deck && to!=Zone.Hand && to!=Zone.Discard_Pile)
            throw new IllegalArgumentException("Active destination zone");
        java.util.List<java.util.Map.Entry<UUID,java.util.List<UUID>>> batches=
                new java.util.ArrayList<>();
        com.visitor.game.events.StagedInactiveZonePlan zonePlan=beginInactiveZonePlan();
        java.util.Set<UUID> allIds=new java.util.HashSet<>();
        java.util.Set<UUID> seenPlayers=new java.util.HashSet<>();
        for(OrderedInactiveZoneBatch entry:orderedBatches) {
            java.util.Objects.requireNonNull(entry,"batch");
            UUID playerId=entry.playerId;
            if(!seenPlayers.add(playerId))throw new IllegalArgumentException("Duplicate player batch");
            com.visitor.game.Player player=players.get(playerId);
            if(player==null)throw new IllegalArgumentException("Unknown player");
            java.util.List<Card> source=inactiveZone(player,from),destination=inactiveZone(player,to);
            java.util.List<UUID> ids=entry.cardIds;
            for(UUID id:ids) {
                if(id==null || !allIds.add(id))throw new IllegalArgumentException("Duplicate/null child");
                Card card=getCard(id);
                if(card==null || !playerId.equals(card.controller) || card.zone!=from
                        || java.util.Collections.frequency(source,card)!=1
                        || java.util.Collections.frequency(destination,card)!=0)
                    throw new IllegalArgumentException("Invalid cross-player child");
                zonePlan.move(playerId,id,from,to);
            }
            batches.add(new java.util.AbstractMap.SimpleImmutableEntry<>(playerId,ids));
        }
        java.util.List<com.visitor.game.events.StagedInactiveZonePlan.Move> zoneMoves=zonePlan.seal();
        // Prevalidation is complete. Preserve original container order on any
        // failure by snapshotting both inactive zones for every participant.
        java.util.Map<UUID,java.util.List<Card>> sourceBefore=new java.util.LinkedHashMap<>();
        java.util.Map<UUID,java.util.List<Card>> destinationBefore=new java.util.LinkedHashMap<>();
        for(java.util.Map.Entry<UUID,java.util.List<UUID>> batch:batches) {
            com.visitor.game.Player player=players.get(batch.getKey());
            sourceBefore.put(batch.getKey(),new java.util.ArrayList<>(inactiveZone(player,from)));
            destinationBefore.put(batch.getKey(),new java.util.ArrayList<>(inactiveZone(player,to)));
        }
        java.util.Map<Card,com.visitor.card.properties.Damagable.TransformCombatSnapshot>
                healthBefore=new java.util.LinkedHashMap<>();
        if(to==Zone.Discard_Pile)
            for(java.util.Map.Entry<UUID,java.util.List<UUID>> batch:batches)
                for(UUID cardId:batch.getValue()) {
                    Card card=getCard(cardId);
                    if(card.damagable!=null)
                        healthBefore.put(card,card.damagable.transformCombatSnapshot());
                }
        // Simultaneous cross-player children share one pre-exit observation
        // checkpoint. Capture all eligible triggers before any player's zone
        // changes; the inner transfer publishes facts but not trigger captures.
        com.visitor.game.events.EventCoordinator.ActionFrame groupFrame=
                new com.visitor.game.events.EventCoordinator().newFrame();
        com.visitor.game.events.EventCause groupCause=
                new com.visitor.game.events.EventCause(
                        com.visitor.game.events.EventCause.Kind.RULE,null,null);
        java.util.Map<UUID,com.visitor.game.events.TypedFacts.CardMoved> plannedFacts=
                new java.util.LinkedHashMap<>();
        int groupIndex=0;
        for(com.visitor.game.events.StagedInactiveZonePlan.Move move:zoneMoves) {
                UUID cardId=move.cardId;
                Card card=getCard(cardId);
                com.visitor.game.events.EventId factId=
                        com.visitor.game.events.EventId.fresh();
                com.visitor.game.events.TypedFacts.CardMoved fact=
                        new com.visitor.game.events.TypedFacts.CardMoved(
                                factId,groupCause,committedInactiveMoveSequence+groupIndex++,
                                cardId,from.name(),to.name(),
                                new com.visitor.game.events.SourceSnapshot(
                                        cardId,card.controller,from.name(),
                                        card.getBattlefieldGeneration()));
                plannedFacts.put(cardId,fact);
                com.visitor.game.events.TypedFacts.CardMoved localFact=
                        new com.visitor.game.events.TypedFacts.CardMoved(
                                factId,groupCause,groupIndex-1,cardId,from.name(),to.name(),
                                fact.before());
                groupFrame.record(com.visitor.game.events.CommittedOutcome.committed(
                        factId,java.util.Collections.singletonList(localFact)));
            }
        groupFrame.close();
        java.util.List<com.visitor.game.events.EventAbilities.CapturedTrigger> groupCaptures=
                captureRegisteredTypedFacts(groupFrame);
        if(!zonePlan.initial().equals(beginInactiveZonePlan().initial()))
            throw new IllegalStateException("Typed capture changed live inactive-zone order");
        pendingTypedDrawTriggers.ensureCapacity(
                pendingTypedDrawTriggers.size()+groupCaptures.size());
        committedDrawTriggerCaptures.ensureCapacity(
                committedDrawTriggerCaptures.size()+groupCaptures.size());
        int priorCrossPendingCaptures=pendingTypedDrawTriggers.size();
        int priorCrossCommittedCaptures=committedDrawTriggerCaptures.size();
        int priorMoveFactCount=committedInactiveMoveFacts.size();
        int priorMoveFrameCount=committedInactiveMoveFrames.size();
        long priorMoveSequence=committedInactiveMoveSequence;
        committedInactiveMoveFrames.ensureCapacity(committedInactiveMoveFrames.size()+batches.size()+1);
        if(suppressNestedInactiveCapture)
            throw new IllegalStateException("Nested simultaneous zone parent");
        suppressNestedInactiveCapture=true;
        plannedInactiveMoveFacts=plannedFacts;
        try {
            for(java.util.Map.Entry<UUID,java.util.List<UUID>> batch:batches)
                transferInactiveCardsAtomically(batch.getKey(),batch.getValue(),from,to);
            // One simultaneous parent frame replaces its individual child
            // frames. Fact identities and ordered facts remain unchanged.
            while(committedInactiveMoveFrames.size()>priorMoveFrameCount)
                committedInactiveMoveFrames.remove(committedInactiveMoveFrames.size()-1);
            committedInactiveMoveFrames.add(groupFrame);
            committedDrawTriggerCaptures.addAll(groupCaptures);
            pendingTypedDrawTriggers.addAll(groupCaptures);
        } catch(RuntimeException | Error failure) {
            while(pendingTypedDrawTriggers.size()>priorCrossPendingCaptures)
                pendingTypedDrawTriggers.remove(pendingTypedDrawTriggers.size()-1);
            while(committedDrawTriggerCaptures.size()>priorCrossCommittedCaptures)
                committedDrawTriggerCaptures.remove(committedDrawTriggerCaptures.size()-1);
            while(committedInactiveMoveFacts.size()>priorMoveFactCount)
                committedInactiveMoveFacts.remove(committedInactiveMoveFacts.size()-1);
            while(committedInactiveMoveFrames.size()>priorMoveFrameCount)
                committedInactiveMoveFrames.remove(committedInactiveMoveFrames.size()-1);
            committedInactiveMoveSequence=priorMoveSequence;
            for(java.util.Map.Entry<UUID,java.util.List<UUID>> batch:batches) {
                com.visitor.game.Player player=players.get(batch.getKey());
                java.util.List<Card> source=inactiveZone(player,from);
                java.util.List<Card> destination=inactiveZone(player,to);
                source.clear();
                source.addAll(sourceBefore.get(batch.getKey()));
                destination.clear();
                destination.addAll(destinationBefore.get(batch.getKey()));
                for(Card card:source)card.zone=from;
                for(Card card:destination)card.zone=to;
            }
            for(java.util.Map.Entry<Card,com.visitor.card.properties.Damagable.TransformCombatSnapshot>
                    entry:healthBefore.entrySet())
                entry.getKey().damagable.restoreTransformCombatSnapshot(entry.getValue());
            throw failure;
        } finally {
            plannedInactiveMoveFacts=null;
            suppressNestedInactiveCapture=false;
        }
    }

    /**
     * Restricted cross-player inactive-zone operation with a single event,
     * recorder and immutable network outbox. All children prevalidate before
     * any authoritative zone mutation. Battlefield and Stack are excluded.
     */
    public void transferInactiveCardsAcrossPlayersWithBufferedEffects(
            java.util.List<OrderedInactiveZoneBatch> orderedBatches,Zone from,Zone to,
            java.util.List<com.visitor.game.events.EventFact> events,
            java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messages) {
        if(!isMatchThread() || isEnded())throw new IllegalStateException("Active match owner required");
        java.util.Objects.requireNonNull(events,"events");
        java.util.Objects.requireNonNull(messages,"messages");
        java.util.List<com.visitor.game.events.EventFact> eventCopy=new java.util.ArrayList<>(events);
        java.util.Map<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> messageCopy=
                new java.util.LinkedHashMap<>(messages);
        if(eventCopy.contains(null) || messageCopy.containsKey(null) || messageCopy.containsValue(null))
            throw new IllegalArgumentException("Invalid buffered effect");
        for(UUID recipient:messageCopy.keySet())
            if(!players.containsKey(recipient))throw new IllegalArgumentException("Unknown message recipient");
        beginBufferedFactPublication();
        try {
            beginBufferedOutboundMessages();
            try {
                beginRecordedActionTransaction();
            } catch(RuntimeException | Error failure) {
                abortBufferedOutboundMessages();
                throw failure;
            }
        } catch(RuntimeException | Error failure) {
            abortBufferedFactPublication();
            throw failure;
        }
        boolean committed=false;
        try {
            for(com.visitor.game.events.EventFact event:eventCopy)publishFact(event,false);
            transferInactiveCardsAcrossPlayersAtomically(orderedBatches,from,to);
            committed=true;
        } finally {
            if(!committed) {
                abortRecordedActionTransaction();
                abortBufferedFactPublication();
                abortBufferedOutboundMessages();
            }
        }
        commitBufferedFactPublication();
        commitRecordedActionTransaction();
        for(java.util.Map.Entry<UUID,com.visitor.protocol.ServerGameMessages.ServerGameMessage> entry:
                messageCopy.entrySet())bufferCommittedOutboundMessage(entry.getKey(),entry.getValue());
        commitBufferedOutboundMessages();
    }

    /** Owner-only isolated card-value staging, separate from live legacy cards. */
    public com.visitor.game.events.StagedCardState beginCardStaging() {
        if(!isMatchThread()||isEnded())throw new IllegalStateException("Active match owner required");
        return new com.visitor.game.events.StagedCardState(eventStagingExecutor(),stagedCardsRoot().get());
    }
    public com.visitor.game.events.StagedCardState.Snapshot cardStagingSnapshot() {
        return stagedCardsRoot().get();
    }
    /** Publishes an isolated immutable card-value root, never live Card fields. */
    public com.visitor.game.events.StagedCardState.Snapshot publishCardStaging(
            com.visitor.game.events.StagedCardState staged,
            java.util.function.Consumer<com.visitor.game.events.StagedCardState.Snapshot> validator) {
        if(!isMatchThread()||isEnded())throw new IllegalStateException("Active match owner required");
        return java.util.Objects.requireNonNull(staged,"staged").publish(stagedCardsRoot(),
                java.util.Objects.requireNonNull(validator,"validator"));
    }
    /** Seed isolated card values for staging tests or a future validated snapshot adapter. */
    public void initializeCardStaging(com.visitor.game.events.StagedCardState.Snapshot initial) {
        if(!isMatchThread()||isEnded())throw new IllegalStateException("Active match owner required");
        if(!stagedCardsRoot().compareAndSet(cardStagingInitialRoot,java.util.Objects.requireNonNull(initial,"initial")))
            throw new IllegalStateException("Card staging already initialized or modified");
    }
    private final com.visitor.game.events.StagedCardState.Snapshot cardStagingInitialRoot = cardStagingSnapshot();


    /**
     * Serializes an isolated typed card operation on the actual match worker.
     * Every staged attempt must succeed before the card-value root is published.
     * This does not mutate live legacy Card objects or emit replay/event facts.
     */
    public java.util.concurrent.CompletableFuture<Void> executeStagedCardAttempts(
            java.util.List<? extends com.visitor.game.events.EventAttempt> attempts,
            java.util.function.Consumer<com.visitor.game.events.StagedCardState.Snapshot> validator) {
        java.util.Objects.requireNonNull(attempts,"attempts");
        java.util.Objects.requireNonNull(validator,"validator");
        java.util.List<com.visitor.game.events.EventAttempt> copy=new java.util.ArrayList<>(attempts);
        if(copy.contains(null))throw new IllegalArgumentException("Null attempt");
        java.util.Set<com.visitor.game.events.EventId> seen=new java.util.HashSet<>();
        for(com.visitor.game.events.EventAttempt attempt:copy)
            if(!seen.add(attempt.id()))throw new IllegalArgumentException("Duplicate event attempt identity");
        // A batch is an ordered depth-first transcript, not a set of unrelated
        // child identities. An in-batch parent must precede its descendants;
        // an absent parent may belong to an already-established outer lineage.
        java.util.Set<com.visitor.game.events.EventId> available=new java.util.HashSet<>();
        for(com.visitor.game.events.EventAttempt attempt:copy) {
            if(attempt.parentId()!=null && seen.contains(attempt.parentId())
                    && !available.contains(attempt.parentId()))
                throw new IllegalArgumentException("Child precedes in-batch parent");
            available.add(attempt.id());
        }
        return executeAction(()->{
            if(!java.util.Collections.disjoint(committedStagedCardAttemptIds,seen))
                throw new IllegalStateException("Previously committed typed card attempt");
            com.visitor.game.events.StagedCardState tx=beginCardStaging();
            try {
                for(com.visitor.game.events.EventAttempt attempt:copy)tx.apply(attempt);
                if(isEnded())throw new java.util.concurrent.CancellationException("Match ended");
                publishCardStaging(tx,validator);
                committedStagedCardAttemptIds.addAll(seen);
            } catch(RuntimeException|Error failure) {
                try {tx.abort();}catch(IllegalStateException closed) {
                    // Failed publication or validation already closed the stage.
                }
                throw failure;
            }
        });
    }

    /** Production games use source-owned destination constructors by default. */
    public Game() {
        super();
        installSourceOwnedTransforms();
    }

    /** Rebuild a transformed form on a fresh identity; ordinary copy rules do not copy modifiers. */
    public Card copyTransformedCard(Card original, Card copy) {
        if (original == null || copy == null || original == copy
                || original.gameForTransform() != this || copy.gameForTransform() != this)
            throw new IllegalArgumentException("Invalid transformed-card copy");
        if (transformCopyFactory == null)
            throw new IllegalStateException("Transform executor is not installed");
        com.visitor.game.Transforming originalState = original.getTransforming();
        if (originalState == null || !original.getTransformProgress().isTransformed()
                || originalState.activeForm() != original)
            throw new IllegalArgumentException("Only an active transformed card can be copied");
        String sourceId = originalState.sourceFormId();
        String destinationId = originalState.destinationFormId();
        if (sourceId == null || sourceId.isEmpty() || destinationId == null
                || !destinationId.equals(com.visitor.game.TransformCatalog.destinationFor(sourceId)))
            throw new IllegalStateException("Transformed card has incomplete form history");

        // Build and validate the destination before mutating the copy's Transform history.
        // The destination is source-owned: rebuild its prototype from the approved
        // source class, not from the already transformed destination class.
        Card sourcePrototype = com.visitor.helpers.HelperFunctions.createCard(
                this, copy.controller, sourceId);
        if (sourcePrototype == null)
            throw new IllegalStateException("Cannot reconstruct Transform source " + sourceId);
        com.visitor.game.TransformFormDefinition definition =
                transformCopyFactory.apply(sourcePrototype, destinationId);
        if (!destinationId.equals(definition.destinationId()))
            throw new IllegalStateException("Transform copy destination mismatch");
        Card replacement = definition.applyTo(copy);
        replacement.getTransforming().bindSourceFormId(sourceId);
        replacement.getTransformProgress().markTransformedFrom(sourceId);
        replacement.getTransforming().setDestinationForm(replacement, destinationId);
        return replacement;
    }

    /** Atomically substitute the active form object in every match-owned card reference. */
    public void replaceCardObject(Card oldCard, Card newCard) {
        if (oldCard == null || newCard == null || oldCard == newCard
                || !oldCard.getId().equals(newCard.getId())
                || oldCard.gameForTransform() != newCard.gameForTransform())
            throw new IllegalArgumentException("Invalid same-identity card replacement");
        players.values().forEach(player -> player.replaceCardWith(oldCard, newCard));
        for (int i = 0; i < stack.size(); i++) {
            if (stack.get(i) == oldCard) stack.set(i, newCard);
        }
        if (currentlyResolving == oldCard) currentlyResolving = newCard;
        replaceActiveObserverCard(oldCard, newCard);
        resetLiveReplacementPreferences(oldCard.getId());
    }

    /** Explicit factory injection for isolated tests; production remains source-owned. */
    public void installTransformFactories(
            java.util.function.Function<com.visitor.game.PendingTransform, com.visitor.game.TransformFormDefinition> checkpointFactory,
            java.util.function.BiFunction<Card, String, com.visitor.game.TransformFormDefinition> copyFactory) {
        if (checkpointFactory == null || copyFactory == null)
            throw new IllegalArgumentException("Missing Transform factory dependency");
        com.visitor.game.TransformCheckpointTransaction transaction =
                new com.visitor.game.TransformCheckpointTransaction(this, checkpointFactory);
        transformCopyFactory = copyFactory;
        setTransformCheckpointExecutor(transaction::execute);
    }

    /** Install the approved source-owned Transform executor without a factory registry. */
    public void installSourceOwnedTransforms() {
        com.visitor.game.TransformCheckpointTransaction transaction =
                new com.visitor.game.TransformCheckpointTransaction(this,
                        request -> com.visitor.game.TransformCheckpointTransaction.sourceOwnedDefinition(
                                request.card(), request.destinationId()));
        transformCopyFactory = com.visitor.game.TransformCheckpointTransaction::sourceOwnedDefinition;
        setTransformCheckpointExecutor(transaction::execute);
    }

    /** Shuffle before recording the ordered starting decks, then deal opening hands and publish state. */
    public void addPlayers(com.visitor.game.Player p1, com.visitor.game.Player p2) {
        Runnable setup=() -> initializePlayers(p1,p2);
        if(isMatchThread())setup.run();
        else executeControl(setup).join();
    }

    private void initializePlayers(com.visitor.game.Player p1,com.visitor.game.Player p2) {
        if(!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required for setup");
        liveEventCoordinator.initializePlayerBucket(p1.getId());
        liveEventCoordinator.initializePlayerBucket(p2.getId());

        players.put(p1.getId(), p1);
        players.put(p2.getId(), p2);

        p1.deck.shuffle();
        p2.deck.shuffle();

        phase = REDRAW;
        turnPlayer = nextBoolean() ? p1.getId() : p2.getId();
        activePlayer = turnPlayer;
        turnCount = 0;
        passCount = 0;
        if (matchRecorder != null) matchRecorder.start(this, p1, p2);
        java.util.List<UUID> first=openingDrawIds(p1,5);
        java.util.List<UUID> second=openingDrawIds(p2,5);
        // Both decks validate before either side is moved. Opening hands
        // are one ordered group with one committed frame and rollback.
        java.util.List<DrawChild> ordered=new java.util.ArrayList<>();
        for(UUID cardId:first)ordered.add(new DrawChild(p1.getId(),cardId));
        for(UUID cardId:second)ordered.add(new DrawChild(p2.getId(),cardId));
        transferDrawChildrenAtomically(ordered);
        LOG.fine(() -> "Updating players from Game addPlayers matchId=" + id + " activePlayer=" + activePlayer);
        updatePlayers();
        startActiveClock();
    }

    private java.util.List<UUID> openingDrawIds(com.visitor.game.Player player,int count) {
        java.util.List<UUID> ids=new java.util.ArrayList<>();
        for(Card card:player.deck.getFromTop(count)) {
            if(card==null || card.zone!=Zone.Deck || !player.getId().equals(card.controller)
                    || java.util.Collections.frequency(player.deck,card)!=1
                    || player.hand.contains(card) || player.playArea.contains(card)
                    || player.discardPile.contains(card) || stack.contains(card))
                throw new IllegalStateException("Invalid opening draw card");
            ids.add(card.getId());
        }
        if(new java.util.HashSet<>(ids).size()!=ids.size())
            throw new IllegalStateException("Duplicate opening draw card");
        return ids;
    }

    /** Keep the opening redraw's return, shuffle, and new draw in one owner action. */
    public void redrawOpeningHand(UUID playerId) {
        if(!isMatchThread() || isEnded())
            throw new IllegalStateException("Active match owner required");
        requireNoSuspendedParentMutation();
        com.visitor.game.Player player=players.get(playerId);
        if(player==null)throw new IllegalArgumentException("Unknown player");
        java.util.List<Card> deckBefore=new java.util.ArrayList<>(player.deck);
        java.util.List<Card> handBefore=new java.util.ArrayList<>(player.hand);
        java.util.Set<UUID> seen=new java.util.HashSet<>();
        for(Card card:deckBefore) {
            if(card==null || card.getId()==null || !seen.add(card.getId())
                    || card.zone!=Zone.Deck || !playerId.equals(card.controller))
                throw new IllegalStateException("Invalid opening deck");
        }
        for(Card card:handBefore) {
            if(card==null || card.getId()==null || !seen.add(card.getId())
                    || card.zone!=Zone.Hand || !playerId.equals(card.controller))
                throw new IllegalStateException("Invalid opening hand");
        }
        if(handBefore.isEmpty())return;
        java.util.Map<UUID, java.util.Set<UUID>> visibilityBefore = snapshotCardVisibility();
        try {
            player.deck.putToBottom(handBefore.toArray(new Card[0]));
            player.hand.clear();
            player.deck.shuffle();
            transferDeckCardsAtomically(playerId,openingDrawIds(player,handBefore.size()-1));
        } catch(RuntimeException | Error failure) {
            restoreCardVisibility(visibilityBefore);
            player.deck.clear();
            player.deck.addAll(deckBefore);
            player.hand.clear();
            player.hand.addAll(handBefore);
            for(Card card:deckBefore)card.zone=Zone.Deck;
            for(Card card:handBefore)card.zone=Zone.Hand;
            throw failure;
        }
    }

    public void stopActiveClock() {
        if (activePlayer != null) {
            getPlayer(activePlayer).clock.pause();
        }
        if(isMatchThread()) {
            com.visitor.game.events.PendingOptionalReplacement pending=pendingRegisteredOptionalDecision();
            if(pending!=null && !pending.controllerId().equals(activePlayer))
                getPlayer(pending.controllerId()).clock.pause();
        }
    }

    public void startActiveClock() {
        if (clocksDisabled) {
            stopActiveClock();
            return;
        }
        com.visitor.game.events.PendingOptionalReplacement pending=
                isMatchThread()?pendingRegisteredOptionalDecision():null;
        UUID clockOwner=pending==null?activePlayer:pending.controllerId();
        if(activePlayer!=null && !activePlayer.equals(clockOwner))
            getPlayer(activePlayer).clock.pause();
        if(clockOwner!=null)getPlayer(clockOwner).clock.activate();
    }

    /**
     * Initialize a deterministic tutorial match without shuffling decks or starting clocks.
     * Runs atomically on the match thread and invokes {@code checkpointSetup} before publishing state.
     */
    public void setupTutorialMatch(com.visitor.game.Player p1, com.visitor.game.Player p2,
                                   UUID startingTurnPlayer, int p1OpeningDraw, int p2OpeningDraw,
                                   java.util.function.Consumer<Game> checkpointSetup) {
        Runnable setup = () -> {
            if (!isMatchThread() || isEnded()) {
                throw new IllegalStateException("Active match owner required for tutorial setup");
            }
            disableClocks();
            liveEventCoordinator.initializePlayerBucket(p1.getId());
            liveEventCoordinator.initializePlayerBucket(p2.getId());
            players.put(p1.getId(), p1);
            players.put(p2.getId(), p2);
            setFullSnapshotOnlyPlayer(p2.getId());
            p1.clock.pause();
            p2.clock.pause();

            phase = REDRAW;
            turnPlayer = startingTurnPlayer != null ? startingTurnPlayer : p1.getId();
            activePlayer = turnPlayer;
            turnCount = 0;
            passCount = 0;
            if (matchRecorder != null) matchRecorder.start(this, p1, p2);

            java.util.List<DrawChild> ordered = new java.util.ArrayList<>();
            if (p1OpeningDraw > 0) {
                for (UUID cardId : openingDrawIds(p1, p1OpeningDraw)) {
                    ordered.add(new DrawChild(p1.getId(), cardId));
                }
            }
            if (p2OpeningDraw > 0) {
                for (UUID cardId : openingDrawIds(p2, p2OpeningDraw)) {
                    ordered.add(new DrawChild(p2.getId(), cardId));
                }
            }
            if (!ordered.isEmpty()) {
                transferDrawChildrenAtomically(ordered);
            }
            if (checkpointSetup != null) {
                checkpointSetup.accept(this);
            }
            updatePlayers();
        };
        if (isMatchThread()) setup.run();
        else executeControl(setup).join();
    }

    /** Set phase, turn owner, active player, and turn count during tutorial checkpoint setup. */
    public void setTutorialPhase(com.visitor.protocol.Types.Phase nextPhase,
                                 UUID nextTurnPlayer, UUID nextActivePlayer, int nextTurnCount) {
        requireOwnerForTypedMutation();
        this.phase = nextPhase;
        this.turnPlayer = nextTurnPlayer;
        this.activePlayer = nextActivePlayer;
        this.turnCount = nextTurnCount;
        this.passCount = 0;
    }

    /** Configure a player's starting health, essence, persistent knowledge, and studies for a tutorial checkpoint. */
    public void setTutorialPlayerState(UUID playerId, int health, int energy, int maxEnergy,
                                       com.visitor.helpers.CounterMap<com.visitor.protocol.Types.Knowledge> knowledge,
                                       int studiesLeft) {
        requireOwnerForTypedMutation();
        com.visitor.game.Player player = getPlayer(playerId);
        if (player == null) {
            throw new IllegalArgumentException("Unknown tutorial player: " + playerId);
        }
        player.setTutorialState(health, energy, maxEnergy, knowledge, studiesLeft);
    }

    /** Place a card directly onto the battlefield during tutorial checkpoint setup. */
    public Card placeTutorialCardInPlay(UUID playerId, String cardName, boolean depleted, boolean deploying) {
        requireOwnerForTypedMutation();
        com.visitor.game.Player player = getPlayer(playerId);
        if (player == null) {
            throw new IllegalArgumentException("Unknown tutorial player: " + playerId);
        }
        String canonical = com.visitor.helpers.HelperFunctions.resolveCardName(cardName);
        Card card = com.visitor.helpers.HelperFunctions.createCard(this, playerId, canonical);
        if (card == null) {
            throw new IllegalArgumentException("Unknown tutorial card: " + cardName);
        }
        card.zone = Zone.Play;
        player.playArea.add(card);
        card.enterPlay();
        if (!deploying && card.damagable != null) {
            card.damagable.newTurn();
        }
        if (depleted) {
            card.deplete();
        }
        return card;
    }

    /** Place a card directly into a player's hand during tutorial checkpoint setup. */
    public Card placeTutorialCardInHand(UUID playerId, String cardName) {
        requireOwnerForTypedMutation();
        com.visitor.game.Player player = getPlayer(playerId);
        if (player == null) {
            throw new IllegalArgumentException("Unknown tutorial player: " + playerId);
        }
        String canonical = com.visitor.helpers.HelperFunctions.resolveCardName(cardName);
        Card card = com.visitor.helpers.HelperFunctions.createCard(this, playerId, canonical);
        if (card == null) {
            throw new IllegalArgumentException("Unknown tutorial card: " + cardName);
        }
        card.zone = Zone.Hand;
        player.hand.add(card);
        return card;
    }

    public com.visitor.protocol.Types.Phase getPhase() {
        return phase;
    }

    public UUID getActivePlayer() {
        return activePlayer;
    }

    public int getStackSize() {
        return stack == null ? 0 : stack.size();
    }

    public com.visitor.game.Player getPlayerView(UUID playerId) {
        return getPlayer(playerId);
    }

    public int getPlayerHealth(UUID playerId) {
        com.visitor.game.Player player = getPlayer(playerId);
        return player == null || player.damagable == null ? 0 : player.damagable.getHealth();
    }

    public void purge(UUID controller, UUID cardId) {
        if (ended) return;
        Card card = getCard(cardId);
        if (card != null && controller != null && controller.equals(card.controller)) purge(cardId);
    }

    public void purge(UUID targetId) {
        if (ended) return;
        Card c = getCard(targetId);
        if (c == null) return;
        // Leaving play must run cleanup and lethal checks, even though purge has no destination zone.
        boolean leftPlay = c.zone == Zone.Play;
        if (leftPlay) c.leavePlay();
        extractCard(targetId);
        c.zone = Zone.None;
        if (leftPlay) checkLethalUnits();
    }

    /** Validate global structural, identity, zone, resource, initiative, combat and attachment invariants. */
    public void validateMatchStateInvariants() {
        MatchStateInvariants.validate(this);
    }

    /** Validate that player-perspective snapshots redact opponent hand, deck colors, and hidden candidates. */
    public void validatePerspectivePrivacyInvariants() {
        MatchStateInvariants.validatePerspectivePrivacy(this);
    }

    /**
     * Transformation Methods
     * To change one card to another in-place.

     private void replaceWith (Card oldCard, Card newCard) {
     players.values().forEach(p -> p.replaceCardWith(oldCard, newCard));
     for (int i = 0; i < stack.size(); i++) {
     if (stack.get(i).equals(oldCard)) {
     stack.remove(i);
     stack.add(i, newCard);
     replaceLegacyStackOrder(oldCard,newCard);
     }
     }
     }

     public void transformTo (Card transformingCard, Card transformedCard, Card transformTo) {
     replaceWith(transformedCard, transformTo);
     addEvent(Event.transform(transformingCard, transformedCard, transformTo));
     }


     public void transformToJunk (Card transformingCard, UUID cardID) {
     Card card = getCard(cardID);
     Junk junk = new Junk(this, card.controller);
     junk.copyPropertiesFrom(card);
     transformTo(transformingCard, card, junk);
     }
     */

}
