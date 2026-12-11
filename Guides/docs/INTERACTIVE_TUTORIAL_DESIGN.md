# OMEN Server-Backed Interactive Tutorial — Design Specification

- **Goal:** `OMEN-TUTORIAL-001` (Design Only)
- **Status:** `Draft — Awaiting User Review & Decision Sign-Off (DD-1 through DD-6)`
- **Authorization Boundary:** This document specifies the architecture, curriculum, protocol contract, and phased implementation plan for a server-backed interactive tutorial. **No runtime `Server/`, `Client/`, `Server/src/main/proto/`, or `Scripts/` changes are authorized under `OMEN-TUTORIAL-001`.** Runtime implementation will proceed only after explicit user approval of this specification and its escalated design decisions.
- **Authoritative Sources:** `Guides/omen_cards.json`, `Guides/OMEN_Rules_Reference.md`, `Server/src/main/proto/*.proto`, `Server/src/main/java/com/visitor/server/`, `Client/src/Tutorial/`, `Client/src/GameBoard/GameBoard.gd`.

---

## 1. Audit of Existing Tutorial & Server Match Lifecycle

### 1.1 Existing Client-Simulated Tutorial (`Client/src/Tutorial/`)

The current tutorial (`Client/src/Tutorial/Tutorial.tscn`, `Tutorial.gd`, `TutorialGameSocket.gd`, `TutorialArrowOverlay.gd`) instantiates the real `GameBoard.tscn` scene in `tutorial_mode = true`, but drives it through a hardcoded local dictionary simulation (`TutorialGameSocket.gd` + `CARD_LIBRARY` + `LESSONS`) that synthesizes `GameStateP` protobuf objects on the client without connecting to the Java rules engine.

#### Reusable Client Assets & Hooks
| Component | Location | Reusable Capabilities |
|---|---|---|
| Curved Guide & Combat Arrows | `Client/src/Tutorial/TutorialArrowOverlay.gd` | Draws cubic-Bezier brass guide arrows (`#f1c17b`) from the coach panel to target controls and blue combat-route arrows (`#80bddb`) with glow and arrowheads. Zero simulation coupling. |
| Overlay Layer & Coach Panel | `Client/src/Tutorial/Tutorial.gd` (`_tutorial_layer` layer 200, `_coach_panel`, `_coach_scroll`, `_fit_coach_panel`) | Chapter/step header, prompt title/body, hint box, green feedback / coral nudge line, selected-card details panel, viewport-resize fitting above `GamePhaseIndicator`, and theme styling (`MainTheme.tres`, Barlow fonts, `panel_standard.tres`, primary/secondary buttons). |
| Board Target Registry | `Client/src/Tutorial/Tutorial.gd` (`_register_board_targets`, `_refresh_highlight`, `_refresh_arrow_positions`) | Maps logical target IDs (`opponent_info`, `player_info`, `play_zone`, `stack_item`, `card:<id>`, `unit:<id>`, etc.) to live `GameBoard` `Control` nodes for highlighting and arrow endpoints. |
| Board Input Hooks | `Client/src/GameBoard/GameBoard.gd` (`tutorial_mode`, `_install_tutorial_input_targets`, `_on_tutorial_target_input`, `notify_tutorial_action`) | Captures both desktop left-click and mobile `InputEventScreenTouch` taps (via `TouchInput`) on board zones/panels without breaking normal board layout. |

#### Defects & Non-Reusable Parts in the Current Simulation
1. **Broken Core Rules (Knowledge Subtraction):** `Tutorial.gd` `_pay_card_cost()` decrements `_red_knowledge`, `_yellow_knowledge`, etc. when playing cards. In OMEN, **Knowledge is persistent** and never spent.
2. **Stale Card Data & Retired Terminology:** `CARD_LIBRARY` hardcodes outdated names, types, keywords, and rules text that contradict `Guides/omen_cards.json`:
   - Labels `base.ExplosiveShot` and `base.ProtectiveField` as `"type": "SPELL"` instead of **Fast Action** (`Action` + `Fast` supertype).
   - Gives `base.Sentry` (`Sentry`) the **Vigilance** keyword — Vigilance is explicitly removed from Aegis/Yellow; the approved `base.Sentry` has `Shield 1` and `Command 2: This unit gains +1{A}/+1{H}.`.
   - Uses retired names/texts: `"Blitz Robbers"` (now `base.BlitzRobbers` **Shock Raiders**, `Fast Unit`, Blitz, Transform), `"Fortress"` (now `base.Fortress` **Mobile Fortress**, `{1}, {Use}` Shield 2 + Transform), `"Prefire"` (now `base.Prefire` **Incendiary Doctrine**, cost 3 Asset, triggers on allied unit attacks rather than playing `{R}` cards).
   - `_make_card()` resets `card["shield"] = 0`, silently erasing printed Shield values on `Mobile Fortress` (Shield 5) and `Sentry` (Shield 1).
   - `_play_selected_unit()` marks `base.Stormtrooper` exhausted (`ready = false`) even though it has **Blitz**.
