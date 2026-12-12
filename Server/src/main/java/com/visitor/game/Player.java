package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.properties.Damagable;
import com.visitor.card.properties.Targetable;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.card.containers.Damage;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.Knowledge;
import com.visitor.protocol.Types.KnowledgeGroup;

import java.util.UUID;
import java.util.function.Predicate;

import static java.util.UUID.randomUUID;

/**
 * Match participant and owner of its ordered card zones, resources, health,
 * and clock. The player snapshot deliberately omits an opponent's hand while
 * preserving its public size and all battlefield/discard information.
 */
public class Player implements Targetable {

    public final Game game;

    public String username;
    private final UUID id;
    private final String[] originalDecklist;
    private int energy;
    private int turnlyEnergy;
    private int maxEnergy;
    private int numOfStudiesLeft;
    private int studiesThisTurn;
    private int freePlayCredits;
    private boolean lastStandArmed;
    public Deck deck;
    public Arraylist<Card> hand;
    public Arraylist<Card> discardPile;
    public Arraylist<Card> playArea;
    public CounterMap<Knowledge> knowledgePool;
    public Damagable damagable;
    public Clock clock;
    private final java.util.Map<String, com.visitor.card.CardVariantRegistry.CardVariantSpec> cardVariantPreferences = new java.util.LinkedHashMap<>();

    public void applyCardVariantPreferences(
            java.util.Map<String, com.visitor.card.CardVariantRegistry.CardVariantSpec> preferences) {
        if (preferences == null || preferences.isEmpty()) {
            return;
        }
        for (java.util.Map.Entry<String, com.visitor.card.CardVariantRegistry.CardVariantSpec> entry : preferences.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            String canonical = com.visitor.card.CardVariantRegistry.resolveCanonicalId(entry.getKey());
            com.visitor.card.CardVariantRegistry.CardVariantSpec normalized =
                    com.visitor.card.CardVariantRegistry.normalizeForCard(canonical, entry.getValue());
            if (!normalized.isStandard()) {
                cardVariantPreferences.put(canonical, normalized);
            }
        }
        if (deck != null) {
            for (Card c : deck) {
                com.visitor.card.CardVariantRegistry.CardVariantSpec pref = resolveVariantForCard(c.getCanonicalCardId());
                if (!pref.isStandard()) {
                    String art = c.getArtVariantId().isEmpty() ? pref.artVariantId : c.getArtVariantId();
                    Types.FoilStyle foil = c.getFoilStyle() == Types.FoilStyle.STANDARD ? pref.foilStyle : c.getFoilStyle();
                    boolean textless = c.isTextless() || pref.textless;
                    boolean parallax = c.isParallaxEnabled() || pref.parallaxEnabled;
                    c.setCosmeticVariant(art, foil, textless, parallax);
                }
            }
        }
    }

    public com.visitor.card.CardVariantRegistry.CardVariantSpec resolveVariantForCard(String canonicalCardId) {
        if (canonicalCardId == null || canonicalCardId.isBlank()) {
            return com.visitor.card.CardVariantRegistry.CardVariantSpec.STANDARD;
        }
        com.visitor.card.CardVariantRegistry.CardVariantSpec direct = cardVariantPreferences.get(canonicalCardId);
        if (direct != null) {
            return direct;
        }
        String resolved = com.visitor.card.CardVariantRegistry.resolveCanonicalId(canonicalCardId);
        return cardVariantPreferences.getOrDefault(resolved, com.visitor.card.CardVariantRegistry.CardVariantSpec.STANDARD);
    }


    public Player(Game game, String username, String[] decklist) {
        this(game, null, username, decklist);
    }

    /** Create a match participant with an optional fixed seat UUID (reused across Bo3 games). */
    public Player(Game game, UUID fixedId, String username, String[] decklist) {
        this.game = game;
        this.username = username;
        this.originalDecklist = decklist == null ? new String[0] : java.util.Arrays.copyOf(decklist, decklist.length);
        id = fixedId != null ? fixedId : (game != null ? game.nextUuid() : randomUUID());
        this.deck = new Deck(game, id, decklist);
        energy = 0;
        turnlyEnergy = 0;
        maxEnergy = 0;
        numOfStudiesLeft = 1;
        studiesThisTurn = 0;
        hand = new Arraylist<>();
        discardPile = new Arraylist<>();
        playArea = new Arraylist<>();
        knowledgePool = new CounterMap<>();
        damagable = new Damagable(game, null, 30);
        damagable.setPlayerId(id);
        clock = new Clock(20 * 60, () -> game.gameEnd(id, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_TIMEOUT), tick -> game.executeControl(() -> {
            if (!game.isEnded()) tick.run();
        }));
        clock.start();
    }

