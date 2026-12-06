/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.card.properties;

import com.visitor.card.containers.EventChecker;
import com.visitor.card.Card;
import com.visitor.game.Event;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;

/**
 * Event subscriptions owned by a card. Permanent checkers register while the
 * card is in play. Temporary checkers are removed at turn end or on departure.
 */
public class Triggering {

    private Card card;
    private final Game game;

    private final Arraylist<EventChecker> eventCheckerList;
    private final Arraylist<EventChecker> externallyGrantedCheckers;
    private final Arraylist<EventChecker> untilTurnEndCheckers;

    public Triggering(Game game, Card card) {
        this.card = card;
        this.game = game;
        eventCheckerList = new Arraylist<>();
        externallyGrantedCheckers = new Arraylist<>();
        untilTurnEndCheckers = new Arraylist<>();
    }

    public Triggering(Game game, Card card, EventChecker eventChecker) {
        this(game, card);
        eventCheckerList.add(eventChecker);
    }

    public final void checkEvent(Event event) {
        // Snapshot permanent and temporary subscriptions at event entry. Newly
        // registered checkers begin with the next event, not mid-dispatch.
        Arraylist<EventChecker> permanent = new Arraylist<>(eventCheckerList);
        Arraylist<EventChecker> external = new Arraylist<>(externallyGrantedCheckers);
        Arraylist<EventChecker> temporary = new Arraylist<>(untilTurnEndCheckers);
        try {
            for (EventChecker checker : permanent) {
                if (game.isEnded()) break;
                checker.accept(event);
            }
            for (EventChecker checker : external) {
                if (game.isEnded()) break;
                checker.accept(event);
            }
            for (EventChecker checker : temporary) {
                if (game.isEnded()) break;
                checker.accept(event);
            }
        } finally {
            // Turn-scoped subscriptions must expire even when a checker fails.
            if (event.type == Event.EventType.Turn_End) untilTurnEndCheckers.clear();
        }
    }



    public final Triggering register() {
        game.addTriggeringCard(card.controller, card);
        return this;
    }

    public final Triggering deregister() {
        untilTurnEndCheckers.clear();
        game.removeTriggeringCard(card);
        return this;
    }

    //Adders
    public final Triggering addEventChecker(EventChecker eventChecker) {
        eventCheckerList.add(eventChecker);
        return this;
    }

    /** Externally granted permanent checker, retained across an in-place Transform. */
    public final Triggering addExternallyGrantedEventChecker(EventChecker checker) {
        if (checker == null) throw new IllegalArgumentException("Missing granted checker");
        externallyGrantedCheckers.add(checker);
        return this;
    }

    /** Preserve independent and turn-only subscriptions when the active form object is replaced. */
    public void copyExternalRuntimeStateFrom(Triggering source) {
        if (source == null) throw new IllegalArgumentException("Missing source triggering state");
        for (EventChecker checker : source.externallyGrantedCheckers) {
            checker.rebindCard(card);
            externallyGrantedCheckers.add(checker);
        }
        for (EventChecker checker : source.untilTurnEndCheckers) {
            checker.rebindCard(card);
            untilTurnEndCheckers.add(checker);
        }
    }

    public java.util.List<EventChecker> snapshotIntrinsicEventCheckers() {
        return new java.util.ArrayList<>(eventCheckerList);
    }

    public void restoreIntrinsicEventCheckers(java.util.Collection<EventChecker> snapshot) {
        if (snapshot == null || snapshot.contains(null)) throw new IllegalArgumentException("Invalid trigger snapshot");
        eventCheckerList.clear();
        eventCheckerList.addAll(snapshot);
    }

    /** Replace only printed intrinsic handlers, preserving external and turn-only watchers. */
    public final void replaceIntrinsicEventCheckers(java.util.Collection<EventChecker> replacements) {
        if (replacements == null || replacements.contains(null))
            throw new IllegalArgumentException("Invalid intrinsic checker replacement");
        eventCheckerList.clear();
        eventCheckerList.addAll(replacements);
    }

    /** Watch events on a battlefield card until turn end or until it leaves play. */
    public final void addEventCheckerUntilTurnEnd(EventChecker eventChecker) {
        untilTurnEndCheckers.add(eventChecker);
    }

    // Resetters
    public final void resetEventCheckerList() {
        eventCheckerList.clear();
    }
}