3. **Bypassed Live Board Controls:** `TutorialGameSocket.gd` replaces `GameSocket` and `GameBoard.gd` hides real `_action_buttons` in favor of a synthetic `TutorialSubmit` button, teaching UI flows that diverge from live matches.
4. **Curriculum Gaps:** Omits Opening `REDRAW` (mulligan), Turn-1 no-draw exception, Asset vs. Unit distinction, Slow Action vs. Fast Action timing, Transform (Unit & Asset), five-faction identities, Debt, and non-health win/loss conditions.

### 1.2 Server Match & Protocol Lifecycle Audit

| Layer | Existing Entry Points | Relevant Invariants & Extension Points |
|---|---|---|
| Profile Socket | `GeneralEndpoint.java` (`/profiles/{playerId}`), `ServerSocket.gd` | Handles `ClientMessage.JoinQueue` (with `GameType`), `GetCollection`, and `LoginResponse` (returns active `gameId`/`playerId` for reconnect). |
| Match Coordinator | `GameServer.java` | Owns `ConcurrentMap<UUID, Game> games`. `joinQueue()` dispatches by `Types.GameType`. `registerGame()` publishes `NewGame` with `gameType`, `aiId`, and initial `GameStateP`. `handleGameMessage()` splits control-lane (`Concede`, prompt responses) from action-lane (`PlayCard`, `StudyCard`, `Pass`, `Keep`, `Redraw`, `SelectAttackers`, `SelectBlockers`, `ActivateCard`). |
| Match Sockets | `GameEndpoint.java` (`/games/{playerId}/{gameID}`), `AiEndpoint.java` (`/ai/{playerId}/{gameID}/{aiId}`), `GameSocket.gd` | `AiEndpoint` binds one WebSocket to both `playerId` and `aiId`, intercepting `aiId`-targeted `ServerGameMessage`s to schedule `AiPlayer.getResponse(...)` via `ACTION_DELAY_MS`. Both endpoints support `resendLastMessage(targetId)` on reconnect. |
| Engine & Concurrency | `MatchExecutor.java`, `Base.java`, `Game.java`, `Deck.java`, `Turns.java`, `ClientActions.java` | All mutations run serialized on `MatchExecutor` (control lane vs. action lane). `Deck` is an ordered list (`index 0` = top) that validates against `isGeneratedOnly()`. `Base` tracks `lastMessages`, `MatchRecorder`, `turnCount`, `debtDue`, and `PendingTransformQueue`. |
| Protobuf Schemas | `Server/src/main/proto/*.proto` | Highest assigned tags: `Types.GameType` = `7` (`AI_DRAFT_GAME`), `Types.GameStateP` = `9`, `ClientMessages.JoinQueue` = `4`, `ClientGameMessages.ClientGameMessage` = `16`, `ServerGameMessages.ServerGameMessage` = `10`. Field tags are permanent and never reused. |

---

## 2. Teaching Curriculum (Rules- & JSON-Grounded)

All cards, types, costs, stats, keywords, and rules below strictly match `Guides/omen_cards.json` and `Guides/OMEN_Rules_Reference.md`:
- **Action** is the base spell type; **Fast** is an independent supertype (applies to Fast Actions and Fast Units). Retired **Research** and **Graft** mechanics are never referenced.
- **Knowledge is persistent** (requirements check threshold, never consumed).
- **Ash (Red)** has no Trample; **Aegis (Yellow)** has no Vigilance or Cancel.
- **Turn-start ordering:** Aegis Asset Transform → resource/Shield refresh → Debt repayment → normal draw (Turn-1 exception: no draw on the first turn) → other start-of-turn abilities.
- **Alternate victory settlement:** Nonrespondable once condition holds at checkpoint, with turn-player tiebreaker on simultaneous terminal victory.

### Curriculum Overview (7 Chapters, ~12–15 Minutes Total)

