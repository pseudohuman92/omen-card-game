package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Scores draft picks for card quality, mana curve, removal/unit balance, and Knowledge
 * consistency, and constructs focused 30–40 card draft decks from the 40-card drafted pool.
 *
 * <p>Records every offered card, waits through five rounds before committing, then selects
 * the strongest two- or three-color palette from offers and existing picks.
 */
public final class DraftAi {
    /** Selectable profile for paired Draft AI quality benchmarking. */
    public enum StrategyProfile {
        /** Original pre-OMEN-AI-002 heuristic baseline (all 40 cards played as-is). */
        BASELINE,
        /** Upgraded OMEN-aware Draft AI with curve/removal/pip valuation and 30-card deck building. */
        IMPROVED
    }

    public static final int MIN_DRAFT_DECK_SIZE = 30;
    public static final int MAX_DRAFT_DECK_SIZE = 40;
    private static final int PACKS_BEFORE_COMMITMENT = 5;
    private static final Types.Knowledge[] COLORS = {
            Types.Knowledge.PURPLE, Types.Knowledge.GREEN, Types.Knowledge.RED,
            Types.Knowledge.BLUE, Types.Knowledge.YELLOW};

    private final StrategyProfile profile;
    private final List<Card> seen = new ArrayList<>();
    private final Set<UUID> seenIds = new HashSet<>();
    private EnumSet<Types.Knowledge> committedColors = EnumSet.noneOf(Types.Knowledge.class);
    // Round indices are zero-based; -1 denotes an unseen round.
    private int lastRoundSeen = -1;
    private int packsSeen;

    public DraftAi() {
        this(StrategyProfile.IMPROVED);
    }

    public DraftAi(StrategyProfile profile) {
        this.profile = profile == null ? StrategyProfile.IMPROVED : profile;
    }

    public StrategyProfile getProfile() {
        return profile;
    }

