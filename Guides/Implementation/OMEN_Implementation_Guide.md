# OMEN — Current-State Implementation Guide

> **Status:** Authoritative current-state implementation guide (rewritten 2026-12-10 from full codebase audit). Replaces all historical patch logs, supersede chains, and legacy mechanic drafts.

---

## 1. Authority, Companion Docs, and Catalogue Snapshot

When specs and code disagree, **never treat source code quirks as approved rulings**. Authority hierarchy:

1. **`Guides/omen_cards.json`** — Authoritative card catalogue: stable `base.*` IDs, display names, essence costs, knowledge requirements, printed stats, structured keywords, types/supertypes/subtypes, `generatedOnly`, `transformInto`, and exact rules text.
2. **`Guides/OMEN_Comprehensive_Rulebook.md`** — Authoritative numbered gameplay rules specification and approved rulings (companion quick reference: `Guides/OMEN_Rules_Reference.md`).
3. **`Guides/OMEN_Card_Text_Conventions.md`** — Canonical wording, symbol notation, and structured keyword deduplication.
4. **This guide (`Guides/Implementation/OMEN_Implementation_Guide.md`)** — Current-state engineering architecture, invariants, card-authoring recipes, protocol/client contracts, and local verification workflows.

### Companion Technical Docs (`Guides/docs/` & `Guides/archive/`)

- `Guides/docs/RULES_ENGINE_GUIDE.md` — Detailed rules-engine internals.
- `Guides/docs/MATCH_EXECUTION.md` — `MatchExecutor` threading and decision-awaiting model.
- `Guides/docs/MATCH_REPLAY_LOG.md` — Replay recording format (`MatchRecorder`).
- `Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md` — Active unified event/replacement migration plan (`OMEN-EVENT-001`; historical baseline/call-site snapshots archived in `Guides/archive/`).
- `Guides/archive/README.md` — Historical archive index (superseded snapshots preserved for provenance, including `STRAIN_IMPLEMENTATION.md`).

### Catalogue Snapshot (Verified Against `Guides/omen_cards.json` & `Server/src/main/java/com/visitor/sets/base/`)

- **Total cards:** **257** `base.*` records with **1:1 parity** against **257** Java classes in `Server/src/main/java/com/visitor/sets/base/`.
- **Types:** `Unit` (101), `Action` (70), `Asset` (50), `Tome` (36). **Supertype:** `Fast` (34).
- **Transform pairs:** **26** approved source-to-destination pairs registered in `TransformCatalog`.
- **Generated-only cards:** **31** (`generatedOnly: true`; excluded from decks, draft pools, and random generation; explicit creation and Transform destinations allowed).
- **Active structured keywords (20 in `omen_cards.json`):**
  - *Numbered (5):* `Adapt`, `Debt`, `Forecast`, `Mobilize`, `Regenerate`.
  - *Presence-based (15):* `Blitz`, `Command`, `Deadly`, `Decay`, `Defender`, `Drain`, `Evasive`, `FirstStrike`, `Harvest`, `Insight`, `Killer`, `Reach`, `Retaliate`, `Trample`, `Transform`.
  - *Retained global engine keywords (0 printed cards currently):* `Vigilance`, `Lifelink`, `Unblockable`.
- **Targeted lookup:** Always query cards and guide sections via `.agents/skills/omen-spec-lookup/scripts/query_specs.py` (`card`, `filter`, `toc`, `section`, `grep`) rather than loading raw monolithic files.

---

## 2. Repository & Subsystem Architecture

| Subsystem | Path | Stack / Role |
|---|---|---|
| **Rules Engine & Server** | `Server/` | Java 9, Maven WAR (`com.ccg:Visitor`), Jetty WebSockets, JUnit 4. Preserves `com.visitor.*` packages. |
| **Wire Protocol** | `Server/src/main/proto/` | Single authoritative protobuf3 schema source (5 `.proto` files). Generates Java (Maven) and GDScript (`Scripts/protocol_schema.py`). |
| **Godot Client** | `Client/` | Godot 4.7, GDScript, 1920×1080 design viewport, `src/MainMenu/MainMenu.tscn`. |
| **Tooling & Audits** | `Scripts/` | Python 3 schema generator, impact selector, asset/art audits, backend integration harness, visual comparison. |
| **Specs & Goals** | `Guides/`, `goals/` | Authoritative rules/catalogue/docs and per-goal tracking (`work/<goal-id-lowercase>`). |