| # | Chapter | Core Concepts Taught | Approved Cards Used (`Guides/omen_cards.json`) |
|---|---|---|---|
| 1 | **Board, Redraw & Turn Structure** | Public vs. hidden zones, starting Health (30), opening `REDRAW` (Keep/Redraw), Turn-1 no-draw exception, phase progression (`BEGIN → MAIN_BEFORE → ATTACK → ATTACK_PLAY → BLOCK → BLOCK_PLAY → MAIN_AFTER → END`), `turnPlayer` vs. `activePlayer`. | `base.TacticalBriefing` (*Tactical Briefing*), `base.Stormtrooper` (*Stormtrooper*), `base.Sentry` (*Sentry*) |
| 2 | **Studying, Essence & Persistent Knowledge** | Normal Study (once/turn in Main phase; studied playable card stays in hand, +1 max/current Essence, +1 chosen Knowledge) vs. Tome Study (`base.TacticalBriefing` leaves hand for `{R}{R}` + Essence); proving Knowledge is **persistent** by playing two `{R}` cards without losing `{R}`. | `base.TacticalBriefing` (*Tactical Briefing*), `base.Stormtrooper` (*Stormtrooper*), `base.ExplosiveShot` (*Explosive Shot*) |
| 3 | **Units, Assets, Actions & Fast Timing** | Slow **Unit** (`base.Stormtrooper`, Blitz) vs. Slow **Asset** (`base.Prefire` *Incendiary Doctrine*, non-combat permanent with attack trigger) vs. Slow **Action** (`base.FireAtWill` *Firing Line*) vs. **Fast Action** (`base.ExplosiveShot` *Explosive Shot*) & **Fast Unit** (`base.BlitzRobbers` *Shock Raiders*); Stack LIFO resolution & initiative passing. | `base.Stormtrooper` (*Stormtrooper*), `base.Prefire` (*Incendiary Doctrine*), `base.FireAtWill` (*Firing Line*), `base.ExplosiveShot` (*Explosive Shot*), `base.BlitzRobbers` (*Shock Raiders*) |
| 4 | **Combat, Shields & Combat Tricks** | Declaring attackers & Blitz; declaring blockers (`base.Fortress` *Mobile Fortress*, Defender, Shield 5) and Shield absorbing damage before Health; `BLOCK_PLAY` response window with Fast Action `base.ProtectiveField` (*Protective Field*) saving `base.Sentry` (*Sentry*, Shield 1, Command 2); Shield replenishment at turn start. | `base.Stormtrooper` (*Stormtrooper*), `base.BlitzRobbers` (*Shock Raiders*), `base.Fortress` (*Mobile Fortress*), `base.Sentry` (*Sentry*), `base.ProtectiveField` (*Protective Field*) |
| 5 | **Transform & Five-Faction Identity** | Live Unit Transform: `base.DiscardedSpecimen` (*Discarded Specimen*, 2/2, Adapt, Transform) + `base.ExperimentalSerum` (*Mutagenic Serum*) → `base.RecoveredAberration` (*Reconstituted Specimen*, 3/3, Adapt, Trample). Asset Transform rules briefing: Asset-to-Unit readying (`base.ProbabilityEngine` → `base.OracleofSingularity`) vs. Asset-to-Asset depletion preservation (`base.WeaponsDevelopmentFacility` → `base.DoomsdayArsenal`). Guided tour of all 5 factions' identities. | `base.DiscardedSpecimen` (*Discarded Specimen*), `base.ExperimentalSerum` (*Mutagenic Serum*), `base.RecoveredAberration` (*Reconstituted Specimen*), `base.JuniorResearcher` (*Junior Researcher*), `base.AcceleratedLearning` (*Accelerated Learning*), `base.ASoulforASoul` (*A Soul for A Soul*), `base.PactKeeper` (*Pact Keeper*), `base.ProbabilityEngine` (*Probability Engine*), `base.OracleofSingularity` (*Oracle of Singularity*), `base.WeaponsDevelopmentFacility` (*Weapons Development Facility*), `base.DoomsdayArsenal` (*Doomsday Arsenal*) |
| 6 | **Victory, Defeat & Alternate Win Conditions** | Lethal combat with `base.Bloodrunner` (*Bloodrunner*, 2/1, Blitz, death trigger) reducing opponent Health to 0; non-health loss conditions (Deck Exhaustion, Failed Debt Repayment, Clock Expiration); nonrespondable Alternate Victory Assets (`base.TotalWar`, `base.TheTheoryofEverything`, `base.TheFinalEvolution`, `base.TheGreatOffering`, `base.AbsoluteDominion`) and turn-player tiebreaker. | `base.Bloodrunner` (*Bloodrunner*), `base.TotalWar` (*Total War*), `base.TheTheoryofEverything` (*The Theory of Everything*), `base.TheFinalEvolution` (*The Final Evolution*), `base.TheGreatOffering` (*The Great Offering*), `base.AbsoluteDominion` (*Absolute Dominion*) |
| 7 | **Graduation Skirmish (Guided Free-Play)** | Short, low-pressure live server match (opponent starts at 12 Health, gentle tutorial AI) with a balanced Ash/Aegis starter deck so the player independently executes Study, Unit deployment, Fast combat tricks, blocking, and lethal damage. | Curated starter deck built from `base.TacticalBriefing`, `base.PathofEnlightenment`, `base.JustWar`, `base.Stormtrooper`, `base.Sentry`, `base.HitTeam`, `base.SecurityOfficer`, `base.ExplosiveShot`, `base.ProtectiveField`, `base.Prefire`, `base.MassUpgrade` (*Combat Retrofit*) |

