# OMEN — Current-State Implementation Guide

> **Status:** Authoritative current-state implementation guide (synchronized 2026-12-11 for the 272-card `base` + `set2` catalog and Waves 6–9B). Replaces all historical patch logs, supersede chains, and legacy mechanic drafts.

---

## 1. Authority, Companion Docs, and Catalogue Snapshot

When specs and code disagree, **never treat source code quirks as approved rulings**. Authority hierarchy:

1. **`Guides/omen_cards.json`** — Authoritative card catalogue: stable `base.*` and `set2.*` IDs, display names, essence costs, knowledge requirements, printed stats, structured keywords, types/supertypes/subtypes, `generatedOnly`, `transformInto`, `flavorText`, and exact rules text.
2. **`Guides/OMEN_Comprehensive_Rulebook.md`** — Authoritative numbered gameplay rules specification and approved rulings (companion quick reference: `Guides/OMEN_Rules_Reference.md`).
3. **`Guides/OMEN_Card_Text_Conventions.md`** & **`Guides/OMEN_Color_Pie.md`** — Canonical wording, symbol notation, structured keyword deduplication, and faction mechanical pie boundaries.
4. **This guide (`Guides/Implementation/OMEN_Implementation_Guide.md`)** — Current-state engineering architecture, invariants, card-authoring recipes, protocol/client/website contracts, and local verification workflows.

### Companion Technical Docs (`Guides/docs/` & `Guides/archive/`)

See [`Guides/README.md`](../README.md) for the complete categorized index of all guides and design docs, including:

- `Guides/docs/RULES_ENGINE_GUIDE.md` — `OMEN-ENGINE-003` rules-engine refactor architecture and `com.visitor.card.dsl` card-authoring guide.
- `Guides/docs/MATCH_EXECUTION.md` & `Guides/docs/MATCH_REPLAY_LOG.md` — `MatchExecutor` threading model and deterministic JSONL replay recording.
- `Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md` — Unified typed event/replacement pipeline (`OMEN-EVENT-001`).
- `Guides/docs/SECURITY_AUTH_DESIGN.md` (`OMEN-SEC-001`), `Guides/docs/DYNAMODB_PERSISTENCE_DESIGN.md` (`OMEN-DB-001`), `Guides/docs/DELTA_SYNC_WIRE_CONTRACT.md` (`OMEN-PROTO-003`), `Guides/docs/NETWORK_RESILIENCE_BENCHMARK.md` (`OMEN-NET-001`).
- `Guides/docs/RANKED_MATCHMAKING_DESIGN.md` (`OMEN-RANK-001`), `Guides/docs/TOURNAMENT_RUNS_DESIGN.md` (`OMEN-RUNS-001`), `Guides/docs/BO3_SIDEBOARD_DESIGN.md` (`OMEN-BO3-001`), `Guides/docs/CLIENT_THEMES_DESIGN.md` (`OMEN-THEMES-001`).
- `Guides/archive/README.md` — Historical archive index (superseded snapshots preserved for provenance).

### Catalogue Snapshot (Verified Against `Guides/omen_cards.json`, `sets/base/`, and `sets/set2/`)

- **Total cards:** **272** records with **1:1 parity** against **272** Java classes (`205` in `Server/src/main/java/com/visitor/sets/base/` + `67` in `Server/src/main/java/com/visitor/sets/set2/`, enforced by `CardCatalogMetadataParityTest`) and **272** `5:7` (`750×1050`) PNGs (`205` in `Card Art/base/` + `67` in `Card Art/set2/`).
  - **Set 1 (`"set": "base"`):** **205** cards (`172` deck-buildable + `33` `generatedOnly`: `179` mono-faction + `26` base Tomes). Legal by default in Constructed & Draft.
  - **Set 2 (`"set": "set2"`):** **67** deck-buildable cards (`57` dual-faction multicolored + `10` dual-color choice+creation Tomes), with legacy `base.<Card> -> set2.<Card>` alias mapping (`OMEN-SET-001`, opt-in via `-Domen.sets.includeSet2=true` or explicit `legalSets`).
- **Deck-buildable vs. generated-only:** **239** deck-buildable (`172` base + `67` set2) and **33** `generatedOnly: true` (`26` Transform destinations, `5` Infrastructure Assets [`Prediction Terminal`, `Incubation Pod`, `Bone Altar`, `Ammunition Cache`, `Shield Station`], and `2` named token Units [`base.Bat`, `base.Zombie`]).
- **Types (Total / Deck-buildable / Generated-only):**
  - `Unit`: **107** (`81` deck-buildable, `26` generated-only; `83` base, `24` set2)
  - `Action`: **78** (`78` deck-buildable, `0` generated-only; `58` base, `20` set2)
  - `Asset`: **51** (`44` deck-buildable, `7` generated-only; `38` base, `13` set2)
  - `Tome`: **36** (`36` deck-buildable, `0` generated-only; `26` base, `10` set2; all 36 colorless)
  - **Supertype:** `Fast` (**40** cards: `28` base Actions, `2` base Units, `10` set2 Actions).
- **Transform pairs:** **26** approved source-to-destination pairs registered in `TransformCatalog` (`21` Unit-to-Unit, `3` Asset-to-Unit, `2` Asset-to-Asset; all in `base`).
- **Active structured keywords (24 in `Card.Keyword`; 21 printed in `omen_cards.json`):**
  - *Numbered (7):* `Adapt`, `Debt`, `Forecast`, `Insight`, `Mobilize`, `Regenerate`, `Shrapnel` (note: in Java `Card.Keyword.isNumbered()` returns `true` for the 6 printed-number keywords `Adapt`, `Debt`, `Forecast`, `Mobilize`, `Regenerate`, `Shrapnel`, while `Insight` carries its numeric cap `1..3` in `omen_cards.json`).
  - *Presence-based active (14):* `Blitz`, `Command`, `Deadly`, `Decay`, `Defender`, `Drain`, `Evasive`, `FirstStrike`, `Harvest`, `Killer`, `Reach`, `Retaliate`, `Trample`, `Transform`.
  - *Retained global engine keywords (3; 0 printed cards currently):* `Lifelink`, `Unblockable`, `Vigilance`.
  - *Named keyword actions (non-structured, in text):* `Suppress`, `Displace N`, `Lien N`, `Lockdown N`, and `Impulse` play.
