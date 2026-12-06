package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Explicit destination-bound factories whose approved forms have no printed
 * activated abilities or event handlers. Each factory creates a detached
 * prototype from the live source class, then replaces its printed metadata.
 */
public final class TransformDestinationFactories {
    private static final Set<String> IMPLEMENTED;
    static {
        Set<String> sources = new LinkedHashSet<>();
        sources.add("base.DiscardedSpecimen");
        sources.add("base.PatientZero");
        sources.add("base.RapidRegenerator");
        sources.add("base.Assassin");
        IMPLEMENTED = Collections.unmodifiableSet(sources);
    }

    private TransformDestinationFactories() {}

    public static Set<String> implementedSources() { return IMPLEMENTED; }

    /** Register the destination-specific factories completed in this batch. */
    public static void registerImplemented(TransformFormRegistry registry) {
        if (registry == null) throw new IllegalArgumentException("Missing Transform registry");
        registry.register("base.DiscardedSpecimen", live -> form(live, "base.RecoveredAberration",
                "Reconstituted Specimen", "", 3, 3, 0,
                new String[]{"Mutant", "Experiment"}, keywords(Card.Keyword.Adapt, 1, Card.Keyword.Trample, 1)));
        registry.register("base.PatientZero", live -> form(live, "base.PatientOmega",
                "Patient Omega", "", 2, 3, 0,
                new String[]{"Mutant", "Survivor"}, keywords(Card.Keyword.Adapt, 1, Card.Keyword.Regenerate, 1)));
        registry.register("base.RapidRegenerator", live -> form(live, "base.ImmortalMutant",
                "Undying Mutant", "", 3, 5, 0,
                new String[]{"Mutant", "Regenerator"}, keywords(Card.Keyword.Regenerate, 3, Card.Keyword.Adapt, 1, Card.Keyword.Trample, 1)));
        registry.register("base.Assassin", live -> form(live, "base.Deathbringer",
                "Deathbringer", "", 2, 2, 0,
                new String[]{"Human", "Assassin"}, keywords(Card.Keyword.Deadly, 1, Card.Keyword.Evasive, 1)));
    }

    private static CounterMap<Card.Keyword> keywords(Object... values) {
        CounterMap<Card.Keyword> result = new CounterMap<>();
        for (int i = 0; i < values.length; i += 2)
            result.put((Card.Keyword) values[i], (Integer) values[i + 1]);
        return result;
    }

    private static TransformFormDefinition form(Card live, String destinationId, String name, String text,
            int attack, int health, int shield, String[] subtypes, CounterMap<Card.Keyword> keywords) {
        if (live == null || live.damagable == null)
            throw new IllegalArgumentException("Destination factory requires a live Unit source");
        Card prototype = live.freshCopy(live.controller);
        prototype.name = name;
        prototype.text = text;
        prototype.subtypes.clear();
        for (String subtype : subtypes)
            prototype.subtypes.add(Card.CardSubtype.valueOf(subtype));
        prototype.replacePrototypePrintedKeywords(keywords);
        prototype.damagable.applyTransformedPrintedStats(attack, health, shield);
        java.util.List<EventChecker> handlers = new java.util.ArrayList<>();
        if (keywords.getOrDefault(Card.Keyword.Regenerate, 0) > 0) {
            Game game = live.gameForTransform();
            handlers.add(EventChecker.of(game, live, Event.EventType.Turn_End,
                    event -> live.zone == Base.Zone.Play && event.playersTurnEnd(live.controller)
                            && live.getKeywordValue(Card.Keyword.Regenerate) > 0,
                    event -> game.heal(live.getId(), live.getKeywordValue(Card.Keyword.Regenerate))));
        }
        return new TransformFormDefinition(destinationId, prototype,
                Collections.emptyList(), handlers);
    }
}
