package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Explicit destination-bound factories. Each factory creates a detached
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
        sources.add("base.BlitzRobbers");
        sources.add("base.HitTeam");
        sources.add("base.Necropainter");
        sources.add("base.NeuralAnalyst");
        sources.add("base.RecklessMercenary");
        sources.add("base.AlphaPredator");
        sources.add("base.TacticalGenius");
        sources.add("base.ThePrimeOrganism");
        sources.add("base.ExperimentalDrone");
        sources.add("base.QuantumTechnician");
        sources.add("base.ShieldTechnician");
        sources.add("base.SoulArchivist");
        sources.add("base.Fortress");
        sources.add("base.RealityArchitect");
        sources.add("base.SecurityOfficer");
        sources.add("base.AegisCommander");
        sources.add("base.PactKeeper");
        sources.add("base.ProbabilityEngine");
        sources.add("base.EvolutionaryIncubator");
        sources.add("base.AltarofAscension");
        sources.add("base.WeaponsDevelopmentFacility");
        sources.add("base.CitadelConstructionSite");
        IMPLEMENTED = Collections.unmodifiableSet(sources);
    }

    private TransformDestinationFactories() {}

    public static Set<String> implementedSources() { return IMPLEMENTED; }

    /** Register the destination-specific factories completed in this batch. */
    public static void registerImplemented(TransformFormRegistry registry) {
        if (registry == null) throw new IllegalArgumentException("Missing Transform registry");
        registry.registerSourceOwned("base.DiscardedSpecimen");
        registry.registerSourceOwned("base.PatientZero");
        registry.registerSourceOwned("base.RapidRegenerator");
        registry.registerSourceOwned("base.Assassin");

        registry.registerSourceOwned("base.BlitzRobbers");
        registry.registerSourceOwned("base.HitTeam");
        registry.registerSourceOwned("base.Necropainter");
        registry.registerSourceOwned("base.RecklessMercenary");
        registry.registerSourceOwned("base.AlphaPredator");
        registry.registerSourceOwned("base.TacticalGenius");
        registry.registerSourceOwned("base.ThePrimeOrganism");
        registry.registerSourceOwned("base.ExperimentalDrone");
        registry.registerSourceOwned("base.QuantumTechnician");
        registry.registerSourceOwned("base.ShieldTechnician");
        registry.registerSourceOwned("base.SoulArchivist");
        registry.registerSourceOwned("base.NeuralAnalyst");
        registry.registerSourceOwned("base.Fortress");

        registry.registerSourceOwned("base.RealityArchitect");

        registry.registerSourceOwned("base.SecurityOfficer");

        registry.registerSourceOwned("base.AegisCommander");

        registry.registerSourceOwned("base.PactKeeper");

        registry.registerSourceOwned("base.ProbabilityEngine");

        registry.registerSourceOwned("base.EvolutionaryIncubator");

        registry.registerSourceOwned("base.AltarofAscension");

        registry.registerSourceOwned("base.WeaponsDevelopmentFacility");

        registry.registerSourceOwned("base.CitadelConstructionSite");
    }

    private static CounterMap<Card.Keyword> keywords(Object... values) {
        CounterMap<Card.Keyword> result = new CounterMap<>();
        for (int i = 0; i < values.length; i += 2)
            result.put((Card.Keyword) values[i], (Integer) values[i + 1]);
        return result;
    }

    private static TransformFormDefinition form(Card live, String destinationId, String name, String text,
            int attack, int health, int shield, String[] subtypes, CounterMap<Card.Keyword> keywords) {
        return form(live, destinationId, name, text, attack, health, shield, subtypes, keywords, Collections.emptyList());
    }

    private static TransformFormDefinition form(Card live, String destinationId, String name, String text,
            int attack, int health, int shield, String[] subtypes, CounterMap<Card.Keyword> keywords,
            java.util.List<EventChecker> additionalHandlers) {
        return form(live, destinationId, name, text, attack, health, shield, subtypes, keywords,
                Collections.emptyList(), additionalHandlers);
    }

    private static TransformFormDefinition form(Card live, String destinationId, String name, String text,
            int attack, int health, int shield, String[] subtypes, CounterMap<Card.Keyword> keywords,
            java.util.List<ActivatedAbility> additionalAbilities, java.util.List<EventChecker> additionalHandlers) {
        if (live == null || live.damagable == null)
            throw new IllegalArgumentException("Destination factory requires a live Unit source");
        Card prototype = live;
        prototype.name = name;
        prototype.text = text;
        prototype.subtypes.clear();
        for (String subtype : subtypes)
            prototype.subtypes.add(Card.CardSubtype.valueOf(subtype));
        prototype.replacePrototypePrintedKeywords(keywords);
        prototype.damagable.applyTransformedPrintedStats(attack, health, shield);
        java.util.List<EventChecker> handlers = new java.util.ArrayList<>(additionalHandlers);
        if (keywords.getOrDefault(Card.Keyword.Regenerate, 0) > 0) {
            Game game = live.gameForTransform();
            handlers.add(EventChecker.of(game, live, Event.EventType.Turn_End,
                    event -> live.zone == Base.Zone.Play && event.playersTurnEnd(live.controller)
                            && live.getKeywordValue(Card.Keyword.Regenerate) > 0,
                    event -> game.heal(live.getId(), live.getKeywordValue(Card.Keyword.Regenerate))));
        }
        return new TransformFormDefinition(destinationId, prototype,
                additionalAbilities, handlers);
    }
}