- **Targeted lookup:** Always query cards and guide sections via `.agents/skills/omen-spec-lookup/scripts/query_specs.py` (`card`, `filter`, `toc`, `section`, `grep`) rather than loading raw monolithic files.

---

## 2. Repository & Subsystem Architecture

| Subsystem | Path | Stack / Role |
|---|---|---|
| **Rules Engine & Server** | `Server/` | Java 9 bytecode (JDK 11+/21), Maven WAR (`com.ccg:Visitor`), Jetty WebSockets, AWS SDK v2 DynamoDB / in-memory persistence, JUnit 4. Preserves `com.visitor.*` packages. |
| **Wire Protocol** | `Server/src/main/proto/` | Single authoritative protobuf3 schema source (5 `.proto` files). Generates Java (Maven) and GDScript (`Scripts/protocol_schema.py`). |
| **Godot Client** | `Client/` | Godot 4.7.2, GDScript, 1920×1080 design viewport, `src/MainMenu/MainMenu.tscn`, 7 switchable Dark Low Fantasy themes, delta sync, Bo3 sideboard & Tournament Runs UI, sticker emotes. |
| **Static Website** | `Website/` | Framework-free static multi-page site (`index.html`, `cards.html`, `factions.html`, `lore.html`, `rules.html`, `learn*.html`, `tutorial.html`, `quiz.html`), synced directly from `Guides/omen_cards.json` and `Card Art/` (`sync-art.py`, `optimise-art.py`, `check-site.py`, Playwright `smoke-test.cjs`). |
| **Tooling & Audits** | `Scripts/` | Python 3 schema generator, impact selector, artwork/asset/export/doc-coherence audits, backend integration harness, visual comparison. |
| **Specs, Lore & Goals** | `Guides/`, `Lore/`, `goals/` | Authoritative rules/catalogue/docs, Dark Low Fantasy narrative canon, and per-goal sharded tracking (`work/<goal-id-lowercase>`). |

---

## 3. Server Rules Engine (`Server/`)

### 3.1 Concurrency, MatchExecutor, Security & WebSocket Endpoints

- **Single-threaded match ownership (`OMEN-NET-001` hardened):** All live match state mutations MUST execute on the match's dedicated owner thread via `com.visitor.game.MatchExecutor` (`action(Runnable)` for player/game actions with bounded queues, `control(Runnable)` for lifecycle/control commands, `await(CompletableFuture<T>)` for blocking on player decisions). Outbound traffic uses a bounded FIFO `OutboundFrameSender` to isolate slow clients. Never mutate a live `Game` from an unrelated thread.
- **Authentication & transport security (`OMEN-SEC-001`):** Opaque server-issued session tokens (`SessionRegistry`), protobuf WebSocket authentication, strict seat/mode binding, Origin checks, and DoS/frame-size/rate limits across endpoints.
- **Server coordination (`com.visitor.server`):**
  - `GameServer` — Central registry of active games, Bo3 series, drafts, ranked/run queues, match history, and `/health` observability.
  - Endpoints: `GeneralEndpoint` (profile/auth/queue/collection/runs), `GameEndpoint` (human-vs-human/AI match, Bo3 series, and rate-limited emote WebSocket), `DraftEndpoint` (draft WebSocket), `AiEndpoint` / `AiVsAiEndpoint` (AI-driven matches), sharing `GameEndpointInterface`.
- **Server-authoritative legality:** All play/activate/study/attack/block/choice/sideboard legality is validated server-side (`ClientActions`, `ZoneAndLegality`, `Bo3SideboardValidator`, `TournamentRunValidator`, `IllegalGameActionException`). Both human clients and `AiStrategy` / `DraftAi` obey identical legality rules.

### 3.2 Refactored Game Architecture (`com.visitor.game.parts` — `OMEN-ENGINE-003`)

`OMEN-ENGINE-003` collapsed the legacy 17-class inheritance hierarchy down to **8 cohesive layers** backed by **3 composed collaborators** and a composable card-authoring DSL (`com.visitor.card.dsl`):

