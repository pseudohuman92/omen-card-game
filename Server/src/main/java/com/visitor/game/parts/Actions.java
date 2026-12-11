package com.visitor.game.parts;

import com.visitor.card.properties.Targetable;
import com.visitor.card.Card;
import com.visitor.game.events.EventCause;
import com.visitor.game.events.EventId;
import com.visitor.game.events.SourceSnapshot;
import com.visitor.game.events.TypedFacts;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.HelperFunctions;
import com.visitor.helpers.Predicates;
import com.visitor.card.containers.Damage;
import com.visitor.protocol.Types;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.UUID;

import static com.visitor.card.Card.Keyword.Deadly;
import static com.visitor.game.parts.Base.Zone.*;
import static java.util.logging.Level.SEVERE;
import static java.util.logging.Logger.getLogger;

/** Common rule actions invoked by cards and turn flow, including draw, damage,
 * destruction, discard, and changes to player/card state. These methods create
 * the corresponding events so triggers see the same results as direct actions. */
public class Actions extends Stack {

    // ── CombatEngine Collaborator Delegates ──
    protected final CombatEngine combatEngine = new CombatEngine(this);

    public boolean isKillerUsed(UUID cardId) { return combatEngine.isKillerUsed(cardId); }
    public void resetKiller(UUID cardId) { combatEngine.resetKiller(cardId); }
    public void enableKiller(Card card) { combatEngine.enableKiller(card); }
    public void killerAttack(UUID attackerId, UUID defenderId) { combatEngine.killerAttack(attackerId, defenderId); }
    public final boolean isDeclaredAttacker(UUID cardId) { return combatEngine.isDeclaredAttacker(cardId); }
    public final boolean isDeclaredBlocker(UUID cardId) { return combatEngine.isDeclaredBlocker(cardId); }
    protected final void clearCombatParticipationOnControlChange(Card c) { combatEngine.clearCombatParticipationOnControlChange(c); }
    public void dealDamage(UUID sourceId, UUID targetId, Damage damage) { combatEngine.dealDamage(sourceId, targetId, damage); }
    public void dealDamage(UUID sourceId, UUID targetId, int damage) { combatEngine.dealDamage(sourceId, targetId, damage); }
    public void dealDamageToAll(UUID playerId, UUID sourceId, Damage damage) { combatEngine.dealDamageToAll(playerId, sourceId, damage); }
    void dealCombatDamage() { combatEngine.dealCombatDamage(); }
    void unsetAttackers() { combatEngine.unsetAttackers(); }
    void unsetBlockers() { combatEngine.unsetBlockers(); }
    public void assignDamage(UUID id, Arraylist<UUID> possibleTargets, Damage damage, boolean trample) { combatEngine.assignDamage(id, possibleTargets, damage, trample); }
    public Arraylist<Card> getPossibleBlockTargets(java.util.function.Predicate<Card> pred) { return combatEngine.getPossibleBlockTargets(pred); }

    // ── Card Property Helpers (consolidated from CardDelegators) ──
    /**
     * Adders
     */
    public void addAttackAndHealth(UUID cardId, int attack, int health, boolean turnly) {
        if (ended) return;
        Card c = getCard(cardId);
        if (c != null) c.addAttackAndHealth(attack, health, turnly);
    }

    public void addAttachmentTo(UUID attachedId, UUID attachmentId) {
        if (ended) return;
        Card c = getCard(attachedId);
        if (c != null && attachmentId != null && !c.attachments.contains(attachmentId)) {
            c.addAttachment(attachmentId);
        }
    }

    public void addCombatAbility(UUID cardId, Card.Keyword combatAbility, boolean turnly) {
        if (ended || combatAbility == null) return;
        Card c = getCard(cardId);
        if (c != null) c.addCombatAbility(combatAbility, turnly);
    }

