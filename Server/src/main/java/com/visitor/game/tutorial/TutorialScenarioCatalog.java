package com.visitor.game.tutorial;

import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.Knowledge;
import com.visitor.protocol.Types.Phase;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Authoritative immutable catalog of all 7 OMEN interactive tutorial chapters
 * grounded in {@code Guides/omen_cards.json} and {@code Guides/docs/INTERACTIVE_TUTORIAL_DESIGN.md}.
 */
public final class TutorialScenarioCatalog {

    public static final String CH1_BASICS = "tutorial.ch1_basics";
    public static final String CH2_RESOURCES = "tutorial.ch2_resources";
    public static final String CH3_CARD_TYPES = "tutorial.ch3_card_types";
    public static final String CH4_COMBAT = "tutorial.ch4_combat";
    public static final String CH5_TRANSFORM = "tutorial.ch5_transform";
    public static final String CH6_VICTORY = "tutorial.ch6_victory";
    public static final String CH7_SKIRMISH = "tutorial.ch7_skirmish";

    /** All 31 approved cards referenced across the 7-chapter curriculum (verified against omen_cards.json). */
    public static final List<String> CURRICULUM_CARD_IDS = Collections.unmodifiableList(Arrays.asList(
            "base.TacticalBriefing",
            "base.CinderMilitant",
            "base.Sentry",
            "base.ExplosiveShot",
            "base.IncendiaryDoctrine",
            "base.BarricadeVolley",
            "base.ShockRaiders",
            "base.MobileFortress",
            "base.ProtectiveField",
            "base.DiscardedSpecimen",
            "base.MutagenicSerum",
            "base.ReconstitutedSpecimen",
            "base.FieldObserver",
            "base.AcceleratedCalibration",
            "base.ASoulforaSoul",
            "base.PactKeeper",
            "base.ProbabilityEngine",
            "base.OracleofSingularity",
            "base.ClandestineOrdnanceShop",
            "base.DoomsdayArsenal",
            "set2.Bloodrunner",
            "base.TotalInsurrection",
            "base.TheUnifiedTheorem",
            "base.TheFinalEvolution",
            "base.TheGreatOffering",
            "base.TotalContainmentMandate",
            "base.DoctrineofOrder",
            "base.JustWar",
            "base.BreachCell",
            "base.SecurityOfficer",
            "base.CombatRetrofit"
    ));

    public static final class ScenarioDefinition {
        public final String scenarioId;
        public final int chapterIndex;
        public final String chapterTitle;
        public final String opponentName;
        public final boolean strictSteps;
        public final List<String> playerDeck;
        public final List<String> opponentDeck;
        public final int playerOpeningDraw;
        public final int opponentOpeningDraw;
        public final BiConsumer<Game, UUID> checkpointSetup;
        public final List<TutorialStep> steps;

        public ScenarioDefinition(String scenarioId,
                                  int chapterIndex,
                                  String chapterTitle,
                                  String opponentName,
                                  boolean strictSteps,
                                  List<String> playerDeck,
                                  List<String> opponentDeck,
                                  int playerOpeningDraw,
                                  int opponentOpeningDraw,
                                  BiConsumer<Game, UUID> checkpointSetup,
                                  List<TutorialStep> steps) {
            this.scenarioId = scenarioId;
            this.chapterIndex = chapterIndex;
            this.chapterTitle = chapterTitle;
            this.opponentName = opponentName;
            this.strictSteps = strictSteps;
            this.playerDeck = Collections.unmodifiableList(playerDeck);
            this.opponentDeck = Collections.unmodifiableList(opponentDeck);
            this.playerOpeningDraw = playerOpeningDraw;
            this.opponentOpeningDraw = opponentOpeningDraw;
            this.checkpointSetup = checkpointSetup;
            this.steps = Collections.unmodifiableList(steps);
        }
    }

    private static final Map<String, ScenarioDefinition> SCENARIOS = new LinkedHashMap<>();
    private static final List<ScenarioDefinition> ORDERED;

    static {
        List<ScenarioDefinition> list = Arrays.asList(
                buildChapter1(),
                buildChapter2(),
                buildChapter3(),
                buildChapter4(),
                buildChapter5(),
                buildChapter6(),
                buildChapter7()
        );
        for (ScenarioDefinition def : list) {
            SCENARIOS.put(def.scenarioId, def);
        }
        ORDERED = Collections.unmodifiableList(list);
    }

    private TutorialScenarioCatalog() {}

    public static List<ScenarioDefinition> allScenarios() {
        return ORDERED;
    }

    public static int chapterCount() {
        return ORDERED.size();
    }

    public static ScenarioDefinition getById(String scenarioId) {
        if (scenarioId == null || scenarioId.isBlank()) {
            return ORDERED.get(0);
        }
        ScenarioDefinition found = SCENARIOS.get(scenarioId.trim());
        return found != null ? found : ORDERED.get(0);
    }

    public static boolean contains(String scenarioId) {
        return scenarioId != null && SCENARIOS.containsKey(scenarioId.trim());
    }

    public static String nextScenarioId(String scenarioId) {
        ScenarioDefinition current = getById(scenarioId);
        int idx = ORDERED.indexOf(current);
        if (idx < 0 || idx + 1 >= ORDERED.size()) {
            return null;
        }
        return ORDERED.get(idx + 1).scenarioId;
    }