1. `Base` — Core match state (`players`, `phase`, `turnPlayer`, `activePlayer`, `passCount`, `turnCount`, `ended`, Debt ledger, `PendingTransformQueue`, `Zone` enum, `ownerServer`).
2. `ZoneAndLegality` — Zone lookup, card extraction/placement, legality/predicate checks, and queries (consolidating legacy `Getters`/`Extractors`/`Putters`/`Checkers`/`HigherOrder`).
3. `Messaging` — Player/endpoint bindings (consolidating legacy `Connections`), delta/full `UpdateGameStateP` broadcasts (`OMEN-PROTO-003`), interactive prompts (`selectFrom`, `orderCards`, `forecast`, `assignDamage`, `selectXValue`, `selectKnowledge`, `publishOptionalReplacementChoice`), and `gameEnd(UUID, boolean)`.
4. `Events` — Event dispatch (`processEvents()`), deferred deregistration (`toDeregister`), transaction event buffering (`bufferedTransactionEvents`), and nonrespondable `claimAlternateVictory(...)`.
5. `Stack` — Spell/ability stack (`addToStack`, `resolveStack`), unified priority checkpoint bridging legacy `Card` resolution and typed triggers (`resolveTopTypedTriggerAtCheckpoint`).
6. `Actions` — Card/player mutation helpers (`draw`, `discard`, `destroy`, `sacrifice`, `purge`, `mobilize`, `displace`, `applyLien`, `applyLockdown`, `addShield`, etc., consolidating legacy `CardDelegators`/`PlayerDelegators`).
7. `ClientActions` — Server entry points for every `ClientGameMessage` (`playCard`, `activateCard`, `studyCard`, `pass`, `redraw`, `keep`, `concede`, attacker/blocker/damage/choice responses, `sendEmote`).
8. `Game` — Concrete match facade delegating to composed collaborators:
   - `TurnManager` — Phase machine (`changePhase`), `newTurn()`, pre-refresh Turn-Start Transforms, `repayDebtAtTurnStart()`, `processLienUpkeep()`, and `endTurn()`.
   - `CombatEngine` — Combat damage waves (`dealCombatDamage`), First Strike wave snapshots, `Shrapnel N` blocker-declaration damage, `Killer` two-wave combat, and `Retaliate` survival emission.
   - `EventStagingEngine` — Staged transactional operations (`executeExpandedDrawAtomically`, `reorderDeckCardAtomically`, `createCardInHandAtomically`) coordinated with `EventCoordinator`.

### 3.3 Turn-Start, Phase Machine, and End-of-Turn Ordering

- **Phases (`Types.Phase`):** `REDRAW` → `BEGIN` → `MAIN_BEFORE` → `ATTACK` → `ATTACK_PLAY` → `BLOCK` → `BLOCK_PLAY` → `MAIN_AFTER` → `END` → next `BEGIN`. If no attackers are declared in `ATTACK`, `TurnManager.changePhase()` skips directly to `MAIN_AFTER`.
- **Pending Transform checkpoint:** `TurnManager.changePhase()` drains `processPendingTransformsAtCheckpoint()` before advancing any phase so queued Transforms finish before exposing another action.
- **Authoritative turn-start sequence (`TurnManager.newTurn()`):**
  1. **Pre-refresh Aegis Asset Transform (`evaluatePreRefreshTurnStartTransforms`):** Close Aegis observation interval and evaluate `Citadel Construction Site` (`base.CitadelConstructionSite`) Transform before resource/Shield refresh so a newly transformed `The Iron Citadel` triggers in Step 5 of that same turn.
  2. **Refresh (`Player.newTurn()`):** Refill active player's essence to `maxEnergy`, restore 1 normal study, ready battlefield permanents (consuming suppression counters on suppressed Units), apply `Decay`, and replenish permanent Shield to `maxShield` for the active player and their units in Play. Replenishment is not a shield grant, healing, readying, or Mobilize event; suppression does not prevent it.
  3. **Debt repayment (`repayDebtAtTurnStart`):** Repay full due Debt using any available essence (including temporary essence). Failure to repay ends the game immediately (`gameEnd(player, false)`) before draw. Successful aggregate repayment emits one `Debt_Repaid` event.
  4. **Normal draw:** Draw 1 card (skipped on the opening turn, `turnCount == 0`).
  5. **Lien upkeep & start-of-turn abilities (`processLienUpkeep`, `processBeginEvents`):** Resolve `Lien N` upkeep taxes (pay `{N}` or sacrifice the permanent), then emit `Turn_Start` and resolve ordinary start-of-turn triggers (including a newly transformed `The Iron Citadel`).
- **End-of-turn sequence (`TurnManager.endTurn()`):**
  1. Evaluate end-of-turn Transform conditions before other end-of-turn abilities resolve.
  2. Process `Turn_End` events (`processEndEvents`), including `Regenerate`, `Lockdown` counter decrements, and alternate-victory checkpoints.
  3. Apply `LastStand` cleanup (`consumeLastStand`), purge unplayed `Impulse` cards, and expire temporary stats/shields/energy/free-play credits (`Player.endTurn()` visits all zones so temporary effects do not leak across zone moves).
  4. Enforce 7-card maximum hand size discard for the turn player, flush events, advance to `BEGIN`.

### 3.4 Stack, Priority, and Action / Fast Timing

- **Action & Fast:** Authoritative card type is `Action` with an independent `Fast` supertype (Slow Actions and Fast Actions; Fast Units/Assets also permitted). In Java, `Cantrip` (Fast) and `Ritual` (Slow) extend `Spell` (`CardType.Spell`) and set `playable.setFast()` / `playable.setSlow()` with `setEphemeral()`.
- **Play acceptance & targeting:**
  - Lock `Insight` cost reduction when play is accepted and paid.
  - Snapshot the controller's knowledge before the card begins resolving; use that snapshot for its conditional upgrades (including entry effects of that play). Continuous knowledge effects recalculate continuously.
  - Units with targeted entry abilities may be played without legal entry targets (skip the targeted effect). Mandatory triggers without legal targets are skipped.
  - If a card has partially invalid targets at resolution, resolve remaining legal targets and independent effects. If cancelled (e.g., `base.SignalInterruption`) or fully target-invalidated, incur no Debt and do not trigger printed Forecast.
- **Resolution order for played cards:** Incur printed `Debt` on successful resolution → `Forecast` → ordinary card effects. Direct creation incurs no Debt and does not trigger printed Forecast; free play still incurs Debt.

### 3.5 Combat, Damage, Shields, and Lethal Cleanup