    /** Create a tutorial participant with a stable UUID and deterministic ordered deck. */
    public Player(Game game, UUID fixedId, String username, java.util.List<String> orderedDeck) {
        this.game = game;
        this.username = username;
        this.originalDecklist = orderedDeck == null ? new String[0]
                : orderedDeck.stream().map(c -> "1;" + c).toArray(String[]::new);
        this.id = fixedId != null ? fixedId : (game != null ? game.nextUuid() : randomUUID());
        this.deck = Deck.createOrdered(game, this.id, orderedDeck);
        energy = 0;
        turnlyEnergy = 0;
        maxEnergy = 0;
        numOfStudiesLeft = 1;
        studiesThisTurn = 0;
        hand = new Arraylist<>();
        discardPile = new Arraylist<>();
        playArea = new Arraylist<>();
        knowledgePool = new CounterMap<>();
        damagable = new Damagable(game, null, 30);
        damagable.setPlayerId(this.id);
        clock = new Clock(20 * 60, () -> game.gameEnd(this.id, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_TIMEOUT), tick -> game.executeControl(() -> {
            if (!game.isEnded()) tick.run();
        }));
        clock.start();
    }

    /** Configure starting resources and health for a deterministic tutorial checkpoint. */
    public void setTutorialState(int health, int currentEnergy, int maxEnergyValue,
                                 CounterMap<Knowledge> knowledge, int studiesLeft) {
        damagable.setHealth(health);
        this.energy = Math.max(0, currentEnergy);
        this.turnlyEnergy = 0;
        this.maxEnergy = Math.max(0, maxEnergyValue);
        this.knowledgePool = new CounterMap<>();
        if (knowledge != null) {
            this.knowledgePool.merge(knowledge);
        }
        this.numOfStudiesLeft = Math.max(0, studiesLeft);
        this.studiesThisTurn = 0;
    }

    public Arraylist<UUID> draw(int count) {
        game.requireOwnerForTypedMutation();
        if(game.isMatchThread()) {
            Arraylist<UUID> ids=new Arraylist<>();
            for(Card card:deck.getFromTop(Math.max(0,count)))ids.add(card.getId());
            game.transferDeckCardsAtomically(id,ids);
            return ids;
        }
        // Validate all selected deck entries before moving any authoritative card.
        Arraylist<Card> selected = deck.getFromTop(Math.max(0,count));
        java.util.Set<UUID> identities = new java.util.HashSet<>();
        for (Card card : selected) {
            if (card == null || card.zone != Base.Zone.Deck || !id.equals(card.controller)
                    || !identities.add(card.getId()) || hand.contains(card))
                throw new IllegalStateException("Invalid deck draw pre-state");
        }
        int handSize = hand.size(), removed = 0;
        try {
            for (Card card : selected) {
                if (deck.isEmpty() || deck.get(0) != card)
                    throw new IllegalStateException("Deck changed during draw");
                deck.remove(0);
                removed++;
            }
            hand.addAll(selected);
            for (Card card : selected) card.zone = Base.Zone.Hand;
        } catch (RuntimeException | Error failure) {
            while (hand.size() > handSize) hand.remove(hand.size()-1);
            for (int i=removed-1;i>=0;i--) deck.add(0,selected.get(i));
            for (Card card : selected) card.zone = Base.Zone.Deck;
            throw failure;
        }
        Arraylist<UUID> drawnIds = new Arraylist<>();
        for (Card card : selected) drawnIds.add(card.getId());
        return drawnIds;
    }

    public void receiveDamage(Damage damage, Card source) {
        damagable.receiveDamage(new Damage(damage.amount, false, damage.combat), source);
        if (damagable.getHealth() <= 0) {
            game.gameEnd(id, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_HEALTH);
        }
    }

    public void payHealth(int amount) {
        damagable.loseHealth(amount);
        if (damagable.getHealth() <= 0 && !game.isEnded()) {
            game.gameEnd(id, false, com.visitor.protocol.ServerGameMessages.GameEndReason.GAME_END_HEALTH);
        }
    }

