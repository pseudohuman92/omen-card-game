package com.visitor.ai;

import com.visitor.game.Deck;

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
 * Named deck definition with faction metadata for deterministic AI-vs-AI simulations.
 * Loads standard {@code .deck} files (such as {@code Client/decks/*.deck}) without
 * hardcoding concrete card class names into core simulation code.
 */
public final class SimulationDeck {
    public static final List<String> ALL_FACTIONS = Collections.unmodifiableList(
            Arrays.asList("Blue", "Green", "Purple", "Red", "Yellow"));

    public final String name;
    public final String faction;
    private final String[] decklist;

    public SimulationDeck(String name, String faction, String[] decklist) {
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
    }

    public static SimulationDeck of(String name, String faction, String[] decklist) {
        return new SimulationDeck(name, faction, decklist);
    }

    public String[] decklist() {
        return Arrays.copyOf(decklist, decklist.length);
    }

    /** Load a single {@code .deck} file (first line = name, remaining lines before {@code # Sideboard} = count;set.Card). */
    public static SimulationDeck loadDeckFile(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        List<String> rawLines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<String> nonEmpty = new ArrayList<>();
        for (String line : rawLines) {
            if (line == null) continue;
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            if (trimmed.startsWith("#")) {
                if (trimmed.toLowerCase(Locale.ROOT).contains("sideboard")) {
                    break;
                }
                continue;
            }
            nonEmpty.add(trimmed);
        }
        if (nonEmpty.size() < 2) {
            throw new IllegalArgumentException("Invalid .deck file (expected name + entries): " + file);
        }
        String deckName = nonEmpty.get(0);
        String[] entries = nonEmpty.subList(1, nonEmpty.size()).toArray(new String[0]);
        Deck.validateConstructedDecklist(entries);
        String faction = inferFaction(deckName, file.getFileName().toString());
        return new SimulationDeck(deckName, faction, entries);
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
        for (String faction : ALL_FACTIONS) {
            if (combined.contains(faction.toLowerCase(Locale.ROOT))) {
                return faction;
            }
        }
        return "Mixed";
    }

    @Override
    public String toString() {
        return name + " [" + faction + "]";
    }
}