- **Combat (`CombatEngine.java` & `Damagable.java`):**
  - Upon blocker declaration, `Shrapnel N` on blocked attackers immediately deals `N` damage to the defending player.
  - Combat resolves in two waves when `FirstStrike` is present: First Strike wave (with lethal cleanup) followed by regular wave. `Killer` uses the identical two-wave combat-damage and lethal cleanup path (`CombatEngine.killerAttack`).
  - **Shields (§13.14 rulings):** Permanent Shield replenishes at its controller's turn start (never at turn end; Transform does not replenish Shield). Temporary Shield increases current Shield only and expires at end of turn (`base.ProtectiveField` base mode grants temporary Shield; `{Y}{Y}` mode grants permanent Shield). Shield conditions require positive current Shield.
  - **Damage attribution & triggers (§13.14 Option 1):** *"Survives damage"* and all damage-taken triggers (`Adapt`, `Evolutionary Incubator`, `Living Rampart`, `Drain`, etc.) strictly require **actual Health damage** (`> 0` after Shield absorption); fully shield-absorbed damage emits `Shield_Damage_Absorbed` instead. `set2.ArmoredSurvivor` (once per turn) and `set2.BastionEvolution` explicitly observe `"survives damage or its Shield absorbs damage"`.
  - **Effective Attack** is floored at `0`. `Purge` is not death (does not emit `Death`).
  - **Retaliate:** Triggers once per completed blocking combat after lethal checks (`Blocker_Combat_Survived`), using the surviving blocker's form at that checkpoint. Shield-only and zero-damage blocking combat qualify; multiple damage packets do not multiply triggers; Killer attacks do not qualify.

### 3.6 Unified Event Pipeline & Staged Transactions (`com.visitor.game.events`)

The server uses the unified, transactional event/replacement pipeline (`OMEN-EVENT-001`, see `Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md`):

- **Core types:** `EventFoundation`, `EventId`, `EventCause`, `EventAttempt` / `TypedAttempts`, `EventFact` / `TypedFacts`, `EventAbility` / `EventAbilities`, `SourceSnapshot`, `CommittedOutcome`.
- **Coordinator & replacements:** `EventCoordinator`, `LiveEventCoordinator`, `MandatoryReplacementResolver`, `MixedReplacementResolver`, `MixedReplacementOperation`, `OptionalReplacementSession`, `PendingOptionalReplacement`, `OptionalReplacementPreferences`, `ReplacementBatchEvaluator`, `ReplacementBatchSession`, `ReplacementChildContinuation`, `ReplacementResult`.
- **Staged transactions:** `StagedMatchTransaction`, `StagedCardState`, `StagedInactiveZonePlan`, `StagedNonlethalDamagePlan`, `EnclosingTriggerBoundary`, orchestrated via `EventStagingEngine`. Staged operations buffer outbound messages (`GameBufferedOutboundMessages`) and event publication (`Events.bufferedTransactionEvents`) until atomic commit, rolling back on failure.
- **Event dispatch (`Events.processEvents`):** FIFO event order; per event, turn player's `triggeringCards` run before opponent's in registration order; deregistration is deferred until outermost `eventProcessingDepth == 0`.

### 3.7 Alternate Victory Conditions & Tiebreaker

Five mono-faction Assets implement alternate victory (`OMEN-BALANCE-002` thresholds and `OMEN-LORE-006` display names):
- `The Unified Theorem` (`base.TheTheoryofEverything`): `15{B}`
- `The Final Evolution` (`base.TheFinalEvolution`): 3 transformed allied units each `>= 5{A}` and `>= 5{H}` current remaining Health
- `The Great Offering` (`base.TheGreatOffering`): `14` soul counters
- `Total Insurrection` (`base.TotalWar`): `15` assault counters
- `Total Containment Mandate` (`base.AbsoluteDominion`): `5` dominion counters

- **Nonrespondable settlement:** Alternate-win triggers do **not** open a player response window. They call `Events.claimAlternateVictory(winner, stillValid)` (or `VictoryHooks`) during their event checkpoint.
- **Revalidation & source continuity:** At checkpoint settlement, the condition is revalidated and requires the same source Asset to remain in Play under the same controller (and not disabled by `Lockdown`). Named progress counters clear on leaving Play; copies accumulate independently.
- **Simultaneous tiebreaker (2026-12-09):** In `Events.processEvents()`, if both players simultaneously satisfy terminal victory conditions at the same checkpoint, **the player whose turn it is (`turnPlayer`) wins** (no draw outcome in the wire protocol). Sequentially resolved terminal outcomes stop immediately on the first terminal result.

### 3.8 Persistence, Matchmaking, Runs, Bo3, Emotes & AI (Waves 7–9B)