    public static Set<String> allDeckCardIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (ScenarioDefinition def : ORDERED) {
            ids.addAll(def.playerDeck);
            ids.addAll(def.opponentDeck);
        }
        return Collections.unmodifiableSet(ids);
    }

    // ── Chapter 1: Board, Redraw & Turn Structure ────────────────────────────

    private static ScenarioDefinition buildChapter1() {
        List<String> playerDeck = Arrays.asList(
                "base.TacticalBriefing", "base.CinderMilitant", "base.Sentry",
                "base.ExplosiveShot", "base.TacticalBriefing",
                "base.CinderMilitant", "base.Sentry", "base.ExplosiveShot",
                "base.TacticalBriefing", "base.CinderMilitant"
        );
        List<String> opponentDeck = Arrays.asList(
                "base.Sentry", "base.CinderMilitant", "base.TacticalBriefing",
                "base.Sentry", "base.CinderMilitant",
                "base.TacticalBriefing", "base.Sentry", "base.CinderMilitant"
        );
        List<TutorialStep> steps = Arrays.asList(
                ackStep("ch1_opp_info",
                        "Read the opponent's status",
                        "Each player starts at 30 Health. The top status panel displays your opponent's Health, Essence, persistent Knowledge, Deck, and Discard Pile.",
                        "Tap Continue or the opponent's status panel.",
                        "Bring the opponent's Health to 0—or win via an Alternate Victory condition—to claim the match.",
                        "zone:opponent_info", Collections.emptyList()),
                ackStep("ch1_player_info",
                        "Track your own resources",
                        "Your status panel shows Health, current/max Essence, and persistent Knowledge icons. Your hand at the bottom is private; Deck and Discard counts are public.",
                        "Tap Continue or your status panel.",
                        "You always see your own hand while the opponent's hand remains hidden.",
                        "zone:player_info", Collections.emptyList()),
                new TutorialStep(
                        "ch1_keep",
                        "Opening Redraw: Keep or mulligan",
                        "Matches begin in REDRAW. You may Redraw for one fewer card or Keep a balanced opening hand. This hand has Tactical Briefing, Stormtrooper, and Sentry—keep it.",
                        "Select Keep to lock in your opening hand.",
                        "Both players kept their opening hands. Turn 1 begins!",
                        "Select Keep to accept your starting hand and begin Turn 1.",
                        "button:keep", Collections.emptyList(), false,
                        (g, p, m) -> m.hasKeep(),
                        (g, p) -> g.getPhase() != Phase.REDRAW
                ),
                ackStep("ch1_phases",
                        "Turn-1 no-draw exception & phases",
                        "On Turn 1 the starting player skips the normal draw. Every turn flows through BEGIN → MAIN_BEFORE → ATTACK → ATTACK_PLAY → BLOCK → BLOCK_PLAY → MAIN_AFTER → END.",
                        "Tap Continue or the phase bar.",
                        "Both players can respond during Action windows before the phase advances.",
                        "zone:phase_bar", Collections.emptyList()),
                new TutorialStep(
                        "ch1_pass",
                        "Pass initiative to advance phases",
                        "When you have no more actions in a phase, Pass hands initiative to your opponent. Two consecutive passes resolve the top of the Stack or advance the phase.",
                        "Select Pass to advance from Main Before to Attack.",
                        "Chapter 1 complete! You navigated Redraw, Turn-1 rules, and phase progression.",
                        "Select Pass to advance from Main Before.",
                        "button:pass", Collections.emptyList(), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getPhase() != Phase.MAIN_BEFORE
                )
        );
        return new ScenarioDefinition(
                CH1_BASICS, 1, "Board, Redraw & Turn Structure", "Academy Proctor",
                true, playerDeck, opponentDeck, 5, 5, null, steps
        );
    }

    // ── Chapter 2: Studying, Essence & Persistent Knowledge ──────────────────

    private static ScenarioDefinition buildChapter2() {
        List<String> playerDeck = Arrays.asList(
                "base.CinderMilitant", "base.Sentry", "base.ExplosiveShot",
                "base.TacticalBriefing", "base.CinderMilitant", "base.Sentry"
        );
        List<String> opponentDeck = Arrays.asList(
                "base.Sentry", "base.CinderMilitant", "base.TacticalBriefing",
                "base.Sentry", "base.CinderMilitant", "base.TacticalBriefing"
        );
        BiConsumer<Game, UUID> setup = (game, playerId) -> {
            UUID oppId = game.getOpponentId(playerId);
            game.setTutorialPhase(Phase.MAIN_BEFORE, playerId, playerId, 1);
            game.setTutorialPlayerState(playerId, 30, 1, 1, new CounterMap<>(), 1);
            game.setTutorialPlayerState(oppId, 20, 1, 1, new CounterMap<>(), 1);
            game.placeTutorialCardInHand(playerId, "base.TacticalBriefing");
            game.placeTutorialCardInHand(playerId, "base.CinderMilitant");
            game.placeTutorialCardInHand(playerId, "base.ExplosiveShot");
        };
        List<TutorialStep> steps = Arrays.asList(
                new TutorialStep(
                        "ch2_study_tome",
                        "Study Tactical Briefing",
                        "Once per turn in a Main phase you may Study a card to gain +1 max/current Essence and Knowledge. Tomes like Tactical Briefing leave your hand to grant {R}{R}; studied playable cards stay in hand.",
                        "Study Tactical Briefing from your hand.",
                        "Tactical Briefing left your hand and granted {R}{R} plus +1 Essence (now 2/2)!",
                        "Study Tactical Briefing first to gain {R}{R} Knowledge.",
                        "hand:base.TacticalBriefing", Collections.singletonList("zone:player_info"), false,
                        (g, p, m) -> isStudyOf(g, p, m, "base.TacticalBriefing"),
                        (g, p) -> g.getKnowledgeCount(p, Knowledge.RED) >= 2
                ),
                new TutorialStep(
                        "ch2_play_stormtrooper",
                        "Play Stormtrooper ({1}, {R})",
                        "Play Stormtrooper. It spends 1 Essence (2 → 1) and checks that you have at least {R}. Watch your Knowledge icons—they are NEVER consumed!",
                        "Play Stormtrooper from your hand.",
                        "Stormtrooper is on the Stack. Notice {R}{R} Knowledge is untouched.",
                        "Play Stormtrooper from your hand.",
                        "hand:base.CinderMilitant", Collections.singletonList("zone:play_area"), false,
                        (g, p, m) -> isPlayOf(g, p, m, "base.CinderMilitant"),
                        (g, p) -> g.getStackSize() > 0 || hasCardInPlay(g, p, "base.CinderMilitant")
                ),
                new TutorialStep(
                        "ch2_resolve_stormtrooper",
                        "Resolve Cinder Militant",
                        "Your opponent passed initiative back. Pass to resolve Cinder Militant onto the battlefield with Blitz.",
                        "Select Pass to resolve Cinder Militant.",
                        "Cinder Militant entered play ready to attack, and your {R}{R} Knowledge remained intact!",
                        "Select Pass to resolve Cinder Militant from the Stack.",
                        "button:pass", Collections.singletonList("stack_item"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> hasCardInPlay(g, p, "base.CinderMilitant") && g.getStackSize() == 0
                ),
                ackStep("ch2_persistent_check",
                        "Knowledge is persistent",
                        "Look at your status panel: you spent 1 Essence, yet you STILL have {R}{R} Knowledge. Unlike Essence, Knowledge is a permanent threshold.",
                        "Tap Continue to prove it with a second {R} card.",
                        "Now cast Explosive Shot using the exact same persistent {R}{R} Knowledge.",
                        "zone:player_info", Collections.emptyList()),
                new TutorialStep(
                        "ch2_play_explosive_shot",
                        "Cast Explosive Shot ({1}, {R})",
                        "Play Explosive Shot targeting the opponent. It spends your remaining 1 Essence and reuses your persistent {R} threshold.",
                        "Play Explosive Shot targeting the opponent.",
                        "Explosive Shot is on the Stack—and your {R}{R} Knowledge is still intact!",
                        "Play Explosive Shot and target the opponent.",
                        "hand:base.ExplosiveShot", Collections.singletonList("zone:opponent_info"), false,
                        (g, p, m) -> isPlayOf(g, p, m, "base.ExplosiveShot"),
                        (g, p) -> g.getStackSize() > 0 || g.getPlayerHealth(g.getOpponentId(p)) < 20
                ),
                new TutorialStep(
                        "ch2_resolve_explosive_shot",
                        "Resolve Explosive Shot",
                        "Pass to resolve Explosive Shot from the Stack for 2 damage.",
                        "Select Pass to resolve Explosive Shot.",
                        "Chapter 2 complete! Essence refreshes each turn; Knowledge is persistent forever.",
                        "Select Pass to resolve Explosive Shot.",
                        "button:pass", Collections.singletonList("stack_item"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getPlayerHealth(g.getOpponentId(p)) <= 18 && g.getStackSize() == 0
                )
        );
        return new ScenarioDefinition(
                CH2_RESOURCES, 2, "Studying, Essence & Persistent Knowledge", "Resource Proctor",
                true, playerDeck, opponentDeck, 0, 2, setup, steps
        );
    }

    // ── Chapter 3: Units, Assets, Actions & Fast Timing ──────────────────────

    private static ScenarioDefinition buildChapter3() {
        List<String> playerDeck = Arrays.asList(
                "base.CinderMilitant", "base.ExplosiveShot", "base.IncendiaryDoctrine",
                "base.BarricadeVolley", "base.ShockRaiders", "base.TacticalBriefing"
        );
        List<String> opponentDeck = Arrays.asList(
                "base.Sentry", "base.CinderMilitant", "base.TacticalBriefing",
                "base.Sentry", "base.CinderMilitant", "base.TacticalBriefing"
        );
        BiConsumer<Game, UUID> setup = (game, playerId) -> {
            UUID oppId = game.getOpponentId(playerId);
            game.setTutorialPhase(Phase.MAIN_BEFORE, playerId, playerId, 3);
            game.setTutorialPlayerState(playerId, 30, 7, 7, new CounterMap<>(Knowledge.RED, 2), 0);
            game.setTutorialPlayerState(oppId, 20, 2, 2, new CounterMap<>(Knowledge.YELLOW, 1), 0);
            game.placeTutorialCardInPlay(playerId, "base.CinderMilitant", false, false);
            game.placeTutorialCardInHand(playerId, "base.IncendiaryDoctrine");
            game.placeTutorialCardInHand(playerId, "base.BarricadeVolley");
            game.placeTutorialCardInHand(playerId, "base.ExplosiveShot");
            game.placeTutorialCardInHand(playerId, "base.ShockRaiders");
        };
        List<TutorialStep> steps = Arrays.asList(
                new TutorialStep(
                        "ch3_play_asset",
                        "Deploy a Slow Asset: Incendiary Doctrine",
                        "Assets are non-combat permanents with ongoing effects. Incendiary Doctrine deals 1 damage whenever an allied unit attacks. Slow cards require your Main phase and an empty Stack.",
                        "Play Incendiary Doctrine from your hand.",
                        "Incendiary Doctrine entered the Stack.",
                        "Play Incendiary Doctrine from your hand.",
                        "hand:base.IncendiaryDoctrine", Collections.singletonList("zone:play_area"), false,
                        (g, p, m) -> isPlayOf(g, p, m, "base.IncendiaryDoctrine"),
                        (g, p) -> g.getStackSize() > 0 || hasCardInPlay(g, p, "base.IncendiaryDoctrine")
                ),
                new TutorialStep(
                        "ch3_resolve_asset",
                        "Resolve Incendiary Doctrine",
                        "Pass to resolve Incendiary Doctrine onto your Asset row.",
                        "Select Pass to resolve the Stack.",
                        "Incendiary Doctrine is now active on your Asset row!",
                        "Select Pass to resolve Incendiary Doctrine.",
                        "button:pass", Collections.singletonList("stack_item"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> hasCardInPlay(g, p, "base.IncendiaryDoctrine") && g.getStackSize() == 0
                ),
                new TutorialStep(
                        "ch3_play_slow_action",
                        "Cast a Slow Action: Barricade Volley",
                        "Actions are one-shot effects that go to Discard after resolving. Cast Barricade Volley (Slow Action) to place it on the Stack.",
                        "Play Barricade Volley from your hand.",
                        "Barricade Volley is now waiting on the Stack.",
                        "Play Barricade Volley from your hand.",
                        "hand:base.BarricadeVolley", Collections.singletonList("zone:play_area"), false,
                        (g, p, m) -> isPlayOf(g, p, m, "base.BarricadeVolley"),
                        (g, p) -> g.getStackSize() > 0
                ),
                new TutorialStep(
                        "ch3_respond_fast_action",
                        "Respond with a Fast Action (LIFO Stack)",
                        "Fast is an independent supertype on Fast Actions and Fast Units. While Barricade Volley is still on the Stack, cast Fast Action Explosive Shot targeting the opponent!",
                        "Play Explosive Shot targeting the opponent while Barricade Volley is on the Stack.",
                        "Explosive Shot sits ABOVE Barricade Volley. The Stack resolves Last-In, First-Out!",
                        "Cast Fast Action Explosive Shot targeting the opponent before passing.",
                        "hand:base.ExplosiveShot", Collections.singletonList("zone:opponent_info"), false,
                        (g, p, m) -> isPlayOf(g, p, m, "base.ExplosiveShot"),
                        (g, p) -> g.getStackSize() >= 2
                ),
                new TutorialStep(
                        "ch3_resolve_top",
                        "Resolve the top of the Stack first",
                        "Pass to resolve Explosive Shot FIRST (2 damage), leaving Barricade Volley underneath.",
                        "Select Pass to resolve Explosive Shot.",
                        "Explosive Shot resolved first (2 damage)! Now Barricade Volley is on top.",
                        "Select Pass to resolve Explosive Shot on top of the Stack.",
                        "button:pass", Collections.singletonList("stack_item"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getStackSize() == 1 && g.getPlayerHealth(g.getOpponentId(p)) <= 18
                ),
                new TutorialStep(
                        "ch3_resolve_bottom",
                        "Resolve Barricade Volley",
                        "Pass once more to resolve Barricade Volley for 1 damage (1 allied unit in play).",
                        "Select Pass to resolve Barricade Volley.",
                        "Barricade Volley resolved and both Actions moved to your Discard Pile.",
                        "Select Pass to resolve Barricade Volley.",
                        "button:pass", Collections.singletonList("stack_item"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getStackSize() == 0 && g.getPlayerHealth(g.getOpponentId(p)) <= 17
                ),
                ackStep("ch3_fast_unit_note",
                        "Fast Units share Fast timing",
                        "Shock Raiders in your hand is a Fast Unit—like Fast Actions, Fast Units can be played whenever you have initiative, even in combat or on your opponent's turn!",
                        "Tap Continue to finish Chapter 3.",
                        "Chapter 3 complete! You mastered Units, Assets, Slow/Fast Actions, and LIFO Stack resolution.",
                        "hand:base.ShockRaiders", Collections.emptyList())
        );
        return new ScenarioDefinition(
                CH3_CARD_TYPES, 3, "Units, Assets, Actions & Fast Timing", "Tactics Proctor",
                true, playerDeck, opponentDeck, 0, 2, setup, steps
        );
    }

    // ── Chapter 4: Combat, Shields & Combat Tricks ───────────────────────────

    private static ScenarioDefinition buildChapter4() {
        List<String> playerDeck = Arrays.asList(
                "base.Sentry", "base.ProtectiveField", "base.MobileFortress",
                "base.DoctrineofOrder", "base.Sentry", "base.ProtectiveField"
        );
        List<String> opponentDeck = Arrays.asList(
                "base.CinderMilitant", "base.ShockRaiders", "base.TacticalBriefing",
                "base.CinderMilitant", "base.ShockRaiders", "base.TacticalBriefing"
        );
        BiConsumer<Game, UUID> setup = (game, playerId) -> {
            UUID oppId = game.getOpponentId(playerId);
            game.setTutorialPhase(Phase.MAIN_BEFORE, playerId, playerId, 3);
            game.setTutorialPlayerState(playerId, 20, 2, 2, new CounterMap<>(Knowledge.YELLOW, 2), 0);
            game.setTutorialPlayerState(oppId, 15, 2, 2, new CounterMap<>(Knowledge.RED, 2), 0);
            game.placeTutorialCardInPlay(playerId, "base.Sentry", false, false);
            game.placeTutorialCardInPlay(playerId, "base.MobileFortress", false, false);
            game.placeTutorialCardInHand(playerId, "base.ProtectiveField");
            game.placeTutorialCardInPlay(oppId, "base.CinderMilitant", false, false);
        };
        List<TutorialStep> steps = Arrays.asList(
                new TutorialStep(
                        "ch4_enter_attack",
                        "Advance to Combat",
                        "Mobile Fortress (0/5, Shield 5) has Defender so it guards your board and cannot attack. Sentry (1/1, Shield 1) is ready to attack!",
                        "Select Pass to enter the Attack phase.",
                        "You are now in the Attack phase.",
                        "Select Pass to enter the Attack phase.",
                        "button:pass", Collections.singletonList("play:base.Sentry"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getPhase() == Phase.ATTACK
                ),
                new TutorialStep(
                        "ch4_declare_attack",
                        "Declare Sentry as an attacker",
                        "Select Sentry and confirm attackers. Attacking with Blitz units works immediately; other units wait one turn after entering play.",
                        "Declare Sentry as your attacker.",
                        "Sentry is attacking! Pass in Attack Play to let the opponent declare blockers.",
                        "Select Sentry as your attacker and confirm.",
                        "play:base.Sentry", Collections.singletonList("button:declare_attackers"), false,
                        (g, p, m) -> m.hasSelectAttackers() && m.getSelectAttackers().getAttackersCount() == 1
                                && matchesCardInZone(g, p, Base.Zone.Play, m.getSelectAttackers().getAttackers(0).getAttackerId(), "base.Sentry"),
                        (g, p) -> g.getPhase() == Phase.ATTACK_PLAY
                ),
                new TutorialStep(
                        "ch4_pass_attack_play",
                        "Pass Attack Play to Blocker declaration",
                        "Pass in Attack Play. Your opponent will block Sentry with their 1/1 Cinder Militant.",
                        "Select Pass to move to the Block step.",
                        "The opponent blocked Sentry with Cinder Militant! Now you have initiative in BLOCK_PLAY.",
                        "Select Pass in Attack Play.",
                        "button:pass", Collections.emptyList(), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getPhase() == Phase.BLOCK_PLAY
                ),
                new TutorialStep(
                        "ch4_combat_trick",
                        "Cast Protective Field in Block Play",
                        "Before combat damage is dealt, BLOCK_PLAY lets you cast Fast combat tricks. Cast Protective Field targeting Sentry to bolster its Shield!",
                        "Play Protective Field targeting Sentry.",
                        "Protective Field is on the Stack targeting Sentry.",
                        "Cast Fast Action Protective Field targeting your Sentry.",
                        "hand:base.ProtectiveField", Collections.singletonList("play:base.Sentry"), false,
                        (g, p, m) -> isPlayOf(g, p, m, "base.ProtectiveField"),
                        (g, p) -> g.getStackSize() > 0
                ),
                new TutorialStep(
                        "ch4_resolve_trick",
                        "Resolve Protective Field",
                        "Pass to resolve Protective Field—Sentry gains +1 Shield (now Shield 2)!",
                        "Select Pass to resolve Protective Field.",
                        "Sentry now has Shield 2! Pass again to resolve combat damage.",
                        "Select Pass to resolve Protective Field from the Stack.",
                        "button:pass", Collections.singletonList("stack_item"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getStackSize() == 0 && g.getPhase() == Phase.BLOCK_PLAY
                ),
                new TutorialStep(
                        "ch4_resolve_combat",
                        "Resolve combat damage",
                        "Pass in Block Play to deal combat damage. Shield absorbs damage before Health—Cinder Militant dies while Sentry survives!",
                        "Select Pass to resolve combat.",
                        "Cinder Militant was defeated while Sentry survived with Shield remaining!",
                        "Select Pass to resolve combat.",
                        "button:pass", Collections.emptyList(), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getPhase() == Phase.MAIN_AFTER && hasCardInPlay(g, p, "base.Sentry")
                ),
                ackStep("ch4_recap",
                        "Shields & Defender mastery",
                        "Shield absorbs damage before Health and refreshes to its printed value at the start of your turn. Defender units like Mobile Fortress protect you from enemy attacks.",
                        "Tap Continue to finish Chapter 4.",
                        "Chapter 4 complete! You mastered combat, Shields, Defender, and BLOCK_PLAY combat tricks.",
                        "play:base.Sentry", Collections.emptyList())
        );
        return new ScenarioDefinition(
                CH4_COMBAT, 4, "Combat, Shields & Combat Tricks", "Vanguard Proctor",
                true, playerDeck, opponentDeck, 0, 2, setup, steps
        );
    }

    // ── Chapter 5: Transform & Five-Faction Identity ─────────────────────────

    private static ScenarioDefinition buildChapter5() {
        List<String> playerDeck = Arrays.asList(
                "base.DiscardedSpecimen", "base.MutagenicSerum", "base.FieldObserver",
                "base.AcceleratedCalibration", "base.ASoulforaSoul", "base.PactKeeper"
        );
        List<String> opponentDeck = Arrays.asList(
                "base.Sentry", "base.CinderMilitant", "base.ProbabilityEngine",
                "base.ClandestineOrdnanceShop", "base.Sentry", "base.CinderMilitant"
        );
        BiConsumer<Game, UUID> setup = (game, playerId) -> {
            UUID oppId = game.getOpponentId(playerId);
            game.setTutorialPhase(Phase.MAIN_BEFORE, playerId, playerId, 3);
            game.setTutorialPlayerState(playerId, 25, 2, 2, new CounterMap<>(Knowledge.GREEN, 2), 0);
            game.setTutorialPlayerState(oppId, 20, 2, 2, new CounterMap<>(Knowledge.BLUE, 1), 0);
            game.placeTutorialCardInPlay(playerId, "base.DiscardedSpecimen", false, false);
            game.placeTutorialCardInHand(playerId, "base.MutagenicSerum");
        };
        List<TutorialStep> steps = Arrays.asList(
                new TutorialStep(
                        "ch5_cast_serum",
                        "Trigger a live Unit Transform",
                        "Discarded Specimen (2/2, Adapt 1) transforms when its non-temporary Attack reaches 4 or more. Cast Mutagenic Serum targeting Discarded Specimen!",
                        "Play Mutagenic Serum targeting Discarded Specimen.",
                        "Mutagenic Serum is on the Stack targeting Discarded Specimen.",
                        "Cast Mutagenic Serum targeting Discarded Specimen.",
                        "hand:base.MutagenicSerum", Collections.singletonList("play:base.DiscardedSpecimen"), false,
                        (g, p, m) -> isPlayOf(g, p, m, "base.MutagenicSerum"),
                        (g, p) -> g.getStackSize() > 0 || hasCardInPlay(g, p, "base.ReconstitutedSpecimen")
                ),
                new TutorialStep(
                        "ch5_resolve_serum",
                        "Resolve Mutagenic Serum",
                        "Pass to resolve Mutagenic Serum: 1 damage triggers Adapt (+1/+1) and Serum adds +2/+2, raising Discarded Specimen to 5 Attack and qualifying it to Transform!",
                        "Select Pass to resolve Mutagenic Serum.",
                        "Discarded Specimen reached 5 Attack! Pass once more to reach the Transform checkpoint.",
                        "Select Pass to resolve Mutagenic Serum.",
                        "button:pass", Collections.singletonList("stack_item"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getStackSize() == 0
                ),
                new TutorialStep(
                        "ch5_trigger_transform",
                        "Trigger the Transform checkpoint",
                        "Pass to reach the Transform checkpoint—the server converts Discarded Specimen into Reconstituted Specimen (Adapt, Trample) in-place!",
                        "Select Pass to complete the Transform.",
                        "Discarded Specimen transformed live into Reconstituted Specimen!",
                        "Select Pass to complete the Transform checkpoint.",
                        "button:pass", Collections.singletonList("play:base.DiscardedSpecimen"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> hasCardInPlay(g, p, "base.ReconstitutedSpecimen")
                ),
                ackStep("ch5_inspect_transformed",
                        "Transform preserves identity & zone",
                        "Reconstituted Specimen kept the same battlefield slot and gains Trample. Asset Transforms follow clear rules: Asset-to-Unit Transforms (Probability Engine → Oracle of Singularity) enter ready, while Asset-to-Asset Transforms (Weapons Development Facility → Doomsday Arsenal) preserve depletion.",
                        "Tap Continue or Reconstituted Specimen.",
                        "Transform cards never start in decks as their destination form—only via live Transform.",
                        "play:base.ReconstitutedSpecimen", Collections.emptyList()),
                ackStep("ch5_factions",
                        "Five-Faction Identities",
                        "OMEN's five factions each specialize: Ash {R} (Blitz & burn), Aegis {Y} (Shields & Command), Chronos {B} (Forecast & card draw), Chimera {G} (Adapt & Trample), and Pact {P} (sacrifice & Debt).",
                        "Tap Continue to finish Chapter 5.",
                        "Chapter 5 complete! You witnessed live Transform and toured all five factions.",
                        "zone:play_area", Collections.emptyList())
        );
        return new ScenarioDefinition(
                CH5_TRANSFORM, 5, "Transform & Five-Faction Identity", "Bio-Lab Proctor",
                true, playerDeck, opponentDeck, 0, 2, setup, steps
        );
    }

    // ── Chapter 6: Victory, Defeat & Alternate Win Conditions ────────────────

    private static ScenarioDefinition buildChapter6() {
        List<String> playerDeck = Arrays.asList(
                "set2.Bloodrunner", "base.TotalInsurrection", "base.TheUnifiedTheorem",
                "base.TheFinalEvolution", "base.TheGreatOffering", "base.TotalContainmentMandate"
        );
        List<String> opponentDeck = Arrays.asList(
                "base.Sentry", "base.CinderMilitant", "base.TacticalBriefing",
                "base.Sentry", "base.CinderMilitant", "base.TacticalBriefing"
        );
        BiConsumer<Game, UUID> setup = (game, playerId) -> {
            UUID oppId = game.getOpponentId(playerId);
            game.setTutorialPhase(Phase.MAIN_BEFORE, playerId, playerId, 3);
            game.setTutorialPlayerState(playerId, 18, 2, 2,
                    new CounterMap<>(Knowledge.RED, 1).add(Knowledge.PURPLE, 1), 0);
            game.setTutorialPlayerState(oppId, 2, 2, 2, new CounterMap<>(Knowledge.YELLOW, 1), 0);
            game.placeTutorialCardInHand(playerId, "set2.Bloodrunner");
        };
        List<TutorialStep> steps = Arrays.asList(
                new TutorialStep(
                        "ch6_play_bloodrunner",
                        "Deploy Bloodrunner for lethal",
                        "Your opponent is down to 2 Health with no blockers! Play Bloodrunner (2/1, Blitz, {1}{R}{P})—Blitz lets it attack immediately.",
                        "Play Bloodrunner from your hand.",
                        "Bloodrunner is on the Stack.",
                        "Play Bloodrunner from your hand.",
                        "hand:set2.Bloodrunner", Collections.singletonList("zone:play_area"), false,
                        (g, p, m) -> isPlayOf(g, p, m, "set2.Bloodrunner"),
                        (g, p) -> g.getStackSize() > 0 || hasCardInPlay(g, p, "set2.Bloodrunner")
                ),
                new TutorialStep(
                        "ch6_resolve_bloodrunner",
                        "Resolve Bloodrunner",
                        "Pass to resolve Bloodrunner onto the battlefield.",
                        "Select Pass to resolve Bloodrunner.",
                        "Bloodrunner is ready to strike!",
                        "Select Pass to resolve Bloodrunner.",
                        "button:pass", Collections.singletonList("stack_item"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> hasCardInPlay(g, p, "set2.Bloodrunner") && g.getStackSize() == 0
                ),
                new TutorialStep(
                        "ch6_enter_attack",
                        "Win & loss conditions overview",
                        "Besides 0 Health, players lose to Deck Exhaustion, failed Debt repayment, or Clock expiration. Faction Alternate Victory Assets (Total Insurrection, The Unified Theorem, Final Evolution, Great Offering, Total Containment Mandate) settle immediately without response—turn player wins ties!",
                        "Select Pass to enter Attack.",
                        "Now finish the match in combat!",
                        "Select Pass to enter Attack.",
                        "button:pass", Collections.singletonList("zone:opponent_info"), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getPhase() == Phase.ATTACK
                ),
                new TutorialStep(
                        "ch6_attack_lethal",
                        "Attack for lethal damage",
                        "Declare Bloodrunner as an attacker to deal 2 lethal damage!",
                        "Declare Bloodrunner as your attacker.",
                        "Bloodrunner charges in!",
                        "Select Bloodrunner as your attacker and confirm.",
                        "play:set2.Bloodrunner", Collections.singletonList("button:declare_attackers"), false,
                        (g, p, m) -> m.hasSelectAttackers() && m.getSelectAttackers().getAttackersCount() == 1
                                && matchesCardInZone(g, p, Base.Zone.Play, m.getSelectAttackers().getAttackers(0).getAttackerId(), "set2.Bloodrunner"),
                        (g, p) -> g.getPhase() == Phase.ATTACK_PLAY
                ),
                new TutorialStep(
                        "ch6_pass_attack_play",
                        "Proceed to Block",
                        "Pass in Attack Play—the opponent has no blockers.",
                        "Select Pass in Attack Play.",
                        "No blockers declared! One more Pass finishes combat.",
                        "Select Pass in Attack Play.",
                        "button:pass", Collections.emptyList(), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.getPhase() == Phase.BLOCK_PLAY || g.isEnded()
                ),
                new TutorialStep(
                        "ch6_finish_lethal",
                        "Deal lethal combat damage",
                        "Pass in Block Play to deal 2 lethal damage and win the match!",
                        "Select Pass to claim victory.",
                        "Chapter 6 complete! Ready for your Graduation Skirmish in Chapter 7.",
                        "Select Pass in Block Play to deal lethal damage.",
                        "button:pass", Collections.emptyList(), false,
                        (g, p, m) -> m.hasPass(),
                        (g, p) -> g.isEnded()
                )
        );
        return new ScenarioDefinition(
                CH6_VICTORY, 6, "Victory, Defeat & Alternate Win Conditions", "Final Proctor",
                true, playerDeck, opponentDeck, 0, 2, setup, steps
        );
    }

    // ── Chapter 7: Graduation Skirmish (Guided Free-Play) ────────────────────

    private static ScenarioDefinition buildChapter7() {
        List<String> starterDeck = Arrays.asList(
                "base.TacticalBriefing", "base.CinderMilitant", "base.Sentry",
                "base.ExplosiveShot", "base.DoctrineofOrder",
                "base.BreachCell", "base.ProtectiveField", "base.JustWar",
                "base.SecurityOfficer", "base.IncendiaryDoctrine", "base.CombatRetrofit",
                "base.CinderMilitant", "base.Sentry", "base.ExplosiveShot",
                "base.TacticalBriefing", "base.BreachCell", "base.ProtectiveField",
                "base.SecurityOfficer", "base.CombatRetrofit", "base.JustWar",
                "base.CinderMilitant", "base.Sentry", "base.ExplosiveShot",
                "base.IncendiaryDoctrine", "base.BreachCell"
        );
        List<String> aiDeck = Arrays.asList(
                "base.DoctrineofOrder", "base.Sentry", "base.CinderMilitant",
                "base.JustWar", "base.SecurityOfficer",
                "base.TacticalBriefing", "base.Sentry", "base.CinderMilitant",
                "base.BreachCell", "base.ProtectiveField", "base.ExplosiveShot",
                "base.Sentry", "base.CinderMilitant", "base.DoctrineofOrder",
                "base.SecurityOfficer", "base.JustWar", "base.BreachCell",
                "base.Sentry", "base.CinderMilitant", "base.TacticalBriefing"
        );
        BiConsumer<Game, UUID> setup = (game, playerId) -> {
            UUID oppId = game.getOpponentId(playerId);
            game.setTutorialPhase(Phase.MAIN_BEFORE, playerId, playerId, 1);
            game.setTutorialPlayerState(playerId, 20, 1, 1,
                    new CounterMap<>(Knowledge.RED, 1).add(Knowledge.YELLOW, 1), 1);
            game.setTutorialPlayerState(oppId, 12, 1, 1,
                    new CounterMap<>(Knowledge.YELLOW, 1), 1);
        };
        List<TutorialStep> steps = Collections.singletonList(
                new TutorialStep(
                        "ch7_free_play",
                        "Graduation Skirmish",
                        "All rules are live and every legal move is yours! Study to grow Essence and persistent Knowledge, deploy Ash/Aegis Units, use Fast combat tricks, and bring the sparring AI from 12 Health to 0.",
                        "Study a card, deploy units, or attack to win the match.",
                        "Congratulations—you graduated the OMEN Interactive Tutorial!",
                        "",
                        "zone:play_area", Collections.emptyList(), false,
                        (g, p, m) -> true,
                        (g, p) -> g.isEnded()
                )
        );
        return new ScenarioDefinition(
                CH7_SKIRMISH, 7, "Graduation Skirmish (Guided Free-Play)", "Sparring AI",
                false, starterDeck, aiDeck, 5, 5, setup, steps
        );
    }

    // ── Helper Predicates ────────────────────────────────────────────────────

    private static TutorialStep ackStep(String id, String title, String body, String hint,
                                        String feedback, String target, List<String> secondary) {
        return new TutorialStep(
                id, title, body, hint, feedback,
                "Tap Continue or the highlighted area to advance.",
                target, secondary, true,
                (g, p, m) -> false,
                (g, p) -> false
        );
    }

    private static boolean isStudyOf(Game game, UUID playerId, ClientGameMessage msg, String canonicalId) {
        if (!msg.hasStudyCard()) return false;
        return matchesCardInZone(game, playerId, Base.Zone.Hand, msg.getStudyCard().getCardId(), canonicalId);
    }

    private static boolean isPlayOf(Game game, UUID playerId, ClientGameMessage msg, String canonicalId) {
        if (!msg.hasPlayCard()) return false;
        return matchesCardInZone(game, playerId, Base.Zone.Hand, msg.getPlayCard().getCardId(), canonicalId);
    }

    private static boolean matchesCardInZone(Game game, UUID playerId, Base.Zone zone,
                                             String cardIdStr, String canonicalId) {
        if (cardIdStr == null || cardIdStr.isBlank()) return false;
        UUID cardId;
        try {
            cardId = UUID.fromString(cardIdStr);
        } catch (IllegalArgumentException e) {
            return false;
        }
        Card card = game.getCard(cardId);
        if (card == null || !playerId.equals(card.controller) || card.zone != zone) {
            return false;
        }
        int dot = canonicalId.indexOf('.');
        String suffix = dot > 0 ? canonicalId.substring(dot + 1) : canonicalId;
        return card.getClass().getSimpleName().equals(suffix);
    }

    private static boolean hasCardInPlay(Game game, UUID playerId, String canonicalId) {
        Player player = game.getPlayerView(playerId);
        if (player == null) return false;
        return TutorialStep.findByCanonicalId(player.playArea, canonicalId) != null;
    }
}