---

## 3. Server Rules Engine (`Server/`)

### 3.1 Concurrency, MatchExecutor, and WebSocket Endpoints

- **Single-threaded match ownership:** All live match state mutations MUST execute on the match's dedicated owner thread via `com.visitor.game.MatchExecutor` (`action(Runnable)` for player/game actions, `control(Runnable)` for lifecycle/control commands, `await(CompletableFuture<T>)` for blocking on player decisions). Never mutate a live `Game` from an unrelated thread.
- **Server coordination (`com.visitor.server`):**
  - `GameServer` — Central registry of active games, drafts, queues, and match history.
  - Endpoints: `GeneralEndpoint` (profile/queue/collection), `GameEndpoint` (human-vs-human/AI match WebSocket), `DraftEndpoint` (draft WebSocket), `AiEndpoint` / `AiVsAiEndpoint` (AI-driven matches), sharing `GameEndpointInterface`.
- **Server-authoritative legality:** All play/activate/study/attack/block/choice legality is validated server-side (`ClientActions`, `Checkers`, `IllegalGameActionException`). Both human clients and `AiStrategy` / `DraftAi` obey identical legality rules.

### 3.2 Game Inheritance Chain (`com.visitor.game.parts`)

`Game` is composed as a linear single-inheritance chain of focused rule layers (base to leaf):

1. `Base` — Core match state (`players`, `phase`, `turnPlayer`, `activePlayer`, `passCount`, `turnCount`, `ended`, Debt ledger, `PendingTransformQueue`, `Zone` enum).
2. `Getters` → `Extractors` → `Putters` → `Checkers` → `HigherOrder` — Zone lookup, card extraction/placement, legality/predicate checks, higher-order queries.
3. `Connections` → `Messaging` — Player/endpoint bindings, `UpdateGameStateP` broadcasts, interactive prompts (`selectFrom`, `orderCards`, `forecast`, `assignDamage`, `selectXValue`, `selectKnowledge`, `publishOptionalReplacementChoice`), and `gameEnd(UUID, boolean)`.
4. `Events` — Legacy FIFO event queue (`eventQueue`), `processEvents()`, deferred deregistration (`toDeregister`), transaction event buffering (`bufferedTransactionEvents`), and nonrespondable `claimAlternateVictory(...)`.
5. `Stack` — Spell/ability stack (`addToStack`, `resolveStack`), unified priority checkpoint bridging legacy `Card` resolution and typed triggers (`resolveTopTypedTriggerAtCheckpoint`).
6. `Combat` — Combat damage waves (`dealCombatDamage`), First Strike wave snapshots, `Killer` activation and two-wave resolution (`killerAttack`), `Retaliate` survival event emission.
7. `CardDelegators` → `PlayerDelegators` → `Actions` — Card/player mutation helpers (`draw`, `discard`, `destroy`, `sacrifice`, `purge`, `mobilize`, `addShield`, etc.).
8. `Turns` — Phase machine (`changePhase`), `newTurn()`, `repayDebtAtTurnStart()`, and `endTurn()`.
9. `ClientActions` — Server entry points for every `ClientGameMessage` (`playCard`, `activateCard`, `studyCard`, `pass`, `redraw`, `keep`, `concede`, attacker/blocker/damage/choice responses).
10. `Game` — Concrete match facade integrating `MatchExecutor`, `MatchRecorder`, `EventCoordinator`, staged transactions (`executeExpandedDrawAtomically`, `reorderDeckCardAtomically`, `createCardInHandAtomically`), and Transform execution (`installTransformFactories`, `installSourceOwnedTransforms`, `copyTransformedCard`).

### 3.3 Turn-Start, Phase Machine, and End-of-Turn Ordering