    public Card discard(UUID cardId) {
        Card c = extractCardFromList(cardId, hand);
        c.clearImpulseFlag();
        c.clearCostTax();
        c.zone = Base.Zone.Discard_Pile;
        discardPile.add(c);
        if (game != null) {
            game.onCardExitedHand(id, c, false);
        }
        return c;
    }

    public Arraylist<Card> discardAll(Arraylist<UUID> cardIds) {
        Arraylist<Card> discarded = new Arraylist<>();
        cardIds.stream().map((cardID) -> extractCardFromList(cardID, hand))
                .forEachOrdered((card) -> {
                    card.clearImpulseFlag();
                    card.clearCostTax();
                    discarded.add(card);
                    card.zone = Base.Zone.Discard_Pile;
                    discardPile.add(card);
                    if (game != null) {
                        game.onCardExitedHand(id, card, false);
                    }
                });
        return discarded;
    }

    public void redraw() {
        game.requireOwnerForTypedMutation();
        if(game.isMatchThread()) {
            game.redrawOpeningHand(id);
            return;
        }
        int size = hand.size();
        if (size > 0) {
            deck.putToBottom(hand.toArray(new Card[0]));
            hand.clear();
            deck.shuffle();
            draw(size - 1);
        }
    }

    public void newTurn() {
        // Refill current essence, restore one normal study, and ready battlefield cards.
        energy = maxEnergy;
        numOfStudiesLeft = 1;
        studiesThisTurn = 0;
        freePlayCredits = 0;
        damagable.replenishPermanentShield();
        playArea.forEach(Card::newTurn);
    }

    public void addKnowledge(CounterMap<Knowledge> knowledge) {
        addKnowledge(knowledge, false);
    }

    public void addKnowledge(CounterMap<Knowledge> knowledge, boolean fromStudy) {
        addKnowledge(knowledge, fromStudy, null);
    }

    public void addKnowledge(CounterMap<Knowledge> knowledge, boolean fromStudy, UUID sourceId) {
        // Emit an event only for an actual increase, so knowledge triggers can
        // distinguish studies and identify the effect that granted the resource.
        IllegalGameActionException.require(knowledge != null, "Missing knowledge grant");
        knowledge.forEach((color, count) -> IllegalGameActionException.require(
                color != null && count != null && count >= 0
                && (count == 0 || (color != Knowledge.NONE && color != Knowledge.UNRECOGNIZED))
                && (long) knowledgePool.getOrDefault(color, 0) + count <= Integer.MAX_VALUE,
                "Invalid knowledge grant"));
        knowledge.forEach((color, count) -> {
            if (count > 0) knowledgePool.add(color, count);
        });
        if (knowledge.values().stream().anyMatch(count -> count > 0))
            game.publishFact(new com.visitor.game.events.TypedFacts.KnowledgeGained(
                    com.visitor.game.events.EventId.fresh(),
                    new com.visitor.game.events.EventCause(
                            fromStudy ? com.visitor.game.events.EventCause.Kind.COST : com.visitor.game.events.EventCause.Kind.ACTION,
                            sourceId, null),
                    game.liveEventCoordinator().nextFactSequence(),
                    id, knowledge, fromStudy, sourceId));
    }

    public boolean hasFreePlayCredit() { return freePlayCredits > 0; }

    public int getFreePlayCredits() { return freePlayCredits; }

    public int getStudiesLeft() { return numOfStudiesLeft; }

    public int getRegularEnergy() { return energy; }

    public int getTurnlyEnergy() { return turnlyEnergy; }

    public void registerStudy() { studiesThisTurn++; }

    public int getStudiesThisTurn() { return studiesThisTurn; }

    public void addFreePlayCredit() {
        IllegalGameActionException.require(freePlayCredits < Integer.MAX_VALUE, "Invalid free play credit adjustment");
        freePlayCredits++;
    }

    public void useFreePlayCredit() {
        IllegalGameActionException.require(hasFreePlayCredit(), "No free play credit");
        freePlayCredits--;
    }

    public void armLastStand() { lastStandArmed = true; }

    public boolean consumeLastStand() {
        boolean armed = lastStandArmed;
        lastStandArmed = false;
        return armed;
    }

    public boolean hasKnowledge(CounterMap<Knowledge> cardKnowledge) {
        if (cardKnowledge == null) return false;
        boolean result = true;
        for (Knowledge k : cardKnowledge.keySet()) {
            Integer required = cardKnowledge.get(k);
            result = result && required != null && required <= knowledgePool.getOrDefault(k, 0);
        }
        return result;
    }

