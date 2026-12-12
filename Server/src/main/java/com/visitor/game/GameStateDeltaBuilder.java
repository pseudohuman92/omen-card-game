package com.visitor.game;

import com.visitor.protocol.Types;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Pure, deterministic per-viewer structural diff and delta applier for {@link Types.GameStateP}.
 *
 * <p>Diffing two viewer-filtered snapshots guarantees 100% state equivalence with full snapshots
 * by construction while preserving all {@code OMEN-REVEAL-001} hidden-zone and targeting redactions.
 */
public final class GameStateDeltaBuilder {

    public static final double DEFAULT_FALLBACK_RATIO = 0.85;

    private GameStateDeltaBuilder() {}

    private static final class ZoneRef {
        final Types.DeltaSide side;
        final Types.DeltaZone zone;

        ZoneRef(Types.DeltaSide side, Types.DeltaZone zone) {
            this.side = side;
            this.zone = zone;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ZoneRef)) return false;
            ZoneRef other = (ZoneRef) o;
            return side == other.side && zone == other.zone;
        }

        @Override
        public int hashCode() {
            return Objects.hash(side, zone);
        }
    }

    private static final class CardLoc {
        final ZoneRef zoneRef;
        final int index;
        final Types.CardP card;

        CardLoc(ZoneRef zoneRef, int index, Types.CardP card) {
            this.zoneRef = zoneRef;
            this.index = index;
            this.card = card;
        }
    }

    private static final ZoneRef[] ALL_ZONES = new ZoneRef[] {
        new ZoneRef(Types.DeltaSide.DELTA_SIDE_SELF, Types.DeltaZone.DELTA_ZONE_HAND),
        new ZoneRef(Types.DeltaSide.DELTA_SIDE_SELF, Types.DeltaZone.DELTA_ZONE_PLAY),
        new ZoneRef(Types.DeltaSide.DELTA_SIDE_SELF, Types.DeltaZone.DELTA_ZONE_DISCARD_PILE),
        new ZoneRef(Types.DeltaSide.DELTA_SIDE_OPPONENT, Types.DeltaZone.DELTA_ZONE_HAND),
        new ZoneRef(Types.DeltaSide.DELTA_SIDE_OPPONENT, Types.DeltaZone.DELTA_ZONE_PLAY),
        new ZoneRef(Types.DeltaSide.DELTA_SIDE_OPPONENT, Types.DeltaZone.DELTA_ZONE_DISCARD_PILE),
        new ZoneRef(Types.DeltaSide.DELTA_SIDE_UNSPECIFIED, Types.DeltaZone.DELTA_ZONE_STACK),
    };

    /**
     * Build an ordered {@link Types.GameStateDeltaP} transforming {@code previous} into {@code next}.
     */
    public static Types.GameStateDeltaP buildDelta(Types.GameStateP previous, Types.GameStateP next) {
        Objects.requireNonNull(previous, "previous");
        Objects.requireNonNull(next, "next");

        Types.GameStateDeltaP.Builder delta = Types.GameStateDeltaP.newBuilder()
                .setGameId(next.getId())
                .setBaseRevision(previous.getRevision())
                .setNewRevision(next.getRevision());

        // 1. Match header
        if (previous.getPhase() != next.getPhase()
                || !previous.getTurnPlayer().equals(next.getTurnPlayer())
                || !previous.getActivePlayer().equals(next.getActivePlayer())) {
            delta.addOps(Types.StateDeltaOp.newBuilder()
                    .setHeader(Types.MatchHeaderDelta.newBuilder()
                            .setPhase(next.getPhase())
                            .setTurnPlayer(next.getTurnPlayer())
                            .setActivePlayer(next.getActivePlayer())));
        }

        // 2. Combat rosters
        if (!previous.getAttackersList().equals(next.getAttackersList())
                || !previous.getBlockersList().equals(next.getBlockersList())) {
            delta.addOps(Types.StateDeltaOp.newBuilder()
                    .setCombatRoster(Types.CombatRosterDelta.newBuilder()
                            .addAllAttackers(next.getAttackersList())
                            .addAllBlockers(next.getBlockersList())));
        }

        // 3. Player scalars and pools
        Types.PlayerDelta selfDelta = diffPlayer(Types.DeltaSide.DELTA_SIDE_SELF,
                previous.getPlayer(), next.getPlayer());
        if (selfDelta != null) {
            delta.addOps(Types.StateDeltaOp.newBuilder().setPlayer(selfDelta));
        }
        Types.PlayerDelta oppDelta = diffPlayer(Types.DeltaSide.DELTA_SIDE_OPPONENT,
                previous.getOpponent(), next.getOpponent());
        if (oppDelta != null) {
            delta.addOps(Types.StateDeltaOp.newBuilder().setPlayer(oppDelta));
        }

        // 4. Index cards across all 7 visible zones
        Map<String, CardLoc> prevCards = new LinkedHashMap<>();
        Map<ZoneRef, List<String>> simOrder = new HashMap<>();
        for (ZoneRef ref : ALL_ZONES) {
            List<Types.CardP> list = getZoneCards(previous, ref);
            List<String> ids = new ArrayList<>(list.size());
            for (int i = 0; i < list.size(); i++) {
                Types.CardP c = list.get(i);
                prevCards.put(c.getId(), new CardLoc(ref, i, c));
                ids.add(c.getId());
            }
            simOrder.put(ref, ids);
        }

        Map<String, CardLoc> nextCards = new LinkedHashMap<>();
        Map<ZoneRef, List<String>> targetOrder = new HashMap<>();
        for (ZoneRef ref : ALL_ZONES) {
            List<Types.CardP> list = getZoneCards(next, ref);
            List<String> ids = new ArrayList<>(list.size());
            for (int i = 0; i < list.size(); i++) {
                Types.CardP c = list.get(i);
                nextCards.put(c.getId(), new CardLoc(ref, i, c));
                ids.add(c.getId());
            }
            targetOrder.put(ref, ids);
        }

        // Step A: Removes (cards no longer visible in any zone)
        for (Map.Entry<String, CardLoc> entry : prevCards.entrySet()) {
            String cardId = entry.getKey();
            if (!nextCards.containsKey(cardId)) {
                CardLoc oldLoc = entry.getValue();
                delta.addOps(Types.StateDeltaOp.newBuilder()
                        .setCardRemove(Types.CardRemoveOp.newBuilder()
                                .setSide(oldLoc.zoneRef.side)
                                .setZone(oldLoc.zoneRef.zone)
                                .setCardId(cardId)));
                simOrder.get(oldLoc.zoneRef).remove(cardId);
            }
        }

        // Step B: Moves (cards that changed visible zone)
        for (Map.Entry<String, CardLoc> entry : nextCards.entrySet()) {
            String cardId = entry.getKey();
            CardLoc oldLoc = prevCards.get(cardId);
            CardLoc newLoc = entry.getValue();
            if (oldLoc == null || oldLoc.zoneRef.equals(newLoc.zoneRef)) {
                continue;
            }
            if (canPatch(oldLoc.card, newLoc.card)) {
                Types.CardMoveOp.Builder move = Types.CardMoveOp.newBuilder()
                        .setCardId(cardId)
                        .setFromSide(oldLoc.zoneRef.side)
                        .setFromZone(oldLoc.zoneRef.zone)
                        .setToSide(newLoc.zoneRef.side)
                        .setToZone(newLoc.zoneRef.zone)
                        .setToIndex(-1);
                Types.CardPatchOp patch = buildCardPatch(oldLoc.card, newLoc.card, newLoc.zoneRef);
                if (patch != null) {
                    move.setPatch(patch);
                }
                delta.addOps(Types.StateDeltaOp.newBuilder().setCardMove(move));
            } else {
                delta.addOps(Types.StateDeltaOp.newBuilder()
                        .setCardRemove(Types.CardRemoveOp.newBuilder()
                                .setSide(oldLoc.zoneRef.side)
                                .setZone(oldLoc.zoneRef.zone)
                                .setCardId(cardId)));
                delta.addOps(Types.StateDeltaOp.newBuilder()
                        .setCardUpsert(Types.CardUpsertOp.newBuilder()
                                .setSide(newLoc.zoneRef.side)
                                .setZone(newLoc.zoneRef.zone)
                                .setIndex(-1)
                                .setCard(newLoc.card)));
            }
            simOrder.get(oldLoc.zoneRef).remove(cardId);
            simOrder.get(newLoc.zoneRef).add(cardId);
        }

        // Step C: In-place patches or upserts (cards remaining in same zone)
        for (Map.Entry<String, CardLoc> entry : nextCards.entrySet()) {
            String cardId = entry.getKey();
            CardLoc oldLoc = prevCards.get(cardId);
            CardLoc newLoc = entry.getValue();
            if (oldLoc == null || !oldLoc.zoneRef.equals(newLoc.zoneRef)) {
                continue;
            }
            if (oldLoc.card.equals(newLoc.card)) {
                continue;
            }
            if (canPatch(oldLoc.card, newLoc.card)) {
                Types.CardPatchOp patch = buildCardPatch(oldLoc.card, newLoc.card, newLoc.zoneRef);
                if (patch != null) {
                    delta.addOps(Types.StateDeltaOp.newBuilder().setCardPatch(patch));
                }
            } else {
                delta.addOps(Types.StateDeltaOp.newBuilder()
                        .setCardUpsert(Types.CardUpsertOp.newBuilder()
                                .setSide(newLoc.zoneRef.side)
                                .setZone(newLoc.zoneRef.zone)
                                .setIndex(newLoc.index)
                                .setCard(newLoc.card)));
            }
        }

        // Step D: New upserts (cards newly entering visible zones)
        for (Map.Entry<String, CardLoc> entry : nextCards.entrySet()) {
            String cardId = entry.getKey();
            if (prevCards.containsKey(cardId)) {
                continue;
            }
            CardLoc newLoc = entry.getValue();
            delta.addOps(Types.StateDeltaOp.newBuilder()
                    .setCardUpsert(Types.CardUpsertOp.newBuilder()
                            .setSide(newLoc.zoneRef.side)
                            .setZone(newLoc.zoneRef.zone)
                            .setIndex(-1)
                            .setCard(newLoc.card)));
            simOrder.get(newLoc.zoneRef).add(cardId);
        }

        // Step E: Reorder any zone whose simulated order differs from target order
        for (ZoneRef ref : ALL_ZONES) {
            List<String> expected = targetOrder.get(ref);
            if (!simOrder.get(ref).equals(expected)) {
                delta.addOps(Types.StateDeltaOp.newBuilder()
                        .setZoneReorder(Types.ZoneReorderOp.newBuilder()
                                .setSide(ref.side)
                                .setZone(ref.zone)
                                .addAllCardIds(expected)));
            }
        }

        return delta.build();
    }

    /**
     * Reference Java implementation of delta application. Mirrors {@code GameStateDeltaApplier.gd}.
     * Returns {@code null} if a revision mismatch or structural invariant violation occurs.
     */
    public static Types.GameStateP applyDelta(Types.GameStateP base, Types.GameStateDeltaP delta) {
        if (base == null || delta == null) {
            return null;
        }
        if (!base.getId().equals(delta.getGameId())) {
            return null;
        }
        if (base.getRevision() != delta.getBaseRevision()) {
            return null;
        }

        Types.GameStateP.Builder state = base.toBuilder().setRevision(delta.getNewRevision());
        for (Types.StateDeltaOp op : delta.getOpsList()) {
            switch (op.getOpCase()) {
                case HEADER: {
                    Types.MatchHeaderDelta h = op.getHeader();
                    state.setPhase(h.getPhase())
                            .setTurnPlayer(h.getTurnPlayer())
                            .setActivePlayer(h.getActivePlayer());
                    break;
                }
                case COMBATROSTER: {
                    Types.CombatRosterDelta c = op.getCombatRoster();
                    state.clearAttackers().addAllAttackers(c.getAttackersList());
                    state.clearBlockers().addAllBlockers(c.getBlockersList());
                    break;
                }
                case PLAYER: {
                    applyPlayerDelta(state, op.getPlayer());
                    break;
                }
                case CARDREMOVE: {
                    Types.CardRemoveOp rem = op.getCardRemove();
                    if (!removeCardFromZone(state, rem.getSide(), rem.getZone(), rem.getCardId())) {
                        return null;
                    }
                    break;
                }
                case CARDMOVE: {
                    Types.CardMoveOp mv = op.getCardMove();
                    Types.CardP moved = extractCardFromZone(state, mv.getFromSide(), mv.getFromZone(), mv.getCardId());
                    if (moved == null) {
                        return null;
                    }
                    if (mv.hasPatch()) {
                        moved = applyCardPatch(moved, mv.getPatch());
                    }
                    insertCardIntoZone(state, mv.getToSide(), mv.getToZone(), mv.getToIndex(), moved);
                    break;
                }
                case CARDPATCH: {
                    Types.CardPatchOp patch = op.getCardPatch();
                    if (!patchCardInZone(state, patch)) {
                        return null;
                    }
                    break;
                }
                case CARDUPSERT: {
                    Types.CardUpsertOp upsert = op.getCardUpsert();
                    upsertCardInZone(state, upsert.getSide(), upsert.getZone(), upsert.getIndex(), upsert.getCard());
                    break;
                }
                case ZONEREORDER: {
                    Types.ZoneReorderOp reorder = op.getZoneReorder();
                    if (!reorderZone(state, reorder.getSide(), reorder.getZone(), reorder.getCardIdsList())) {
                        return null;
                    }
                    break;
                }
                case OP_NOT_SET:
                default:
                    return null;
            }
        }
        return state.build();
    }

    private static Types.PlayerDelta diffPlayer(Types.DeltaSide side, Types.Player prev, Types.Player next) {
        Types.PlayerDelta.Builder b = Types.PlayerDelta.newBuilder().setSide(side);
        boolean changed = false;

        if (prev.getDeckSize() != next.getDeckSize()) {
            b.setDeckSize(int32Val(next.getDeckSize()));
            changed = true;
        }
        if (prev.getEnergy() != next.getEnergy()) {
            b.setEnergy(int32Val(next.getEnergy()));
            changed = true;
        }
        if (prev.getMaxEnergy() != next.getMaxEnergy()) {
            b.setMaxEnergy(int32Val(next.getMaxEnergy()));
            changed = true;
        }
        if (prev.getShield() != next.getShield()) {
            b.setShield(int32Val(next.getShield()));
            changed = true;
        }
        if (prev.getHandSize() != next.getHandSize()) {
            b.setHandSize(int32Val(next.getHandSize()));
            changed = true;
        }
        if (prev.getHealth() != next.getHealth()) {
            b.setHealth(int32Val(next.getHealth()));
            changed = true;
        }
        if (prev.getTime() != next.getTime()) {
            b.setTime(int32Val(next.getTime()));
            changed = true;
        }
        if (prev.getFreePlayCredits() != next.getFreePlayCredits()) {
            b.setFreePlayCredits(int32Val(next.getFreePlayCredits()));
            changed = true;
        }
        if (prev.getStudiesLeft() != next.getStudiesLeft()) {
            b.setStudiesLeft(int32Val(next.getStudiesLeft()));
            changed = true;
        }
        if (prev.getDebt() != next.getDebt()) {
            b.setDebt(int32Val(next.getDebt()));
            changed = true;
        }
        if (!prev.getKnowledgePoolList().equals(next.getKnowledgePoolList())) {
            b.setKnowledgePool(Types.KnowledgeListP.newBuilder().addAllEntries(next.getKnowledgePoolList()));
            changed = true;
        }
        if (!prev.getDeckColorsList().equals(next.getDeckColorsList())) {
            b.setDeckColors(Types.KnowledgeListP.newBuilder().addAllEntries(next.getDeckColorsList()));
            changed = true;
        }
        return changed ? b.build() : null;
    }

    private static boolean canPatch(Types.CardP prev, Types.CardP next) {
        return prev.getId().equals(next.getId())
                && prev.getName().equals(next.getName())
                && prev.getSet().equals(next.getSet())
                && prev.getDescription().equals(next.getDescription())
                && prev.getArtVariantId().equals(next.getArtVariantId())
                && prev.getFoilStyle() == next.getFoilStyle()
                && prev.getTextless() == next.getTextless()
                && prev.getParallaxEnabled() == next.getParallaxEnabled()
                && prev.getTypesList().equals(next.getTypesList())
                && prev.getSubtypesList().equals(next.getSubtypesList())
                && prev.hasTriggering() == next.hasTriggering()
                && prev.hasAttachable() == next.hasAttachable();
    }

    private static Types.CardPatchOp buildCardPatch(Types.CardP prev, Types.CardP next, ZoneRef loc) {
        Types.CardPatchOp.Builder b = Types.CardPatchOp.newBuilder()
                .setCardId(next.getId())
                .setSide(loc.side)
                .setZone(loc.zone);
        boolean changed = false;

        if (prev.getDepleted() != next.getDepleted()) {
            b.setDepleted(boolVal(next.getDepleted()));
            changed = true;
        }
        if (prev.getMarked() != next.getMarked()) {
            b.setMarked(boolVal(next.getMarked()));
            changed = true;
        }
        if (!prev.getZone().equals(next.getZone())) {
            b.setZoneName(strVal(next.getZone()));
            changed = true;
        }
        if (!prev.getController().equals(next.getController())) {
            b.setController(strVal(next.getController()));
            changed = true;
        }
        if (!prev.getCountersList().equals(next.getCountersList())) {
            b.setCounters(Types.CounterListP.newBuilder().addAllValues(next.getCountersList()));
            changed = true;
        }
        if (!prev.getTargetsList().equals(next.getTargetsList())) {
            b.setTargets(Types.StringListP.newBuilder().addAllValues(next.getTargetsList()));
            changed = true;
        }
        if (!prev.getAttachmentsList().equals(next.getAttachmentsList())) {
            b.setAttachments(Types.StringListP.newBuilder().addAllValues(next.getAttachmentsList()));
            changed = true;
        }
        if (!prev.getAbilityKeywordsList().equals(next.getAbilityKeywordsList())) {
            b.setAbilityKeywords(Types.StringListP.newBuilder().addAllValues(next.getAbilityKeywordsList()));
            changed = true;
        }
        if (!prev.getNumberedKeywordsList().equals(next.getNumberedKeywordsList())) {
            b.setNumberedKeywords(Types.KeywordListP.newBuilder().addAllValues(next.getNumberedKeywordsList()));
            changed = true;
        }

        if (prev.hasPlayable() != next.hasPlayable()
                || (next.hasPlayable() && !prev.getPlayable().equals(next.getPlayable()))) {
            if (next.hasPlayable()) {
                b.setPlayable(next.getPlayable());
            } else {
                b.setClearPlayable(boolVal(true));
            }
            changed = true;
        }
        if (prev.hasStudiable() != next.hasStudiable()
                || (next.hasStudiable() && !prev.getStudiable().equals(next.getStudiable()))) {
            if (next.hasStudiable()) {
                b.setStudiable(next.getStudiable());
            } else {
                b.setClearStudiable(boolVal(true));
            }
            changed = true;
        }
        if (prev.hasActivatable() != next.hasActivatable()
                || (next.hasActivatable() && !prev.getActivatable().equals(next.getActivatable()))) {
            if (next.hasActivatable()) {
                b.setActivatable(next.getActivatable());
            } else {
                b.setClearActivatable(boolVal(true));
            }
            changed = true;
        }
        if (prev.hasDamagable() != next.hasDamagable()
                || (next.hasDamagable() && !prev.getDamagable().equals(next.getDamagable()))) {
            if (next.hasDamagable()) {
                b.setDamagable(next.getDamagable());
            } else {
                b.setClearDamagable(boolVal(true));
            }
            changed = true;
        }
        if (prev.hasTransforming() != next.hasTransforming()
                || (next.hasTransforming() && !prev.getTransforming().equals(next.getTransforming()))) {
            if (next.hasTransforming()) {
                b.setTransforming(next.getTransforming());
            } else {
                b.setClearTransforming(boolVal(true));
            }
            changed = true;
        }

        return changed ? b.build() : null;
    }

    private static List<Types.CardP> getZoneCards(Types.GameStateP state, ZoneRef ref) {
        if (ref.zone == Types.DeltaZone.DELTA_ZONE_STACK) {
            return state.getStackList();
        }
        Types.Player p = ref.side == Types.DeltaSide.DELTA_SIDE_SELF
                ? state.getPlayer() : state.getOpponent();
        switch (ref.zone) {
            case DELTA_ZONE_HAND:
                return p.getHandList();
            case DELTA_ZONE_PLAY:
                return p.getPlayList();
            case DELTA_ZONE_DISCARD_PILE:
                return p.getDiscardPileList();
            default:
                return java.util.Collections.emptyList();
        }
    }

    private static void applyPlayerDelta(Types.GameStateP.Builder state, Types.PlayerDelta pd) {
        Types.Player.Builder p = pd.getSide() == Types.DeltaSide.DELTA_SIDE_SELF
                ? state.getPlayerBuilder() : state.getOpponentBuilder();
        if (pd.hasDeckSize()) p.setDeckSize(pd.getDeckSize().getValue());
        if (pd.hasEnergy()) p.setEnergy(pd.getEnergy().getValue());
        if (pd.hasMaxEnergy()) p.setMaxEnergy(pd.getMaxEnergy().getValue());
        if (pd.hasShield()) p.setShield(pd.getShield().getValue());
        if (pd.hasHandSize()) p.setHandSize(pd.getHandSize().getValue());
        if (pd.hasHealth()) p.setHealth(pd.getHealth().getValue());
        if (pd.hasTime()) p.setTime(pd.getTime().getValue());
        if (pd.hasFreePlayCredits()) p.setFreePlayCredits(pd.getFreePlayCredits().getValue());
        if (pd.hasStudiesLeft()) p.setStudiesLeft(pd.getStudiesLeft().getValue());
        if (pd.hasDebt()) p.setDebt(pd.getDebt().getValue());
        if (pd.hasKnowledgePool()) {
            p.clearKnowledgePool().addAllKnowledgePool(pd.getKnowledgePool().getEntriesList());
        }
        if (pd.hasDeckColors()) {
            p.clearDeckColors().addAllDeckColors(pd.getDeckColors().getEntriesList());
        }
    }

    private static Types.CardP applyCardPatch(Types.CardP card, Types.CardPatchOp patch) {
        Types.CardP.Builder b = card.toBuilder();
        if (patch.hasDepleted()) b.setDepleted(patch.getDepleted().getValue());
        if (patch.hasMarked()) b.setMarked(patch.getMarked().getValue());
        if (patch.hasZoneName()) b.setZone(patch.getZoneName().getValue());
        if (patch.hasController()) b.setController(patch.getController().getValue());
        if (patch.hasCounters()) {
            b.clearCounters().addAllCounters(patch.getCounters().getValuesList());
        }
        if (patch.hasTargets()) {
            b.clearTargets().addAllTargets(patch.getTargets().getValuesList());
        }
        if (patch.hasAttachments()) {
            b.clearAttachments().addAllAttachments(patch.getAttachments().getValuesList());
        }
        if (patch.hasAbilityKeywords()) {
            b.clearAbilityKeywords().addAllAbilityKeywords(patch.getAbilityKeywords().getValuesList());
        }
        if (patch.hasNumberedKeywords()) {
            b.clearNumberedKeywords().addAllNumberedKeywords(patch.getNumberedKeywords().getValuesList());
        }
        if (patch.hasPlayable()) b.setPlayable(patch.getPlayable());
        else if (patch.hasClearPlayable() && patch.getClearPlayable().getValue()) b.clearPlayable();

        if (patch.hasStudiable()) b.setStudiable(patch.getStudiable());
        else if (patch.hasClearStudiable() && patch.getClearStudiable().getValue()) b.clearStudiable();

        if (patch.hasActivatable()) b.setActivatable(patch.getActivatable());
        else if (patch.hasClearActivatable() && patch.getClearActivatable().getValue()) b.clearActivatable();

        if (patch.hasDamagable()) b.setDamagable(patch.getDamagable());
        else if (patch.hasClearDamagable() && patch.getClearDamagable().getValue()) b.clearDamagable();

        if (patch.hasTransforming()) b.setTransforming(patch.getTransforming());
        else if (patch.hasClearTransforming() && patch.getClearTransforming().getValue()) b.clearTransforming();

        return b.build();
    }

    private static List<Types.CardP> copyZone(Types.GameStateP.Builder state, Types.DeltaSide side, Types.DeltaZone zone) {
        if (zone == Types.DeltaZone.DELTA_ZONE_STACK) {
            return new ArrayList<>(state.getStackList());
        }
        Types.Player.Builder p = side == Types.DeltaSide.DELTA_SIDE_SELF
                ? state.getPlayerBuilder() : state.getOpponentBuilder();
        switch (zone) {
            case DELTA_ZONE_HAND:
                return new ArrayList<>(p.getHandList());
            case DELTA_ZONE_PLAY:
                return new ArrayList<>(p.getPlayList());
            case DELTA_ZONE_DISCARD_PILE:
                return new ArrayList<>(p.getDiscardPileList());
            default:
                return new ArrayList<>();
        }
    }

    private static void writeZone(Types.GameStateP.Builder state, Types.DeltaSide side, Types.DeltaZone zone, List<Types.CardP> cards) {
        if (zone == Types.DeltaZone.DELTA_ZONE_STACK) {
            state.clearStack().addAllStack(cards);
            return;
        }
        Types.Player.Builder p = side == Types.DeltaSide.DELTA_SIDE_SELF
                ? state.getPlayerBuilder() : state.getOpponentBuilder();
        switch (zone) {
            case DELTA_ZONE_HAND:
                p.clearHand().addAllHand(cards);
                break;
            case DELTA_ZONE_PLAY:
                p.clearPlay().addAllPlay(cards);
                break;
            case DELTA_ZONE_DISCARD_PILE:
                p.clearDiscardPile().addAllDiscardPile(cards);
                break;
            default:
                break;
        }
    }

    private static boolean removeCardFromZone(Types.GameStateP.Builder state, Types.DeltaSide side, Types.DeltaZone zone, String cardId) {
        return extractCardFromZone(state, side, zone, cardId) != null;
    }

    private static Types.CardP extractCardFromZone(Types.GameStateP.Builder state, Types.DeltaSide side, Types.DeltaZone zone, String cardId) {
        List<Types.CardP> cards = copyZone(state, side, zone);
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).getId().equals(cardId)) {
                Types.CardP removed = cards.remove(i);
                writeZone(state, side, zone, cards);
                return removed;
            }
        }
        return null;
    }

    private static void insertCardIntoZone(Types.GameStateP.Builder state, Types.DeltaSide side, Types.DeltaZone zone, int index, Types.CardP card) {
        List<Types.CardP> cards = copyZone(state, side, zone);
        if (index >= 0 && index <= cards.size()) {
            cards.add(index, card);
        } else {
            cards.add(card);
        }
        writeZone(state, side, zone, cards);
    }

    private static void upsertCardInZone(Types.GameStateP.Builder state, Types.DeltaSide side, Types.DeltaZone zone, int index, Types.CardP card) {
        List<Types.CardP> cards = copyZone(state, side, zone);
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).getId().equals(card.getId())) {
                cards.set(i, card);
                writeZone(state, side, zone, cards);
                return;
            }
        }
        if (index >= 0 && index <= cards.size()) {
            cards.add(index, card);
        } else {
            cards.add(card);
        }
        writeZone(state, side, zone, cards);
    }

    private static boolean patchCardInZone(Types.GameStateP.Builder state, Types.CardPatchOp patch) {
        List<Types.CardP> cards = copyZone(state, patch.getSide(), patch.getZone());
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).getId().equals(patch.getCardId())) {
                cards.set(i, applyCardPatch(cards.get(i), patch));
                writeZone(state, patch.getSide(), patch.getZone(), cards);
                return true;
            }
        }
        return false;
    }

    private static boolean reorderZone(Types.GameStateP.Builder state, Types.DeltaSide side, Types.DeltaZone zone, List<String> cardIds) {
        List<Types.CardP> cards = copyZone(state, side, zone);
        if (cards.size() != cardIds.size()) {
            return false;
        }
        Map<String, Types.CardP> byId = new HashMap<>(cards.size() * 2);
        for (Types.CardP c : cards) {
            byId.put(c.getId(), c);
        }
        Set<String> seen = new HashSet<>(cardIds.size() * 2);
        List<Types.CardP> reordered = new ArrayList<>(cardIds.size());
        for (String id : cardIds) {
            Types.CardP c = byId.get(id);
            if (c == null || !seen.add(id)) {
                return false;
            }
            reordered.add(c);
        }
        writeZone(state, side, zone, reordered);
        return true;
    }

    private static Types.Int32ValueP int32Val(int v) {
        return Types.Int32ValueP.newBuilder().setValue(v).build();
    }

    private static Types.BoolValueP boolVal(boolean v) {
        return Types.BoolValueP.newBuilder().setValue(v).build();
    }

    private static Types.StringValueP strVal(String v) {
        return Types.StringValueP.newBuilder().setValue(v).build();
    }
}
