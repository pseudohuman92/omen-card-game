package com.visitor.helpers;

import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.protocol.Types;

import java.io.File;
import java.io.FilenameFilter;
import java.io.UnsupportedEncodingException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static java.lang.Class.forName;
import static java.util.logging.Level.SEVERE;
import static java.util.logging.Logger.getLogger;

public class HelperFunctions {

    public static final String COLLECTION_SET = "base";
    public static final String SET2_CODE = "set2";
    public static final List<String> ALL_SETS = List.of(COLLECTION_SET, SET2_CODE);
    public static final String INCLUDE_SET2_PROPERTY = "omen.sets.includeSet2";

    public static boolean isSet2EnabledByDefault() {
        return Boolean.getBoolean(INCLUDE_SET2_PROPERTY);
    }

    public static List<String> getDefaultLegalSets() {
        return isSet2EnabledByDefault() ? ALL_SETS : List.of(COLLECTION_SET);
    }


    // Taken from stackoverflow
    public static List<String> getClassesInPackage(String packageName) {
        List<String> classes = new ArrayList<String>();
        URL root = Thread.currentThread().getContextClassLoader().getResource(packageName.replace(".", "/"));

        // Filter .class files.
        File[] files = new File[0];
        try {
            files = new File(URLDecoder.decode(root.getFile(), "UTF-8")).listFiles(new FilenameFilter() {
                public boolean accept(File dir, String name) {
                    return name.endsWith(".class");
                }
            });
        } catch (UnsupportedEncodingException e) {
            java.util.logging.Logger.getLogger(HelperFunctions.class.getName())
                    .log(java.util.logging.Level.SEVERE, "Failed to decode package path package=" + packageName, e);
        }

// Find classes implementing ICommand.
        for (File file : files) {
            classes.add(file.getName().replaceAll(".class$", ""));

        }
        return classes;
    }

    private static final java.util.Map<String, String> LEGACY_CARD_ALIASES = buildLegacyCardAliases();