- **Pluggable Persistence (`com.visitor.persistence`, `OMEN-DB-001`):** Repository abstraction (`ProfileRepository`, `DeckRepository`, `MatchLogRepository`, `SessionRepository`, `TournamentRunRepository`, `ReplayBlobStore`) with `OMEN_DB_BACKEND=memory` offline default and AWS SDK for Java v2 DynamoDB backend (`D1`–`D4` Option A: separate On-Demand domain tables `<prefix>profiles`, `<prefix>decks`, `<prefix>matches`, `<prefix>sessions`, `<prefix>runs`; gzipped replay blobs; synchronous profile/deck/session writes + non-blocking async match-log writes off `MatchExecutor`).
- **Ranked Matchmaking (`OMEN-RANK-001`, `RANK-1A`):** Independent Constructed and Draft PvP ladders (`RankedMatchmakingQueue`, expanding ±100 MMR + 50/10s, unbounded at 180s) across 7 tiers (`Initiate` 100–1299, `Operative` 1300–1599, `Analyst` 1600–1899, `Warden` 1900–2199, `Arbiter` 2200–2499, `Sovereign` 2500–2799, `Apex` 2800+), Elo with RD-driven K-factor (provisional `K=48`, high-rank `K=16`), excluding AI/Tutorial/Solitaire.
- **7-Win / 3-Loss Tournament Runs (`OMEN-RUNS-001`, `RUN-1B`):** Server-authoritative Constructed Runs (deck locked) and Draft Runs (30–40 card active deck editable between matches strictly from the immutable server-owned 40-card drafted pool) tracked via `TournamentRunRecord` / `TournamentRunRepository`, paired by `RunMatchmakingQueue` (record differential widening +1/15s, unbounded at 120s), with atomic idempotent settlement.
- **Best-of-3 & 15-Card Sideboarding (`OMEN-BO3-001`, `BO3-1A`/`BO3-2`/`BO3-3A`/`BO3-4A`):** `Bo3Series` + `Bo3SideboardValidator` orchestrate Game 1 → 120s Sideboarding → Game 2 → 120s Sideboarding → Game 3 over a single stable WebSocket/`seriesId`, enforcing combined 3-copy limits, loser-first Game 2/3, asymmetric swaps within format bounds, automatic post-match revert, and single atomic Rank/Run settlement per completed series (`BO3_CONSTRUCTED`, `AI_BO3_CONSTRUCTED`, `P2_BO3_DRAFT_GAME`, `AI_BO3_DRAFT_GAME`, and Bo3 Tournament Runs).
- **In-Match Sticker Emotes (`OMEN-EMOTES-001`):** Server-validated canonical emote registry (`6` Dark Low Fantasy starter medallions) relayed over `GameEndpoint` with per-player server-side cooldown/rate limiting (`ClientGameMessage.sendEmote = 22`, `ServerGameMessage.emoteEvent = 15`).
- **Invariants, Replay & AI (`MatchStateInvariants`, `MatchRecorder`, `AiPlayer`, `AiStrategy`, `DraftAi`):** Structural & perspective-privacy validation, JSONL replay verification (`MatchReplayVerifier`), and server-authoritative AI exercising identical legality checks.

---

## 4. Card Model, Keywords, and Mechanics

### 4.1 Card Base Classes, Properties & DSL (`com.visitor.card`)

- **Base class:** `Card` owns identity (`UUID`), `name`, `text`, `flavorText`, `knowledge`, `types`, `subtypes`, `counters`, `zone`, `owner`, `controller`, intrinsic/granted keywords, and `Transforming` state.
- **Composition via `card/properties/`:** Keep property state in the dedicated property component rather than adding ad-hoc fields to `Card`:
  - `Playable` — cost, slow/fast timing, persistent/ephemeral destination, play/resolve hooks.
  - `Damagable` — printed/max/current attack, health, permanent/temporary shield, combat flags, damage/heal/lethal handling.
  - `Activatable` — `ActivatedAbility` list (costs, targeting, depleting, slow/fast).
  - `Studiable` — study allowance, purge-on-study, Tome extra study effect.
  - `Triggering` — `EventChecker` registrations (registered while in Play).
  - `Targetable` — targeting constraints and selection prompts.
  - `Attachable` — attachment host binding and post-Transform reconciliation (`reconcileAfterTransform`).
- **Card Authoring DSL (`com.visitor.card.dsl`, `OMEN-ENGINE-003`):** Composable, correct-by-construction primitives — `KnowledgeCost`, `Targets`, `Ability`, `TriggerDsl`, `Modifiers`, `Auras`, `TransformSupport` + `MultiTurnTransformTracker`, `VictoryHooks`, `Queries`, `Tokens` — documented in `Guides/docs/RULES_ENGINE_GUIDE.md` §7.
- **Card type subclasses (`card/types/`):** `Unit`, `Asset`, `Spell` (`Cantrip`, `Ritual`), `Tome`, `Attachment`, `Junk`. Token helper: `sets/token/UnitToken`.
- **Containers (`card/containers/`):** `AbilityCard`, `ActivatedAbility`, `Damage`, `Effect`, `EventChecker`, `TargetSelections`.

### 4.2 Authoritative Mechanics Reference

