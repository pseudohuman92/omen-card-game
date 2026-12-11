package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.game.Player;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import static com.visitor.game.parts.Base.Zone.Both_Play;
import static com.visitor.protocol.Types.Phase.*;
import static com.visitor.protocol.Types.SelectFromType.NOTYPE;

/**
 * Consolidated zone queries, card extraction/insertion, legality checkers, and
 * zone iteration helpers (merged from Getters, Extractors, Putters, Checkers,
 * and HigherOrder to eliminate 4 intermediate inheritance layers).
 */
public class ZoneAndLegality extends Base {
    // ── Consolidated from Getters ──
    /**
     * Card Accessor Methods
     * Getting Card objects from various places
     */
    Arraylist<? extends Targetable> getZone(UUID playerId, Game.Zone zone) {
        Arraylist<Targetable> a = new Arraylist<>();
        switch (zone) {
            case Deck:
                return getPlayer(playerId).deck;
            case Hand:
                return getPlayer(playerId).hand;
            case Play:
                return getPlayer(playerId).playArea;
            case Play_With_Player:
                a.add(getPlayer(playerId));
                a.addAll(getPlayer(playerId).playArea);
                return a;
            case Discard_Pile:
                return getPlayer(playerId).discardPile;
            case Both_Discard_Pile:
                players.values().forEach(player -> a.addAll(player.discardPile));
                return a;
            case Opponent_Discard_Pile: {
                UUID oppId = getOpponentId(playerId);
                if (oppId != null && getPlayer(oppId) != null) {
                    a.addAll(getPlayer(oppId).discardPile);
                }
                return a;
            }
            case Stack:
                return stack;
            case Both_Play:
                players.values().forEach(player -> a.addAll(player.playArea));
                return a;
            case Both_Play_With_Players:
                players.values().forEach(player -> a.addAll(player.playArea));
                a.addAll(players.values());
                return a;
            case Players:
                a.addAll(players.values());
                return a;
            default:
                return a;
        }
    }

    // Return a new list of card references; callers cannot reorder a live zone.
    Arraylist<Card> getBothZones(Game.Zone zone) {
        Arraylist<Card> total = new Arraylist<>();
        switch (zone) {
            case Deck:
                players.values().forEach(player -> total.addAll(player.deck));
                break;
            case Hand:
                players.values().forEach(player -> total.addAll(player.hand));
                break;
            case Play:
            case Both_Play:
                players.values().forEach(player -> total.addAll(player.playArea));
                break;
            case Discard_Pile:
            case Both_Discard_Pile:
            case Opponent_Discard_Pile:
                players.values().forEach(player -> total.addAll(player.discardPile));
                break;
            case Stack:
                total.addAll(stack);
                break;
        }
        return total;
    }

    Types.SelectFromType getZoneLabel(Game.Zone zone) {
        switch (zone) {
            case Hand:
                return Types.SelectFromType.HAND;
            case Play:
            case Both_Play:
            case Players:
            case Both_Play_With_Players:
            case Play_With_Player:
                return Types.SelectFromType.PLAY;
            case Discard_Pile:
            case Both_Discard_Pile:
            case Opponent_Discard_Pile:
                return Types.SelectFromType.DISCARD_PILE;
            case Stack:
                return Types.SelectFromType.STACK;
            case Deck:
                return Types.SelectFromType.LIST;
            default:
                return NOTYPE;
        }
    }

    Player getPlayer(UUID playerId) {
        return players.get(playerId);
    }

    public UUID getPlayerId(String username) {
        for (Player p : players.values()) {
            if (p.username.equals(username)) return p.getId();
        }
        return null;
    }

    public UUID getOpponentId(UUID playerId) {
        for (UUID id : players.keySet()) {
            if (!id.equals(playerId)) {
                return id;
            }
        }
        return null;
    }

    public Card getCard(UUID targetID) {
        for (Player player : players.values()) {
            Card c = player.getCard(targetID);
            if (c != null) {
                return c;
            }
        }
        for (Card c : stack) {
            if (c.getId().equals(targetID)) {
                return c;
            }
        }
        if (currentlyResolving != null && currentlyResolving.getId().equals(targetID))
            return currentlyResolving;
        return null;
    }