    public Card extractCardFromList(UUID cardID, Arraylist<Card> list) {
        if (cardID == null) {
            java.util.logging.Logger.getLogger(Player.class.getName())
                    .warning(() -> "Null cardID requested player=" + username + " playerId=" + id
                            + " matchId=" + (game != null ? game.getId() : null));
        }
        for (Card card : list) {
            if (card == null) {
                java.util.logging.Logger.getLogger(Player.class.getName())
                        .warning(() -> "Null card encountered in zone list player=" + username + " playerId=" + id
                                + " matchId=" + (game != null ? game.getId() : null));
            } else if (card.getId().equals(cardID)) {
                list.remove(card);
                return card;
            }
        }
        return null;
    }

    public Card extractCard(UUID cardID) {
        Card c;
        Arraylist<Arraylist<Card>> lists = new Arraylist<>();
        lists.add(hand);
        lists.add(playArea);
        lists.add(discardPile);
        lists.add(deck);
        for (Arraylist<Card> list : lists) {
            c = extractCardFromList(cardID, list);
            if (c != null) {
                c.zone = Base.Zone.None;
                return c;
            }
        }
        return null;
    }

    public Card getCardFromList(UUID cardID, Arraylist<Card> list) {
        for (Card card : list) {
            if (card.getId().equals(cardID)) {
                return card;
            }
        }
        return null;
    }

    public Card getCard(UUID cardID) {
        Card c;
        Arraylist<Arraylist<Card>> lists = new Arraylist<>();
        lists.add(hand);
        lists.add(playArea);
        lists.add(discardPile);
        lists.add(deck);
        for (Arraylist<Card> list : lists) {
            c = getCardFromList(cardID, list);
            if (c != null) {
                return c;
            }
        }
        return null;
    }