| Mechanic | Engine Entry Point(s) | Authoritative Semantics |
|---|---|---|
| **Transform** | `TransformCatalog`, `TransformSupport`, `MultiTurnTransformTracker`, `Transforming`, `PendingTransformQueue`, `TransformCheckpointTransaction` | Preserves live card `UUID`, modifiers, counters (including suppression counters), attachments (`reconcileHostedAttachmentsAfterTransform`), and banked progress across zones. Asset-to-Unit Transform enters ready unless otherwise stated. Does not replenish Shield. Runs at safe checkpoints (`changePhase`, priority checkpoints). |
| **Shrapnel N** | `Card.Keyword.Shrapnel`, `CombatEngine` | Red numbered combat keyword. Whenever a Unit with `Shrapnel N` is blocked, it immediately deals `N` damage to the defending player upon blocker declaration. |
| **Displace N** | `Actions.displace(...)` | Blue named positional removal. Moves target enemy Unit or Asset from Play into its controller's Deck as the `N`th card from top (1-indexed, clamped to bottom if `< N - 1` cards), running ordinary leave-play cleanup. |
| **Lien N** | `Actions.applyLien(...)`, `TurnManager.processLienUpkeep(...)` | Purple named upkeep tax. Places `N` Lien counters on target enemy Unit or Asset; at the start of its controller's turn (after refresh, Debt, and draw), controller pays `{N}` or sacrifices the permanent. Persists in Play; clears on leaving Play. |
| **Lockdown N** | `Actions.applyLockdown(...)`, `TurnManager.endTurn()` | Yellow named Asset containment. Places `N` Lockdown counters on target enemy Asset; while `>= 1` counter remains, activated/triggered/observer abilities, Transform checks, and alternate-victory claims are disabled. Removes 1 counter at end of its controller's turn. |
| **Impulse Play** | `SpoilsofWar`, `NotoriousRaiders`, `TurnManager.endTurn()` | Reveals top `N` cards of your Deck (no draw / no deck-exhaustion loss); playable until end of turn (cannot be studied); unplayed cards are purged at end of turn before hand-size discard. |
| **Mobilize N** | `Actions.mobilize(player, sourceId, n)`, `Card.readyByMobilize()` | Readies up to `N` depleted allied permanents (decrementing suppression on suppressed targets without readying; emitting `EventType.Mobilized` only for actual readying). Printed `Mobilize` is restricted to permanents; Actions write Mobilize in effect text order. |
| **Command N** | `Card.Keyword.Command` + per-card continuous/triggered checks | Threshold counts ready allied units in Play (other allied units for Unit sources; total allied units for Assets). Continuous bonuses recalculate without duplicate application and recheck lethal state after Health loss. |
| **Suppress** | `MulticolorEffects.suppress(game, targetId[, times])` | Named action adding suppression counter(s); does not prevent turn-start Shield replenishment; preserved across Transform; cleared on leaving Play. |
| **Retaliate** | `Card.Keyword.Retaliate`, `EventType.Blocker_Combat_Survived` (`CombatEngine`) | Once per completed blocking combat after lethal checks, using surviving form. Shield-only / 0-damage blocks qualify; Killer attacks do not. |
| **Debt N** | `Base.incurDebt`, `Base.getDebtDue`, `TurnManager.repayDebtAtTurnStart` | Incurred on successful resolution before Forecast/effects; repaid at next controller turn start after refresh, before draw. Failure ends the game immediately. Aggregate repayment emits one `Debt_Repaid` event. |
| **Forecast N** | `Deck.forecastCandidates`, `Messaging.forecast` | Inspect up to `N` top cards of deck, choose order/bottoming. Printed Forecast requires successful play resolution (not direct creation). Emits `Forecast_Completed` with inspected/bottomed counts. |
| **Insight N** | `MulticolorEffects.installInsight`, `MulticolorEffects.syncInsightCost` | Reduces cost by 1 per `{B}` above printed `{B}` requirement (up to `N`, floored at 0); locked when play is accepted and paid. |
| **Tomes & Study** | `Tome.java`, `Studiable.java`, `EventType.Study` | Study consumes 1 study allowance, purges the Tome from hand, grants essence and knowledge, executes extra study effect (e.g. create card), emits `Study`. |

### 4.3 Faction & Catalogue Invariants

- **Knowledge is persistent** (never spent). Notation: repeat 1–5 same-color icons (`{B}{B}`), compact >5 (`6{B}`); paired signed stat modifiers (`+1{A}/+0{H}`).
- **Aegis (Yellow) restrictions:** No `Vigilance` and no `Cancel` on any Yellow card (including hybrids and transformed forms). Global engine support for both mechanics remains intact for non-Yellow cards.
- **Ash (Red) restrictions:** No printed or granted `Trample` on any Red card (including hybrids and transformed forms). Global `Trample` support remains intact for non-Red cards.
- **Generated-only cards:** Excluded from random generation pools, decklists, and Draft packs; explicit creation by named effects and Transform destinations is allowed.
- **Engine card clarifications (settled):**
  - `Singularity Protocol`: Free Actions qualify when printed essence cost `> 0` and actual paid essence `< printedCost` (including 0); printed 0-cost Actions do not qualify.
  - `Evolutionary Overseer`: Only positive permanent Attack grants qualify for healing (not Transform printed Attack changes, temporary buffs, or continuous auras).
  - `Infernal Accountant`: One `Debt_Repaid` event per aggregate repayment; none on failed repayment or 0 Debt due.
  - `The Endless Funeral`: Clears ritual counters on leaving Play.

### 4.4 Card Authoring Recipes & Shared Helpers

1. **ID & class naming:** Class `Server/src/main/java/com/visitor/sets/<set>/<PascalId>.java` (`base` or `set2`) must match `<set>.<PascalId>` in `Guides/omen_cards.json` and pass `CardCatalogMetadataParityTest` and `CardCatalogTest`.
2. **Choose base class:** Extend `Unit`, `Asset`, `Cantrip` (Fast Action), `Ritual` (Slow Action), or `Tome`.
3. **Prefer `com.visitor.card.dsl` primitives** (`KnowledgeCost`, `Targets`, `Ability`, `TriggerDsl`, `Modifiers`, `Auras`, `TransformSupport`, `VictoryHooks`, `Queries`, `Tokens`; see `Guides/docs/RULES_ENGINE_GUIDE.md` §7) alongside `MulticolorEffects` helpers (`oncePerTurn`, `suppress`, `grantShield`, `installInsight`, etc.). Always resolve `controller` dynamically inside lambdas rather than eagerly capturing it at construction time.
4. **Transform cards:** Add `addIntrinsicKeyword(Keyword.Transform, false)`, override `createTransformDestination()`, enqueue `new PendingTransform(this, sourceId, destId)` via `TransformSupport`, and ensure the pair is registered in `TransformCatalog`.
5. **Continuous auras:** Override `getContinuousAttackBonusFor(Card)` / `getContinuousHealthBonusFor(Card)` (or use `Auras`) rather than mutating stats on enter/leave.

---

## 5. Wire Protocol Contract (`Server/src/main/proto/`)

### 5.1 Authoritative Schemas & Regeneration Workflow

`Server/src/main/proto/` is the **single source of truth** (no duplicate `.proto` files in `Client/`):