- **Phases (`Types.Phase`):** `REDRAW` → `BEGIN` → `MAIN_BEFORE` → `ATTACK` → `ATTACK_PLAY` → `BLOCK` → `BLOCK_PLAY` → `MAIN_AFTER` → `END` → next `BEGIN`. If no attackers are declared in `ATTACK`, `changePhase()` skips directly to `MAIN_AFTER`.
- **Pending Transform checkpoint:** `Turns.changePhase()` drains `processPendingTransformsAtCheckpoint()` before advancing any phase so queued Transforms finish before exposing another action.
- **Authoritative turn-start sequence (`OMEN_Rules_Reference.md`):**
  1. Close Aegis Asset observation interval and evaluate `Citadel Construction Site` Transform (see §8.2 for current code status).
  2. **Refresh:** Refill active player's essence to `maxEnergy`, restore 1 normal study, ready battlefield permanents, and replenish permanent Shield to `maxShield` for the active player and their units in Play (`Player.newTurn()`). Replenishment is not a shield grant, healing, readying, or Mobilize event; suppression does not prevent it.
  3. **Debt repayment (`Turns.repayDebtAtTurnStart`):** Repay full due Debt using any available essence (including temporary essence). Failure to repay ends the game immediately (`gameEnd(player, false)`) before draw. Successful aggregate repayment emits one `Debt_Repaid` event.
  4. **Normal draw:** Draw 1 card (skipped on the opening turn, `turnCount == 0`).
  5. **Start-of-turn abilities (`processBeginEvents`):** Emit `Turn_Start` and resolve ordinary start-of-turn triggers (including a newly transformed `The Iron Citadel`).
- **End-of-turn sequence (`Turns.endTurn`):**
  1. Evaluate end-of-turn Transform conditions before other end-of-turn abilities resolve.
  2. Process `Turn_End` events (`processEndEvents`), including alternate-victory checkpoints.
  3. Apply `LastStand` cleanup (`consumeLastStand`), expire temporary stats/shields/energy/free-play credits (`Player.endTurn()` visits all zones so temporary effects do not leak across zone moves).
  4. Enforce 7-card maximum hand size discard for the turn player, flush events, advance to `BEGIN`.

### 3.4 Stack, Priority, and Action / Fast Timing

- **Action & Fast:** Authoritative card type is `Action` with an independent `Fast` supertype (Slow Actions and Fast Actions; Fast Units/Assets also permitted). In Java, `Cantrip` (Fast) and `Ritual` (Slow) extend `Spell` (`CardType.Spell`) and set `playable.setFast()` / `playable.setSlow()` with `setEphemeral()`.
- **Play acceptance & targeting:**
  - Lock `Insight` cost reduction when play is accepted and paid.
  - Snapshot the controller's knowledge before the card begins resolving; use that snapshot for its conditional upgrades (including entry effects of that play). Continuous knowledge effects recalculate continuously.
  - Units with targeted entry abilities may be played without legal entry targets (skip the targeted effect). Mandatory triggers without legal targets are skipped.
  - If a card has partially invalid targets at resolution, resolve remaining legal targets and independent effects. If cancelled or fully target-invalidated, incur no Debt and do not trigger printed Forecast.
- **Resolution order for played cards:** Incur printed `Debt` on successful resolution → `Forecast` → ordinary card effects. Direct creation incurs no Debt and does not trigger printed Forecast; free play still incurs Debt.

### 3.5 Combat, Damage, Shields, and Lethal Cleanup

- **Combat (`Combat.java` & `Damagable.java`):**
  - Combat resolves in two waves when `FirstStrike` is present: First Strike wave (with lethal cleanup) followed by regular wave. `Killer` uses the identical two-wave combat-damage and lethal cleanup path (`Combat.killerAttack`).
  - **Shields:** Permanent Shield replenishes at its controller's turn start (never at turn end; Transform does not replenish Shield). Temporary Shield increases current Shield only and expires at end of turn. Shield conditions require positive current Shield.
  - **Damage attribution & triggers:** Damage triggers (`Damage`, `Health_Damage_Survived`) require **actual Health damage** (`> 0` after Shield absorption); fully shield-absorbed damage emits `Shield_Damage_Absorbed` instead. `Drain` heals the controller for actual Health damage dealt.
  - **Effective Attack** is floored at `0`. `Purge` is not death (does not emit `Death`).
  - **Retaliate:** Triggers once per completed blocking combat after lethal checks (`Blocker_Combat_Survived`), using the surviving blocker's form at that checkpoint. Shield-only and zero-damage blocking combat qualify; multiple damage packets do not multiply triggers; Killer attacks do not qualify.

