package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.helpers.Arraylist;

import java.util.UUID;

import static com.visitor.protocol.Types.Phase.REDRAW;
import static java.lang.Math.random;
import static java.lang.System.out;


/**
 * Concrete match assembled from the rule layers in game.parts. The inheritance
 * chain adds zone access, legality checks, messaging, events, combat, turn flow,
 * and validated client actions to the shared state in Base. Endpoints use Game
 * as the single entry point for a running match.
 */
public class Game extends ClientActions {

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
        replaceTriggeringCard(oldCard, newCard);
    }

    /** Install the complete rules-owned registry-backed safe-checkpoint executor. */
    public void installTransformFormRegistry(com.visitor.game.TransformFormRegistry registry) {
        if (registry == null) throw new IllegalArgumentException("Missing Transform form registry");
        registry.requireComplete();
        com.visitor.game.TransformCheckpointTransaction transaction =
                new com.visitor.game.TransformCheckpointTransaction(this, registry);
        setTransformCheckpointExecutor(transaction::execute);
    }

    /** Shuffle before recording the ordered starting decks, then deal opening hands and publish state. */
    public void addPlayers(com.visitor.game.Player p1, com.visitor.game.Player p2) {
        triggeringCards.put(p1.getId(), new Arraylist<>());
        triggeringCards.put(p2.getId(), new Arraylist<>());

        players.put(p1.getId(), p1);
        players.put(p2.getId(), p2);

        p1.deck.shuffle();
        p2.deck.shuffle();

        phase = REDRAW;
        turnPlayer = (random() < 0.5) ? p1.getId() : p2.getId();
        activePlayer = turnPlayer;
        turnCount = 0;
        passCount = 0;
        if (matchRecorder != null) matchRecorder.start(this, p1, p2);
        p1.draw(5);
        p2.draw(5);
        out.println("Updating players from Game addPlayers. AP: " + activePlayer);
        updatePlayers();
        startActiveClock();
    }

    public void stopActiveClock() {
        if (activePlayer != null) {
            getPlayer(activePlayer).clock.pause();
        }
    }

    public void startActiveClock() {
        if (activePlayer != null) {
            getPlayer(activePlayer).clock.activate();
        }
    }

    public void purge(UUID controller, UUID cardId) {
        Card card = getCard(cardId);
        if (card != null && controller.equals(card.controller)) purge(cardId);
    }

    public void purge(UUID targetId) {
        Card c = getCard(targetId);
        if (c == null) return;
        // Leaving play must run cleanup and lethal checks, even though purge has no destination zone.
        boolean leftPlay = c.zone == Zone.Play;
        if (leftPlay) c.leavePlay();
        extractCard(targetId);
        c.zone = Zone.None;
        if (leftPlay) checkLethalUnits();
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