- `Types.proto` — `Phase`, `SelectFromType`, `GameType` (Bo1/Bo3 Constructed, Draft, AI, Tutorial), `Knowledge`, `CardP` (incl. `flavor_text = 38`), property messages (`PlayableP`, `StudiableP`, `ActivatableP`, `DamagableP`, `TriggeringP`, `AttachableP`, `TransformingP`), `Combat`, `Player`, `GameStateP`, `GameStateDeltaP` (`OMEN-PROTO-003`), `DraftState`, `RankLadder` / `RankInfoP` / `RankUpdateP` (`OMEN-RANK-001`), `RunFormat` / `RunStatus` / `RunStateP` (`OMEN-RUNS-001`), Bo3 series & sideboarding payloads (`OMEN-BO3-001`).
- `ClientMessages.proto` / `ServerMessages.proto` — Authenticated login/session envelopes (`OMEN-SEC-001`), profile/rank/collection/queue, Tournament Run lifecycle (`StartRun`, `QueueRunMatch`, `CancelRunQueue`, `ResignRun`, `GetActiveRuns`, `UpdateDraftRunDeck`, `RunStateUpdate`, `ActiveRunsResponse`), new game/draft/Bo3 series envelopes.
- `ClientGameMessages.proto` / `ServerGameMessages.proto` — Correlated in-match actions and prompts (`OMEN-PROTO-002`: `OrderCards`, `SelectFrom`, `SelectXValue`, `AssignDamage`, `SelectKnowledge`, `OptionalReplacementChoice`, `PickCard`), delta/full `UpdateGameStateP`, Bo3 sideboarding messages, in-match emotes (`SendEmote = 22`, `EmoteEvent = 15`), and `GameEnd` (with optional `RankUpdateP` and `RunStateP`).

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

See [`Client/README.md`](../../Client/README.md) for full scene inventory, local commands, and test suites.

### 6.1 Autoloads, Scenes, Themes & Presentation Invariants

- **Godot 4.7.2**, 1920×1080 design viewport, main scene `Client/src/MainMenu/MainMenu.tscn`.
- **Autoload singletons (`Client/project.godot`):**
  - `GS` (`src/GlobalScripts/GameState.gd`) — Session/game/series/run state, delta state application (`OMEN-PROTO-003`), initiative/phase helpers, preview/popup lifecycle, socket URLs and teardown.
  - `SS` (`src/GlobalScripts/SelectionState.gd`) — Interactive target/attacker/blocker selection state.
  - `CS` (`src/GlobalScripts/CardScript.gd`) — Centralized card rendering, frame/border styling, printed-stat delta coloring, knowledge icon formatting, Set 1/Set 2 + legacy alias art loading.
  - `O` (`src/GlobalScripts/Options.gd`) — Persisted audio, motion, UX, opponent-emote mute, and appearance (`theme_id`, `board_backdrop_id`, `card_back_accent_id`) settings in `user://settings.cfg`.
  - `SFX` (`src/GlobalScripts/SoundEffects.gd`), `CursorTheme` (`src/GlobalScripts/CursorTheme.gd`), `ArtDownload` (`src/Startup/CardArtDownloader.gd`).
- **Switchable Themes (`OMEN-THEMES-001`):** `Client/src/Themes/ThemeManager.gd` provides 7 WCAG-verified Dark Low Fantasy presets (`obsidian_amber`, `parallax_steel`, `strain_moss`, `covenant_amethyst`, `ash_iron`, `aegis_containment`, `high_contrast`), 5 board backdrops, and 6 card-back accents with instant runtime switching via `OptionsPanelBuilder.gd`.
- **Scene layout:** `src/MainMenu/` (rank badges, Bo1/Bo3 toggle, runs entry), `src/GameBoard/` (board zones, HUD, collapsible Action Log, Dark Low Fantasy animations, `SideboardOverlay`, Emote picker/popups & mute toggle), `src/Cards/` (`Card.tscn`, `SquareCard.tscn`, `CollectionCard.tscn`, `DecklistCard.tscn`, `AbilityCard.tscn`, `CardPreview.gd` with Lore/flavor modal, `RelatedCardPreview.gd`), `src/DeckBuilder/` (Main/Sideboard tabs, import/export), `src/Draft/`, `src/Runs/` (`TournamentRuns.tscn`), `src/Tutorial/`, `src/Themes/`.
- **Approved UI/asset invariants:**
  - **Resting hand height:** Player's resting hand intentionally occupies **half the card height** (partial card visibility below the viewport at rest is approved design; do not expand without explicit user approval).
  - **Image padding:** Preserve PNG canvas sizes including transparent padding (`5:7` card art, `1:1` icons/emotes); never crop or batch-trim.
  - **Shared card variants:** When modifying card presentation, verify all variants (hand/board, square, collection, deck-list, preview, ability-card).

### 6.2 Network Layer, Protocol Bindings, and Asset Sync

- Separate WebSocket transports: `src/ServerSocket.gd` (profile/queue/runs), `src/GameSocket.gd` (match/Bo3/emotes), `src/Draft/DraftSocket.gd` (draft), `src/Tutorial/TutorialGameSocket.gd` (local scripted tutorial), sharing `src/GlobalScripts/SocketTransport.gd`.
- Generated bindings live in `Client/src/proto/*.gd`.
- **Clean-checkout asset staging:** Copy `Guides/omen_cards.json` → `Client/assets/card-data/omen_cards.json` and `Card Art/base`, `Card Art/set2`, `Card Art/placeholders` → `Client/assets/card-images/` before `godot --headless --editor --path Client --import --quit`. These staged copies are not authoritative sources.

### 6.3 Client Regression & Visual Evidence Harness