### 3.6 Unified Event Pipeline & Staged Transactions (`com.visitor.game.events`)

The server is transitioning from the legacy `Events.eventQueue` to a unified, transactional event/replacement pipeline (`OMEN-EVENT-001`, see `Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`):

- **Core types:** `EventFoundation`, `EventId`, `EventCause`, `EventAttempt` / `TypedAttempts`, `EventFact` / `TypedFacts`, `EventAbility` / `EventAbilities`, `SourceSnapshot`, `CommittedOutcome`.
- **Coordinator & replacements:** `EventCoordinator`, `MandatoryReplacementResolver`, `MixedReplacementResolver`, `MixedReplacementOperation`, `OptionalReplacementSession`, `PendingOptionalReplacement`, `OptionalReplacementPreferences`, `ReplacementBatchEvaluator`, `ReplacementBatchSession`, `ReplacementChildContinuation`, `ReplacementResult`.
- **Staged transactions:** `StagedMatchTransaction`, `StagedCardState`, `StagedInactiveZonePlan`, `StagedNonlethalDamagePlan`, `EnclosingTriggerBoundary`. Staged operations buffer outbound messages (`GameBufferedOutboundMessages`) and event publication (`Events.bufferedTransactionEvents`) until atomic commit, rolling back on failure.
- **Legacy event dispatch (`Events.processEvents`):** FIFO event order; per event, turn player's `triggeringCards` run before opponent's in registration order; deregistration is deferred until outermost `eventProcessingDepth == 0`.

### 3.7 Alternate Victory Conditions & Tiebreaker

Five mono-faction Assets implement alternate victory (`TheTheoryofEverything` 15`{B}`, `TheFinalEvolution` 3 transformed allied units each `>=7{A}` and `>=7{H}` current remaining Health, `TheGreatOffering` 20 soul counters, `TotalWar` 25 assault counters, `AbsoluteDominion` 5 dominion counters):

- **Nonrespondable settlement:** Alternate-win triggers do **not** open a player response window. They call `Events.claimAlternateVictory(winner, stillValid)` during their event checkpoint.
- **Revalidation & source continuity:** At checkpoint settlement, the condition is revalidated and requires the same source Asset to remain in Play under the same controller. Named progress counters clear on leaving Play; copies accumulate independently.
- **Simultaneous tiebreaker (2026-12-09):** In `Events.processEvents()`, if both players simultaneously satisfy terminal victory conditions at the same checkpoint, **the player whose turn it is (`turnPlayer`) wins** (no draw outcome in the wire protocol). Sequentially resolved terminal outcomes stop immediately on the first terminal result.

### 3.8 Match State Invariants, Replay Recording, and AI

- **`MatchStateInvariants`:** Validates structural integrity (`validate(Game)`) and hidden-information privacy (`validatePerspectivePrivacy(Game)` — opponent hand/deck contents never leak in `GameStateP`).
- **`MatchRecorder`:** Records deterministic match action/state history (`Guides/docs/MATCH_REPLAY_LOG.md`).
- **AI (`AiPlayer`, `AiStrategy`, `DraftAi`):** Exercises the same server legality checks as human clients.

---

## 4. Card Model, Keywords, and Mechanics

### 4.1 Card Base Classes & Properties (`com.visitor.card`)

- **Base class:** `Card` owns identity (`UUID`), `name`, `text`, `knowledge`, `types`, `subtypes`, `counters`, `zone`, `owner`, `controller`, intrinsic/granted keywords, and `Transforming` state.
- **Composition via `card/properties/`:** Keep property state in the dedicated property component rather than adding ad-hoc fields to `Card`:
  - `Playable` — cost, slow/fast timing, persistent/ephemeral destination, play/resolve hooks.
  - `Damagable` — printed/max/current attack, health, permanent/temporary shield, combat flags, damage/heal/lethal handling.
  - `Activatable` — `ActivatedAbility` list (costs, targeting, depleting, slow/fast).
  - `Studiable` — study allowance, purge-on-study, Tome extra study effect.
  - `Triggering` — `EventChecker` registrations (registered while in Play).
  - `Targetable` — targeting constraints and selection prompts.
  - `Attachable` — attachment host binding and post-Transform reconciliation (`reconcileAfterTransform`).