    public Card choose(List<Card> offer, List<Card> drafted, int roundIndex) {
        // A round presents the same pack twice; count it once even when choose is
        // called for both pick opportunities.
        if (offer.isEmpty()) throw new IllegalArgumentException("Draft offer is empty");
        if (roundIndex != lastRoundSeen) {
            lastRoundSeen = roundIndex;
            packsSeen++;
        }
        for (Card card : offer) {
            if (seenIds.add(card.getId())) seen.add(card);
        }
        // The fifth pack is completed before the sixth round begins.
        if (roundIndex >= PACKS_BEFORE_COMMITMENT && packsSeen >= PACKS_BEFORE_COMMITMENT
                && committedColors.isEmpty()) {
            committedColors = choosePalette(drafted);
        }

        Card best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Card card : offer) {
            double score = profile == StrategyProfile.BASELINE
                    ? baselinePickScore(card, drafted)
                    : improvedPickScore(card, drafted);
            if (score > bestScore) {
                best = card;
                bestScore = score;
            }
        }
        return best;
    }

    public int getPacksSeen() {
        return packsSeen;
    }

    public Set<Types.Knowledge> getCommittedColors() {
        return EnumSet.copyOf(committedColors);
    }

    /**
     * Construct a focused 30-card draft deck (or {@code pool.size()} if smaller) from a drafted pool.
     * In {@link StrategyProfile#BASELINE}, returns the full pool unchanged (40 cards).
     */
    public List<Card> buildDeck(List<Card> pool) {
        return buildDeck(pool, MIN_DRAFT_DECK_SIZE);
    }

    /**
     * Construct a draft deck of {@code targetSize} cards (clamped to {@code [30, 40]} when pool allows)
     * maximizing on-color playability, curve smoothness, unit density, removal, and card quality.
     */
    public List<Card> buildDeck(List<Card> pool, int targetSize) {
        if (pool == null || pool.isEmpty()) return new ArrayList<>();
        if (profile == StrategyProfile.BASELINE || pool.size() <= MIN_DRAFT_DECK_SIZE) {
            return new ArrayList<>(pool);
        }

        int desired = Math.max(MIN_DRAFT_DECK_SIZE, Math.min(MAX_DRAFT_DECK_SIZE, Math.min(targetSize, pool.size())));

        // Choose the best 2-color (or 3-color if needed) palette specifically for this final pool.
        EnumSet<Types.Knowledge> deckPalette = chooseFinalDeckPalette(pool, desired);

        List<Card> remaining = new ArrayList<>(pool);
        List<Card> selected = new ArrayList<>(desired);

        int[] curveCounts = new int[4]; // [0]: <=2, [1]: 3, [2]: 4, [3]: 5+
        int unitsSelected = 0;
        int removalSelected = 0;
        Map<Types.Knowledge, Integer> colorSupply = new EnumMap<>(Types.Knowledge.class);

        // Ideal targets for a 30-card OMEN draft deck (scaled proportionally if desired > 30).
        double scale = desired / 30.0;
        int targetLow = (int) Math.round(9 * scale);   // 1-2 cost
        int targetThree = (int) Math.round(8 * scale); // 3 cost
        int targetFour = (int) Math.round(7 * scale);  // 4 cost
        int targetHigh = (int) Math.round(6 * scale);  // 5+ cost
        int targetUnits = (int) Math.round(18 * scale);

        while (selected.size() < desired && !remaining.isEmpty()) {
            int bestIdx = 0;
            double bestScore = Double.NEGATIVE_INFINITY;

            for (int i = 0; i < remaining.size(); i++) {
                Card card = remaining.get(i);
                double score = deckInclusionScore(
                        card, deckPalette, curveCounts, unitsSelected, removalSelected,
                        colorSupply, targetLow, targetThree, targetFour, targetHigh, targetUnits);
                if (score > bestScore) {
                    bestScore = score;
                    bestIdx = i;
                }
            }

            Card chosen = remaining.remove(bestIdx);
            selected.add(chosen);

            Types.CardP details = chosen.toCardMessage().build();
            int bucket = curveBucket(parseCost(details.getPlayable().getCost()));
            curveCounts[bucket]++;
            if (details.getTypesList().contains("Unit")) unitsSelected++;
            if (isRemoval(details)) removalSelected++;
            for (Types.Knowledge k : colors(chosen)) {
                colorSupply.merge(k, 1, Integer::sum);
            }
            for (Types.Knowledge k : studyColors(chosen)) {
                colorSupply.merge(k, 1, Integer::sum);
            }
        }
        return selected;
    }

    /** Build a validated {@code count;set.CardName} decklist array from the drafted pool. */
    public String[] buildDecklist(List<Card> pool) {
        return toDecklistArray(buildDeck(pool, MIN_DRAFT_DECK_SIZE));
    }

    /** Convert any card list into sorted {@code count;set.CardName} decklist format. */
    public static String[] toDecklistArray(List<Card> cards) {
        TreeMap<String, Integer> counts = new TreeMap<>();
        for (Card c : cards) {
            String fullName = c.getClass().getName();
            String prefix = "com.visitor.sets.";
            String identifier = fullName.startsWith(prefix)
                    ? fullName.substring(prefix.length())
                    : fullName;
            counts.merge(identifier, 1, Integer::sum);
        }
        List<String> lines = new ArrayList<>(counts.size());
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            lines.add(entry.getValue() + ";" + entry.getKey());
        }
        return lines.toArray(new String[0]);
    }

    // =========================================================================
    // Palette Commitment & Deck Palette Selection
    // =========================================================================

    private EnumSet<Types.Knowledge> choosePalette(List<Card> drafted) {
        EnumSet<Types.Knowledge> best = EnumSet.noneOf(Types.Knowledge.class);
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int first = 0; first < COLORS.length; first++) {
            for (int second = first + 1; second < COLORS.length; second++) {
                EnumSet<Types.Knowledge> pair = EnumSet.of(COLORS[first], COLORS[second]);
                double pairScore = profile == StrategyProfile.BASELINE
                        ? baselinePaletteScore(pair, drafted)
                        : improvedPaletteScore(pair, drafted);
                if (pairScore > bestScore) {
                    best = pair;
                    bestScore = pairScore;
                }
                for (int third = second + 1; third < COLORS.length; third++) {
                    EnumSet<Types.Knowledge> trio = EnumSet.copyOf(pair);
                    trio.add(COLORS[third]);
                    double trioScore = profile == StrategyProfile.BASELINE
                            ? baselinePaletteScore(trio, drafted)
                            : improvedPaletteScore(trio, drafted);
                    if (trioScore > bestScore) {
                        best = trio;
                        bestScore = trioScore;
                    }
                }
            }
        }
        return best;
    }

    private EnumSet<Types.Knowledge> chooseFinalDeckPalette(List<Card> pool, int desiredSize) {
        EnumSet<Types.Knowledge> best = EnumSet.noneOf(Types.Knowledge.class);
        double bestScore = Double.NEGATIVE_INFINITY;

        for (int first = 0; first < COLORS.length; first++) {
            for (int second = first + 1; second < COLORS.length; second++) {
                EnumSet<Types.Knowledge> pair = EnumSet.of(COLORS[first], COLORS[second]);
                double score = scoreFinalPalette(pair, pool, desiredSize);
                if (score > bestScore) {
                    best = pair;
                    bestScore = score;
                }
                for (int third = second + 1; third < COLORS.length; third++) {
                    EnumSet<Types.Knowledge> trio = EnumSet.copyOf(pair);
                    trio.add(COLORS[third]);
                    double trioScore = scoreFinalPalette(trio, pool, desiredSize);
                    if (trioScore > bestScore) {
                        best = trio;
                        bestScore = trioScore;
                    }
                }
            }
        }
        return best.isEmpty() && !committedColors.isEmpty() ? EnumSet.copyOf(committedColors) : best;
    }

    private double scoreFinalPalette(Set<Types.Knowledge> palette, List<Card> pool, int desiredSize) {
        List<Double> onColorQualities = new ArrayList<>();
        int onColorUnits = 0;
        int onColorEarly = 0;
        for (Card c : pool) {
            if (palette.containsAll(colors(c))) {
                Types.CardP d = c.toCardMessage().build();
                onColorQualities.add(improvedCardValue(c, d));
                if (d.getTypesList().contains("Unit")) onColorUnits++;
                if (parseCost(d.getPlayable().getCost()) <= 3) onColorEarly++;
            }
        }
        onColorQualities.sort(Comparator.reverseOrder());

        // Consistency bonus for tight 2-color deck when we have enough playables!
        double score = palette.size() == 2 ? 12.0 : 0.0;
        if (!committedColors.isEmpty() && committedColors.containsAll(palette)) {
            score += 2.0;
        }
        int take = Math.min(desiredSize, onColorQualities.size());
        for (int i = 0; i < take; i++) {
            score += onColorQualities.get(i);
        }
        // Heavy penalty if palette doesn't even have enough on-color cards to fill the deck!
        int deficit = Math.max(0, desiredSize - onColorQualities.size());
        score -= deficit * 14.0;
        score += Math.min(onColorUnits, 18) * 0.6;
        score += Math.min(onColorEarly, 14) * 0.45;
        return score;
    }

    private double improvedPaletteScore(Set<Types.Knowledge> palette, List<Card> drafted) {
        // Strong 2-color preference for Knowledge consistency unless 3rd color adds major power.
        double score = palette.size() == 2 ? 15.0 : 0.0;
        int onColorUnits = 0;
        int onColorEarly = 0;
        for (Card card : drafted) {
            Types.CardP details = card.toCardMessage().build();
            double quality = improvedCardValue(card, details);
            if (palette.containsAll(colors(card))) {
                score += quality * 1.9;
                if (details.getTypesList().contains("Unit")) onColorUnits++;
                if (parseCost(details.getPlayable().getCost()) <= 3) onColorEarly++;
                if (palette.size() >= 3 && totalPips(card) >= 2) {
                    score -= (totalPips(card) - 1) * 1.1;
                }
            } else {
                score -= quality * 0.95;
            }
            score += matchingColors(palette, studyColors(card)) * 2.6;
        }
        score += Math.min(onColorUnits, 6) * 0.8 + Math.min(onColorEarly, 5) * 0.6;
        for (Card card : seen) {
            if (palette.containsAll(colors(card))) {
                score += improvedCardValue(card, card.toCardMessage().build()) * 0.14;
            }
            score += matchingColors(palette, studyColors(card)) * 0.25;
        }
        return score;
    }

    private double baselinePaletteScore(Set<Types.Knowledge> palette, List<Card> drafted) {
        double score = palette.size() == 2 ? 4.0 : 0.0;
        for (Card card : drafted) {
            double quality = baselineQuality(card);
            score += palette.containsAll(colors(card)) ? quality * 1.8 : -quality * 0.9;
            score += matchingColors(palette, studyColors(card)) * 2.0;
        }
        for (Card card : seen) {
            if (palette.containsAll(colors(card))) score += baselineQuality(card) * 0.12;
            score += matchingColors(palette, studyColors(card)) * 0.2;
        }
        return score;
    }

    // =========================================================================
    // Pick Scoring (Improved vs Baseline)
    // =========================================================================

    private double improvedPickScore(Card card, List<Card> drafted) {
        Types.CardP details = card.toCardMessage().build();
        double score = improvedCardValue(card, details);
        int cost = parseCost(details.getPlayable().getCost());
        boolean isUnit = details.getTypesList().contains("Unit");
        boolean removal = isRemoval(details);

        // Track current drafted curve & unit/removal composition.
        int[] curve = new int[4];
        int unitCount = 0;
        int removalCount = 0;
        for (Card c : drafted) {
            Types.CardP p = c.toCardMessage().build();
            curve[curveBucket(parseCost(p.getPlayable().getCost()))]++;
            if (p.getTypesList().contains("Unit")) unitCount++;
            if (isRemoval(p)) removalCount++;
        }

        // Dynamic curve adjustments relative to current draft progress.
        int bucket = curveBucket(cost);
        int totalDrafted = drafted.size();
        if (bucket == 0) { // 1-2 drop
            if (curve[0] < Math.max(3, (int) (totalDrafted * 0.30))) score += 1.6;
        } else if (bucket == 1) { // 3 drop
            if (curve[1] < Math.max(3, (int) (totalDrafted * 0.26))) score += 1.1;
        } else if (bucket == 3) { // 5+ drop
            score -= Math.max(0, cost - 4) * 0.55;
            if (curve[3] >= Math.max(4, (int) (totalDrafted * 0.22))) score -= 2.2;
        }

        // Maintain healthy Unit density (~55-65%) and prioritize premium removal.
        if (isUnit) {
            if (totalDrafted >= 4 && unitCount * 10 < totalDrafted * 6) score += 1.5;
            if (cost <= 3 && curve[0] + curve[1] < Math.max(4, totalDrafted / 2)) score += 1.0;
        } else if (removal) {
            score += removalCount < 6 ? 1.8 : 0.6;
        } else if (totalDrafted >= 8 && unitCount * 10 < totalDrafted * 5) {
            score -= 1.2; // Avoid non-removal spell glut when low on units.
        }

        // Knowledge pip consistency & faction commitment.
        Set<Types.Knowledge> required = colors(card);
        int pips = totalPips(card);
        if (pips >= 3) score -= (pips - 2) * 0.85;

        if (!committedColors.isEmpty()) {
            int outside = 0;
            for (Types.Knowledge color : required) {
                if (!committedColors.contains(color)) outside++;
            }
            score += outside == 0 ? 10.0 : -34.0 * outside;
            Set<Types.Knowledge> produces = studyColors(card);
            int useful = matchingColors(committedColors, produces);
            score += useful * 2.4 - (produces.size() - useful) * 1.8;
        } else {
            EnumSet<Types.Knowledge> pickedColors = EnumSet.noneOf(Types.Knowledge.class);
            for (Card picked : drafted) pickedColors.addAll(colors(picked));
            if (!required.isEmpty() && pickedColors.containsAll(required)) score += 1.4;
            EnumSet<Types.Knowledge> combined = EnumSet.copyOf(pickedColors);
            combined.addAll(required);
            if (combined.size() > 2) score -= (combined.size() - 2) * 2.2;
            if (combined.size() > 3) score -= (combined.size() - 3) * 5.0;
            score -= Math.max(0, required.size() - 1) * 0.9;
        }
        return score;
    }

    private double deckInclusionScore(
            Card card,
            Set<Types.Knowledge> palette,
            int[] curveCounts,
            int unitsSelected,
            int removalSelected,
            Map<Types.Knowledge, Integer> colorSupply,
            int targetLow,
            int targetThree,
            int targetFour,
            int targetHigh,
            int targetUnits) {
        Types.CardP details = card.toCardMessage().build();
        double score = improvedCardValue(card, details);

        Set<Types.Knowledge> required = colors(card);
        int outside = 0;
        for (Types.Knowledge k : required) {
            if (!palette.contains(k)) outside++;
        }
        if (outside > 0) {
            score -= 40.0 * outside;
        } else {
            score += 12.0;
        }

        // Curve-slot filling bonus & overflow penalty.
        int cost = parseCost(details.getPlayable().getCost());
        int bucket = curveBucket(cost);
        int[] targets = {targetLow, targetThree, targetFour, targetHigh};
        if (curveCounts[bucket] < targets[bucket]) {
            score += 2.2;
        } else {
            score -= (curveCounts[bucket] - targets[bucket] + 1) * 1.1;
        }

        boolean isUnit = details.getTypesList().contains("Unit");
        if (isUnit) {
            score += unitsSelected < targetUnits ? 1.8 : -0.6;
        } else if (isRemoval(details)) {
            score += removalSelected < 7 ? 2.0 : 0.4;
        }

        // Reward cards that supply underrepresented palette colors for studying.
        for (Types.Knowledge k : required) {
            if (palette.contains(k) && colorSupply.getOrDefault(k, 0) < 8) {
                score += 0.9;
            }
        }
        for (Types.Knowledge k : studyColors(card)) {
            if (palette.contains(k)) score += 1.4;
        }
        return score;
    }

    private double baselinePickScore(Card card, List<Card> drafted) {
        Types.CardP details = card.toCardMessage().build();
        double score = baselineQuality(card);
        int cost = parseCost(details.getPlayable().getCost());
        score -= Math.max(0, cost - 3) * 0.45;
        if (details.getTypesList().contains("Unit") && cost <= 3) {
            long cheapUnits = drafted.stream().filter(c -> {
                Types.CardP p = c.toCardMessage().build();
                return p.getTypesList().contains("Unit") && parseCost(p.getPlayable().getCost()) <= 3;
            }).count();
            if (cheapUnits * 3 < drafted.size() + 1) score += 1.2;
        }

        Set<Types.Knowledge> required = colors(card);
        if (!committedColors.isEmpty()) {
            int outside = 0;
            for (Types.Knowledge color : required) {
                if (!committedColors.contains(color)) outside++;
            }
            score += outside == 0 ? 8.0 : -30.0 * outside;
            Set<Types.Knowledge> produces = studyColors(card);
            int useful = matchingColors(committedColors, produces);
            score += useful * 2.0 - (produces.size() - useful) * 1.5;
        } else {
            EnumSet<Types.Knowledge> pickedColors = EnumSet.noneOf(Types.Knowledge.class);
            for (Card picked : drafted) pickedColors.addAll(colors(picked));
            if (!required.isEmpty() && pickedColors.containsAll(required)) score += 1.0;
            EnumSet<Types.Knowledge> combined = EnumSet.copyOf(pickedColors);
            combined.addAll(required);
            if (combined.size() > 3) score -= (combined.size() - 3) * 6.0;
            score -= Math.max(0, required.size() - 1) * 0.6;
        }
        return score;
    }

    // =========================================================================
    // Card Quality & Classification Helpers
    // =========================================================================

    static double improvedCardValue(Card card, Types.CardP details) {
        int cost = parseCost(details.getPlayable().getCost());
        double score = 1.4 + AiStrategy.effectScore(details.getDescription()) * 0.55;

        if (details.getTypesList().contains("Unit") && details.hasDamagable() && details.getDamagable().hasCombat()) {
            Types.Combat c = details.getDamagable().getCombat();
            double totalStats = c.getAttack() + c.getHealth() + c.getShield() * 0.75;
            double statEfficiency = 1.8 + c.getAttack() * 1.10 + c.getHealth() * 0.75 + c.getShield() * 0.50
                    - cost * 0.72;
            // Penalize inefficient high-cost bodies whose raw stat budget falls below 2.0 * cost
            // (prevents 5-cost 3/5 traps from out-scoring efficient early/mid-curve units).
            if (cost >= 4 && totalStats < cost * 2.0) {
                statEfficiency -= (cost * 2.0 - totalStats) * 0.85;
            }
            score += Math.max(0.8, statEfficiency);
            score += keywordDraftBonus(details);
        } else {
            score -= cost * 0.35;
            if (details.getTypesList().contains("Asset")) {
                score += 1.5;
                if (details.hasTransforming()) score += 1.8;
            }
        }
        // Narrow tribal/keyword build-around lords (e.g. "allied units with Blitz" on a below-rate body)
        // underperform in Limited unless supported by a dedicated pool.
        if (isNarrowKeywordPayoff(details)) {
            score -= 1.8;
        }
        // Set 2 dual-color hybrid payoff bonus (stronger rate on gold cards)
        if (colors(card).size() == 2) {
            score += 0.85;
        }
        if (isRemoval(details)) score += 2.2;
        if (isCardAdvantage(details)) score += 1.6;
        return score;
    }

    private static boolean isNarrowKeywordPayoff(Types.CardP details) {
        String text = details.getDescription() == null ? "" : details.getDescription().toLowerCase(Locale.ROOT);
        boolean blitzLord = (text.contains("unit with blitz") || text.contains("units with blitz"))
                && !details.getAbilityKeywordsList().contains("Blitz");
        return blitzLord;
    }

    private static double keywordDraftBonus(Types.CardP details) {
        double bonus = 0.0;
        Set<String> all = new HashSet<>(details.getAbilityKeywordsList());
        if (details.hasDamagable() && details.getDamagable().hasCombat()) {
            all.addAll(details.getDamagable().getCombat().getCombatAbilitiesList());
        }
        if (all.contains("Evasive")) bonus += 2.0;
        if (all.contains("Unblockable")) bonus += 2.3;
        if (all.contains("Deadly")) bonus += 1.8;
        if (all.contains("FirstStrike")) bonus += 1.4;
        if (all.contains("Trample")) bonus += 1.2;
        if (all.contains("Drain") || all.contains("Lifelink")) bonus += 1.4;
        if (all.contains("Retaliate")) bonus += 1.2;
        if (all.contains("Killer")) bonus += 1.8;
        if (all.contains("Command")) bonus += 1.6;
        if (all.contains("Transform") || details.hasTransforming()) bonus += 1.5;
        if (all.contains("Vigilance")) bonus += 1.0;
        if (all.contains("Blitz")) bonus += 0.9;
        // Set 2 / Balance-pass interaction keywords
        if (all.contains("Shrapnel")) bonus += 1.45;
        for (Types.KeywordP kw : details.getNumberedKeywordsList()) {
            String kname = kw.getName();
            if ("Shrapnel".equalsIgnoreCase(kname)) bonus += 1.1 + kw.getValue() * 0.45;
            else if ("Mobilize".equalsIgnoreCase(kname)) bonus += 0.9 + kw.getValue() * 0.4;
            else if ("Command".equalsIgnoreCase(kname)) bonus += 0.8 + kw.getValue() * 0.35;
        }
        String text = details.getDescription() == null ? "" : details.getDescription().toLowerCase(Locale.ROOT);
        if (text.contains("lien")) bonus += 1.25;
        if (text.contains("lockdown")) bonus += 1.35;
        if (text.contains("displace")) bonus += 1.50;
        return bonus;
    }

    private static boolean isRemoval(Types.CardP details) {
        String text = details.getDescription() == null ? "" : details.getDescription().toLowerCase(Locale.ROOT);
        boolean hardRemoval = text.contains("destroy") || text.contains("kill")
                || text.contains("banish") || text.contains("exile")
                || text.contains("return to hand") || text.contains("return target")
                || text.contains("displace") || text.contains("lockdown")
                || details.getAbilityKeywordsList().contains("Killer");
        if (hardRemoval) return true;
        // Only classify damage text as unit removal when it can actually hit units
        // (not face-only pings like "deal 1 damage to your opponent").
        boolean dealsUnitDamage = (text.contains("damage to target")
                || text.contains("damage to any")
                || text.contains("damage to each enemy")
                || text.contains("damage to all")
                || text.contains("damage to an enemy unit")
                || text.contains("damage to a unit"));
        return dealsUnitDamage;
    }

    private static boolean isCardAdvantage(Types.CardP details) {
        String text = details.getDescription() == null ? "" : details.getDescription().toLowerCase(Locale.ROOT);
        return text.contains("draw") || text.contains("search your deck")
                || text.contains("forecast") || text.contains("insight") || text.contains("lien");
    }

    private static int curveBucket(int cost) {
        if (cost <= 2) return 0;
        if (cost == 3) return 1;
        if (cost == 4) return 2;
        return 3;
    }

    private static int totalPips(Card card) {
        int sum = 0;
        for (Map.Entry<Types.Knowledge, Integer> e : card.knowledge.entrySet()) {
            if (e.getKey() != Types.Knowledge.NONE && e.getValue() != null && e.getValue() > 0) {
                sum += e.getValue();
            }
        }
        return sum;
    }

    public static Set<Types.Knowledge> colors(Card card) {
        EnumSet<Types.Knowledge> colors = EnumSet.noneOf(Types.Knowledge.class);
        for (Types.Knowledge color : card.knowledge.keySet()) {
            if (color != Types.Knowledge.NONE && card.knowledge.get(color) > 0) colors.add(color);
        }
        return colors;
    }

    private static Set<Types.Knowledge> studyColors(Card card) {
        EnumSet<Types.Knowledge> colors = EnumSet.noneOf(Types.Knowledge.class);
        if (!card.types.contains(Card.CardType.Tome)) return colors;
        if (card.text.contains("{P}")) colors.add(Types.Knowledge.PURPLE);
        if (card.text.contains("{G}")) colors.add(Types.Knowledge.GREEN);
        if (card.text.contains("{R}")) colors.add(Types.Knowledge.RED);
        if (card.text.contains("{B}")) colors.add(Types.Knowledge.BLUE);
        if (card.text.contains("{Y}")) colors.add(Types.Knowledge.YELLOW);
        return colors;
    }

    private static int matchingColors(Set<Types.Knowledge> palette, Set<Types.Knowledge> other) {
        int count = 0;
        for (Types.Knowledge color : other) {
            if (palette.contains(color)) count++;
        }
        return count;
    }

    private static double baselineQuality(Card card) {
        return AiStrategy.cardValue(card.toCardMessage().build());
    }

    private static int parseCost(String cost) {
        try {
            return Math.max(0, Integer.parseInt(cost));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    /**
     * Builds a focused 30-card Sealed deck from a 60-card canonical Sealed pool
     * ({@code "qty;set.CardName"} entries) using {@link DraftAi} color/curve valuation.
     */
    public static String[] buildSealedDeck(List<String> poolEntries) {
        if (poolEntries == null || poolEntries.isEmpty()) {
            return new String[0];
        }
        com.visitor.game.parts.Game dummy = new com.visitor.game.parts.Game();
        Player p1 = new Player(dummy, "SealedBuilder", new String[0]);
        Player p2 = new Player(dummy, "SealedOpponent", new String[0]);
        dummy.addPlayers(p1, p2);
        dummy.stopActiveClock();
        p1.clock.interrupt();
        p2.clock.interrupt();
        UUID owner = p1.getId();
        List<Card> poolCards = new ArrayList<>();
        for (String line : poolEntries) {
            if (line == null || line.isBlank()) continue;
            String[] parts = line.split(";", -1);
            if (parts.length != 2) continue;
            int qty = Integer.parseInt(parts[0].trim());
            String cardId = parts[1].trim();
            for (int i = 0; i < qty; i++) {
                Card c = com.visitor.helpers.HelperFunctions.createCard(dummy, owner, cardId);
                if (c != null) {
                    poolCards.add(c);
                }
            }
        }
        DraftAi builder = new DraftAi(StrategyProfile.IMPROVED);
        List<Card> built = builder.buildDeck(poolCards);
        Map<String, Integer> counts = new TreeMap<>();
        for (Card c : built) {
            String pkg = c.getClass().getPackageName();
            String setCode = pkg.substring(pkg.lastIndexOf('.') + 1);
            counts.merge(setCode + "." + c.getClass().getSimpleName(), 1, Integer::sum);
        }
        String[] out = new String[counts.size()];
        int idx = 0;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            out[idx++] = e.getValue() + ";" + e.getKey();
        }
        return out;
    }
}