### Detailed Step Progression (Representative Mechanics Verification)

- **Chapter 2 (Persistent Knowledge Proof):** Checkpoint starts in `MAIN_BEFORE` with 0 Essence, 0 Knowledge, hand containing `base.TacticalBriefing` (*Tactical Briefing*), `base.Stormtrooper` (*Stormtrooper*), and `base.ExplosiveShot` (*Explosive Shot*).
  1. Study `base.TacticalBriefing` → Tome leaves hand; player gains `{R}{R}` and `1/1` Essence.
  2. Play `base.Stormtrooper` (cost `{1}`, `{R}`) → spends 1 Essence (`0/1`), **Knowledge remains `{R}{R}`**. Coach highlights the `{R}{R}` indicator to reinforce persistence.
  3. Pass to next turn (server refreshes Essence to `1/1`, draws next card) → Play `base.ExplosiveShot` (cost `{1}`, `{R}`) targeting opponent → deals 2 damage; **Knowledge still remains `{R}{R}`**.
- **Chapter 4 (Shields & `BLOCK_PLAY` Combat Trick):**
  1. Opponent attacks with `base.BlitzRobbers` (*Shock Raiders*, 1/1); player blocks with `base.Fortress` (*Mobile Fortress*, 0/5, Shield 5, Defender). Server resolves combat: Shield drops `5 → 4`, Health stays `5`.
  2. Next checkpoint: Player attacks with `base.Sentry` (*Sentry*, 1/1, Shield 1) into opponent's `base.Stormtrooper` (1/1). Opponent blocks; server enters `BLOCK_PLAY` and hands initiative to player.
  3. Player plays `base.ProtectiveField` (*Protective Field*, Fast Action, cost `{1}`, `{Y}`) targeting `base.Sentry`, passes to resolve stack (`Sentry` reaches 2 Shield), passes again to resolve combat: `Stormtrooper` dies (its death trigger resolves on the stack dealing 1 damage to player), `Sentry` survives with 1 Shield remaining.
- **Chapter 5 (Live Transform):**
  1. Checkpoint starts in `MAIN_BEFORE` with `base.DiscardedSpecimen` (*Discarded Specimen*, 2/2, Adapt, Transform) in Play, `base.ExperimentalSerum` (*Mutagenic Serum*, Action, cost `{2}`, `{G}{G}`) in hand, `2/2` Essence, `{G}{G}` Knowledge.
  2. Player casts `base.ExperimentalSerum` targeting `base.DiscardedSpecimen` and passes to resolve.
  3. Server deals 1 damage → `Discarded Specimen` survives → `Adapt` adds `+1/+1` and `Mutagenic Serum` adds `+2/+2` → permanent Attack reaches `5{A}` (`>= 4{A}`) → server Transform checkpoint converts `Discarded Specimen` into `base.RecoveredAberration` (*Reconstituted Specimen*, 3/3, Adapt, Trample) while preserving instance identity and zone.

---

## 3. Server-Backed Tutorial Architecture

### 3.1 High-Level Data Flow