    private Card getCardFromZone(UUID playerId, Game.Zone zone, UUID cardId) {
        Arraylist<Card> card = new Arraylist<>();
        getZone(playerId, zone).forEach(c -> {
            if (c.getId().equals(cardId))
                card.add((Card)c);
        });
        assert (card.size() < 2);
        return card.getOrDefault(0, null);
    }

    public Arraylist<Targetable> getAllFrom(UUID playerId, Zone zone, Predicate<Targetable> pred) {
        Arraylist<Targetable> cards = new Arraylist<>();
        getZone(playerId, zone).forEach(c -> {
            if (pred.test(c)) {
                cards.add(c);
            }
        });
        return cards;
    }

    public Arraylist<Targetable> getAllFrom(Game.Zone zone, Predicate<Targetable> pred) {
        // Shared zones already contain both players' objects; do not enumerate them twice.
        switch (zone) {
            case Stack:
            case Both_Play:
            case Both_Play_With_Players:
            case Players:
                return getAllFrom(turnPlayer, zone, pred);
            default:
                return getAllFrom(turnPlayer, zone, pred).putAllIn(getAllFrom(getOpponentId(turnPlayer), zone, pred));
        }
    }

    Arraylist<Card> getAllZones(UUID playerId) {
            Arraylist<Card> cards = new Arraylist<>();
            return cards.putAllIn(
                getPlayer(playerId).deck).putAllIn(
                getPlayer(playerId).hand).putAllIn(
                getPlayer(playerId).playArea).putAllIn(
                getPlayer(playerId).discardPile);
    }

    public Arraylist<Card> getAllCards(Predicate<Targetable> pred) {
        Arraylist<Card> cards = new Arraylist<>();
        getAllZones(turnPlayer).forEach(c -> {
            if (pred.test(c)) {
                cards.add(c);
            }
        });
        getAllZones(getOpponentId(turnPlayer)).forEach(c -> {
            if (pred.test(c)) {
                cards.add(c);
            }
        });
        // After placement, after-resolution callbacks can still see currentlyResolving.
        // The same instance must not be enumerated again or evaluated twice.
        if (currentlyResolving != null
                && getAllZones(turnPlayer).stream().noneMatch(c -> c.getId().equals(currentlyResolving.getId()))
                && getAllZones(getOpponentId(turnPlayer)).stream().noneMatch(c -> c.getId().equals(currentlyResolving.getId()))
                && pred.test(currentlyResolving))
            cards.add(currentlyResolving);
        return cards;
    }

    public Arraylist<UUID> getAllIds(Predicate<Targetable> pred) {
        Arraylist<UUID> a = new Arraylist<>();
        for(Targetable target:getAllCards(pred))a.add(target.getId());
        a.addAll(getAllPlayerIds(pred));
        return a;
    }

    protected Collection<Player> getAllPlayers(Predicate<Targetable> pred) {
        Arraylist<Player> ids = new Arraylist<>();
        players.values().forEach(i -> {
           if (pred.test(i)){
               ids.add(i);
           }
        });
        return ids;
    }

    protected Collection<UUID> getAllPlayerIds(Predicate<Targetable> pred) {
        Arraylist<UUID> ids = new Arraylist<>();
        players.values().forEach(i -> {
            if (pred.test(i)){
                ids.add(i.getId());
            }
        });
        return ids;
    }

    public Collection<UUID> getAllPlayerIds() {
        Arraylist<UUID> ids = new Arraylist<>();
        players.values().forEach(i -> {
                ids.add(i.getId());
        });
        return ids;
    }


    public Arraylist<Card> getAllCardsById(List<UUID> list) {
        return new Arraylist<>(list.stream().map(this::getCard).collect(Collectors.toList()));
    }

    public Targetable getTargetable(UUID targetId){
        Targetable t = getPlayer(targetId);
        if (t == null)
            return getCard(targetId);
        else
            return t;
    }