    public void addShield(UUID id, int i, boolean turnly) {
        if (ended || i <= 0) return;
        Card c = getCard(id);
        if (c != null) {
            c.addShield(i, turnly);
        } else if (getPlayer(id) != null) {
            getPlayer(id).damagable.addShield(i, turnly);
        }
    }

    /**
     * Removers
     */
    public void removeAttachmentFrom(UUID attachedTo, UUID attachmentId) {
        Card c = getCard(attachedTo);
        if (c != null) c.removeAttachment(attachmentId);
    }

    public void removeAttackAndHealth(UUID cardId, int attack, int health) {
        if (ended) return;
        Card c = getCard(cardId);
        if (c != null) {
            c.loseAttack(attack);
            c.loseHealth(health);
        }
    }

    /**
     * Getters
     */
    public int getAttack(UUID cardId) {
        return getCard(cardId).getAttack();
    }

    public int getHealth(UUID cardId) {
        return getCard(cardId).getHealth();
    }

    /**
     * Setters
     */
    public void setAttackAndHealth(UUID cardId, int attack, int health) {
        if (ended) return;
        Card c = getCard(cardId);
        if (c != null) {
            c.setAttack(attack);
            c.setHealth(health);
        }
    }

    /**
     * Misc
     */
    public void heal(UUID cardId, int healAmount) {
        if (ended || healAmount <= 0) return;
        Card c = getCard(cardId);
        if (c != null) c.heal(healAmount);
    }

    // ── Player Helpers (consolidated from PlayerDelegators) ──
    public Arraylist<Card> getPlayerCardsFromTop(UUID playerId, int count) {
        return getPlayer(playerId) == null ? new Arraylist<>() : getPlayer(playerId).getFromTopOfDeck(count);
    }
    public void shuffleIntoDeck(UUID playerId, Card... cards) {
        if (ended || cards == null || getPlayer(playerId) == null) return;
        getPlayer(playerId).shuffleIntoDeck(cards);
    }

    public int getPlayerEnergy(UUID playerId) {
        return getPlayer(playerId).getEnergy();
    }

    public int getMaxEnergy(UUID playerId) {
        return getPlayer(playerId).getMaxEnergy();
    }

    public boolean hasMaxEnergy(UUID playerId, int count) {
        return count >= 0 && getPlayer(playerId) != null && getPlayer(playerId).getMaxEnergy() >= count;
    }

    public boolean hasFreePlayCredit(UUID playerId) {
        return getPlayer(playerId) != null && getPlayer(playerId).hasFreePlayCredit();
    }