    private static java.util.Map<String, String> buildLegacyCardAliases() {
        java.util.Map<String, String> aliases = new java.util.HashMap<>();
        aliases.put("base.asoulforasoul", "base.ASoulforaSoul");
        aliases.put("base.acceleratedlearning", "base.AcceleratedCalibration");
        aliases.put("base.airblaster", "base.GuardianDrone");
        aliases.put("base.ammofactory", "base.SalvageOrdnanceShop");
        aliases.put("base.assassin", "base.ThresholdAssassin");
        aliases.put("base.banish", "base.Interdiction");
        aliases.put("base.barracks", "base.StrikeCellSafehouse");
        aliases.put("base.blitzrobbers", "base.ShockRaiders");
        aliases.put("base.cognitiveoverseer", "base.CognitiveDirector");
        aliases.put("base.contagion", "base.FinalForeclosure");
        aliases.put("base.darkphonebook", "base.AnatomyoftheDead");
        aliases.put("base.deploymenttruck", "base.TroopCarrier");
        aliases.put("base.destructiveleadership", "base.BiologyofWarfare");
        aliases.put("base.disassemble", "base.ForcedWithdrawal");
        aliases.put("base.drone", "base.ReconDrone");
        aliases.put("base.endlessskies", "base.SystemsEngineering");
        aliases.put("base.energyconversion", "base.CognitiveTransduction");
        aliases.put("base.eternalspawn", "base.DeathlessSpawn");
        aliases.put("base.experimentalserum", "base.MutagenicSerum");
        aliases.put("base.fireatwill", "base.BarricadeVolley");
        aliases.put("base.flamestrike", "base.IncendiaryStrike");
        aliases.put("base.flamesweep", "base.ScorchedEarth");
        aliases.put("base.fortress", "base.MobileFortress");
        aliases.put("set2.gravefrontrecruiter", "set2.GravefrontSummoner");
        aliases.put("base.gravefrontrecruiter", "set2.GravefrontSummoner");
        aliases.put("base.hitteam", "base.BreachCell");
        aliases.put("base.infuselife", "base.BloodCommunion");
        aliases.put("base.juniorresearcher", "base.FieldObserver");
        aliases.put("base.knowledgeharvester", "base.CognitiveConverter");
        aliases.put("base.knowledgeoverload", "base.NeuralOverload");
        aliases.put("base.massupgrade", "base.CombatRetrofit");
        aliases.put("base.mutationcatalyst", "base.StrainGraftkeeper");
        aliases.put("base.mysticalmixology", "base.TheBookofBlood");
        aliases.put("base.naturality", "base.BiologicalEngineering");
        aliases.put("base.necropainter", "base.MortuaryArtist");
        aliases.put("base.nuclearblast", "base.AlchemicalCataclysm");
        aliases.put("base.optimalprimo", "base.DirectorateApexRig");
        aliases.put("base.outofcommision", "base.ForeclosureMark");
        aliases.put("base.pathofenlightenment", "base.DoctrineofOrder");
        aliases.put("base.personalrelations", "base.PrinciplesofAdaptation");
        aliases.put("base.prefire", "base.IncendiaryDoctrine");
        aliases.put("base.prick", "base.CheapShot");
        aliases.put("base.prohibit", "base.ExclusionOrder");
        aliases.put("base.rapidregenerator", "base.RegenerativeMutant");
        aliases.put("base.reanimator", "base.ReanimationChamber");
        aliases.put("base.researchlaboratory", "base.PredictiveResearchLab");
        aliases.put("base.ressurrector", "base.MortuaryReanimator");
        aliases.put("base.shieldbarrage", "base.BarrierDischarge");
        aliases.put("base.stormtrooper", "base.CinderMilitant");
        aliases.put("base.tacticalgenius", "base.FieldTactician");
        aliases.put("base.transformyourself", "base.TheoriesofMutation");
        aliases.put("base.calculatederasure", "base.SpatialDisplacement");
        aliases.put("base.phaseinterceptor", "base.PhaseDisruptor");
        aliases.put("base.geneticmemory", "base.GeneticReconstruction");
        aliases.put("base.greatersacrifice", "base.RiteofRevelation");
        aliases.put("base.commandcenter", "base.CombatIntelligenceCenter");
        aliases.put("set2.combustionformula", "set2.PrecisionDetonation");
        aliases.put("base.combustionformula", "set2.PrecisionDetonation");
        aliases.put("set2.corpsegrafter", "set2.CorpseAssimilator");
        aliases.put("base.corpsegrafter", "set2.CorpseAssimilator");
        aliases.put("set2.necroticinquiry", "set2.PostmortemAnalysis");
        aliases.put("base.necroticinquiry", "set2.PostmortemAnalysis");
        aliases.put("set2.soulresearchfacility", "set2.ThanatologyLaboratory");
        aliases.put("base.soulresearchfacility", "set2.ThanatologyLaboratory");
        aliases.put("set2.calculatedassault", "set2.BallisticAnalysis");
        aliases.put("base.calculatedassault", "set2.BallisticAnalysis");
        aliases.put("set2.acceleratedwarhead", "set2.WarheadDrone");
        aliases.put("base.acceleratedwarhead", "set2.WarheadDrone");
        aliases.put("set2.knowledgebastion", "set2.ContainmentTelemetryGrid");
        aliases.put("base.knowledgebastion", "set2.ContainmentTelemetryGrid");
        aliases.put("set2.deathfedgrowth", "set2.NecrobioticReactor");
        aliases.put("base.deathfedgrowth", "set2.NecrobioticReactor");
        aliases.put("set2.riotmutant", "set2.BarricadeMutant");
        aliases.put("base.riotmutant", "set2.BarricadeMutant");
        aliases.put("set2.warbornevolution", "set2.CombatAdaptation");
        aliases.put("base.warbornevolution", "set2.CombatAdaptation");
        aliases.put("set2.bastionevolution", "set2.ReactiveBioarmor");
        aliases.put("base.bastionevolution", "set2.ReactiveBioarmor");
        aliases.put("set2.lastingtribute", "set2.FinalTribute");
        aliases.put("base.lastingtribute", "set2.FinalTribute");
        aliases.put("set2.sanctuaryofremains", "set2.ReliquaryoftheFallen");
        aliases.put("base.sanctuaryofremains", "set2.ReliquaryoftheFallen");
        aliases.put("base.emergencyoverdrive", "base.OverdrawnGrid");
        aliases.put("base.borrowedvictory", "base.BurntheBarricades");
        aliases.put("set2.lastcredit", "set2.DesperateBargain");
        aliases.put("base.lastcredit", "set2.DesperateBargain");
        aliases.put("base.neuralascendant", "base.NeuralSavant");
        aliases.put("base.recoveredaberration", "base.ReconstitutedSpecimen");
        aliases.put("base.pactascendant", "base.ExaltedPactkeeper");
        aliases.put("base.veteranhitteam", "base.VeteranBreachCell");
        aliases.put("base.immortalmutant", "base.UndyingMutant");
        aliases.put("base.deathbringer", "base.SwornExecutioner");
        aliases.put("base.soulpainter", "base.SoulSculptor");
        aliases.put("base.citadel", "base.MobileBulwark");
        aliases.put("base.aegishighcommander", "base.AegisSectorDirector");
        aliases.put("base.weaponsdevelopmentfacility", "base.ClandestineOrdnanceShop");
        aliases.put("base.evolutionaryoverseer", "base.AscendantCultivator");
        aliases.put("base.thetheoryofeverything", "base.TheUnifiedTheorem");
        aliases.put("base.totalwar", "base.TotalInsurrection");
        aliases.put("base.absolutedominion", "base.TotalContainmentMandate");
        return java.util.Collections.unmodifiableMap(aliases);
    }

    private static volatile java.util.Map<String, String> cardAliasMap = null;

    private static String normalizeCardToken(String token) {
        return token.replace(" ", "")
                .replace(".", "")
                .replace("-", "")
                .replace("'", "")
                .toLowerCase(java.util.Locale.ROOT);
    }

