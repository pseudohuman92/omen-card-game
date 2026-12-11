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

    protected GameTestFixture f;
    protected com.visitor.game.parts.DeterministicTestGame g;
    protected Player a;
    protected Player b;

    @Before
    public void setUp() {
        g = new com.visitor.game.parts.DeterministicTestGame();
        f = new GameTestFixture(g);
        a = f.player;
        b = f.opponent;
        g.installSourceOwnedTransforms();
    }

    @After
    public void tearDown() throws Exception {
        f.close();
    }

    protected void fund(Player p, int energy, Types.Knowledge color, int amount) {
        f.fund(p, energy, color, amount);
    }

    protected <T extends Card> T board(T card, Player owner) {
        return f.board(card, owner);
    }

    protected <T extends Card> T discard(T card, Player owner) {
        return f.discard(card, owner);
    }

    protected void resolveTop() {
        f.resolveTop();
    }

    protected Types.TargetSelection selectGroup(Types.Targeting group, UUID... ids) {
        return GameTestFixture.selectGroup(group, ids);
    }

    protected Arraylist<Types.TargetSelection> selections(Types.TargetSelection... items) {
        return GameTestFixture.selections(items);
    }

    protected Types.AttackerAssignment assignAttack(Card attacker, UUID targetId) {
        return GameTestFixture.assignAttack(attacker, targetId);
    }

    protected Types.BlockerAssignment assignBlock(Card blocker, Card attacker) {
        return GameTestFixture.assignBlock(blocker, attacker);
    }

    protected void advanceGlobalTurnAndStart(Player turnOwner) {
        f.advanceGlobalTurnAndStart(turnOwner);
    }

    protected boolean isKillerUsed(UUID cardId) {
        return g.isKillerUsed(cardId);
    }

    protected static Path resolveCataloguePath() {
        Path fromServer = Paths.get("..", "Guides", "omen_cards.json");
        if (Files.exists(fromServer)) return fromServer;
        return Paths.get("Guides", "omen_cards.json");
    }
}
