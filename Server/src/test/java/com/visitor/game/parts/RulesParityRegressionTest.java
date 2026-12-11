package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.card.properties.Playable;
import com.visitor.card.properties.Studiable;
import com.visitor.card.types.Asset;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import com.visitor.sets.MulticolorEffects;
import com.visitor.sets.base.AegisMarshal;
import com.visitor.sets.base.CitadelConstructionSite;
import com.visitor.sets.base.SecurityOfficer;
import com.visitor.sets.base.Stormtrooper;
import com.visitor.sets.base.TheIronCitadel;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.visitor.protocol.Types.Knowledge.YELLOW;
import static org.junit.Assert.*;

/**
 * Consolidated regressions for OMEN-ENGINE-004 spec-vs-code parity fixes:
 * 1. Rule 403.1 / 902.4c: Aegis Asset Transform before refresh and same-turn Iron Citadel trigger.
 * 2. Structured Card.Keyword.Retaliate emission on SecurityOfficer and AegisMarshal.
 * 3. Removal of dead retired Research and Graft runtime hooks while preserving wire compatibility.
 */
public class RulesParityRegressionTest {

    private static void setTurnCount(Game game, int value) throws Exception {
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        turnCount.setInt(game, value);
    }

    @Test
    public void citadelTransformsBeforeRefreshDebtDrawAndTriggersIronCitadelSameTurn() throws Exception {
        List<String> trace = new ArrayList<>();
        Game observed = new Game() {
            @Override
            protected boolean processPendingTransformsAtCheckpoint() {
                boolean hadPending = pendingTransformCount() > 0;
                boolean result = super.processPendingTransformsAtCheckpoint();
                if (hadPending) {
                    trace.add("transform:" + getPlayerEnergy(turnPlayer));
                }
                return result;
            }

            @Override
            protected void onDebtRepaid(UUID playerId, int amount) {
                trace.add("repay:" + amount + ":" + getPlayerEnergy(playerId));
                super.onDebtRepaid(playerId, amount);
            }

            @Override
            public Arraylist<UUID> draw(UUID playerId, int count) {
                trace.add("draw:" + getPlayerEnergy(playerId));
                return super.draw(playerId, count);
            }

            @Override
            public void addShield(UUID targetId, int amount, boolean turnly) {
                if (turnly && amount == 3 && targetId.equals(turnPlayer)) {
                    trace.add("ironCitadelShield:" + getPlayerEnergy(targetId));
                }
                super.addShield(targetId, amount, turnly);
            }

            @Override
            public Arraylist<UUID> selectFromZone(UUID playerId, Zone zone,
                    java.util.function.Predicate<com.visitor.card.properties.Targetable> validTarget,
                    int minCount, int maxCount, String message) {
                Arraylist<UUID> selected = new Arraylist<>();
                for (com.visitor.card.properties.Targetable target : getAllFrom(playerId, zone, validTarget)) {
                    selected.add(target.getId());
                    if (selected.size() >= maxCount) break;
                }
                return selected;
            }
        };

        try (GameTestFixture f = new GameTestFixture(observed)) {
            setTurnCount(observed, 1);
            CitadelConstructionSite site = f.play(new CitadelConstructionSite(observed, f.player.getId()), f.player);
            site.enterPlay();

            // Baseline + 2 complete undamaged intervals -> 2/3.
            for (int i = 0; i < 3; i++) {
                f.setPhase(Types.Phase.END, f.opponent.getId(), f.opponent.getId());
                observed.changePhase();
            }
            assertEquals(2, site.getTransformProgress().total());
            assertTrue(observed.getCard(site.getId()) instanceof CitadelConstructionSite);

            // Prepare Turn 3: spend all energy (0/max), incur 1 Debt, deplete CitadelConstructionSite,
            // and suppress an allied unit with 1 counter.
            f.player.addMaxEnergy(4);
            int expectedMaxEnergy = f.player.getMaxEnergy();
            f.player.removeEnergy(f.player.getEnergy());
            observed.incurDebt(f.player.getId(), 1);
            site.deplete();
            SecurityOfficer ally = f.play(new SecurityOfficer(observed, f.player.getId()), f.player);
            ally.enterPlay();
            MulticolorEffects.suppress(observed, ally.getId(), 1);
            trace.clear();

            f.setPhase(Types.Phase.END, f.opponent.getId(), f.opponent.getId());
            observed.changePhase();

            Card active = observed.getCard(site.getId());
            assertTrue("Site must transform into TheIronCitadel", active instanceof TheIronCitadel);
            assertFalse("Depleted site transforms in Step 1 then readies in Step 2 refresh", active.isDepleted());
            int afterDebt = expectedMaxEnergy - 1;
            assertEquals("Strict Rule 403.1 ordering: transform(pre-refresh 0 energy) -> repay(after refresh) -> draw -> Iron Citadel Step 5 trigger",
                    Arrays.asList("transform:0", "repay:1:" + afterDebt, "draw:" + afterDebt, "ironCitadelShield:" + afterDebt), trace);
            assertFalse("Suppressed ally clears suppression in Step 2 and is readied by Iron Citadel Mobilize 2 in Step 5",
                    ally.isDepleted());
            assertEquals(3, f.player.damagable.getShield());
        }
    }

