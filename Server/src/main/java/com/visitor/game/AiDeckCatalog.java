package com.visitor.game;

import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Canonical catalogue of 15 AI archetype decks (5 mono-faction Set 1 + 10 dual-faction Set 2 hybrids),
 * each with a 45-card Main Deck and 15-card Sideboard using canonical post-{@code ENGINE-005} card IDs
 * ({@code OMEN-MODES-001}).
 */
public final class AiDeckCatalog {

    public static final class ArchetypeDeck {
        public final String id;
        public final String displayName;
        public final Types.CardFormat minimumFormat;
        public final List<String> mainDeck;
        public final List<String> sideboard;

        public ArchetypeDeck(String id,
                             String displayName,
                             Types.CardFormat minimumFormat,
                             String[] mainDeck,
                             String[] sideboard) {
            this.id = id;
            this.displayName = displayName;
            this.minimumFormat = minimumFormat;
            this.mainDeck = Collections.unmodifiableList(List.of(mainDeck));
            this.sideboard = Collections.unmodifiableList(List.of(sideboard));
        }

        public String[] mainDeckArray() {
            return mainDeck.toArray(new String[0]);
        }

        public String[] sideboardArray() {
            return sideboard.toArray(new String[0]);
        }
    }

    private static final List<ArchetypeDeck> ALL_DECKS = buildAllDecks();

    private AiDeckCatalog() {
    }

    /** Returns all 15 canonical AI archetype decks (5 mono + 10 Set 2 hybrids). */
    public static List<ArchetypeDeck> allDecks() {
        return ALL_DECKS;
    }

    /** Returns all AI archetype decks legal in {@code format} (5 in SET1_STANDARD, 15 in EXPANDED_ALL). */
    public static List<ArchetypeDeck> decksForFormat(Types.CardFormat format) {
        Types.CardFormat normalized = CardFormatRules.normalize(format);
        if (normalized == Types.CardFormat.CARD_FORMAT_SET1_STANDARD) {
            List<ArchetypeDeck> set1 = new ArrayList<>();
            for (ArchetypeDeck d : ALL_DECKS) {
                if (d.minimumFormat == Types.CardFormat.CARD_FORMAT_SET1_STANDARD) {
                    set1.add(d);
                }
            }
            return Collections.unmodifiableList(set1);
        }
        return ALL_DECKS;
    }

    /** Picks a deterministic AI archetype deck for a given format and seed/index (e.g., Gauntlet round). */
    public static ArchetypeDeck pickForFormat(Types.CardFormat format, int index) {
        List<ArchetypeDeck> eligible = decksForFormat(format);
        int safeIdx = Math.floorMod(index, eligible.size());
        return eligible.get(safeIdx);
    }

    /** Picks a random AI archetype deck legal in {@code format}. */
    public static ArchetypeDeck pickRandomForFormat(Types.CardFormat format, Random rng) {
        List<ArchetypeDeck> eligible = decksForFormat(format);
        Random r = rng == null ? new Random() : rng;
        return eligible.get(r.nextInt(eligible.size()));
    }

