package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.parts.Game;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Real between-game Best-of-3 AI sideboarding engine ({@code OMEN-MODES-001}).
 *
 * <p>Analyzes the opponent's observed game state from the prior game (aggro vs control profile,
 * unit density, asset/shield/removal pressure) and performs matchup-aware swaps between
 * {@code currentMainDeck} and {@code currentSideboard} while strictly preserving
 * {@link Bo3SideboardValidator} invariants (size bounds and exact multiset conservation).
 */
public final class AiSideboarder {

    public static final class SideboardPlan {
        public final List<String> mainDeck;
        public final List<String> sideboard;
        public final int swapsMade;

        public SideboardPlan(List<String> mainDeck, List<String> sideboard, int swapsMade) {
            this.mainDeck = mainDeck;
            this.sideboard = sideboard;
            this.swapsMade = swapsMade;
        }
    }

    private static final class MatchupProfile {
        int observedUnits;
        int observedAssets;
        int observedFastOrSpells;
        int observedShieldedOrHighHp;
        int observedLowCostAggro;

        boolean isAggro() {
            return observedLowCostAggro >= 2 || (observedUnits >= 4 && observedShieldedOrHighHp == 0);
        }

        boolean isAssetHeavy() {
            return observedAssets >= 2;
        }

        boolean isControlOrBig() {
            return observedFastOrSpells >= 2 || observedShieldedOrHighHp >= 2;
        }
    }

    private AiSideboarder() {
    }

    /**
     * Computes a legal between-game sideboard configuration for an AI seat.
     * Performs 1-for-1 swaps (up to 4 cards) when sideboard cards strictly outscore
     * main-deck cards for the observed matchup, always preserving exact multiset conservation.
     */
    public static SideboardPlan chooseSideboard(List<String> currentMain,
                                                List<String> currentSideboard,
                                                Types.GameStateP lastAiSnapshot,
                                                boolean isLimited) {
        if (currentMain == null || currentMain.isEmpty()
                || currentSideboard == null || currentSideboard.isEmpty()) {
            return new SideboardPlan(
                    currentMain == null ? List.of() : List.copyOf(currentMain),
                    currentSideboard == null ? List.of() : List.copyOf(currentSideboard),
                    0);
        }

        MatchupProfile matchup = analyzeOpponent(lastAiSnapshot);
        List<String> mainFlat = expand(currentMain);
        List<String> sideFlat = expand(currentSideboard);
        if (mainFlat.isEmpty() || sideFlat.isEmpty()) {
            return new SideboardPlan(List.copyOf(currentMain), List.copyOf(currentSideboard), 0);
        }

        Game dummy = new Game();
        Player p1 = new Player(dummy, "AiSideboarder", new String[0]);
        Player p2 = new Player(dummy, "Opponent", new String[0]);
        dummy.addPlayers(p1, p2);
        dummy.stopActiveClock();
        p1.clock.interrupt();
        p2.clock.interrupt();
        UUID owner = p1.getId();
        Map<String, Double> scoreCache = new TreeMap<>();

        // Score every distinct card for this matchup
        for (String id : mainFlat) {
            scoreCache.computeIfAbsent(id, k -> matchupCardScore(dummy, owner, k, matchup, isLimited));
        }
        for (String id : sideFlat) {
            scoreCache.computeIfAbsent(id, k -> matchupCardScore(dummy, owner, k, matchup, isLimited));
        }

        // Rank main deck ascending (weakest first, never cutting Tomes if possible) and sideboard descending (strongest first).
        List<Integer> mainIndices = new ArrayList<>();
        for (int i = 0; i < mainFlat.size(); i++) {
            mainIndices.add(i);
        }
        mainIndices.sort(Comparator.comparingDouble(i -> scoreCache.getOrDefault(mainFlat.get(i), 0.0)));

        List<Integer> sideIndices = new ArrayList<>();
        for (int i = 0; i < sideFlat.size(); i++) {
            sideIndices.add(i);
        }
        sideIndices.sort(Comparator.comparingDouble((Integer i) -> scoreCache.getOrDefault(sideFlat.get(i), 0.0)).reversed());

        int maxSwaps = Math.min(4, Math.min(mainIndices.size(), sideIndices.size()));
        int swaps = 0;
        for (int s = 0; s < maxSwaps; s++) {
            int mIdx = mainIndices.get(s);
            int sIdx = sideIndices.get(s);
            String outCard = mainFlat.get(mIdx);
            String inCard = sideFlat.get(sIdx);
            if (outCard.equals(inCard)) continue;
            double outScore = scoreCache.getOrDefault(outCard, 0.0);
            double inScore = scoreCache.getOrDefault(inCard, 0.0);
            // Swap if sideboard card is meaningfully stronger for this matchup (or at least +0.25 better)
            if (inScore > outScore + 0.25) {
                mainFlat.set(mIdx, inCard);
                sideFlat.set(sIdx, outCard);
                swaps++;
            } else {
                break;
            }
        }

        return new SideboardPlan(compact(mainFlat), compact(sideFlat), swaps);
    }

