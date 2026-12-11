package com.visitor.sets;

import com.visitor.game.events.TestFacts;

import com.visitor.sets.base.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.visitor.card.Card;
import com.visitor.card.containers.Damage;
import com.visitor.card.properties.Playable;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Spell;
import com.visitor.game.Draft;
import com.visitor.game.IllegalGameActionException;
import com.visitor.game.PendingTransform;
import com.visitor.game.Player;
import com.visitor.game.TransformCatalog;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Combat;
import com.visitor.game.parts.Game;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.HelperFunctions;
import com.visitor.protocol.Types;
import com.visitor.sets.MulticolorEffects;
import com.visitor.sets.token.UnitToken;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.visitor.card.Card.CardSubtype.Amalgam;
import static com.visitor.card.Card.CardSubtype.Undead;
import static com.visitor.card.Card.CardSubtype.Zombie;
import static com.visitor.card.Card.Keyword.Forecast;
import static com.visitor.card.Card.Keyword.Insight;
import static com.visitor.card.Card.Keyword.Killer;
import static com.visitor.card.Card.Keyword.Regenerate;
import static com.visitor.card.Card.Keyword.Trample;
import static com.visitor.game.parts.Base.Zone.Deck;
import static com.visitor.game.parts.Base.Zone.Discard_Pile;
import static com.visitor.game.parts.Base.Zone.Hand;
import static com.visitor.game.parts.Base.Zone.Play;
import static com.visitor.protocol.Types.Knowledge.BLUE;
import static com.visitor.protocol.Types.Knowledge.GREEN;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
import static com.visitor.protocol.Types.Knowledge.RED;
import static com.visitor.protocol.Types.Knowledge.YELLOW;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Consolidated end-to-end catalogue parity, shared Transform lifecycle, and 2026-12-10
 * approved-ruling regression suite for OMEN-CARDS-001 (scoped strictly to com.visitor.sets).
 */
abstract class OmenCards001TestSupport {

    protected static final class DeterministicGame extends Game {
        private Player primary;
        private Player secondary;

        void bindPlayers(Player primary, Player secondary) {
            this.primary = primary;
            this.secondary = secondary;
        }

        private Player lookupPlayer(UUID playerId) {
            if (primary != null && primary.getId().equals(playerId)) return primary;
            if (secondary != null && secondary.getId().equals(playerId)) return secondary;
            throw new IllegalArgumentException("Unknown player: " + playerId);
        }

        @Override
        public Arraylist<UUID> selectFromZone(
                UUID player,
                Base.Zone zone,
                Predicate<Targetable> valid,
                int min,
                int max,
                String message) {
            Arraylist<UUID> result = new Arraylist<>();
            for (Targetable candidate : getAllFrom(player, zone, valid)) {
                if (result.size() >= max) break;
                result.add(candidate.getId());
            }
            if (result.size() < min) {
                throw new AssertionError("Insufficient valid targets for prompt: " + message);
            }
            return result;
        }

        @Override
        public void forecast(UUID playerId, int count) {
            if (count < 0) throw new IllegalArgumentException("Negative Forecast count");
            com.visitor.game.Deck deck = lookupPlayer(playerId).deck;
            Arraylist<Card> inspected = deck.getFromTop(count);
            if (inspected.isEmpty()) return;
            List<UUID> top = new ArrayList<>();
            for (Card card : inspected) top.add(card.getId());
            deck.reorderForecast(inspected.size(), top, Collections.emptyList());
            onForecastCompleted(playerId, inspected.size(), 0);
        }
    }

    protected GameTestFixture f;
    protected DeterministicGame g;
    protected Player a;
    protected Player b;

    @Before
    public void setUp() {
        g = new DeterministicGame();
        f = new GameTestFixture(g);
        a = f.player;
        b = f.opponent;
        g.bindPlayers(a, b);
        g.installSourceOwnedTransforms();
    }

    @After
    public void tearDown() throws Exception {
        f.close();
    }

    protected void fund(Player p, int energy, Types.Knowledge color, int amount) {
        p.addEnergy(energy, false);
        if (amount > 0) {
            p.knowledgePool.put(color, amount);
        }
    }

    protected <T extends Card> T board(T card, Player owner) {
        f.play(card, owner);
        card.enterPlay();
        g.flushFacts();
        return card;
    }

    protected <T extends Card> T discard(T card, Player owner) {
        card.zone = Discard_Pile;
        owner.discardPile.add(card);
        return card;
    }

    protected void resolveTop() {
        g.pass(b.getId());
        g.pass(a.getId());
    }

    protected Types.TargetSelection selectGroup(Types.Targeting group, UUID... ids) {
        Types.TargetSelection.Builder builder = Types.TargetSelection.newBuilder().setId(group.getId());
        for (UUID id : ids) builder.addTargets(id.toString());
        return builder.build();
    }

    protected Arraylist<Types.TargetSelection> selections(Types.TargetSelection... items) {
        Arraylist<Types.TargetSelection> list = new Arraylist<>();
        list.addAll(Arrays.asList(items));
        return list;
    }

    protected Types.AttackerAssignment assignAttack(Card attacker, UUID targetId) {
        return Types.AttackerAssignment.newBuilder()
                .setAttackerId(attacker.getId().toString())
                .setAttacksTo(targetId.toString())
                .build();
    }

    protected Types.BlockerAssignment assignBlock(Card blocker, Card attacker) {
        return Types.BlockerAssignment.newBuilder()
                .setBlockerId(blocker.getId().toString())
                .setBlockedBy(attacker.getId().toString())
                .build();
    }

    protected void advanceGlobalTurnAndStart(Player turnOwner) throws Exception {
        Field turnCount = Base.class.getDeclaredField("turnCount");
        turnCount.setAccessible(true);
        turnCount.setInt(g, g.currentGlobalTurn() + 1);
        g.publishFact(TestFacts.turnStart(turnOwner.getId()), true);
    }

    @SuppressWarnings("unchecked")
    protected boolean isKillerUsed(UUID cardId) throws Exception {
        Field killerUsedField = Combat.class.getDeclaredField("killerUsed");
        killerUsedField.setAccessible(true);
        Set<UUID> used = (Set<UUID>) killerUsedField.get(g);
        return used.contains(cardId);
    }

    protected static Path resolveCataloguePath() {
        Path fromServer = Paths.get("..", "Guides", "omen_cards.json");
        if (Files.exists(fromServer)) return fromServer;
        return Paths.get("Guides", "omen_cards.json");
    }
}