    @Test
    public void failedDebtOnCitadelTransformTurnEndsBeforeIronCitadelTrigger() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            setTurnCount(f.game, 1);
            CitadelConstructionSite site = f.play(new CitadelConstructionSite(f.game, f.player.getId()), f.player);
            site.enterPlay();

            for (int i = 0; i < 3; i++) {
                f.setPhase(Types.Phase.END, f.opponent.getId(), f.opponent.getId());
                f.game.changePhase();
            }
            assertEquals(2, site.getTransformProgress().total());

            f.game.incurDebt(f.player.getId(), f.player.getMaxEnergy() + 5);
            int shieldBefore = f.player.damagable.getShield();

            f.setPhase(Types.Phase.END, f.opponent.getId(), f.opponent.getId());
            f.game.executeControl(() -> f.game.changePhase())
                    .get(5, java.util.concurrent.TimeUnit.SECONDS);

            assertTrue("Step 1 Transform still completes before Step 3 Debt defeat",
                    f.game.getCard(site.getId()) instanceof TheIronCitadel);
            assertTrue("Step 3 Debt repayment defeats player", f.game.isEnded());
            assertEquals("Step 5 Iron Citadel trigger must not fire after Step 3 defeat",
                    shieldBefore, f.player.damagable.getShield());
        }
    }

    @Test
    public void retaliateKeywordIsDeclaredStructuredAndSerializedOnSecurityOfficerAndAegisMarshal() throws Exception {
        assertFalse("Retaliate is a presence-based keyword, not numbered", Card.Keyword.Retaliate.isNumbered());

        try (GameTestFixture f = new GameTestFixture()) {
            SecurityOfficer officer = f.play(new SecurityOfficer(f.game, f.player.getId()), f.player);
            assertTrue(officer.hasKeyword(Card.Keyword.Retaliate));
            assertEquals(1, officer.getKeywordValue(Card.Keyword.Retaliate));
            assertEquals(Integer.valueOf(1), officer.getKeywords().get(Card.Keyword.Retaliate));
            assertEquals(Integer.valueOf(1), officer.getCombatKeywords().get(Card.Keyword.Retaliate));

            Types.CardP officerWire = Types.CardP.parseFrom(officer.toCardMessage().build().toByteArray());
            assertTrue(officerWire.getAbilityKeywordsList().contains("Retaliate"));
            assertTrue(officerWire.getAbilityKeywordsList().contains("Transform"));
            assertTrue(officerWire.getNumberedKeywordsList().stream()
                    .noneMatch(k -> "Retaliate".equals(k.getName())));

            AegisMarshal marshal = new AegisMarshal(f.game, f.player.getId());
            assertTrue(marshal.hasKeyword(Card.Keyword.Retaliate));
            assertTrue(marshal.hasKeyword(Card.Keyword.Reach));
            assertEquals(1, marshal.getKeywordValue(Card.Keyword.Retaliate));

            Types.CardP marshalWire = Types.CardP.parseFrom(marshal.toCardMessage().build().toByteArray());
            assertTrue(marshalWire.getAbilityKeywordsList().contains("Retaliate"));
            assertTrue(marshalWire.getAbilityKeywordsList().contains("Reach"));
            assertTrue(marshalWire.getNumberedKeywordsList().stream()
                    .noneMatch(k -> "Retaliate".equals(k.getName())));

            // Transforming SecurityOfficer -> AegisMarshal retains structured Retaliate and gains Reach.
            assertTrue(f.game.enqueuePendingTransform(
                    new PendingTransform(officer, "base.SecurityOfficer", "base.AegisMarshal")));
            assertTrue(f.game.processPendingTransformsAtCheckpoint());
            Card transformed = f.game.getCard(officer.getId());
            assertTrue(transformed instanceof AegisMarshal);
            assertTrue(transformed.hasKeyword(Card.Keyword.Retaliate));
            assertTrue(transformed.hasKeyword(Card.Keyword.Reach));
            assertFalse(transformed.hasKeyword(Card.Keyword.Transform));
        }
    }

    @Test
    public void retiredResearchAndGraftKeywordsAndRuntimeHooksAreRemoved() {
        Set<String> keywordNames = Arrays.stream(Card.Keyword.values())
                .map(Enum::name)
                .collect(Collectors.toSet());
        assertFalse("Retired Research keyword must not be declared", keywordNames.contains("Research"));
        assertFalse("Retired Graft keyword must not be declared", keywordNames.contains("Graft"));
        assertTrue("Structured Retaliate keyword must be declared", keywordNames.contains("Retaliate"));

        Set<String> cardMethods = Arrays.stream(Card.class.getDeclaredMethods())
                .map(Method::getName)
                .collect(Collectors.toSet());
        assertFalse("Dead graft() helper must be removed from Card", cardMethods.contains("graft"));
        assertFalse("Dead wasStudiedWithResearchThisTurn() must be removed from Card",
                cardMethods.contains("wasStudiedWithResearchThisTurn"));

        Set<String> playableMethods = Arrays.stream(Playable.class.getDeclaredMethods())
                .map(Method::getName)
                .collect(Collectors.toSet());
        assertFalse("Dead setResearch() must be removed from Playable", playableMethods.contains("setResearch"));

        Set<String> studiableMethods = Arrays.stream(Studiable.class.getDeclaredMethods())
                .map(Method::getName)
                .collect(Collectors.toSet());
        assertFalse("Dead wasResearchedThisTurn() must be removed from Studiable",
                studiableMethods.contains("wasResearchedThisTurn"));
    }

    @Test
    public void ordinaryStudyAndCardWireSerializationRemainIntactWithoutRetiredHooks() throws Exception {
        try (GameTestFixture f = new GameTestFixture()) {
            Card literalTextCard = new Asset(f.game, "Archive Note", 1, new CounterMap<>(YELLOW, 1),
                    "Research 2. Graft: Flavor text only.", f.player.getId()) {};
            assertTrue("Literal Graft/Research text must not synthesize retired keywords",
                    literalTextCard.getKeywords().isEmpty());
            Types.CardP literalWire = Types.CardP.parseFrom(literalTextCard.toCardMessage().build().toByteArray());
            assertEquals("Research 2. Graft: Flavor text only.", literalWire.getDescription());

            SecurityOfficer card = f.hand(new SecurityOfficer(f.game, f.player.getId()), f.player);
            int energyBefore = f.player.getEnergy();
            int maxEnergyBefore = f.player.getMaxEnergy();
            assertTrue(card.canStudy());
            f.game.studyCard(f.player.getId(), card.getId(), true, new CounterMap<>(YELLOW, 1));
            assertEquals(energyBefore + 1, f.player.getEnergy());
            assertEquals(maxEnergyBefore + 1, f.player.getMaxEnergy());
            assertEquals(1, f.player.getKnowledgeCount(YELLOW));
            assertTrue(card.isStudiedThisTurn());
            assertFalse("Studied card cannot be played on the same turn", card.canPlay(false));

            Types.CardP studiedWire = Types.CardP.parseFrom(card.toCardMessage().build().toByteArray());
            assertTrue(studiedWire.hasStudiable());
            assertTrue(studiedWire.getStudiable().getStudied());
            assertFalse(studiedWire.getStudiable().getCanStudy());

            f.player.endTurn();
            f.player.newTurn();
            assertFalse("Ordinary study remains once per game", card.canStudy());
            assertTrue("Studied card becomes playable on subsequent turns", card.canPlay(false));
        }
    }
}