```text
[Client: MainMenu]
   │  ClientMessage.JoinQueue(gameType = TUTORIAL, tutorialScenarioId = "tutorial.ch1")
   ▼
[Server: GeneralEndpoint] ──▶ [GameServer.startTutorialGame]
   │                              ├─ Builds real Game on MatchExecutor (clock disabled)
   │                              ├─ Loads TutorialScenarioDefinition (ordered decks + board checkpoint)
   │                              ├─ Attaches TutorialSession (step cursor, guard, scripted opponent)
   │                              └─ Sends ServerMessage.NewGame(gameType = TUTORIAL, aiId = opponentId, game)
   ▼
[Client: GameBoard (tutorial_overlay = true) + real GameSocket]
   │  Opens WebSocket: /tutorial/{playerId}/{gameID}/{opponentId}
   ▼
[Server: TutorialEndpoint]
   ├─ Inbound ClientGameMessage:
   │    ├─ TutorialControl (ACK_STEP / RESTART_CHAPTER / NEXT_CHAPTER / JUMP_CHAPTER / SKIP_TUTORIAL)
   │    │     ──▶ MatchExecutor control lane ──▶ mutates TutorialSession / resets checkpoint
   │    └─ Standard gameplay command (PlayCard / StudyCard / Pass / SelectAttackers / ...)
   │          ──▶ TutorialStepGuard.validate(session, msg)
   │                ├─ Mismatch (strict step): NO Game mutation; resend GameStateP + TutorialStateUpdate(nudge)
   │                └─ Match (or free-play): delegate to normal GameServer.handleGameMessage(...)
   └─ Outbound ServerGameMessage:
        ├─ To playerId: forward real UpdateGameStateP / SelectFrom / GameEnd + accompanying TutorialStateUpdate
        └─ To opponentId: ScriptedTutorialOpponent.getResponse(session, msg) (fallback: AiPlayer.getResponse)
```

### 3.2 Deterministic Decks & Board Checkpoints

- **`TutorialScenarioCatalog` (Server-only, immutable):** Defines each chapter (`tutorial.ch1_basics` through `tutorial.ch7_skirmish`) with:
  - Ordered player and opponent decklists (`Deck.createOrdered(game, playerId, orderedCardNames)` — bypasses `Collections.shuffle`, still enforces `Deck.isGeneratedOnly()` for decklists).
  - Optional `CheckpointSetup` lambda executed once on `MatchExecutor` immediately after `addPlayers(...)` to place specific battlefield units/assets, set starting Essence/Knowledge/Health/Phase, and advance past `REDRAW` for Chapters 2–6 (Chapter 1 exercises real `REDRAW`).
  - Match clock disabled (`game.disableClocks()`) for all tutorial scenarios so reading never causes clock loss.
  - All card IDs in `TutorialScenarioCatalog` are validated by a JUnit startup test against `CardCatalog` / `Guides/omen_cards.json`.

### 3.3 Guided Legal-Move Validation & Scripted Opponent

- **Authoritative Rules First:** Every gameplay action still executes through `Game.java` / `ClientActions.java` on `MatchExecutor`. No rules logic is duplicated in GDScript.
- **`TutorialStepGuard`:** For strict teaching steps (Chapters 1–6), each step defines an `ExpectedActionPredicate` (e.g., `STUDY_CARD(base.TacticalBriefing)`, `PLAY_CARD(base.ExplosiveShot, target=OPPONENT)`, `SELECT_ATTACKERS([base.Stormtrooper])`, `PASS`, or `ACK_STEP`).
  - If the player sends an action that violates the step predicate (even if rules-legal in a normal match), `TutorialStepGuard` does **not** mutate `Game`; it returns the current `GameStateP` plus a `TutorialStateUpdate` carrying a contextual `nudgeText` (e.g., `"Study Tactical Briefing first to gain {R}{R}."`).
  - Once an accepted action finishes on `MatchExecutor` and `Game` publishes its new `GameStateP`, `TutorialSession` evaluates the post-condition, advances `stepIndex`, and emits the updated `TutorialStateUpdate`.
- **`ScriptedTutorialOpponent`:** Intercepts `ServerGameMessage`s addressed to `opponentId` inside `TutorialEndpoint` (mirroring `AiEndpoint.java` with a short readable delay, e.g., `500 ms`, configurable via `-Dvisitor.tutorial.actionDelayMillis`). Returns deterministic scripted `ClientGameMessage`s per `(scenarioId, stepIndex)` for Chapters 1–6 (e.g., blocking `Sentry` with `Stormtrooper` in Chapter 4), and delegates to `AiPlayer.getResponse(...)` in Chapter 7.