- **Headless functional suites (`Client/tests/`):**
  - `regression.tscn` (`regression.gd` orchestrating `suite_menu_and_assets.gd`, `suite_deck_collection.gd` [incl. `suite_bo3_sideboard.gd`], `suite_socket_transport.gd`, `suite_incremental_updates.gd`, `suite_zone_movement.gd`, `suite_card_ui_controls.gd` [incl. `suite_emotes.gd`], `suite_draft_builder.gd`, `suite_touch_controls.gd`, `suite_tournament_runs.gd`).
  - `sound_effects.tscn`, `tutorial_flow.tscn`, `integration_smoke.tscn`.
- **Graphical verification:** Visual changes require local `xvfb-run -a` viewport captures driven by authoritative server snapshots (`VisualEvidence.gd`, `todo_screenshots.tscn`, `rank_ui_visual_check.tscn`, `runs_ui_visual_check.tscn`, `bo3_ui_visual_check.tscn`, `emote_ui_visual_check.tscn`, `reveal_visual_check.tscn`, `Scripts/visual_compare.py`), inspected locally.

---

## 7. Tooling & Local Verification Workflows (`Scripts/` & `.agents/`)

See [`Scripts/README.md`](../../Scripts/README.md) for the complete script inventory. Remote CI / `runner-reports` polling is **retired globally**; all verification runs locally.

### 7.1 Local Test Suites & Quiet Verification Commands

- **Goal-scoped quiet verification (preferred):**
  ```sh
  python3 .agents/scripts/goal_ctl.py verify <GOAL-ID> --cwd <worktree>
  ```
- **Subsystem quiet runners (`.agents/skills/omen-verify/scripts/run_quiet_tests.py`):**
  - Server compile check: `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --compile-only`
  - Server tests (offline Maven): `mvn -B -o test` (or narrow `-Dtest=ClassName#method`) in `Server/`.
  - Python scripts, audits & doc-coherence checks: `python3 -B -W error -m unittest discover -s Scripts -v`
  - Protocol schema check: `python3 Scripts/protocol_schema.py --check`
  - Godot headless import & suites:
    ```sh
    godot --headless --editor --path Client --import --quit
    godot --headless --path Client res://tests/regression.tscn
    ```
  - Backend integration smoke (ephemeral port): `python3 Scripts/run_backend_integration.py --port 0`
  - Website static check & smoke: `python3 Website/check-site.py _site` and `node Website/smoke-test.cjs` (see [`Website/README.md`](../../Website/README.md)).

### 7.2 Impact Selection, Asset Audits, and Deployment Helpers

- **`Scripts/test_impact.py`** (tested by `Scripts/test_test_impact.py`) — Conservative file-to-test selector mapping changed paths to narrow Server/Client/Protocol/Python suites (`None` means full coverage). Keep accurate whenever adding/renaming test suites.
- **`Scripts/artwork_audit.py` & `Scripts/client_asset_audit.py`** — Read-only 272-card catalogue/artwork parity and client asset inventory checks (never fabricate missing artwork).
- **`Scripts/test_docs_coherence.py`** — Automated doc-coherence guard verifying zero broken relative Markdown links, live `Guides/omen_cards.json` card count parity, and rulebook threshold/mechanics freshness.
- **`Scripts/validate_release_exports.py`** — Local dry-run release-packaging validator for client export presets and SemVer alignment.
- **`Scripts/deploy-*.sh`** — External deployment helpers (`deploy-ec2.sh`, `deploy-godot-web.sh`, `deploy-itch.sh`). Never run deployments without explicit user approval; preserve hardcoded EC2 host and SSH key defaults in `Scripts/deploy-ec2.sh`.

---

## 8. Approved Rulings & Historical Gap Status

### 8.1 Approved EVENT-001 Nested-Damage Transaction Ruling (2026-12-09)

**User-approved option A:** If any nested damage operation fails, abort the **entire parent authoritative damage transaction**, not merely the failing child. Restore all affected authoritative match state, including card/player Health and Shield, zone membership and order, combat/death bookkeeping, pending terminal state, and other mutations caused by the parent or descendants. Discard the parent and descendants' staged event facts, trigger captures, recorder/replay writes, network-visible messages, and terminal effects. No partial gameplay or outward effect may commit. The rule applies to recursive Trample and other nested damage, including Lifelink, Drain, death, and shield interactions. Preserve existing approved damage calculation, replacement/trigger ordering, and nonrespondable alternate-victory checkpoints; prevalidate or stage the complete operation and its descendants before one authoritative commit; a caught child failure must poison the parent transaction. Crash-consistent persistence remains deferred.

### 8.2 Resolution Status of Previously Tracked Code-vs-Spec Gaps

- **Resolved — Aegis Asset Transform (`CitadelConstructionSite`) turn-start ordering:** Implemented in `TurnManager.newTurn()` (`evaluatePreRefreshTurnStartTransforms()` runs in Step 1 before `Player.newTurn()` refresh).
- **Resolved — `Retaliate` & `Shrapnel` in `Card.Keyword` and retired enum cleanup:** `Card.Keyword` declares all 24 active/global keywords (including `Retaliate` and `Shrapnel`) with zero deprecated `Research`/`Graft` enum entries remaining.
- **Retained by design — Legacy Java package/class names:** `com.visitor.*` package namespace, `com.ccg:Visitor` Maven coordinates, and `CardType.Spell` / `Cantrip` / `Ritual` remain stable implementation identifiers for the authoritative `Action` + `Fast` taxonomy.
- **Ongoing migration (`OMEN-ENGINE-005`):** 76 cards are migrated to `com.visitor.card.dsl` (`OMEN-ENGINE-003`); full Set 1 + Set 2 DSL migration and remaining legacy direct mutable damage paths are tracked in `goals/OMEN-ENGINE-005.md`.