- **Card type subclasses (`card/types/`):** `Unit`, `Asset`, `Spell` (`Cantrip`, `Ritual`), `Tome`, `Attachment`, `Junk`. Token helper: `sets/token/UnitToken`.
- **Containers (`card/containers/`):** `AbilityCard`, `ActivatedAbility`, `Damage`, `Effect`, `EventChecker`, `TargetSelections`.

### 4.2 Authoritative Mechanics Reference

| Mechanic | Engine Entry Point(s) | Authoritative Semantics |
|---|---|---|
| **Transform** | `TransformCatalog`, `Transforming`, `TransformProgress`, `PendingTransform`, `PendingTransformQueue`, `TransformCheckpointTransaction`, `Game.installTransformFactories` | Preserves live card `UUID`, modifiers, counters (including suppression counters), attachments (`reconcileHostedAttachmentsAfterTransform`), and banked progress across zones. Asset-to-Unit Transform enters ready unless otherwise stated. Does not replenish Shield. Runs at safe checkpoints (`changePhase`, priority checkpoints). |
| **Mobilize N** | `Actions.mobilize(player, sourceId, n)`, `Card.readyByMobilize()` | Readies up to `N` depleted allied permanents (emitting `EventType.Mobilized` only for actual readying). Printed `Mobilize` is restricted to permanents (entry trigger); Actions write Mobilize in effect text order. |
| **Command N** | `Card.Keyword.Command` + per-card continuous/triggered checks | Threshold counts ready allied units in Play (e.g., `TheIronCitadel`, `AegisHighCommander` cumulative Command 2 + Command 3 = `+2{A}/+2{H}`). Continuous bonuses recalculate without duplicate application and recheck lethal state after Health loss. |
| **Suppress** | `MulticolorEffects.suppress(game, targetId[, times])` | Named action adding suppression counter(s); does not prevent turn-start Shield replenishment; preserved across Transform; cleared on leaving Play (`Cognitive Suppression`). |
| **Retaliate** | `EventType.Blocker_Combat_Survived` (`Combat.java`) | Once per completed blocking combat after lethal checks, using surviving form. Shield-only / 0-damage blocks qualify; Killer attacks do not. |
| **Debt N** | `Base.incurDebt`, `Base.getDebtDue`, `Turns.repayDebtAtTurnStart`, `Event.debtIncurred` / `debtRepaid` | Incurred on successful resolution before Forecast/effects; repaid at next controller turn start after refresh, before draw. Failure ends the game immediately. Aggregate repayment emits one `Debt_Repaid` event. |
| **Forecast N** | `Deck.forecastCandidates`, `Messaging.forecast`, `Event.forecastCompleted` | Inspect up to `N` top cards of deck, choose order/bottoming. Printed Forecast requires successful play resolution (not direct creation). Emits `Forecast_Completed` with inspected/bottomed counts. |
| **Insight** | `MulticolorEffects.installInsight`, `MulticolorEffects.syncInsightCost` | Reduces cost based on qualifying condition; locked when play is accepted and paid. |
| **Tomes & Study** | `Tome.java`, `Studiable.java`, `EventType.Study` | Study consumes 1 study allowance, purges the Tome from hand, grants essence and knowledge, executes extra study effect (e.g. create card), emits `Study`. |

### 4.3 Faction & Catalogue Invariants