    private static List<ArchetypeDeck> buildAllDecks() {
        List<ArchetypeDeck> decks = new ArrayList<>(15);

        // 1. Mono-Red: Ash Aggro (Set 1 Standard)
        decks.add(new ArchetypeDeck(
                "mono_ash_aggro", "Ash Aggro", Types.CardFormat.CARD_FORMAT_SET1_STANDARD,
                new String[]{
                        "3;base.UrbanWarfareManual", "3;base.ImprovisedDemolitions",
                        "3;base.CinderMilitant", "3;base.ShockRaiders", "3;base.ExplosiveShot",
                        "3;base.PuncturingRounds", "3;base.BreachCell", "3;base.FieldTactician",
                        "3;base.IncendiaryStrike", "3;base.BarricadeVolley", "3;base.RecklessMercenary",
                        "3;base.CinderRowBreacher", "3;base.IncendiaryDoctrine", "3;base.TroopCarrier",
                        "3;base.AshfrontSiegebreaker"
                },
                new String[]{
                        "3;base.CheapShot", "3;base.DemolitionCharge", "3;base.ScorchedEarth",
                        "3;base.BurntheBarricades", "3;base.AlchemicalCataclysm"
                }));

        // 2. Mono-Yellow: Aegis Bastion (Set 1 Standard)
        decks.add(new ArchetypeDeck(
                "mono_aegis_bastion", "Aegis Bastion", Types.CardFormat.CARD_FORMAT_SET1_STANDARD,
                new String[]{
                        "3;base.CivilDefenseProtocol", "3;base.ProtectiveEngineering",
                        "3;base.Sentry", "3;base.ProtectiveField", "3;base.BarrierDischarge",
                        "3;base.SecurityOfficer", "3;base.ReconDrone", "3;base.ContainmentLockdown",
                        "3;base.ExclusionOrder", "3;base.GuardianDrone", "3;base.ShieldTechnician",
                        "3;base.DefenseNetwork", "3;base.Interdiction", "3;base.AegisCommander",
                        "3;base.MobileFortress"
                },
                new String[]{
                        "3;base.SanctuaryQuarantine", "3;base.ForcedWithdrawal", "3;base.ShieldDome",
                        "3;base.StrategicReinforcements", "3;base.OrbitalStrike"
                }));

        // 3. Mono-Blue: Parallax Control (Set 1 Standard)
        decks.add(new ArchetypeDeck(
                "mono_parallax_control", "Parallax Control", Types.CardFormat.CARD_FORMAT_SET1_STANDARD,
                new String[]{
                        "3;base.PrinciplesofPrediction", "3;base.AdvancedCognitiveTheory",
                        "3;base.FieldObserver", "3;base.AcceleratedCalibration", "3;base.NeuralShutdown",
                        "3;base.SignalInterruption", "3;base.ComplianceHold", "3;base.CognitiveSuppression",
                        "3;base.NeuralAnalyst", "3;base.QuantumTechnician", "3;base.SpatialDisplacement",
                        "3;base.ExperimentalDrone", "3;base.RealityArchitect", "3;base.CognitiveDirector",
                        "3;base.RealityRejection"
                },
                new String[]{
                        "3;base.CognitiveTransduction", "3;base.ExperimentalBreakthrough", "3;base.PhaseDisruptor",
                        "3;base.NeuralOverload", "3;base.ParallaxEntity"
                }));

        // 4. Mono-Purple: Covenant Sacrifice (Set 1 Standard)
        decks.add(new ArchetypeDeck(
                "mono_covenant_sacrifice", "Covenant Sacrifice", Types.CardFormat.CARD_FORMAT_SET1_STANDARD,
                new String[]{
                        "3;base.ScriptureoftheDeparted", "3;base.TheForbiddenTestament",
                        "3;base.ASoulforaSoul", "3;base.DeathWarrant", "3;base.SiphonLife",
                        "3;base.ThresholdAssassin", "3;base.DeathlessSpawn", "3;base.BloodCommunion",
                        "3;base.SoulBroker", "3;base.Vampireling", "3;base.ForeclosureMark",
                        "3;base.InfernalAccountant", "3;base.ZombieAmalgam", "3;base.CreditorofSouls",
                        "3;base.RavenousVampire"
                },
                new String[]{
                        "3;base.SoulForeclosure", "3;base.GraveRetrieval", "3;base.LedgerAudit",
                        "3;base.FinalForeclosure", "3;base.MortuaryReanimator"
                }));

        // 5. Mono-Green: Strain Growth (Set 1 Standard)
        decks.add(new ArchetypeDeck(
                "mono_strain_growth", "Strain Growth", Types.CardFormat.CARD_FORMAT_SET1_STANDARD,
                new String[]{
                        "3;base.AppliedRegeneration", "3;base.EncyclopediaofMutations",
                        "3;base.CarrionFeeder", "3;base.PatientZero", "3;base.AcceleratedMutation",
                        "3;base.PitbornBruiser", "3;base.MutagenicSerum", "3;base.PredatoryInstinct",
                        "3;base.Bonebreaker", "3;base.FleshHarvester", "3;base.RegenerativeMutant",
                        "3;base.SavagePounce", "3;base.AlphaPredator", "3;base.FleshboundColossus",
                        "3;base.ThePrimeOrganism"
                },
                new String[]{
                        "3;base.DiscardedSpecimen", "3;base.StructuralReclamation", "3;base.SurvivaloftheFittest",
                        "3;base.NaturalSelection", "3;base.ApexPredation"
                }));

        // 6. R/Y Hybrid: Ash-Aegis Midrange (Set 2 Expanded)
        decks.add(new ArchetypeDeck(
                "hybrid_ry_midrange", "Ash-Aegis Midrange", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                new String[]{
                        "3;set2.CombinedArms", "3;base.UrbanWarfareManual", "3;base.CivilDefenseProtocol",
                        "3;set2.CoveringFire", "3;set2.ShieldedSkirmisher", "3;set2.CoordinatedBarrage",
                        "3;set2.VanguardCaptain", "3;set2.ForwardCommand",
                        "3;base.CinderMilitant", "3;base.Sentry", "3;base.ExplosiveShot",
                        "3;base.SecurityOfficer", "3;base.FieldTactician", "3;base.GuardianDrone",
                        "3;base.AegisCommander"
                },
                new String[]{
                        "3;base.ContainmentLockdown", "3;base.Interdiction", "3;base.ScorchedEarth",
                        "3;base.MobileFortress", "3;base.AshfrontSiegebreaker"
                }));

        // 7. B/Y Hybrid: Parallax-Aegis Control (Set 2 Expanded)
        decks.add(new ArchetypeDeck(
                "hybrid_by_control", "Parallax-Aegis Control", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                new String[]{
                        "3;set2.PredictiveDefense", "3;base.PrinciplesofPrediction", "3;base.CivilDefenseProtocol",
                        "3;set2.DefensiveCalculation", "3;set2.ShieldSystemsAnalyst", "3;set2.ContingencyMatrix",
                        "3;set2.PredictiveShielding", "3;set2.ContainmentTelemetryGrid",
                        "3;base.FieldObserver", "3;base.Sentry", "3;base.SignalInterruption",
                        "3;base.ContainmentLockdown", "3;base.SpatialDisplacement", "3;base.Interdiction",
                        "3;base.RealityRejection"
                },
                new String[]{
                        "3;base.ComplianceHold", "3;base.ForcedWithdrawal", "3;base.CognitiveSuppression",
                        "3;base.OrbitalStrike", "3;base.ParallaxEntity"
                }));

        // 8. B/P Hybrid: Parallax-Covenant Tempo (Set 2 Expanded)
        decks.add(new ArchetypeDeck(
                "hybrid_bp_tempo", "Parallax-Covenant Tempo", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                new String[]{
                        "3;set2.OccultSciences", "3;base.PrinciplesofPrediction", "3;base.ScriptureoftheDeparted",
                        "3;set2.ForbiddenAutopsy", "3;set2.GraveScholar", "3;set2.MnemonicReclaimer",
                        "3;set2.PostmortemAnalysis", "3;set2.ThanatologyLaboratory",
                        "3;base.FieldObserver", "3;base.ThresholdAssassin", "3;base.NeuralShutdown",
                        "3;base.DeathWarrant", "3;base.SpatialDisplacement", "3;base.SoulBroker",
                        "3;base.CognitiveDirector"
                },
                new String[]{
                        "3;base.SignalInterruption", "3;base.ForeclosureMark", "3;base.LedgerAudit",
                        "3;base.FinalForeclosure", "3;base.RealityRejection"
                }));

        // 9. B/G Hybrid: Parallax-Strain Adaptation (Set 2 Expanded)
        decks.add(new ArchetypeDeck(
                "hybrid_bg_adaptation", "Parallax-Strain Adaptation", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                new String[]{
                        "3;set2.Bioinformatics", "3;base.PrinciplesofPrediction", "3;base.AppliedRegeneration",
                        "3;set2.EvolutionaryInsight", "3;set2.SynapticSymbiote", "3;set2.DirectedEvolution",
                        "3;set2.NeurogeneticCultivator", "3;set2.GenomeArchive",
                        "3;base.FieldObserver", "3;base.PatientZero", "3;base.AcceleratedMutation",
                        "3;base.PitbornBruiser", "3;base.NeuralAnalyst", "3;base.AlphaPredator",
                        "3;base.RealityArchitect"
                },
                new String[]{
                        "3;base.SignalInterruption", "3;base.SpatialDisplacement", "3;base.SavagePounce",
                        "3;base.StructuralReclamation", "3;base.ThePrimeOrganism"
                }));

        // 10. P/R Hybrid: Covenant-Ash Sacrifice (Set 2 Expanded)
        decks.add(new ArchetypeDeck(
                "hybrid_pr_sacrifice", "Covenant-Ash Sacrifice", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                new String[]{
                        "3;set2.RitesofRuin", "3;base.ScriptureoftheDeparted", "3;base.UrbanWarfareManual",
                        "3;set2.BloodAmmunition", "3;set2.Bloodrunner", "3;set2.GravefrontSummoner",
                        "3;set2.BloodfireDemolitionist", "3;set2.TheBloodworks", "3;set2.AshenReclaimer",
                        "3;set2.CrimsonWarmonger", "3;base.DeathlessSpawn", "3;base.ShockRaiders",
                        "3;base.ExplosiveShot", "3;base.ASoulforaSoul", "3;base.SoulBroker"
                },
                new String[]{
                        "3;set2.DesperateBargain", "3;set2.ViolentResurrection", "3;set2.MassExecution",
                        "3;base.DeathWarrant", "3;base.ScorchedEarth"
                }));

        // 11. P/G Hybrid: Covenant-Strain Recursion (Set 2 Expanded)
        decks.add(new ArchetypeDeck(
                "hybrid_pg_recursion", "Covenant-Strain Recursion", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                new String[]{
                        "3;set2.Necrobiology", "3;base.ScriptureoftheDeparted", "3;base.AppliedRegeneration",
                        "3;set2.CarrionMutator", "3;set2.RecycledBiomass", "3;set2.AncestralTissue",
                        "3;set2.CorpseAssimilator", "3;set2.NecrobioticReactor",
                        "3;base.CarrionFeeder", "3;base.DeathlessSpawn", "3;base.BloodCommunion",
                        "3;base.FleshHarvester", "3;base.ZombieAmalgam", "3;base.FleshboundColossus",
                        "3;base.MortuaryReanimator"
                },
                new String[]{
                        "3;base.DeathWarrant", "3;base.GraveRetrieval", "3;base.StructuralReclamation",
                        "3;base.FinalForeclosure", "3;base.RavenousVampire"
                }));

        // 12. G/R Hybrid: Strain-Ash Aggro (Set 2 Expanded)
        decks.add(new ArchetypeDeck(
                "hybrid_gr_aggro", "Strain-Ash Aggro", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                new String[]{
                        "3;set2.CombatEvolution", "3;base.AppliedRegeneration", "3;base.UrbanWarfareManual",
                        "3;set2.BarricadeMutant", "3;set2.FrenziedMutation", "3;set2.FeralAssault",
                        "3;set2.RiotbornPredator", "3;set2.CombatAdaptation",
                        "3;base.CinderMilitant", "3;base.PatientZero", "3;base.ShockRaiders",
                        "3;base.PitbornBruiser", "3;base.ExplosiveShot", "3;base.Bonebreaker",
                        "3;base.AlphaPredator"
                },
                new String[]{
                        "3;base.MutagenicSerum", "3;base.IncendiaryStrike", "3;base.SavagePounce",
                        "3;base.ScorchedEarth", "3;base.AshfrontSiegebreaker"
                }));

        // 13. G/Y Hybrid: Aegis-Strain Bulwark (Set 2 Expanded)
        decks.add(new ArchetypeDeck(
                "hybrid_gy_bulwark", "Aegis-Strain Bulwark", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                new String[]{
                        "3;set2.BiologicalFortification", "3;base.CivilDefenseProtocol", "3;base.AppliedRegeneration",
                        "3;set2.LivingRampart", "3;set2.AdaptiveBulwark", "3;set2.ArmoredSurvivor",
                        "3;set2.ReinforcedTissue", "3;set2.ReactiveBioarmor",
                        "3;base.Sentry", "3;base.PatientZero", "3;base.SecurityOfficer",
                        "3;base.PitbornBruiser", "3;base.ShieldTechnician", "3;base.RegenerativeMutant",
                        "3;base.MobileFortress"
                },
                new String[]{
                        "3;base.ContainmentLockdown", "3;base.Interdiction", "3;base.StructuralReclamation",
                        "3;base.FleshboundColossus", "3;base.AegisCommander"
                }));

        // 14. B/R Hybrid: Parallax-Ash Burn (Set 2 Expanded)
        decks.add(new ArchetypeDeck(
                "hybrid_br_burn", "Parallax-Ash Burn", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                new String[]{
                        "3;set2.BallisticTheory", "3;base.PrinciplesofPrediction", "3;base.UrbanWarfareManual",
                        "3;set2.PrecisionDetonation", "3;set2.TacticalDataRunner", "3;set2.BallisticAnalysis",
                        "3;set2.OverclockedRaider", "3;set2.WarheadDrone",
                        "3;base.FieldObserver", "3;base.CinderMilitant", "3;base.ExplosiveShot",
                        "3;base.SignalInterruption", "3;base.IncendiaryStrike", "3;base.SpatialDisplacement",
                        "3;base.NeuralOverload"
                },
                new String[]{
                        "3;base.NeuralShutdown", "3;base.PuncturingRounds", "3;base.ScorchedEarth",
                        "3;base.RealityRejection", "3;base.AlchemicalCataclysm"
                }));

        // 15. P/Y Hybrid: Covenant-Aegis Attrition (Set 2 Expanded)
        decks.add(new ArchetypeDeck(
                "hybrid_py_attrition", "Covenant-Aegis Attrition", Types.CardFormat.CARD_FORMAT_EXPANDED_ALL,
                new String[]{
                        "3;set2.FuneralRites", "3;base.ScriptureoftheDeparted", "3;base.CivilDefenseProtocol",
                        "3;set2.FallenGuardian", "3;set2.FuneralSentinel", "3;set2.FinalTribute",
                        "3;set2.MemorialWard", "3;set2.ReliquaryoftheFallen",
                        "3;base.Sentry", "3;base.DeathlessSpawn", "3;base.SiphonLife",
                        "3;base.ContainmentLockdown", "3;base.SoulBroker", "3;base.Interdiction",
                        "3;base.CreditorofSouls"
                },
                new String[]{
                        "3;base.DeathWarrant", "3;base.ExclusionOrder", "3;base.FinalForeclosure",
                        "3;base.OrbitalStrike", "3;base.RavenousVampire"
                }));

        return Collections.unmodifiableList(decks);
    }
}
