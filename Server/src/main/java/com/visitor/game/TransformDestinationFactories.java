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
        registry.register("base.DiscardedSpecimen", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.RecoveredAberration", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.PatientZero", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.PatientOmega", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.RapidRegenerator", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.ImmortalMutant", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.Assassin", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.Deathbringer", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.BlitzRobbers", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.NotoriousRaiders", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.HitTeam", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.VeteranHitTeam", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.Necropainter", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.SoulPainter", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.RecklessMercenary", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.InfamousMercenary", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.AlphaPredator", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.ApexPredator", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.TacticalGenius", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.WarStrategist", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.ThePrimeOrganism", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.ThePerfectOrganism", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.ExperimentalDrone", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.PredictiveDrone", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.QuantumTechnician", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.QuantumEngineer", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.ShieldTechnician", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.BarrierEngineer", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.SoulArchivist", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.KeeperoftheDead", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.NeuralAnalyst", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.NeuralAscendant", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.Fortress", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.Citadel", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.RealityArchitect", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.RealityShaper", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.SecurityOfficer", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.AegisMarshal", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.AegisCommander", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.AegisHighCommander", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.PactKeeper", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.PactAscendant", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.ProbabilityEngine", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.OracleofSingularity", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.EvolutionaryIncubator", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.TheProgenitor", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.AltarofAscension", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.TheUnhallowed", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.WeaponsDevelopmentFacility", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.DoomsdayArsenal", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.CitadelConstructionSite", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.TheIronCitadel", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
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