- **Knowledge is persistent** (never spent). Notation: repeat 1–5 same-color icons (`{B}{B}`), compact >5 (`6{B}`); paired signed stat modifiers (`+1{A}/+0{H}`).
- **Aegis (Yellow) restrictions:** No `Vigilance` and no `Cancel` on any Yellow card (including hybrids and transformed forms). Global engine support for both mechanics remains intact for non-Yellow cards.
- **Ash (Red) restrictions:** No printed or granted `Trample` on any Red card (including hybrids and transformed forms). Global `Trample` support remains intact for non-Red cards.
- **Generated-only cards:** Excluded from random generation pools; explicit creation by named effects and Transform destinations is allowed.
- **Engine card clarifications (settled):**
  - `Singularity Protocol`: Free Actions qualify when printed essence cost `> 0` and actual paid essence `< printedCost` (including 0); printed 0-cost Actions do not qualify.
  - `Evolutionary Overseer`: Only positive permanent Attack grants qualify for healing (not Transform printed Attack changes, temporary buffs, or continuous auras).
  - `Infernal Accountant`: One `Debt_Repaid` event per aggregate repayment; none on failed repayment or 0 Debt due.
  - `The Endless Funeral`: Clears ritual counters on leaving Play.

### 4.4 Card Authoring Recipes & Shared Helpers

1. **ID & class naming:** Class `Server/src/main/java/com/visitor/sets/base/<PascalId>.java` must match `base.<PascalId>` in `Guides/omen_cards.json` and stay registered in `CardCatalogTest`.
2. **Choose base class:** Extend `Unit`, `Asset`, `Cantrip` (Fast Action), `Ritual` (Slow Action), or `Tome`.
3. **Reuse shared helpers (`com.visitor.sets.MulticolorEffects`):**
   - `cost(k1, n1, k2, n2)` — build multicolor `CounterMap<Knowledge>`.
   - `oncePerTurn(...)` / `canClaimOncePerTurn` / `claimOncePerTurn` / `registerOncePerTurnReset` — per-source per-global-turn frequency guards (only when printed on the card; never invent extra caps).
   - `suppress(game, targetId[, times])`, `grantShield(...)`, `installInsight(...)`, `syncInsightCost(...)`, `returnFromDiscardToHand(...)`, `alliedDeath(...)`, `survivingUnit(...)`, `chooseAlly(...)`, `chooseOtherAttacker(...)`, `purgeOptionalUnit(...)`.
4. **Transform cards:** Add `addIntrinsicKeyword(Keyword.Transform, false)`, override `createTransformDestination()`, enqueue `new PendingTransform(this, sourceId, destId)`, and ensure the pair is listed in `TransformCatalog`.
5. **Continuous auras:** Override `getContinuousAttackBonusFor(Card)` / `getContinuousHealthBonusFor(Card)` (see `TheIronCitadel.java`) rather than mutating stats on enter/leave.

---

## 5. Wire Protocol Contract (`Server/src/main/proto/`)

### 5.1 Authoritative Schemas & Regeneration Workflow

`Server/src/main/proto/` is the **single source of truth** (no duplicate `.proto` files in `Client/`):

- `Types.proto` — `Phase`, `SelectFromType`, `GameType`, `Knowledge`, `CardP`, property messages (`PlayableP`, `StudiableP`, `ActivatableP`, `DamagableP`, `TriggeringP`, `AttachableP`, `TransformingP`), `Combat`, `Player`, `GameStateP`, `DraftState`.
- `ClientMessages.proto` / `ServerMessages.proto` — Profile, queue, collection, login, new game/draft envelopes.
- `ClientGameMessages.proto` / `ServerGameMessages.proto` — In-match actions, prompts (`OrderCards`, `SelectFrom`, `SelectXValue`, `AssignDamage`, `SelectKnowledge`, `OptionalReplacementChoice`, `PickCard`), `UpdateGameStateP`, `GameEnd`.

**Coordinated update workflow:**
1. Edit `.proto` files in `Server/src/main/proto/`.
2. Regenerate Java bindings via Maven (`mvn -B -o test-compile` in `Server/`).
3. Regenerate Godot GDScript bindings + `CardP` accessors:
   ```sh
   python3 Scripts/protocol_schema.py --generate
   python3 Scripts/protocol_schema.py --check
   ```
   (`--generate` invokes `Client/addons/protobuf/protobuf_cmdln.gd` via Godot and runs `Client/tools/sync_card_property_accessors.py`.)
4. Never hand-edit generated Java or `Client/src/proto/*.gd` files; commit schema and generated bindings together.

### 5.2 Wire Compatibility Rules

- **Field numbers are permanent.** Never renumber or reuse removed field tags; use `reserved` when retiring fields.
- **Preserve enum numeric values** and zero/default values.
- **Single representation:** Prefer existing property messages and `oneof` payloads over duplicating card fields across messages.

