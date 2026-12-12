package com.visitor.ai;

import com.visitor.game.AiDeckCatalog;
import com.visitor.game.Deck;
import com.visitor.protocol.Types;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Named deck definition with faction and optional sideboard metadata for deterministic
 * AI-vs-AI simulations (Constructed Bo1/Bo3, Draft, and Sealed).
 * Loads standard {@code .deck} files (such as {@code Client/decks/*.deck}) or canonical
 * {@link AiDeckCatalog} archetypes without hardcoding concrete card class names into
 * core simulation code.
 */
public final class SimulationDeck {
    public static final List<String> ALL_FACTIONS = Collections.unmodifiableList(
            Arrays.asList("Blue", "Green", "Purple", "Red", "Yellow"));

    public final String name;
    public final String faction;
    private final String[] decklist;
    private final String[] sideboard;

    public SimulationDeck(String name, String faction, String[] decklist) {
        this(name, faction, decklist, new String[0]);
    }

    public SimulationDeck(String name, String faction, String[] decklist, String[] sideboard) {
        this.name = Objects.requireNonNull(name, "name").trim();
        this.faction = Objects.requireNonNull(faction, "faction").trim();
        if (this.name.isEmpty()) {
            throw new IllegalArgumentException("Deck name cannot be blank");
        }
        if (this.faction.isEmpty()) {
            throw new IllegalArgumentException("Deck faction cannot be blank");
        }
        if (decklist == null || decklist.length == 0) {
            throw new IllegalArgumentException("Decklist cannot be empty for " + this.name);
        }
        this.decklist = Arrays.copyOf(decklist, decklist.length);
        this.sideboard = sideboard == null ? new String[0] : Arrays.copyOf(sideboard, sideboard.length);
    }

    public static SimulationDeck of(String name, String faction, String[] decklist) {
        return new SimulationDeck(name, faction, decklist, new String[0]);
    }

    public static SimulationDeck of(String name, String faction, String[] decklist, String[] sideboard) {
        return new SimulationDeck(name, faction, decklist, sideboard);
    }

    public static SimulationDeck fromCatalog(AiDeckCatalog.ArchetypeDeck archetype) {
        Objects.requireNonNull(archetype, "archetype");
        String faction = inferFaction(archetype.displayName, archetype.id);
        return new SimulationDeck(archetype.displayName, faction, archetype.mainDeckArray(), archetype.sideboardArray());
    }

    /** Load all 15 canonical AI archetype decks (5 mono-faction + 10 Set 2 dual-faction hybrids) with sideboards. */
    public static List<SimulationDeck> loadAllCatalogArchetypes() {
        return loadCatalogArchetypesForFormat(Types.CardFormat.CARD_FORMAT_EXPANDED_ALL);
    }

    /** Load canonical AI archetype decks legal in {@code format} (5 in SET1_STANDARD, 15 in EXPANDED_ALL). */
    public static List<SimulationDeck> loadCatalogArchetypesForFormat(Types.CardFormat format) {
        List<AiDeckCatalog.ArchetypeDeck> archetypes = AiDeckCatalog.decksForFormat(format);
        List<SimulationDeck> decks = new ArrayList<>(archetypes.size());
        for (AiDeckCatalog.ArchetypeDeck archetype : archetypes) {
            decks.add(fromCatalog(archetype));
        }
        return Collections.unmodifiableList(decks);
    }

    public String[] decklist() {
        return Arrays.copyOf(decklist, decklist.length);
    }

    public String[] sideboard() {
        return Arrays.copyOf(sideboard, sideboard.length);
    }

    public boolean hasSideboard() {
        return sideboard.length > 0;
    }

    public SimulationDeck withDeckAndSideboard(String[] newMain, String[] newSideboard) {
        return new SimulationDeck(this.name, this.faction, newMain, newSideboard);
    }

    /** Load a single {@code .deck} file (first line = name, main entries before {@code # Sideboard}, optional sideboard entries after). */
    public static SimulationDeck loadDeckFile(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        List<String> rawLines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<String> mainEntries = new ArrayList<>();
        List<String> sideboardEntries = new ArrayList<>();
        String deckName = null;
        boolean inSideboard = false;
        for (String line : rawLines) {
            if (line == null) continue;
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            if (trimmed.startsWith("#")) {
                if (trimmed.toLowerCase(Locale.ROOT).contains("sideboard")) {
                    inSideboard = true;
                }
                continue;
            }
            if (deckName == null) {
                deckName = trimmed;
            } else if (inSideboard) {
                sideboardEntries.add(trimmed);
            } else {
                mainEntries.add(trimmed);
            }
        }
        if (deckName == null || mainEntries.isEmpty()) {
            throw new IllegalArgumentException("Invalid .deck file (expected name + entries): " + file);
        }
        String[] entries = mainEntries.toArray(new String[0]);
        String[] sbEntries = sideboardEntries.toArray(new String[0]);
        Deck.validateConstructedDecklist(entries);
        String faction = inferFaction(deckName, file.getFileName().toString());
        return new SimulationDeck(deckName, faction, entries, sbEntries);
    }

    /** Load all {@code *.deck} files in {@code decksDir} in deterministic filename order. */
    public static List<SimulationDeck> loadFactionDecks(Path decksDir) throws IOException {
        Objects.requireNonNull(decksDir, "decksDir");
        if (!Files.isDirectory(decksDir)) {
            throw new IOException("Decks directory does not exist: " + decksDir.toAbsolutePath());
        }
        List<Path> deckFiles = new ArrayList<>();
        try (Stream<Path> stream = Files.list(decksDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".deck"))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .forEach(deckFiles::add);
        }
        List<SimulationDeck> decks = new ArrayList<>(deckFiles.size());
        for (Path file : deckFiles) {
            decks.add(loadDeckFile(file));
        }
        if (decks.isEmpty()) {
            throw new IOException("No .deck files found in " + decksDir.toAbsolutePath());
        }
        return Collections.unmodifiableList(decks);
    }

    /** Discover {@code Client/decks} from repo root, {@code Server/}, or {@code visitor.decks.dir}. */
    public static Path defaultDecksDirectory() {
        String configured = System.getProperty("visitor.decks.dir");
        if (configured != null && !configured.trim().isEmpty()) {
            return Path.of(configured.trim());
        }
        Path[] candidates = new Path[]{
                Path.of("Client", "decks"),
                Path.of("..", "Client", "decks"),
                Path.of("..", "..", "Client", "decks")
        };
        for (Path candidate : candidates) {
            if (Files.isDirectory(candidate)) {
                return candidate.toAbsolutePath().normalize();
            }
        }
        return Path.of("Client", "decks").toAbsolutePath().normalize();
    }

    /** Load the 5 representative mono-faction starter decks from {@link #defaultDecksDirectory()}. */
    public static List<SimulationDeck> loadDefaultFactionDecks() throws IOException {
        Path dir = defaultDecksDirectory();
        List<SimulationDeck> mono = new ArrayList<>(ALL_FACTIONS.size());
        for (String faction : ALL_FACTIONS) {
            Path p = dir.resolve(faction + " Deck.deck");
            if (Files.isRegularFile(p)) {
                mono.add(loadDeckFile(p));
            }
        }
        if (mono.size() == ALL_FACTIONS.size()) {
            return Collections.unmodifiableList(mono);
        }
        List<SimulationDeck> decks = loadFactionDecks(dir);
        Set<String> presentFactions = new LinkedHashSet<>();
        for (SimulationDeck deck : decks) {
            presentFactions.add(deck.faction);
        }
        for (String required : ALL_FACTIONS) {
            if (!presentFactions.contains(required)) {
                throw new IOException("Missing representative deck for faction " + required
                        + " in " + defaultDecksDirectory());
            }
        }
        return decks;
    }

    public static String inferFaction(String deckName, String fileName) {
        String combined = (deckName + " " + fileName).toLowerCase(Locale.ROOT);
        Set<String> matched = new LinkedHashSet<>();
        if (combined.contains("blue") || combined.contains("parallax")) matched.add("Blue");
        if (combined.contains("green") || combined.contains("strain")) matched.add("Green");
        if (combined.contains("purple") || combined.contains("covenant")) matched.add("Purple");
        if (combined.contains("red") || combined.contains("ash")) matched.add("Red");
        if (combined.contains("yellow") || combined.contains("aegis")) matched.add("Yellow");
        if (matched.isEmpty()) {
            return "Mixed";
        }
        return String.join("/", matched);
    }

    @Override
    public String toString() {
        return name + " [" + faction + "]";
    }
}
