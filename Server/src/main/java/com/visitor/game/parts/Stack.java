package com.visitor.game.parts;

import com.visitor.card.Card;

import java.util.UUID;

import static java.lang.System.out;

/** Stack storage and resolution; index zero is the topmost card or ability. */
public class Stack extends Events {
    /** Adding an effect restarts the consecutive-pass count and processes its immediate events. */
    public void addToStack(Card c) {
        if (ended) return;
        passCount = 0;
        c.zone = Zone.Stack;
        stack.add(0, c);
        processEvents();
    }

    // TODO: switch prevSize check to flag system
    /** Resolve while both players have passed; a newly added stack item restores initiative. */
    void resolveStack() {
        activePlayer = UUID.randomUUID();
        out.println("Updating players from resolveStack beginning. AP: " + activePlayer);
        updatePlayers();
        while (!ended && !stack.isEmpty() && passCount == 2) {
            currentlyResolving = stack.remove(0);
            int prevSize = stack.size();
            try {
                // A stack object moved to another zone is fully invalidated.
                if (currentlyResolving.zone == Zone.Stack)
                    currentlyResolving.resolve();
                if (!ended) processEvents();
            } finally {
                currentlyResolving = null;
            }
            if (ended) {
                return;
            }
            if (passCount != 2 || stack.isEmpty() || prevSize != stack.size()) {
                passCount = 0;
                activePlayer = turnPlayer;
            } else {
                out.println("Updating players from resolveStack loop. AP: " + activePlayer);
                updatePlayers();
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }
    /*
    // This is stop after each resolution version.
    private void resolveStack() {
        if (passCount == 2) {
            activePlayer = " ";
            updatePlayers();
            Card c = stack.remove(0);
            c.resolve(this);
            passCount = 0;
            activePlayer = turnPlayer;
        }
    }
    */
}
