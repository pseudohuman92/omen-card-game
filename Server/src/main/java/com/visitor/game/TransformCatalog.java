package com.visitor.game;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Approved source-to-destination Transform links. A link is metadata, not a
 * permission to replace a live Card object: the runtime must preserve identity,
 * modifiers, attachments, and registered effects at a safe checkpoint.
 */
public final class TransformCatalog {
    private static final Map<String, String> DESTINATIONS;
    static {
        Map<String, String> links = new LinkedHashMap<>();
        links.put("base.AlphaPredator", "base.ApexPredator");
        links.put("base.Assassin", "base.Deathbringer");
        links.put("base.BlitzRobbers", "base.NotoriousRaiders");
        links.put("base.DiscardedSpecimen", "base.RecoveredAberration");
        links.put("base.ExperimentalDrone", "base.PredictiveDrone");
        links.put("base.Fortress", "base.Citadel");
        links.put("base.HitTeam", "base.VeteranHitTeam");
        links.put("base.Necropainter", "base.SoulPainter");
        links.put("base.NeuralAnalyst", "base.NeuralAscendant");
        links.put("base.PatientZero", "base.PatientOmega");
        links.put("base.QuantumTechnician", "base.QuantumEngineer");
        links.put("base.RapidRegenerator", "base.ImmortalMutant");
        links.put("base.RealityArchitect", "base.RealityShaper");
        links.put("base.TacticalGenius", "base.WarStrategist");
        links.put("base.ThePrimeOrganism", "base.ThePerfectOrganism");
        links.put("base.SoulArchivist", "base.KeeperoftheDead");
        links.put("base.SecurityOfficer", "base.AegisMarshal");
        links.put("base.ShieldTechnician", "base.BarrierEngineer");
        links.put("base.AegisCommander", "base.AegisHighCommander");
        links.put("base.PactKeeper", "base.PactAscendant");
        links.put("base.RecklessMercenary", "base.InfamousMercenary");
        links.put("base.ProbabilityEngine", "base.OracleofSingularity");
        links.put("base.EvolutionaryIncubator", "base.TheProgenitor");
        links.put("base.AltarofAscension", "base.TheUnhallowed");
        links.put("base.WeaponsDevelopmentFacility", "base.DoomsdayArsenal");
        links.put("base.CitadelConstructionSite", "base.TheIronCitadel");
        DESTINATIONS = Collections.unmodifiableMap(links);
    }

    private TransformCatalog() {}

    public static String destinationFor(String sourceId) {
        return DESTINATIONS.get(sourceId);
    }

    public static Map<String, String> links() {
        return DESTINATIONS;
    }

    public static boolean isTransformDestination(String id) {
        return id != null && DESTINATIONS.containsValue(id);
    }

    /** Set-agnostic check matching either a set-qualified ID or bare class name against all Transform destinations. */
    public static boolean isTransformDestinationClass(String classNameOrId) {
        if (classNameOrId == null || classNameOrId.isBlank()) {
            return false;
        }
        String trimmed = classNameOrId.trim();
        if (DESTINATIONS.containsValue(trimmed)) {
            return true;
        }
        int dot = trimmed.indexOf('.');
        String bare = dot >= 0 ? trimmed.substring(dot + 1) : trimmed;
        for (String dest : DESTINATIONS.values()) {
            int destDot = dest.indexOf('.');
            String destBare = destDot >= 0 ? dest.substring(destDot + 1) : dest;
            if (destBare.equals(bare)) {
                return true;
            }
        }
        return false;
    }
}