    public UUID getId() {
        return id;
    }

    public Arraylist<Card> getTopCardsFromDeck(UUID playerId, int i) {
        return getPlayer(playerId).getFromTopOfDeck(i);
    }
    // ── Consolidated from Extractors ──
    /** Stack layer keeps its interleaved card/ability order in sync with extraction. */
    protected void onLegacyStackCardExtracted(Card card) {}

    public Card extractCard(UUID targetID) {
        for (Player player : players.values()) {
            Card existing = player.getCard(targetID);
            Zone fromZone = existing != null ? existing.zone : null;
            Card c = player.extractCard(targetID);
            if (c != null) {
                c.zone = Zone.None;
                recordLastExtractedZone(c.getId(), fromZone);
                if (fromZone == Zone.Hand) {
                    onCardExitedHand(player.getId(), c, false);
                } else if (fromZone != Zone.Deck) {
                    clearCardVisibility(c.getId());
                }
                return c;
            }
        }
        for (Card c : stack) {
            if (c.getId().equals(targetID)) {
                stack.remove(c);
                onLegacyStackCardExtracted(c);
                c.zone = Zone.None;
                recordLastExtractedZone(c.getId(), Zone.Stack);
                clearCardVisibility(c.getId());
                return c;
            }
        }
        return null;
    }

    private Arraylist<Card> extractAll(List<UUID> list) {
        return new Arraylist<>(list.stream().map(this::extractCard).collect(Collectors.toList()));
    }

    private Arraylist<Card> extractAllCopiesFrom(UUID playerId, String cardName, Game.Zone zone) {
        Arraylist<Card> cards = new Arraylist<>(((Arraylist<Card>) getZone(playerId, zone)).parallelStream()
                .filter(c -> c.name.equals(cardName)).collect(Collectors.toList()));
        getZone(playerId, zone).removeAll(cards);
        cards.forEach(c -> c.zone = Zone.None);
        return cards;
    }

    public Arraylist<Card> extractFromTopOfDeck(UUID playerId, int count) {
        return getPlayer(playerId).extractFromTopOfDeck(count);
    }

    public Card extractTopmostMatchingFromDeck(UUID playerId, Predicate<Card> cardPredicate) {
        return getPlayer(playerId).extractTopmostMatchingFromDeck(cardPredicate);
    }

    // ── Consolidated from Putters ──
    /** Recheck units after a continuous health source leaves the battlefield. */
    public void checkLethalUnits() {
        if (ended) return;
        for (Card unit : new Arraylist<>(getBothZones(Zone.Play))) {
            if (ended) return;
            if (unit.zone == Zone.Play && unit.hasType(Card.CardType.Unit) && unit.getHealth() <= 0)
                ((Game) this).destroy(unit.getId());
        }
    }

    private boolean isUnplacedResolvingCard(Card card) {
        return card == currentlyResolving && !stack.contains(card)
                && (card.controller == null || getPlayer(card.controller) == null
                || !getAllZones(card.controller).contains(card));
    }

    public void putToBottomOfDeck(UUID cardId) {
        if (ended) return;
        ((Game)this).requireOwnerForTypedMutation();
        Card card = getCard(cardId);
        if (card == null || getPlayer(card.controller) == null || isUnplacedResolvingCard(card)) return;
        if(card.zone==Zone.Deck && isMatchThread()) {
            ((Game)this).reorderDeckCardAtomically(card.controller,cardId,false);
            return;
        }
        if((card.zone==Zone.Hand || card.zone==Zone.Discard_Pile) && isMatchThread()) {
            ((Game)this).transferInactiveCardToDeckAtomically(
                    card.controller,cardId,card.zone,false);
            return;
        }
        boolean leftPlay = card.zone == Zone.Play;
        Zone fromZone = card.zone;
        UUID ownerId = card.controller;
        if (leftPlay) card.leavePlay();
        Card extracted = extractCard(cardId);
        if (extracted == null) return;
        consumeLastExtractedZone(extracted.getId());
        getPlayer(extracted.controller).putToBottomOfDeck(extracted);
        if (fromZone == Zone.Hand) clearHandVisibilityForHiddenExit(ownerId);
        else if (fromZone != Zone.Deck) clearCardVisibility(extracted.getId());
        if (leftPlay) checkLethalUnits();
    }