    private static java.util.Map<String, String> getCardAliasMap() {
        java.util.Map<String, String> existing = cardAliasMap;
        if (existing != null) {
            return existing;
        }
        synchronized (HelperFunctions.class) {
            if (cardAliasMap != null) {
                return cardAliasMap;
            }
            java.util.Map<String, String> map = new java.util.HashMap<>();
            map.putAll(LEGACY_CARD_ALIASES);
            try (Game g = new Game()) {
                Player p1 = new Player(g, "catalog", new String[0]);
                Player p2 = new Player(g, "catalog", new String[0]);
                g.addPlayers(p1, p2);
                for (String setCode : ALL_SETS) {
                    for (String simpleName : getClassesInPackage("com.visitor.sets." + setCode)) {
                        String canonical = setCode + "." + simpleName;
                        String normSimple = normalizeCardToken(simpleName);
                        map.put(setCode + "." + normSimple, canonical);
                        Card c = createCardDirect(g, p1.getId(), canonical);
                        String normDisplay = (c != null && c.name != null && !c.name.isBlank())
                                ? normalizeCardToken(c.name)
                                : null;
                        if (normDisplay != null) {
                            map.putIfAbsent(setCode + "." + normDisplay, canonical);
                        }
                        if (!COLLECTION_SET.equals(setCode)) {
                            // Legacy alias support: base.<Card> -> set2.<Card> for saved decks & replays.
                            map.putIfAbsent(COLLECTION_SET + "." + normSimple, canonical);
                            if (normDisplay != null) {
                                map.putIfAbsent(COLLECTION_SET + "." + normDisplay, canonical);
                            }
                        }
                    }
                }
            }
            cardAliasMap = java.util.Collections.unmodifiableMap(map);
            return cardAliasMap;
        }
    }

    /**
     * Resolves a set-qualified card name (exact class name, case-insensitive class name,
     * sanitized display-name alias, or legacy {@code base.<Card>} alias for Set 2 cards)
     * to its canonical {@code set.ClassName} identifier.
     */
    public static java.util.Map<String, String> getLegacyCardAliases() {
        return LEGACY_CARD_ALIASES;
    }

    public static String resolveCardName(String cardName) {
        if (cardName == null || cardName.isBlank()) {
            return cardName;
        }
        try {
            forName("com.visitor.sets." + cardName);
            return cardName;
        } catch (ClassNotFoundException ignored) {
            // Fall through to case-insensitive, display-name, and legacy base->set2 alias lookup.
        }
        int dot = cardName.indexOf('.');
        if (dot <= 0 || dot >= cardName.length() - 1) {
            return cardName;
        }
        String setName = cardName.substring(0, dot).toLowerCase(java.util.Locale.ROOT);
        String token = normalizeCardToken(cardName.substring(dot + 1));
        return getCardAliasMap().getOrDefault(setName + "." + token, cardName);
    }

    private static Card createCardDirect(Game game, UUID playerId, String cardName) {
        try {
            Class<?> cardClass = forName("com.visitor.sets." + cardName);
            Constructor<?> cardConstructor = cardClass.getConstructor(Game.class, UUID.class);
            Object card = cardConstructor.newInstance(game, playerId);
            return ((Card) card);
        } catch (NoSuchMethodException | SecurityException | InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException | ClassNotFoundException ex) {
            getLogger(HelperFunctions.class.getName()).log(SEVERE, null, ex);
        }
        return null;
    }

    public static Card createCard(Game game, UUID playerId, String cardName) {
        return createCardDirect(game, playerId, resolveCardName(cardName));
    }

    public static Arraylist<Card> getCollection() {
        return getCollection(ALL_SETS);
    }

    public static Arraylist<Card> getCollection(java.util.Collection<String> sets) {
        Arraylist<Card> cards = new Arraylist<>();
        java.util.Collection<String> targetSets = (sets == null || sets.isEmpty()) ? ALL_SETS : sets;
        try (Game g = new Game()) {
            Player p1 = new Player(g, "asd", new String[0]);
            Player p2 = new Player(g, "asd", new String[0]);
            g.addPlayers(p1, p2);
            for (String setCode : targetSets) {
                getClassesInPackage("com.visitor.sets." + setCode).stream()
                        .filter(s -> !com.visitor.game.TransformCatalog.isTransformDestination(setCode + "." + s))
                        .forEach(s -> cards.add(createCardDirect(g, p1.getId(), setCode + "." + s)));
            }
            return cards;
        }
    }

    public static Types.SelectFromType zoneToSelectFromType (Base.Zone zone){
        switch (zone) {
            case Deck:
                return Types.SelectFromType.LIST;
            case Hand:
                return Types.SelectFromType.HAND;
            case Play:
            case Play_With_Player:
            case Both_Play:
            case Both_Play_With_Players:
            case Players:
                return Types.SelectFromType.PLAY;
            case Discard_Pile:
                return Types.SelectFromType.DISCARD_PILE;
            case Stack:
                return Types.SelectFromType.STACK;
            default:
                return Types.SelectFromType.NOTYPE;
        }
    }

}