### 3.4 Client Presentation & Synchronization

- **Real `GameBoard` + Real `GameSocket`:** Retire `TutorialGameSocket.gd` and `TutorialSubmit`. The client runs the exact same `GameBoard.tscn`, `GameSocket.gd`, `ActionButtons`, drag/tap targeting, and stack display used in live matches.
- **Thin Overlay Controller (`TutorialOverlayController.gd`):** Listens to `GameSocket.tutorial_state_updated(update)` and `GameBoard` state updates:
  - Populates `TutorialCoachPanel` (chapter progress, prompt title/body, hint, feedback/nudge, Restart/Next/Skip/Menu buttons).
  - Resolves server-sent `primaryTarget` / `secondaryTargets` (using real card UUIDs from `GameStateP` or canonical zone/button tokens such as `zone:opponent_info`, `zone:play_area`, `button:pass`, `button:keep`, `button:declare_attackers`) to live `Control` rects.
  - Feeds resolved coordinates into the reused `TutorialArrowOverlay.gd` and applies highlight modulation.
  - For `awaitingAck == true` (explain-only steps), tapping either the highlighted target or the coach panel's **Continue** button sends `TutorialControl(ACK_STEP)`.

### 3.5 Restart, Skip, Reconnect & Lifecycle Cleanup

| Flow | Wire / Server Behavior |
|---|---|
| **Restart Chapter** | Client sends `TutorialControl(RESTART_CHAPTER)`. Server stops current tutorial `Game` state on `MatchExecutor`, re-runs the current scenario's deterministic `CheckpointSetup` in-place (preserving `gameID` and WebSocket), and emits fresh `UpdateGameStateP` + `TutorialStateUpdate(stepIndex=0)`. |
| **Next / Jump Chapter** | Client sends `TutorialControl(NEXT_CHAPTER)` or `TutorialControl(JUMP_CHAPTER, targetScenarioId)`. Server re-initializes the tutorial `Game` to the requested scenario checkpoint on `MatchExecutor` and pushes fresh snapshots. |
| **Skip Tutorial** | Client sends `TutorialControl(SKIP_TUTORIAL)` (or `Concede`), marks local completion/dismissal if desired, closes socket, and returns to `MainMenu`. |
| **Reconnect** | Profile reconnect (`GeneralEndpoint.addConnection`) returns active tutorial `gameId`/`playerId` in `LoginResponse`. Re-opening `/tutorial/{playerId}/{gameID}/{opponentId}` calls `resendLastMessage(playerId)`, which resends both the cached `ServerGameMessage` and the cached `TutorialStateUpdate`, resuming at the exact step. |
| **Abandoned Match GC** | Tutorial matches carry a server-side idle TTL (default 15 minutes after disconnect) and are evicted via `GameServer.removeGame(...)` to prevent orphaned `MatchExecutor` threads. |

### 3.6 Backward-Compatible Protocol Additions

All proposed additions are **strictly additive** and preserve every existing field number and enum value:

1. **`Server/src/main/proto/Types.proto`** (`GameType`, current max tag `7`):
   ```protobuf
   TUTORIAL = 8;
   ```
2. **`Server/src/main/proto/ClientMessages.proto`** (`JoinQueue`, current max tag `4`):
   ```protobuf
   string tutorialScenarioId = 5; // Optional; defaults to "tutorial.ch1_basics" when gameType == TUTORIAL
   ```
3. **`Server/src/main/proto/ClientGameMessages.proto`** (`ClientGameMessage.payload`, current max tag `16`):
   ```protobuf
   enum TutorialControlAction {
       TUTORIAL_CONTROL_ACTION_UNSPECIFIED = 0;
       TUTORIAL_ACK_STEP = 1;
       TUTORIAL_RESTART_CHAPTER = 2;
       TUTORIAL_NEXT_CHAPTER = 3;
       TUTORIAL_JUMP_CHAPTER = 4;
       TUTORIAL_SKIP = 5;
   }

   message TutorialControl {
       TutorialControlAction action = 1;
       string targetScenarioId = 2;
   }
   // Inside ClientGameMessage.oneof payload:
   TutorialControl tutorialControl = 17;
   ```
