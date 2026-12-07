package com.visitor.game;

import com.visitor.card.Card;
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

}