    private static MatchupProfile analyzeOpponent(Types.GameStateP snapshot) {
        MatchupProfile profile = new MatchupProfile();
        if (snapshot == null || !snapshot.hasOpponent()) {
            return profile;
        }
        Types.Player opp = snapshot.getOpponent();
        List<Types.CardP> observed = new ArrayList<>();
        observed.addAll(opp.getPlayList());
        observed.addAll(opp.getDiscardPileList());
        for (Types.CardP card : observed) {
            boolean isUnit = card.getTypesList().contains("Unit");
            boolean isAsset = card.getTypesList().contains("Asset");
            boolean isAction = card.getTypesList().contains("Action");
            if (isUnit) {
                profile.observedUnits++;
                if (card.hasDamagable() && card.getDamagable().hasCombat()) {
                    Types.Combat c = card.getDamagable().getCombat();
                    if (c.getHealth() >= 4 || c.getShield() > 0) {
                        profile.observedShieldedOrHighHp++;
                    }
                }
                int cost = parseCost(card);
                if (cost <= 2) {
                    profile.observedLowCostAggro++;
                }
            }
            if (isAsset) {
                profile.observedAssets++;
            }
            if (isAction) {
                profile.observedFastOrSpells++;
            }
        }
        return profile;
    }

    private static double matchupCardScore(Game dummy, UUID owner, String cardId,
                                           MatchupProfile matchup, boolean isLimited) {
        Card card = HelperFunctions.createCard(dummy, owner, cardId);
        if (card == null) return 0.0;
        Types.CardP proto = card.toCardMessage().build();
        double score = AiStrategy.cardValue(proto);
        String text = (proto.getDescription() == null ? "" : proto.getDescription()).toLowerCase(Locale.ROOT);
        int cost = parseCost(proto);

        // Protect Tomes from being sideboarded out of main decks
        if (card.types.contains(Card.CardType.Tome)) {
            score += 4.5;
        }

        // Against aggro: value cheap removal, sweepers, lifegain/drain, shields, defenders, lockdown
        if (matchup.isAggro()) {
            if (cost <= 2) score += 1.2;
            if (cost >= 6) score -= 1.1;
            if (text.contains("all ") && (text.contains("damage") || text.contains("destroy"))) score += 2.2;
            if (text.contains("heal") || text.contains("drain") || text.contains("shield") || text.contains("lockdown")) {
                score += 1.3;
            }
        }

        // Against asset-heavy opponents: value asset/structural removal & displace
        if (matchup.isAssetHeavy()) {
            if (text.contains("asset") || text.contains("displace") || text.contains("destroy target")) {
                score += 1.8;
            }
        }

        // Against control / big threats: value hard removal, counter/cancel, card draw, big finishers
        if (matchup.isControlOrBig()) {
            if (text.contains("destroy") || text.contains("cancel") || text.contains("draw") || text.contains("lien")) {
                score += 1.6;
            }
            if (cost >= 4) score += 0.6;
        }

        // In Limited (Draft/Sealed), avoid splashing off-color heavy pips unless strong
        if (isLimited && card.knowledge != null && card.knowledge.size() >= 3) {
            score -= 0.8;
        }
        return score;
    }

    private static int parseCost(Types.CardP card) {
        if (!card.hasPlayable()) return 0;
        String raw = card.getPlayable().getCost();
        if (raw == null || raw.isBlank()) return 0;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return 3;
        }
    }

    private static List<String> expand(List<String> entries) {
        List<String> flat = new ArrayList<>();
        for (String line : entries) {
            if (line == null || line.isBlank()) continue;
            String[] parts = line.split(";", -1);
            if (parts.length != 2) continue;
            int qty = Integer.parseInt(parts[0].trim());
            String id = parts[1].trim();
            for (int i = 0; i < qty; i++) {
                flat.add(id);
            }
        }
        return flat;
    }

    private static List<String> compact(List<String> flat) {
        Map<String, Integer> counts = new TreeMap<>();
        for (String id : flat) {
            counts.merge(id, 1, Integer::sum);
        }
        List<String> out = new ArrayList<>(counts.size());
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            out.add(e.getValue() + ";" + e.getKey());
        }
        return out;
    }
}