---

## 6. Godot Client Architecture (`Client/`)

### 6.1 Autoloads, Scenes, and Presentation Invariants

- **Godot 4.7**, 1920×1080 design viewport, main scene `Client/src/MainMenu/MainMenu.tscn`.
- **Autoload singletons (`Client/project.godot`):**
  - `GS` (`src/GlobalScripts/GameState.gd`) — Session/game state, initiative/phase helpers, preview/popup lifecycle, socket URLs and teardown.
  - `SS` (`src/GlobalScripts/SelectionState.gd`) — Interactive target/attacker/blocker selection state.
  - `CS` (`src/GlobalScripts/CardScript.gd`) — Centralized card rendering, frame/border styling, printed-stat delta coloring, knowledge icon formatting, art loading.
  - `O` (`src/GlobalScripts/Options.gd`), `SFX` (`src/GlobalScripts/SoundEffects.gd`), `CursorTheme` (`src/GlobalScripts/CursorTheme.gd`), `ArtDownload` (`src/Startup/CardArtDownloader.gd`).
- **Scene layout:** `src/MainMenu/`, `src/GameBoard/` (board zones, HUD layout, motion/damage/arrow/phase presentation, controls), `src/Cards/` (`Card.tscn`, `SquareCard.tscn`, `CollectionCard.tscn`, `DecklistCard.tscn`, `AbilityCard.tscn`, `CardPreview.gd`, `RelatedCardPreview.gd`), `src/DeckBuilder/`, `src/Draft/`, `src/Tutorial/`, `src/Themes/`.
- **Approved UI/asset invariants:**
  - **Resting hand height:** Player's resting hand intentionally occupies **half the card height** (partial card visibility below the viewport at rest is approved design; do not expand without explicit user approval).
  - **Image padding:** Preserve PNG canvas sizes including transparent padding (`5:7` card art, `1:1` icons); never crop or batch-trim.
  - **Shared card variants:** When modifying card presentation, verify all variants (hand/board, square, collection, deck-list, preview, ability-card).

### 6.2 Network Layer, Protocol Bindings, and Asset Sync

- Separate WebSocket transports: `src/ServerSocket.gd` (profile/queue), `src/GameSocket.gd` (match), `src/Draft/DraftSocket.gd` (draft), `src/Tutorial/TutorialGameSocket.gd` (local scripted tutorial), sharing `src/GlobalScripts/SocketTransport.gd`.
- Generated bindings live in `Client/src/proto/*.gd`.
- **Clean-checkout asset staging:** Copy `Guides/omen_cards.json` → `Client/assets/card-data/omen_cards.json` and `Card Art/base` + `Card Art/placeholders` → `Client/assets/card-images/` before `godot --headless --editor --path Client --import --quit`. These staged copies are not authoritative sources.

### 6.3 Client Regression & Visual Evidence Harness

- **Headless functional suites (`Client/tests/`):**
  - `regression.tscn` (`regression.gd` orchestrating `suite_incremental_updates.gd`, `suite_zone_movement.gd`, `suite_card_ui_controls.gd`, `suite_draft_builder.gd`, `suite_touch_controls.gd`).
  - `sound_effects.tscn`, `tutorial_flow.tscn`, `integration_smoke.tscn`.
- **Graphical verification:** Visual changes require local `xvfb-run -a` viewport captures driven by authoritative server snapshots (`VisualEvidence.gd`, `todo_screenshots.tscn`, `Scripts/visual_compare.py`), inspected locally.

---

## 7. Tooling & Local Verification Workflows (`Scripts/` & `.agents/`)

### 7.1 Local Test Suites & Quiet Verification Commands

Remote CI / `runner-reports` polling is **retired globally**; all verification runs locally.

- **Goal-scoped quiet verification (preferred):**
  ```sh
  python3 .agents/scripts/goal_ctl.py verify <GOAL-ID> --cwd <worktree>
  ```