4. **`Server/src/main/proto/ServerGameMessages.proto`** (`ServerGameMessage.payload`, current max tag `10`):
   ```protobuf
   message TutorialStateUpdate {
       string scenarioId = 1;
       int32 chapterIndex = 2;
       int32 chapterTotal = 3;
       int32 stepIndex = 4;
       int32 stepTotal = 5;
       string chapterTitle = 6;
       string promptTitle = 7;
       string promptBody = 8;
       string hintText = 9;
       string feedbackText = 10;
       string nudgeText = 11;
       string primaryTarget = 12;          // e.g. "card:<uuid>", "zone:player_info", "button:pass"
       repeated string secondaryTargets = 13;
       bool awaitingAck = 14;
       bool chapterComplete = 15;
       bool tutorialComplete = 16;
       bool canSkip = 17;
       bool canRestart = 18;
   }
   // Inside ServerGameMessage.oneof payload:
   TutorialStateUpdate tutorialStateUpdate = 11;
   ```

Compatibility check: Existing PvP, AI, and Draft clients/servers ignore unset optional fields and never emit `GameType.TUTORIAL`, `TutorialControl`, or `TutorialStateUpdate`. Regeneration uses `mvn` (Java) and `python3 Scripts/protocol_schema.py --generate` (GDScript).

---

## 4. Material Design Decisions for User Approval

Implementation is gated on user rulings for the following six decisions:

### DD-1: Step Enforcement Mode
- **Options:**
  - **A (Strict Scripted Throughout):** Every step in all chapters locks the player to one exact action.
  - **B (Guided Free-Play Throughout):** All legal server moves are accepted; coach only gives hints and adapts dynamically.
  - **C (Hybrid — Recommended):** Strict step enforcement via `TutorialStepGuard` in Chapters 1–6 (guaranteeing every mechanic is actually observed cleanly without soft-locks), followed by Guided Free-Play in Chapter 7 (Graduation Skirmish) against a gentle tutorial AI.
- **Recommendation:** **Option C (Hybrid)** — eliminates soft-locks during core rules lessons while still giving players an authentic, unscripted capstone match.

### DD-2: Chapter Continuity Model
- **Options:**
  - **A (One Continuous Unbroken Match):** All 7 chapters run inside one match without resetting board state. Hard to demonstrate 5 factions, Transform, and clean blocking without contrived draws; restarting Chapter 4 forces replaying Chapters 1–3.
  - **B (Discrete Short Scenario Checkpoints — Recommended):** Each chapter is an independent deterministic checkpoint inside the same tutorial WebSocket session, with a Chapter Selector allowing players to replay or jump to any chapter cleanly.
- **Recommendation:** **Option B (Discrete Short Scenario Checkpoints)** — supports instant chapter restart/jump, clean 5-faction/Transform demonstrations, and fast regression testing.

### DD-3: Desktop & Mobile Touch Prompt UX
- **Options:**
  - **A (Desktop-Only Left Panel):** Keep the fixed 380px top-left `TutorialCoachPanel` from `Tutorial.gd` on all viewports. Risks occluding opponent hand/board on narrow/touch screens and relies on drag-only copy ("Drag card onto panel").
  - **B (Adaptive Responsive Layout + Unified Input Copy — Recommended):** Docked left coach panel (`380px`) on desktop (`>=1280px` wide); collapsible compact top-edge banner with tap-to-expand drawer on narrow/mobile viewports; dynamic hint phrasing using `TouchInput` (e.g., `"Tap or drag"` instead of `"Click"` / `"Drag"`).
- **Recommendation:** **Option B (Adaptive Responsive Layout)**.

### DD-4: Progress Persistence & Completion Tracking
- **Options:**
  - **A (Session-Only / Ephemeral):** No persistence across app restarts.
  - **B (Local Client Config `user://tutorial_progress.cfg` — Recommended for Phase 1):** Stores completed chapter IDs and tutorial-finished flag locally per device; zero backend DB dependency (matches current in-memory `GameServer` profile model).
  - **C (Server-Persisted Profile Store):** Requires adding durable user storage/auth to `GameServer`.
- **Recommendation:** **Option B** for initial implementation, keeping the client progress interface decoupled so server persistence can be layered later if durable accounts are added.

### DD-5: Protocol Surface
- **Options:**
  - **A (Dedicated Additive Protobuf Messages — Recommended):** Add `GameType.TUTORIAL`, `JoinQueue.tutorialScenarioId`, `TutorialControl`, and `TutorialStateUpdate` (Section 3.6). Clean, strongly typed, zero overloading of match decision prompts.
  - **B (Overload Existing Messages):** Encode tutorial prompts inside `RevealCards.messageP` / `SelectFrom`. Fragile, breaks existing client popup/selection semantics.