    public void putToTopOfDeck(UUID cardId) {
        if (ended) return;
        ((Game)this).requireOwnerForTypedMutation();
        Card card = getCard(cardId);
        if (card == null || getPlayer(card.controller) == null || isUnplacedResolvingCard(card)) return;
        if(card.zone==Zone.Deck && isMatchThread()) {
            ((Game)this).reorderDeckCardAtomically(card.controller,cardId,true);
            return;
        }
        if((card.zone==Zone.Hand || card.zone==Zone.Discard_Pile) && isMatchThread()) {
            ((Game)this).transferInactiveCardToDeckAtomically(
                    card.controller,cardId,card.zone,true);
            return;
        }
        boolean leftPlay = card.zone == Zone.Play;
        Zone fromZone = card.zone;
        UUID ownerId = card.controller;
        if (leftPlay) card.leavePlay();
        Card extracted = extractCard(cardId);
        if (extracted == null) return;
        consumeLastExtractedZone(extracted.getId());
        getPlayer(extracted.controller).putToTopOfDeck(extracted);
        if (fromZone == Zone.Hand) clearHandVisibilityForHiddenExit(ownerId);
        else if (fromZone != Zone.Deck) clearCardVisibility(extracted.getId());
        if (leftPlay) checkLethalUnits();
    }

    /** Displace N: tuck a permanent from Play as the Nth card from the top of its controller's deck (1-indexed). */
    public void displace(UUID cardId, int depth) {
        if (ended || cardId == null) return;
        ((Game) this).requireOwnerForTypedMutation();
        Card card = getCard(cardId);
        if (card == null || getPlayer(card.controller) == null || isUnplacedResolvingCard(card)) return;
        boolean leftPlay = card.zone == Zone.Play;
        Zone fromZone = card.zone;
        UUID ownerId = card.controller;
        if (leftPlay) card.leavePlay();
        Card extracted = extractCard(cardId);
        if (extracted == null) return;
        consumeLastExtractedZone(extracted.getId());
        com.visitor.game.Player owner = getPlayer(extracted.controller);
        int boundedIndex = Math.min(Math.max(0, depth - 1), owner.deck.size());
        owner.deck.putToIndex(boundedIndex, extracted);
        if (fromZone == Zone.Hand) clearHandVisibilityForHiddenExit(ownerId);
        else if (fromZone != Zone.Deck) clearCardVisibility(extracted.getId());
        if (leftPlay) checkLethalUnits();
    }

    public void putToBottomOfDeck(UUID playerId, Arraylist<Card> toBottom) {
        if (ended || toBottom == null) return;
        com.visitor.game.Player player = getPlayer(playerId);
        if (player == null) return;
        boolean leftPlay = false;
        for (Card card : new Arraylist<>(toBottom)) {
            if (card == null || isUnplacedResolvingCard(card)) continue;
            Zone fromZone = card.zone;
            UUID ownerId = card.controller;
            if (card.zone == Zone.Play) {
                card.leavePlay();
                leftPlay = true;
            }
            extractCard(card.getId());
            consumeLastExtractedZone(card.getId());
            card.controller = playerId;
            player.putToBottomOfDeck(card);
            if (fromZone == Zone.Hand) clearHandVisibilityForHiddenExit(ownerId);
            else if (fromZone != Zone.Deck) clearCardVisibility(card.getId());
        }
        if (leftPlay) checkLethalUnits();
    }

    private boolean isConcreteStorageZone(UUID playerId, Zone zone) {
        if (zone == Zone.Stack) return true;
        if (zone == Zone.Deck || zone == Zone.Hand || zone == Zone.Play || zone == Zone.Discard_Pile)
            return getPlayer(playerId) != null;
        return false;
    }