    public void addFreePlayCredit(UUID playerId) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addFreePlayCredit();
    }

    public void armLastStand(UUID playerId) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).armLastStand();
    }


    public void shuffleDeck(UUID playerId) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).shuffleDeck();
    }


    public int getKnowledgeCount(UUID playerId, Types.Knowledge knowledge) {
        return getPlayer(playerId) == null ? 0 : getPlayer(playerId).getKnowledgeCount(knowledge);
    }

    public int getTotalKnowledge(UUID playerId) {
        if (getPlayer(playerId) == null) return 0;
        int total = 0;
        for (Types.Knowledge knowledge : Types.Knowledge.values()) {
            if (knowledge != Types.Knowledge.NONE && knowledge != Types.Knowledge.UNRECOGNIZED)
                total += getKnowledgeCount(playerId, knowledge);
        }
        return total;
    }

    public int getStudiesThisTurn(UUID playerId) {
        return getPlayer(playerId) == null ? 0 : getPlayer(playerId).getStudiesThisTurn();
    }

    public boolean hasHealth(UUID playerId, int i) {
        return getPlayer(playerId) != null && getPlayer(playerId).hasHealth(i);
    }

    public int getDeckSize(UUID playerId) {
        return getPlayer(playerId) == null ? 0 : getPlayer(playerId).deck.size();
    }

    public void addEnergy(UUID playerId, int i, boolean turnly) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addEnergy(i, turnly);
    }

    public void removeEnergy(UUID playerId, int i) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).removeEnergy(i);
    }

    public void removeMaxEnergy(UUID playerId, int count) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).removeMaxEnergy(count);
    }

    public void loseHealth(UUID playerId, int count) {
        if (ended || count <= 0 || getPlayer(playerId) == null) return;
        getPlayer(playerId).payHealth(count);
    }

    public void addStudyCount(UUID playerId, int count) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addStudyCount(count);
    }

    public void gainHealth(UUID playerId, int health) {
        if (ended || health <= 0 || getPlayer(playerId) == null) return;
        getPlayer(playerId).addHealth(health);
    }


    public Arraylist<UUID> draw(UUID playerId, int count) {
        if (ended || count <= 0 || getPlayer(playerId) == null) return new Arraylist<>();
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed draw");
        if (((Game) this).hasActiveLiveReplacements()) {
            return ((Game) this).executeLiveDrawThroughCoordinator(playerId, count);
        }
        com.visitor.game.Player player = getPlayer(playerId);
        // Player.draw enters the owner batch for live rules execution.
        // Legacy fixture calls retain their synchronous path.
        Arraylist<UUID> drawn=player.draw(count);
        if (player.deck.isEmpty()) {
            gameEnd(playerId, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_DECK_OUT);
        }
        return drawn;
    }

    public void draw(UUID playerId, UUID cardID) {
        if (ended || playerId == null || cardID == null || getPlayer(playerId) == null) return;
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed draw");
        Card card = getCard(cardID);
        if (card != null && card.zone == Deck && playerId.equals(card.controller)
                && getPlayer(playerId).deck.contains(card)) {
            // Selected-card draws use the same authoritative zone transaction
            // and typed committed-fact capture as ordinary draws. Preserve the
            // legacy selected-draw behavior of no deck-out terminal checkpoint.
            if (isMatchThread()) {
                ((Game)this).transferDeckCardsAtomically(
                        playerId,java.util.Collections.singletonList(cardID));
            } else {
                // Legacy synchronous fixtures cannot enter the match-owner
                // transaction; retain their existing reversible transfer.
                com.visitor.game.Player player = getPlayer(playerId);
                int sourceIndex = player.deck.indexOf(card);
                if (sourceIndex < 0) return;
                int handSize = player.hand.size();
                if (!player.deck.remove(card)) return;
                try {
                    player.hand.add(card);
                    card.zone = Hand;
                } catch (RuntimeException | Error failure) {
                    while (player.hand.size() > handSize) player.hand.remove(player.hand.size() - 1);
                    player.deck.add(sourceIndex, card);
                    card.zone = Deck;
                    throw failure;
                }
            }
        }
    }

    public void draw(UUID playerId, Card card) {
        if (ended || playerId == null || card == null || getPlayer(playerId) == null
                || !playerId.equals(card.controller) || getCard(card.getId()) != null) return;
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for generated card creation");
        if(isMatchThread()) {
            ((Game)this).createCardInHandAtomically(playerId,card);
            return;
        }
        com.visitor.game.Player player = getPlayer(playerId);
        Zone originalZone = card.zone;
        int originalSize = player.hand.size();
        try {
            player.hand.add(card);
            card.zone = Hand;
        } catch (RuntimeException | Error failure) {
            while (player.hand.size() > originalSize)
                player.hand.remove(player.hand.size()-1);
            card.zone = originalZone;
            throw failure;
        }
    }

    public void destroy(UUID targetId) {
        destroyWithCombatCredit(targetId, false);
    }

    public void destroyFromCombat(UUID targetId) {
        destroyWithCombatCredit(targetId, true);
    }

    private void destroyWithCombatCredit(UUID targetId, boolean combat) {
        if (ended) return;
        // Queue death before removing the card, preserving its combat source
        // and distinguishing a sacrifice paid as an additional cost.
        Card c = getCard(targetId);
        if (c == null || c.zone != Play) return;
        UUID combatKiller=combat && c.damagable!=null
                ? c.damagable.getLastCombatDamageSource() : null;
        if (((Game) this).hasActiveLiveReplacements()) {
            ((Game) this).executeLiveDestroyThroughCoordinator(c, combatKiller, isPayingAdditionalCost());
            return;
        }
        // Capture the pre-exit incarnation and eligible self-death observers
        // before leavePlay deregisters the source.
        Game.PreparedDeath prepared=isMatchThread()
                ? ((Game)this).prepareDeathObservation(targetId,combatKiller) : null;
        SourceSnapshot preExit = new SourceSnapshot(c.getId(), c.controller, c.zone.name(), c.getBattlefieldGeneration());
        java.util.EnumSet<Card.Keyword> keywordsAtDeath = java.util.EnumSet.noneOf(Card.Keyword.class);
        c.getCombatKeywords().keySet().forEach(keywordsAtDeath::add);
        java.util.EnumSet<Card.CardType> typesAtDeath = java.util.EnumSet.noneOf(Card.CardType.class);
        typesAtDeath.addAll(c.types);
        if (isPayingAdditionalCost()) {
            publishFact(new TypedFacts.CardSacrificed(
                    EventId.fresh(), new EventCause(EventCause.Kind.COST, c.getId(), null),
                    liveEventCoordinator.nextFactSequence(), c.getId(), preExit, c.hasType(Card.CardType.Unit)));
        }
        if (c.hasType(Card.CardType.Unit)) recordUnitDeath(c.controller);
        publishFact(new TypedFacts.CardDied(
                EventId.fresh(), new EventCause(combat ? EventCause.Kind.COMBAT : EventCause.Kind.RULE, combatKiller, null),
                liveEventCoordinator.nextFactSequence(), c.getId(), preExit, combatKiller, keywordsAtDeath, typesAtDeath));
        c.destroy();
        if(prepared!=null)((Game)this).publishDeathObservation(prepared);
    }

    /**
     * Pre-exit observation boundary for simultaneous lethal checks. Capture
     * every participant before any departure can deregister its observers.
     */
    private void destroySimultaneousLethal(java.util.List<UUID> victims) {
        if (ended || victims == null || victims.isEmpty()) return;
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed death capture");
        java.util.Set<UUID> unique = new java.util.LinkedHashSet<>(victims);
        if (unique.size() != victims.size())
            throw new IllegalArgumentException("Duplicate simultaneous victim");
        java.util.List<Card> live = new java.util.ArrayList<>();
        for (UUID id : unique) {
            Card card = getCard(id);
            if (card == null || card.zone != Play)
                throw new IllegalStateException("Simultaneous victim departed before checkpoint");
            live.add(card);
        }
        java.util.List<Game.PreparedDeath> prepared = isMatchThread()
                ? ((Game)this).prepareSimultaneousDeathObservations(new java.util.ArrayList<>(unique))
                : java.util.Collections.emptyList();
        for (Card card : live) {
            SourceSnapshot preExit = new SourceSnapshot(card.getId(), card.controller, card.zone.name(), card.getBattlefieldGeneration());
            java.util.EnumSet<Card.Keyword> keywordsAtDeath = java.util.EnumSet.noneOf(Card.Keyword.class);
            card.getCombatKeywords().keySet().forEach(keywordsAtDeath::add);
            java.util.EnumSet<Card.CardType> typesAtDeath = java.util.EnumSet.noneOf(Card.CardType.class);
            typesAtDeath.addAll(card.types);
            if (isPayingAdditionalCost()) {
                publishFact(new TypedFacts.CardSacrificed(
                        EventId.fresh(), new EventCause(EventCause.Kind.COST, card.getId(), null),
                        liveEventCoordinator.nextFactSequence(), card.getId(), preExit, card.hasType(Card.CardType.Unit)));
            }
            if (card.hasType(Card.CardType.Unit)) recordUnitDeath(card.controller);
            publishFact(new TypedFacts.CardDied(
                    EventId.fresh(), new EventCause(EventCause.Kind.RULE, null, null),
                    liveEventCoordinator.nextFactSequence(), card.getId(), preExit, null, keywordsAtDeath, typesAtDeath));
        }
        // Depart all simultaneous victims before running checkLethalUnits so an
        // earlier victim's moveToZone cannot re-trigger a single-unit destroy on
        // a sibling victim that is already part of this simultaneous batch.
        for (Card card : live) {
            card.leavePlay();
            extractCard(card.getId());
            putTo(card.controller, card, Discard_Pile);
        }
        if (isMatchThread()) ((Game) this).publishSimultaneousDeathObservations(prepared);
        checkLethalUnits();
    }

    public void loot(UUID playerId, int x) {
        this.draw(playerId, x);
        if (!ended) discard(playerId, x);
    }

    public void discard(UUID playerId, int count) {
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed discard");
        if (!ended && count > 0 && !getZone(playerId, Hand).isEmpty()) {
            String message = "Discard " + (count > 1 ? count + " cards." : "a card.");
            discardSelected(playerId,selectFromZone(playerId, Hand, Predicates::any,
                    Math.min(count, getZone(playerId, Hand).size()),
                    Math.min(count, getZone(playerId, Hand).size()), message));
        }
    }

    public void discard(UUID playerId, UUID cardID) {
        if (ended) return;
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed discard");
        Card card = getCard(cardID);
        if (card != null && card.zone == Hand && playerId != null && playerId.equals(card.controller)
                && getPlayer(playerId).hand.contains(card)) {
            discardSelected(playerId,new Arraylist<>(cardID));
        }
    }

    public void discardAll(UUID playerId, Arraylist<Card> cards) {
        if (ended || cards == null || cards.isEmpty() || getPlayer(playerId) == null) return;
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed discard");
        java.util.Set<UUID> seen = new java.util.HashSet<>();
        for (Card card : cards) {
            if (card == null || card.zone != Hand || !playerId.equals(card.controller)
                    || !getPlayer(playerId).hand.contains(card) || !seen.add(card.getId())) return;
        }
        Arraylist<UUID> ids = new Arraylist<>();
        for (Card card : cards) ids.add(card.getId());
        discardSelected(playerId, ids);
    }

    private void discardSelected(UUID playerId,Arraylist<UUID> ids) {
        if(ids==null || ids.isEmpty())return;
        com.visitor.game.Player player=getPlayer(playerId);
        if(player==null)throw new IllegalArgumentException("Unknown discarding player");
        java.util.Set<UUID> seen=new java.util.HashSet<>();
        Arraylist<Card> selected=new Arraylist<>();
        for(UUID id:ids) {
            Card card=getCard(id);
            if(id==null || !seen.add(id) || card==null || card.zone!=Hand
                    || !playerId.equals(card.controller)
                    || java.util.Collections.frequency(player.hand,card)!=1)
                throw new IllegalArgumentException("Invalid discard selection");
            selected.add(card);
        }
        if(isMatchThread()) {
            java.util.List<UUID> discardedIds = new java.util.ArrayList<>(ids);
            ((Game)this).transferInactiveCardsWithBufferedFacts(playerId,
                    discardedIds,Hand,Discard_Pile,
                    java.util.Collections.singletonList(new TypedFacts.CardsDiscarded(
                            EventId.fresh(), new EventCause(EventCause.Kind.ACTION, null, null),
                            liveEventCoordinator.nextFactSequence(), playerId, discardedIds)));
        } else {
            Arraylist<Card> discarded=player.discardAll(ids);
            discarded.forEach(c -> { if(c.damagable!=null)c.damagable.restoreHealthToMax(); });
            java.util.List<UUID> discardedIds = new java.util.ArrayList<>();
            discarded.forEach(c -> discardedIds.add(c.getId()));
            publishFact(new TypedFacts.CardsDiscarded(
                    EventId.fresh(), new EventCause(EventCause.Kind.ACTION, null, null),
                    liveEventCoordinator.nextFactSequence(), playerId, discardedIds));
        }
    }

    public void deplete(UUID id) {
        if (ended) return;
        Card card = getCard(id);
        if (card != null) card.deplete();
    }

    public void ready(UUID id) {
        if (ended) return;
        Card card = getCard(id);
        if (card != null) card.readyIndependently();
    }

    /** Select up to count distinct depleted allied units, excluding the source. */
    public void mobilize(UUID controller, UUID sourceId, int count) {
        if (ended || count <= 0 || getPlayer(controller) == null) return;
        java.util.function.Predicate<com.visitor.card.properties.Targetable> eligible = target ->
                target instanceof Card && ((Card) target).zone == Play
                        && ((Card) target).controller.equals(controller)
                        && ((Card) target).hasType(Card.CardType.Unit)
                        && ((Card) target).isDepleted()
                        && !((Card) target).getId().equals(sourceId);
        int available = getAllFrom(controller, Play, eligible).size();
        if (available == 0) return;
        Arraylist<UUID> selected = selectFromZone(controller, Play, eligible,
                0, Math.min(count, available), "Choose up to " + count + " depleted allied units to Mobilize.");
        java.util.Set<UUID> seen = new java.util.HashSet<>();
        for (UUID id : selected) {
            if (!seen.add(id)) continue;
            Card card = getCard(id);
            if (card != null && eligible.test(card) && card.readyByMobilize())
                publishFact(new TypedFacts.CardMobilized(
                        EventId.fresh(), new EventCause(EventCause.Kind.ACTION, sourceId, null),
                        liveEventCoordinator.nextFactSequence(), sourceId, card.getId(), card.controller), true);
        }
    }

    public void donate(UUID donatedCardId, UUID newController, Zone newZone) {
        possessTo(newController, donatedCardId, newZone);
    }

    public void returnAllCardsToHand() {
        if (ended) return;
        forEachInZone(nextUuid(), Both_Play, Predicates::any, this::returnToHand);
    }

    private Card createFreshCopy(Card c) {
        try {
            Class<?> cardClass = c.getClass();
            Constructor<?> cardConstructor = cardClass.getConstructor(Game.class, UUID.class);
            Object card = cardConstructor.newInstance(this, c.controller);
            return ((Card) card);
        } catch (NoSuchMethodException | SecurityException | InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException ex) {
            getLogger(com.visitor.game.Deck.class.getName()).log(SEVERE, null, ex);
        }
        return null;
    }

    public Card restore(UUID cardId) {
        if (ended) return null;
        Card original = getCard(cardId);
        if (original == null || original.zone != Discard_Pile) return null;
        // Restoring creates a fresh physical copy, but must retain the active printed
        // Transform form and its provenance rather than reconstructing its Java class.
        Card copy = original.freshCopy(original.controller);
        extractCard(cardId);
        return copy;
    }

    public void resurrect(UUID cardId) {
        Card restored = restore(cardId);
        if (restored != null) restored.resolve();
    }

    public void destroyAllUnits() {
        if (ended) return;
        getZone(null, Both_Play).forEach(c -> {
            if (!ended && Predicates.isUnit(c)) {
                destroy(c.getId());
            }
        });
    }

    public void destroyAttackedUnits(UUID playerId) {
        if (ended || getPlayer(playerId) == null) return;
        new Arraylist<>(getPlayer(playerId).playArea).forEach(card -> {
            if (!ended && card.attackedThisTurn() && card.hasType(Card.CardType.Unit) && card.zone == Play)
                destroy(card.getId());
        });
    }

    public void cancel(UUID cardId) {
        if (ended) return;
        Card target = getCard(cardId);
        if (target == null || target.zone != Stack || !stack.contains(target)) return;
        Card card = extractCard(cardId);
        card.clear();
        putTo(card.controller, card, Discard_Pile);
    }

    /** Lien N: place N upkeep-tax counters on a unit or Asset in Play. */
    public void lien(UUID cardId, int amount) {
        if (ended || cardId == null || amount <= 0) return;
        Card target = getCard(cardId);
        if (target == null || target.zone != Play) return;
        if (!target.hasType(Card.CardType.Unit) && !target.hasType(Card.CardType.Asset)) return;
        target.addCounters("lien", amount);
    }

    /** Lockdown N: disable an Asset's abilities and Transform for N controller turns. */
    public void lockdown(UUID cardId, int turns) {
        if (ended || cardId == null || turns <= 0) return;
        Card target = getCard(cardId);
        if (target == null || target.zone != Play || !target.hasType(Card.CardType.Asset)) return;
        target.addCounters("lockdown", turns);
    }

    /**
     * Reveal the top count cards of player's deck as impulse cards playable until end of turn.
     * Unplayed impulse cards are purged at the end of the turn before hand-size discard.
     */
    public Arraylist<Card> impulseRevealTop(UUID playerId, int count) {
        Arraylist<Card> revealed = new Arraylist<>();
        if (ended || playerId == null || count <= 0) return revealed;
        com.visitor.game.Player player = getPlayer(playerId);
        if (player == null) return revealed;
        int n = Math.min(count, player.deck.size());
        for (int i = 0; i < n; i++) {
            Card card = player.deck.remove(0);
            card.zone = Hand;
            card.markImpulseUntilEndOfTurn();
            player.hand.add(card);
            revealCardToAllPlayers(card);
            revealed.add(card);
        }
        return revealed;
    }

    public void purgeFromDeck(UUID playerId, int i) {
        if (ended || i <= 0 || getPlayer(playerId) == null) return;
        getPlayer(playerId).purgeFromDeck(i);
    }


    public Card extractAtRandom(UUID playerId, Arraylist<Card> list) {
        if (ended || list == null || list.isEmpty() || getPlayer(playerId) == null) return null;
        return getPlayer(playerId).extractAtRandom(list);
    }

    public void returnToHand(UUID cardId) {
        if (ended) return;
        Card c = getCard(cardId);
        if (c != null && c.zone == Play)
            c.returnToHand();
    }

    public void gainControlFromZone(UUID newController, Zone oldZone, Zone newZone, UUID targetId) {
        if (ended || getPlayer(newController) == null) return;
        runIfInZone(newController, oldZone, targetId,
                () -> possessTo(newController, targetId, newZone));
    }

    public void possessTo(UUID newController, UUID cardID, Zone zone) {
        if (ended || getPlayer(newController) == null
                || (zone != Hand && zone != Deck && zone != Play && zone != Discard_Pile && zone != Stack)) return;
        Card source = getCard(cardID);
        if (source == null || source == currentlyResolving && !stack.contains(source)
                && !getAllZones(source.controller).contains(source)) return;
        boolean enteringPlay = source.zone != Play && zone == Play;
        boolean leftPlay = source.zone == Play && zone != Play;
        boolean changedControllerInPlay = source.zone == Play && zone == Play
                && !newController.equals(source.controller);
        if (leftPlay) source.leavePlay();
        Card c = extractCard(cardID);
        if (c == null) return;
        c.controller = newController;
        putTo(newController, c, zone);
        if (changedControllerInPlay) {
            clearCombatParticipationOnControlChange(c);
            if (liveEventCoordinator.isCardRegistered(c))
                registerObserverCard(newController, c);
            ((Game) this).rebindLiveReplacementController(c.getId(), c.getBattlefieldGeneration(), newController);
            if (isMatchThread())
                ((Game) this).rebindTypedDrawTriggerController(c.getId(), c.getBattlefieldGeneration(), newController);
        }
        if (enteringPlay) c.enterPlay();
        if (leftPlay || changedControllerInPlay || enteringPlay) checkLethalUnits();
    }

    public void fight(UUID cardId, UUID targetId) {
        if (ended || cardId == null || targetId == null || cardId.equals(targetId)) return;
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed damage capture");
        Card first = getCard(cardId);
        Card second = getCard(targetId);
        if (first == null || second == null || first.zone != Play || second.zone != Play
                || !first.hasType(Card.CardType.Unit) || !second.hasType(Card.CardType.Unit)) return;

        // A fight is simultaneous noncombat damage: snapshot both attacks and
        // Deadly before any hit can change the battlefield or continuous effects.
        int firstAttack = first.getAttack();
        int secondAttack = second.getAttack();
        boolean firstDeadly = first.hasCombatAbility(Deadly);
        boolean secondDeadly = second.hasCombatAbility(Deadly);
        int firstHealth = first.getHealth();
        int secondHealth = second.getHealth();
        dealDamage(cardId, targetId, new Damage(firstAttack, false, false));
        dealDamage(targetId, cardId, new Damage(secondAttack, false, false));
        java.util.List<UUID> lethal = new java.util.ArrayList<>();
        if (second.zone == Play && (second.getHealth() <= 0
                || (firstDeadly && firstAttack > 0 && second.getHealth() < secondHealth)))
            lethal.add(targetId);
        if (first.zone == Play && (first.getHealth() <= 0
                || (secondDeadly && secondAttack > 0 && first.getHealth() < firstHealth)))
            lethal.add(cardId);
        destroySimultaneousLethal(lethal);
        flushFacts();
    }

    /** Apply both noncombat hits using pre-hit attack, then process lethal damage. */
    public void exchangeSpellDamage(UUID firstId, UUID secondId) {
        // An exchange requires two distinct battlefield Units. A repeated UUID
        // would otherwise damage one card twice and misrepresent mutual damage.
        if (ended || firstId == null || secondId == null || firstId.equals(secondId)) return;
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed damage capture");
        Card first = getCard(firstId);
        Card second = getCard(secondId);
        if (first == null || second == null || first.zone != Play || second.zone != Play
                || !first.hasType(Card.CardType.Unit) || !second.hasType(Card.CardType.Unit)) return;
        int firstAttack = first.getAttack();
        int secondAttack = second.getAttack();
        dealDamage(firstId, secondId, new Damage(firstAttack, false, false));
        dealDamage(secondId, firstId, new Damage(secondAttack, false, false));
        java.util.List<UUID> lethal = new java.util.ArrayList<>();
        if (second.zone == Play && second.getHealth() <= 0) lethal.add(secondId);
        if (first.zone == Play && first.getHealth() <= 0) lethal.add(firstId);
        destroySimultaneousLethal(lethal);
        flushFacts();
    }

    public Card discardAtRandom(UUID controller) {
        if (ended || getPlayer(controller) == null || getPlayer(controller).hand.isEmpty()) return null;
        if(!isMatchThread() && typedStackStateRequiresOwner())
            throw new IllegalStateException("Match owner required for typed random discard");
        if(isMatchThread()) {
            com.visitor.game.Player player=getPlayer(controller);
            Card selected=player.hand.get(nextInt(player.hand.size()));
            ((Game)this).transferInactiveCardsAtomically(controller,
                    java.util.Collections.singletonList(selected.getId()),Hand,Discard_Pile);
            return selected;
        }
        Card c = getPlayer(controller).extractAtRandom(getPlayer(controller).hand);
        if (c.damagable != null) c.damagable.restoreHealthToMax();
        c.zone = Discard_Pile;
        getPlayer(controller).discardPile.add(c);
        return c;
    }

    public void drain(UUID sourceId, UUID targetId, int amount) {
        // Validate both participants before mutating health. A resolved target may
        // have left Play or a player may have become unavailable meanwhile.
        if (ended || amount <= 0 || sourceId == null || targetId == null
                || getPlayer(sourceId) == null) return;
        Card target = getCard(targetId);
        if (target == null || target.zone != Play || target.damagable == null) return;
        int drained = target.drain(amount);
        if (drained > 0 && !ended) getPlayer(sourceId).addHealth(drained);
    }
}