- **Recommendation:** **Option A (Dedicated Additive Protobuf Messages)**.

### DD-6: Offline Fallback vs. Server-Only Tutorial
- **Options:**
  - **A (Retire `TutorialGameSocket` — Server-Only — Recommended):** Remove client-simulated rules completely so players can never be taught stale/contradictory rules; if offline, show a clear connection prompt before launching Tutorial.
  - **B (Maintain Dual Offline Simulation):** Doubles maintenance burden and risks repeating the exact rules drift audited in Section 1.1.
- **Recommendation:** **Option A (Server-Only)**.

---

## 5. Phased Implementation Milestones & Verification Plan

> **Approval Gate:** The milestones below are **not** authorized by `OMEN-TUTORIAL-001`. Upon user approval of this document and DD-1..DD-6, they should be registered as follow-on implementation goal(s) (e.g., `OMEN-TUTORIAL-002` Server/Proto and `OMEN-TUTORIAL-003` Client/Visual).

### Milestone 1 — Protocol Contract & Bindings
- Add `TUTORIAL`, `tutorialScenarioId`, `TutorialControl`, and `TutorialStateUpdate` to `Server/src/main/proto/*.proto`.
- Regenerate Java (`mvn -B -o test-compile`) and GDScript (`python3 Scripts/protocol_schema.py --generate`).
- **Verification:** `python3 Scripts/protocol_schema.py --check`, `python3 -B -W error -m unittest discover -s Scripts -v`.

### Milestone 2 — Server Tutorial Engine & Scripted Scenarios
- Implement `TutorialScenarioCatalog` (Chapters 1–7), `Deck.createOrdered(...)`, `TutorialSession`, `TutorialStepGuard`, `ScriptedTutorialOpponent`, `TutorialEndpoint` (`/tutorial/{playerId}/{gameID}/{opponentId}`), `GameServer.startTutorialGame(...)`, and idle-TTL cleanup.
- **Verification (JUnit 4, offline Maven `mvn -B -o test`):**
  - Catalog integrity test: every card ID in `TutorialScenarioCatalog` resolves in `CardCatalog` and matches `Guides/omen_cards.json`.
  - End-to-end deterministic playthrough tests for all 7 chapters (asserting persistent Knowledge in Ch. 2, stack LIFO in Ch. 3, Shield absorption & `BLOCK_PLAY` trick in Ch. 4, live Transform to `base.RecoveredAberration` in Ch. 5, lethal `GameEnd` in Ch. 6, and AI skirmish completion in Ch. 7).
  - Guard rejection tests (wrong action emits nudge without mutating `Game`), restart/jump chapter tests, reconnect `resendLastMessage` tests, and idle-TTL eviction test.

### Milestone 3 — Client Server-Backed Tutorial UI
- Replace `Tutorial.gd` simulation and retire `TutorialGameSocket.gd` / `TutorialSubmit`.
- Wire `MainMenu` Tutorial button to `ServerSocket.joinQueue(TUTORIAL)` → `GameBoard` with real `GameSocket` + `TutorialOverlayController.gd` + reused `TutorialArrowOverlay.gd` + responsive `TutorialCoachPanel` + local `user://tutorial_progress.cfg` tracking.
- **Verification (Godot 4.7.2 headless):**
  - `godot --headless --editor --path Client --import --quit`.
  - Dedicated headless Godot regression scene verifying `TutorialStateUpdate` rendering, target-ID-to-control resolution, `TutorialControl` emission (`ACK_STEP`, `RESTART_CHAPTER`, `JUMP_CHAPTER`), responsive coach layout, and progress persistence.

### Milestone 4 — Live Integration & Visual Evidence
- Launch local Jetty server (`--port 0`) and drive a real client tutorial session under `xvfb-run -a`.
- Capture and locally inspect screenshots at **1920×1080 (desktop)** and **mobile/narrow viewport** across:
  1. Chapter 1 opening `REDRAW` & board orientation arrow.
  2. Chapter 2 persistent Knowledge highlight after studying `Tactical Briefing` and playing `Stormtrooper`.
  3. Chapter 4 `BLOCK_PLAY` combat arrows + `Protective Field` on stack.
  4. Chapter 5 live Transform into `Reconstituted Specimen`.
  5. Chapter 6 lethal victory & completion summary.
- Confirm zero coach-panel overlap with resting hand, phase bar, or active stack cards.
