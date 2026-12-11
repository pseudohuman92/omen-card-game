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

    public static Runnable runIf(boolean b, Runnable runnable, Runnable elseRun) {
        return () -> {
            if (b) {
                runnable.run();
            } else {
                elseRun.run();
            }
        };
    }

    public static Runnable runIf(boolean b, Runnable runnable) {
        return runIf(b, runnable, () -> {});
    }

    public static Runnable runIfEquals(Object object1, Object object2, Runnable runnable) {
        return runIf(object1.equals(object2), runnable);
    }
    public static void runIfNotNull(Object object, Runnable runnable, Runnable elseRun) {
        if (object != null) {
            runnable.run();
        } else {
            java.util.logging.Logger.getLogger(HelperFunctions.class.getName())
                    .fine(() -> "Skipped null target runnable=" + runnable);
            elseRun.run();
        }
    }

    public static <T> T runIfNotNull(Object object, Supplier<T> supplier, Supplier<T> elseRun) {
        if (object != null) {
            return supplier.get();
        } else {
            java.util.logging.Logger.getLogger(HelperFunctions.class.getName())
                    .fine(() -> "Skipped null target supplier=" + supplier);
            return elseRun.get();
        }
    }

    public static void runIfNotNull(Object object, Runnable runnable) {
        runIfNotNull(object, runnable, () -> {
        });
    }

    public static <T> T runIfNotNull(Object object, Supplier<T> supplier) {
        return runIfNotNull(object, supplier, () -> null);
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
            try (Game g = new Game()) {
                Player p1 = new Player(g, "catalog", new String[0]);
                Player p2 = new Player(g, "catalog", new String[0]);
                g.addPlayers(p1, p2);
                for (String simpleName : getClassesInPackage("com.visitor.sets." + COLLECTION_SET)) {
                    String canonical = COLLECTION_SET + "." + simpleName;
                    map.put(COLLECTION_SET + "." + normalizeCardToken(simpleName), canonical);
                    Card c = createCardDirect(g, p1.getId(), canonical);
                    if (c != null && c.name != null && !c.name.isBlank()) {
                        map.putIfAbsent(COLLECTION_SET + "." + normalizeCardToken(c.name), canonical);
                    }
                }
            }
            cardAliasMap = java.util.Collections.unmodifiableMap(map);
            return cardAliasMap;
        }
    }

    /**
     * Resolves a set-qualified card name (exact class name, case-insensitive class name,
     * or sanitized display-name alias) to its canonical {@code set.ClassName} identifier.
     */
    public static String resolveCardName(String cardName) {
        if (cardName == null || cardName.isBlank()) {
            return cardName;
        }
        try {
            forName("com.visitor.sets." + cardName);
            return cardName;
        } catch (ClassNotFoundException ignored) {
            // Fall through to case-insensitive and display-name alias lookup.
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
        Arraylist<Card> cards = new Arraylist<>();
        try (Game g = new Game()) {
            Player p1 = new Player(g, "asd", new String[0]);
            Player p2 = new Player(g, "asd", new String[0]);
            g.addPlayers(p1, p2);
            getClassesInPackage("com.visitor.sets." + COLLECTION_SET).stream()
                    .filter(s -> !com.visitor.game.TransformCatalog.isTransformDestination(COLLECTION_SET + "." + s))
                    .forEach(s -> cards.add(createCardDirect(g, p1.getId(), COLLECTION_SET + "." + s)));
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