    private void updateVisibilityOnPut(UUID playerId, Card c, Zone zone) {
        Zone fromZone = consumeLastExtractedZone(c.getId());
        if ((fromZone == Zone.Play || fromZone == Zone.Discard_Pile || fromZone == Zone.Stack)
                && zone == Zone.Hand) {
            revealCardToAllPlayers(c);
        } else if (fromZone == Zone.Hand && zone == Zone.Deck) {
            clearHandVisibilityForHiddenExit(playerId);
            clearCardVisibility(c.getId());
        } else if (fromZone == Zone.Deck && zone != Zone.Hand) {
            clearCardVisibility(c.getId());
        } else if (zone != Zone.Hand && zone != Zone.Deck) {
            clearCardVisibility(c.getId());
        }
    }

    public void putTo(UUID playerId, Card c, Zone zone) {
        if (ended || c == null || !isConcreteStorageZone(playerId, zone)) return;
        if (zone != Zone.Stack) c.controller = playerId;
        if (zone == Zone.Discard_Pile && c.damagable != null) c.damagable.restoreHealthToMax();
        Arraylist<Card> destination = (Arraylist<Card>) getZone(playerId, zone);
        c.zone = zone;
        if (!destination.contains(c)) destination.add(c);
        updateVisibilityOnPut(playerId, c, zone);
    }

    public void putTo(UUID playerId, Card c, Zone zone, int index) {
        if (ended || c == null || !isConcreteStorageZone(playerId, zone)) return;
        if (zone != Zone.Stack) c.controller = playerId;
        if (zone == Zone.Discard_Pile && c.damagable != null) c.damagable.restoreHealthToMax();
        Arraylist<Card> destination = (Arraylist<Card>) getZone(playerId, zone);
        c.zone = zone;
        if (!destination.contains(c)) {
            int bounded = Math.max(0, Math.min(index, destination.size()));
            destination.add(bounded, c);
        }
        updateVisibilityOnPut(playerId, c, zone);
    }

    public void putTo(UUID playerId, Arraylist<Card> cards, Zone zone) {
        if (ended || cards == null || !isConcreteStorageZone(playerId, zone)) return;
        for (Card c : new Arraylist<>(cards)) {
            putTo(playerId, c, zone);
        }
    }