- **Subsystem quiet runners (`.agents/skills/omen-verify/scripts/run_quiet_tests.py`):**
  - Server compile check: `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --compile-only`
  - Server tests (offline Maven): `mvn -B -o test` (or narrow `-Dtest=ClassName#method`) in `Server/`.
  - Python scripts & audits: `python3 -B -W error -m unittest discover -s Scripts -v`
  - Protocol schema check: `python3 Scripts/protocol_schema.py --check`
  - Godot headless import & suites:
    ```sh
    godot --headless --editor --path Client --import --quit
    godot --headless --path Client res://tests/regression.tscn
    ```
  - Backend integration smoke (ephemeral port): `python3 Scripts/run_backend_integration.py --port 0`

### 7.2 Impact Selection, Asset Audits, and Integration Smoke

- **`Scripts/test_impact.py`** (tested by `Scripts/test_test_impact.py`) — Conservative file-to-test selector mapping changed paths to narrow Server/Client/Protocol/Python suites (`None` means full coverage). Keep accurate whenever adding/renaming test suites.
- **`Scripts/artwork_audit.py` & `Scripts/client_asset_audit.py`** — Read-only catalogue/artwork parity and client asset inventory checks (never fabricate missing artwork).
- **`Scripts/deploy-*.sh`** — External deployment helpers (`deploy-ec2.sh`, `deploy-godot-web.sh`, `deploy-itch.sh`). Never run deployments without explicit user approval; preserve hardcoded EC2 host and SSH key defaults in `Scripts/deploy-ec2.sh`.

---

## 8. Approved Rulings & Known Implemented-vs-Spec Gaps

### 8.1 Approved EVENT-001 Nested-Damage Transaction Ruling (2026-12-09)

**User-approved option A:** If any nested damage operation fails, abort the **entire parent authoritative damage transaction**, not merely the failing child. Restore all affected authoritative match state, including card/player Health and Shield, zone membership and order, combat/death bookkeeping, pending terminal state, and other mutations caused by the parent or descendants. Discard the parent and descendants' staged event facts, trigger captures, recorder/replay writes, network-visible messages, and terminal effects. No partial gameplay or outward effect may commit. The rule applies to recursive Trample and other nested damage, including Lifelink, Drain, death, and shield interactions. Preserve existing approved damage calculation, replacement/trigger ordering, and nonrespondable alternate-victory checkpoints; prevalidate or stage the complete operation and its descendants before one authoritative commit; a caught child failure must poison the parent transaction. Crash-consistent persistence remains deferred.

### 8.2 Current Code vs. Authoritative Spec Gaps

These gaps were verified directly against the codebase during the 2026-12-10 audit. Do not infer new rulings from current code; align code to the authoritative spec under the corresponding implementation goals:

1. **Aegis Asset Transform (`CitadelConstructionSite`) turn-start ordering:** `OMEN_Rules_Reference.md` requires closing the Aegis observation interval and evaluating `Citadel Construction Site` Transform *before* essence and permanent Shield refresh so a newly transformed `The Iron Citadel` triggers in that same turn's ordinary start-of-turn phase. Currently, `Turns.newTurn()` runs `Player.newTurn()` → `repayDebtAtTurnStart()` → `draw()` → `processBeginEvents()`, and `CitadelConstructionSite` listens to `EventType.Turn_Start` (inside `processBeginEvents()`).
2. **`Retaliate` structured keyword in `Card.Keyword`:** `OMEN_Rules_Reference.md` and `Guides/omen_cards.json` define `Retaliate: 1` as a presence-based structured keyword on `base.SecurityOfficer` and `base.AegisMarshal`. Currently, `Card.Keyword` does not declare a `Retaliate` enum value; both cards implement `Blocker_Combat_Survived` triggers and print `"Retaliate: ..."` in card text.
3. **Legacy Server enum/class names:** `Card.Keyword` still retains deprecated enum entries for retired mechanics (0 cards in `omen_cards.json`), and `CardType.Spell` / `Cantrip` / `Ritual` remain the Java implementation types for the authoritative `Action` + `Fast` card taxonomy.
4. **Direct mutable damage paths (`OMEN-EVENT-001`):** `StagedMatchTransaction` and `StagedNonlethalDamagePlan` exist in `com.visitor.game.events`, while legacy mutable `Damagable.receiveDamage` and `Combat.dealDamage` paths still require full transactional migration and rollback regressions under §8.1.