    public void replaceCardWith(Card oldCard, Card newCard) {
        Arraylist<Arraylist<Card>> lists = new Arraylist<>();
        lists.add(hand);
        lists.add(playArea);
        lists.add(discardPile);
        lists.add(deck);
        for (Arraylist<Card> list : lists) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).equals(oldCard)) {
                    list.remove(i);
                    list.add(i, newCard);
                }
            }
        }
    }

    public Types.Player.Builder toPlayerMessage(boolean player) {
        return toPlayerMessage(player, java.util.Collections.emptySet());
    }

    public Types.Player.Builder toPlayerMessage(boolean player, java.util.Set<UUID> revealedHandCardIds) {
        // player means this is the viewer's own snapshot; for opponents, include only
        // explicitly revealed hand cards with actionable flags and target lists redacted.
        Types.Player.Builder builder = Types.Player.newBuilder()
                .setId(id.toString())
                .setUsername(username)
                .setDeckSize(deck.size())
                .setEnergy(energy + turnlyEnergy)
                .setMaxEnergy(maxEnergy)
                .setShield(damagable.getShield())
                .setHandSize(hand.size())
                .setHealth(damagable.getHealth())
                .setTime(clock.getTimeLeft())
                .setFreePlayCredits(freePlayCredits)
                .setStudiesLeft(numOfStudiesLeft)
                .setDebt(game != null ? game.getDebtDue(id) : 0)
                .addAllPlay(playArea.transform(c -> c.toCardMessage().build()))
                .addAllDiscardPile(discardPile.transform(c -> c.toCardMessage().build()));

        if (player) {
            deck.getDeckColors().forEach((k, i) -> builder.addDeckColors(KnowledgeGroup.newBuilder()
                    .setKnowledge(k)
                    .setCount(i).build()));
            builder.addAllHand(hand.transform(c -> c.toCardMessage().build()));
        } else if (revealedHandCardIds != null && !revealedHandCardIds.isEmpty()) {
            for (Card c : hand) {
                if (revealedHandCardIds.contains(c.getId())) {
                    Types.CardP.Builder revealed = c.toCardMessage();
                    if (revealed.hasPlayable()) {
                        revealed.getPlayableBuilder().setCanPlay(false).clearPlayTargets();
                    }
                    if (revealed.hasStudiable()) {
                        revealed.getStudiableBuilder().setCanStudy(false);
                    }
                    if (revealed.hasActivatable()) {
                        revealed.getActivatableBuilder().setCanActivate(false).clearActivateTargets();
                    }
                    builder.addHand(revealed.build());
                }
            }
        }

        knowledgePool.forEach((k, i) -> builder.addKnowledgePool(KnowledgeGroup.newBuilder()
                .setKnowledge(k)
                .setCount(i).build()));
        return builder;
    }


    public void addHealth(int health) {
        damagable.addAttackAndHealth(0, health, false);
    }

    public void endTurn() {
        // Cleanup visits every zone so temporary card effects do not survive
        // simply because a card moved before the turn ended.

        deck.forEach(Card::endTurn);
        hand.forEach(Card::endTurn);
        discardPile.forEach(Card::endTurn);
        playArea.forEach(Card::endTurn);
        damagable.endTurn();
        turnlyEnergy = 0;
        freePlayCredits = 0;
    }

    public void putToBottomOfDeck(Card card) {
        deck.putToBottom(card);
    }

    public void putToTopOfDeck(Card card) {
        deck.putToTop(card);
    }

    public void shuffleIntoDeck(Card[] cards) {
        deck.shuffleInto(cards);
    }

    public Arraylist<Card> extractFromTopOfDeck(int count) {
        return deck.extractFromTop(count);
    }

    public int getHandSize() {
        return hand.size();
    }

    public void shuffleDeck() {
        deck.shuffle();
    }

    public Card extractTopmostMatchingFromDeck(Predicate<Card> cardPredicate) {
        return deck.extractTopmost(cardPredicate);
    }

    public int getKnowledgeCount(Knowledge knowledge) {
        return knowledgePool.getOrDefault(knowledge, 0);
    }

    public boolean hasHealth(int i) {
        return damagable.getHealth() >= i;
    }

    public void purgeFromDeck(int i) {
        extractFromTopOfDeck(i);
    }

    public String[] getOriginalDecklist() {
        return java.util.Arrays.copyOf(originalDecklist, originalDecklist.length);
    }

    public Card extractAtRandom(Arraylist<Card> list) {
        if (list == null || list.isEmpty()) return null;
        int index = game != null ? game.nextInt(list.size()) : (int) (Math.random() * list.size());
        Card c = list.remove(index);
        if (c != null) c.zone = Base.Zone.None;
        return c;
    }

    public Arraylist<Card> getFromTopOfDeck(int i) {
        return deck.getFromTop(i);
    }

    public void purge(UUID cardId) {
        if (game != null && game.isEnded()) return;
        Card c = extractCard(cardId);
        if (c != null) c.zone = Base.Zone.None;
    }

    public void addEnergy(int i, boolean turnly) {
        long bucket = (long) (turnly ? turnlyEnergy : energy) + i;
        long total = (long) energy + turnlyEnergy + i;
        IllegalGameActionException.require(bucket >= 0 && total <= Integer.MAX_VALUE, "Invalid essence adjustment");
        if (turnly)
            turnlyEnergy += i;
        else
            energy += i;
    }

    public void removeEnergy(int i) {
        IllegalGameActionException.require(i >= 0 && i <= getEnergy(), "Invalid essence payment");
        if (turnlyEnergy >= i) {
            turnlyEnergy -= i;
        } else {
            i -= turnlyEnergy;
            turnlyEnergy = 0;
            energy -= i;
        }
    }

    public int getEnergy() {
        return energy + turnlyEnergy;
    }

    public int getMaxEnergy() {
        return maxEnergy;
    }

    public void removeMaxEnergy(int count) {
        IllegalGameActionException.require(count >= 0 && count <= maxEnergy, "Invalid maximum essence deduction");
        maxEnergy -= count;
    }

    public void addStudyCount(int count) {
        IllegalGameActionException.require((long) numOfStudiesLeft + count >= 0 && (long) numOfStudiesLeft + count <= Integer.MAX_VALUE, "Invalid study allowance");
        numOfStudiesLeft += count;
    }

    public boolean hasStudy(int i) {
        return i >= 0 && numOfStudiesLeft >= i;
    }

    public void addMaxEnergy(int i) {
        long next = (long) maxEnergy + i;
        IllegalGameActionException.require(next >= 0 && next <= Integer.MAX_VALUE, "Invalid maximum essence adjustment");
        maxEnergy += i;
    }

    public void removeStudy(int i) {
        IllegalGameActionException.require(i >= 0 && i <= numOfStudiesLeft, "Invalid study payment");
        numOfStudiesLeft -= i;
    }

    @Override
    public UUID getId() {
        return id;
    }
    
    public Base.Zone getZone() {
        return Base.Zone.Players;
    }

    @Override
    public boolean isDamagable() {
        return true;
    }
}