    public void addKnowledge(UUID playerId, CounterMap<Types.Knowledge> studyKnowledgeType) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addKnowledge(studyKnowledgeType);
    }

    public void addKnowledge(UUID playerId, CounterMap<Types.Knowledge> knowledge, boolean fromStudy) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addKnowledge(knowledge, fromStudy);
    }

    public void addKnowledge(UUID playerId, CounterMap<Types.Knowledge> knowledge, UUID sourceId) {
        if (ended || getPlayer(playerId) == null) return;
        getPlayer(playerId).addKnowledge(knowledge, false, sourceId);
    }
    // ── Consolidated from Checkers ──

    public boolean hasIn(UUID playerId, Zone zone, Predicate<Targetable> validTarget, int count) {
        return getZone(playerId, zone).parallelStream().filter(validTarget).count() >= count;
    }

    public boolean hasInWithPlayers(UUID playerId, Zone zone, Predicate<Targetable> validTarget, int count) {
        Arraylist<Targetable> a = new Arraylist<>();
        a.addAll(getZone(playerId, zone));
        a.addAll(getAllPlayers(validTarget));
        return a.parallelStream().filter(validTarget).count() >= count;
    }

    public boolean isIn(UUID playerId, Zone zone, UUID cardID) {
        return cardID != null && getZone(playerId, zone).stream().anyMatch(target -> cardID.equals(target.getId()));
    }

    public boolean hasEnergy(UUID playerId, int i) {
        return i >= 0 && getPlayer(playerId) != null && getPlayer(playerId).getEnergy() >= i;
    }

    public boolean hasKnowledge(UUID playerId, CounterMap<Types.Knowledge> knowledge) {
        return getPlayer(playerId) != null && knowledge != null && getPlayer(playerId).hasKnowledge(knowledge);
    }

    protected boolean hasPendingTypedStackItems() {
        return false;
    }

    public boolean canPlaySlow(UUID playerId) {
        // Slow actions require an empty stack and the acting player's main phase.
        return !ended && playerId != null && playerId.equals(turnPlayer)
                && playerId.equals(activePlayer)
                && stack.isEmpty()
                && !hasPendingTypedStackItems()
                && (phase == MAIN_BEFORE || phase == MAIN_AFTER);
    }

    public boolean canPlayFast(UUID playerId) {
        // Fast actions still require priority, but also work in combat windows.
        return !ended && playerId != null && playerId.equals(activePlayer)
                && (phase == MAIN_BEFORE ||
                phase == ATTACK_PLAY ||
                phase == BLOCK ||
                phase == BLOCK_PLAY ||
                phase == MAIN_AFTER);
    }


    public boolean canStudy(UUID playerId) {
        return canPlaySlow(playerId)
                && getPlayer(playerId).hasStudy(1);
    }

    public boolean canAttack(UUID playerId) {
        return !ended && playerId != null && playerId.equals(turnPlayer)
                && playerId.equals(activePlayer)
                && (phase == ATTACK);
    }

    public boolean canBlock(UUID playerId) {
        return !ended && playerId != null && turnPlayer != null && !playerId.equals(turnPlayer)
                && playerId.equals(activePlayer)
                && (phase == BLOCK);
    }

    public boolean isPlayerActive(UUID playerId) {
        return playerId != null && playerId.equals(activePlayer);
    }

    public boolean isPlayerInGame(String username) {
        return getPlayerId(username) != null;
    }

    public boolean isTurnPlayer(UUID playerId) {
        return playerId != null && playerId.equals(turnPlayer);
    }

    public boolean isPlayer(UUID targetId) {
        return targetId != null && players.values().stream().anyMatch(p -> p.getId().equals(targetId));
    }

    public boolean controlledByOpponent(UUID targetID) {
        Card c = getCard(targetID);
        return c != null && c.controller != null && c.controller.equals(this.getOpponentId(c.controller));
    }

    public boolean controlsUnownedCard(UUID playerId, Zone zone) {
        return getZone(playerId, zone).parallelStream().anyMatch(c -> controlledByOpponent(c.getId()));
    }

    // ── Consolidated from HigherOrder ──
    private boolean canResolveZone(UUID playerId, Zone zone) {
        if (zone == null) return false;
        switch (zone) {
            case Deck:
            case Hand:
            case Play:
            case Play_With_Player:
            case Discard_Pile:
                return playerId != null && getPlayer(playerId) != null;
            default:
                return true;
        }
    }

    public void forEachInZone(UUID playerId, Zone zone, Predicate<Targetable> filter, Consumer<UUID> cardIdConsumer) {
        if (ended || filter == null || cardIdConsumer == null || !canResolveZone(playerId, zone)) return;
        for (Targetable card : new Arraylist<>(getZone(playerId, zone))) {
            if (ended) return;
            if (card != null && filter.test(card)) {
                cardIdConsumer.accept(card.getId());
            }
        }
    }

    public int countInZone(UUID playerId, Zone zone, Predicate<Targetable> cardConsumer) {
        if (cardConsumer == null || !canResolveZone(playerId, zone)) return 0;
        int matches = 0;
        for (Targetable card : new Arraylist<>(getZone(playerId, zone))) {
            if (card != null && cardConsumer.test(card)) {
                matches++;
            }
        }
        return matches;
    }

    public void runIfInZone(UUID playerId, Zone zone, UUID cardId, Runnable function) {
        if (!ended && function != null && isIn(playerId, zone, cardId)) {
            function.run();
        }
    }

    public void runIfHasKnowledge(UUID playerId, CounterMap<Types.Knowledge> knowledge, Runnable effect) {
        if (!ended && effect != null && getPlayer(playerId) != null && getPlayer(playerId).hasKnowledge(knowledge)) {
            effect.run();
        }
    }

    public void runIfInPlay(UUID cardId, Runnable r) {
        runIfInZone(nextUuid(), Both_Play, cardId, r);
    }

}
