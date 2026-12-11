# OMEN-PROTO-003: Delta / Change-Based Server-to-Client Game State Wire Contract

- **Goal:** `OMEN-PROTO-003` — Delta / Change-Based Server-to-Client Game State Communication
- **Phase:** Phase 2 — Approved Implementation
- **Baseline Branch / Commit:** `work/omen-proto-003` (rebased onto `origin/main` incl. `OMEN-CLIENT-UI-001`, `OMEN-AUDIO-002`, `OMEN-TUTORIAL-002`, `OMEN-AI-002`)
- **Status:** **Approved (2026-12-11) — All 5 Design Decisions Approved; Tags Shifted to `ServerGameMessage = 12` / `ClientGameMessage = 18` to Preserve `OMEN-TUTORIAL-002` Tags `11` / `17`**

---

## 1. Executive Summary

Every routine state transition in OMEN currently serializes and transmits a complete `Types.GameStateP` snapshot to each player via `ServerGameMessages.UpdateGameStateP` (and embeds another full `GameStateP` inside every decision prompt, `RevealCards`, and `GameEnd`). Because `GameStateP` includes every card's full `description` string, `types`/`subtypes`, targeting candidate lists, and **both players' entire `discardPile` lists**, payload sizes grow linearly over a match from **~2.1 KB** on Turn 1 to **~9.2 KB** by Turn 5 and **~19.1 KB** by Turn 10 per player per update (**~2.5–4.0 MB** per 10-turn match across both players).

This document audits the current protocol schemas, server emission paths, `OMEN-REVEAL-001` privacy filtering, `OMEN-EVENT-001` outbound staging, and Godot client incremental-update consumers, then specifies an additive, `godobuf`-compatible protobuf delta wire contract (`ApplyGameStateDeltaP` + `RequestResync`) designed to cut routine state-update traffic by **~85–95%** while preserving full-snapshot synchronization for initial join, reconnect, and revision-gap recovery.

---

## 2. Current Architecture & Baseline Audit

### 2.1 Authoritative Protobuf Schemas (`Server/src/main/proto/`)

- **`Types.proto`** (highest tags in use):
  - `GameStateP`: fields `1–9` (`id`, `phase`, `turnPlayer`, `activePlayer`, `attackers`, `blockers`, `stack`, `player`, `opponent`). No revision/sequence field exists yet.
  - `Player`: fields `1–16` (`id`, `username`, `deckSize`, `energy`, `maxEnergy`, `hand`, `play`, `discardPile`, `knowledgePool`, `shield`, `handSize`, `health`, `time`, `deckColors`, `freePlayCredits`, `studiesLeft`). Note: `Base.debtDue` is tracked server-side and in `TypedFacts.DebtIncurred`/`DebtRepaid` but is not yet serialized on `Types.Player`.
  - `CardP`: fields `1–37` (reserved: `7–9`, `11`, `13–16`, `20–23`, `26–27`, `34`). Submessages: `PlayableP` (`28`), `StudiableP` (`29`), `ActivatableP` (`30`), `DamagableP` (`31`), `TriggeringP` (`32`), `AttachableP` (`33`), `TransformingP` (`37`).
- **`ServerGameMessages.proto`**:
  - `ServerGameMessage.oneof payload`: tags `1–10` (`updateGameStateP = 1`, `gameEnd = 2`, `orderCards = 3`, `selectFrom = 4`, `selectXValue = 5`, `assignDamage = 6`, `selectKnowledge = 7`, `pickCard = 8`, `revealCards = 9`, `optionalReplacementChoice = 10`). Every in-match variant except `pickCard` (draft) embeds a full `GameStateP game`.
- **`ClientGameMessages.proto`**:
  - `ClientGameMessage.oneof payload`: tags `1–16` (`playCard = 1` through `optionalReplacementChoiceResponse = 16`). No client resync request exists yet.
- **`ServerMessages.proto`**:
  - `NewGame` (`field 3: GameStateP game`) delivers the initial match snapshot over the profile socket before the match WebSocket opens.
- **Generator constraints (`Client/addons/protobuf/protobuf_cmdln.gd` / `godobuf`)**:
  - Uses standard proto3 without `proto3 optional` keyword presence syntax. Optional field presence in deltas must use **typed `oneof` operations** and **submessage presence (`has_<field>()`)** rather than proto3 `optional` scalars or `map<>` fields, ensuring 100% compatibility across Java (`protoc`) and Godot (`godobuf`).

### 2.2 Server Emission, Privacy Filtering & Outbound Staging Paths

| Path | File & Location | Behavior |
|---|---|---|
| Routine state broadcast | `Messaging.updatePlayers()` (`Messaging.java:430`) | Records unredacted snapshot once via `matchRecorder.snapshot()`, then calls `updatePlayer(playerId)` for both players, emitting `UpdateGameStateP` with `toGameState(playerId, false)`. |
| Action-completion trigger | `GameServer.takeGameAction()` (`GameServer.java:124, 128`) | Calls `game.updatePlayers()` after every action (or `game.updatePlayer(playerId)` on `IllegalGameActionException`). |
| Optional replacement resume | `GameServer.handleGameMessage()` (`GameServer.java:182`) | Calls `game.updatePlayers()` when an optional replacement chain finishes without an enclosing action. |
| Internal rule checkpoints | `Game.addPlayers()` (`Game.java:3454`), `Combat.assignDamage()` (`Combat.java:229`) | Emits `updatePlayers()` after opening draw and prior to combat damage assignment prompt. |
| Prompt / Reveal / Terminal | `Messaging.java:114, 229, 254, 289, 308, 367, 378, 401, 405` | Builds full `toGameState(playerId, true)` inside `OptionalReplacementChoice`, `SelectFrom`, `OrderCards`, `RevealCards`, `AssignDamage`, `SelectXValue`, `SelectKnowledge`, and `GameEnd`. |
| Reconnect replay | `Connections.setLastMessage()` / `getLastMessage()`, `GameEndpoint.resendLastMessage()` (`GameEndpoint.java:100`) | Stores last `ServerGameMessage` per player (or active `pendingDecision.getRequest()`) and resends it verbatim on WebSocket open. **Critical delta constraint:** if `lastMessages` stored a delta, a reconnecting client with no baseline could not apply it; reconnect MUST always deliver a full snapshot (or prompt carrying a full snapshot). |
| AI endpoints | `AiEndpoint.java`, `AiVsAiEndpoint.java`, `AiStrategy.java` | `AiStrategy.respond()` inspects full `GameStateP` from `UpdateGameStateP` and prompts. `AiVsAiEndpoint` deduplicates spectator frames via byte-array equality on `toGameState(playerId, false)`. |
| `OMEN-REVEAL-001` privacy | `Base.cardVisibility`, `Player.toPlayerMessage(false, revealedForViewer)`, `Messaging.hiddenCardIds()` / `redactCandidates()` | Opponent's `hand` omits all unrevealed cards; revealed opponent-hand cards strip `canPlay`/`playTargets`/`canStudy`/`canActivate`/`activateTargets`. All public cards redact hidden card UUIDs (opponent hand + both decks) from targeting candidate lists. `onCardExitedHand()` revokes visibility on departing cards and clears remaining indistinguishable copies (public exit) or all revealed hand cards (hidden Hand→Deck exit). |
| `OMEN-EVENT-001` staging | `Messaging.beginBufferedOutboundMessages()` / `commitBufferedOutboundMessages()`, `TypedFacts` (24 fact types) | Stages immutable outbound messages on the `MatchExecutor` thread until transaction commit, aborting cleanly on failure. `updatePlayers()` is guarded against running inside an active outbound staging buffer (`bufferedOutboundMessages != null`). |

### 2.3 Client Incremental-Update Consumers (`Client/src/`)

- **`GameSocket.gd`**: Decodes `ServerGameMessage` frames and emits `update_game_state(game)` for `UpdateGameStateP`, `SelectFrom`, `RevealCards`, `GameEnd`, `OrderCards` (Forecast), `OptionalReplacementChoice`, and fallback decisions. No revision tracking or resync request exists yet.
- **`GameState.gd` (`GS`)**: Stores `GS.gameState` (`Types.GameStateP`) read directly by `GameBoard.gd`, `SelectionState.gd`, `Card.gd`, `DiscardPile.gd`, `PlayerAvatar.gd`, `InformationPanel.gd`, `Buttons.gd`, and `SFX.observe()`.
- **`GameBoard.gd`**:
  - `initialize_game_state(new_state)`: Receives initial `GameStateP` from `ServerSocket.gd` (`NewGame`), sets IDs, opens `GameSocket`, and calls `update_game_state(new_state)`.
  - `update_game_state(new_state)`: Queues states during `_combat_presentation_busy` while `BoardDamageEvents.collect(new_state, _presented_state, ...)` animates lethal combat collisions.
  - `_apply_game_state_visual(new_state, skip_collisions)`: Calls `SFX.observe(new_state)`, captures screen origins (`BoardMotionPlan.origins`), updates HUD/clocks/phase/turn direction, reconciles zones via `BoardZones.sync_player_zones()`, animates card movement (`BoardMotionPlan.reconcile`) and damage (`BoardDamagePresentation.schedule`), reconciles hover/block arrows, and schedules smart-pass (`_state_revision`).
- **`BoardZones.gd` & `CardContainer.gd`**: Already perform incremental scene-tree reconciliation by comparing `card.to_bytes()` signatures per zone and reusing existing card nodes by `"card:<id>"` (or `"position:<index>"` for hidden opponent-hand backs). Maintaining a complete materialized `Types.GameStateP` in `GS.gameState` after applying each delta allows **all existing animations, hover previews, damage collisions, sound effects, selection states, and UI controls to continue working without regression**.

### 2.4 Baseline Payload Size & Frequency Measurements

Across the 257 cards in `Guides/omen_cards.json`, average card name length is **16.7 bytes** and average card text length is **93.0 bytes** (max **293 bytes**). Using exact protobuf wire-format sizing for `CardP` (including 36-byte UUIDs for `id` and `controller`, `set`, `zone`, `description`, `types`/`subtypes`, and capability submessages):

| Metric / Scenario | Typical Wire Size (per player) | Both Players Combined | Notes |
|---|---:|---:|---|
| Single `CardP` (no target lists) | **~299 B** | — | Dominated by `description` (~95 B), `id`+`controller` (76 B), submessages (~65 B). |
| Single `CardP` (with 6 target candidates) | **~543 B** | — | Each target UUID adds ~38 B (`228 B` for 6 targets). |
| Early game snapshot (T1: 5 hand, 0 play, 0 discard) | **~2.1 KB** | **~4.2 KB** | 5 visible cards + 2 player headers + match header. |
| Mid game snapshot (T5: 5 hand, 1 revealed opp, 4+4 play, 6+6 discard, 1 stack) | **~9.2 KB** | **~18.5 KB** | 27 serialized `CardP` objects; 12 are static discard-pile cards. |
| Late game snapshot (T10: 5 hand, 2 revealed opp, 7+7 play, 18+18 discard, 2 stack) | **~19.1 KB** | **~38.3 KB** | 59 serialized `CardP` objects; **36 (61%) are static discard-pile cards**. |
| Routine `Pass` / priority flip delta (projected) | **~140–450 B** | **~280–900 B** | Header + clock/resource updates + legality patches only (**95–98% reduction** in mid/late game). |
| Play a card / attack / combat damage delta (projected) | **~400–1,200 B** | **~0.8–2.4 KB** | 1–3 card moves/upserts + stat/resource patches (**85–93% reduction**). |

**Emission Frequency:** A typical turn triggers **12–20 `updatePlayers()` calls** (Study, 1–2 card plays + responses, Main→Attack passes, SelectAttackers, Attack Play passes, SelectBlockers, Block Play passes, combat resolution, Main After passes) = **24–40 full `UpdateGameStateP` frames per turn**, plus 1–4 prompt/`RevealCards` frames. Over a 10-turn match (~150 `updatePlayers()` cycles = 300 full snapshots), current outbound traffic totals **~2.5–4.0 MB/match**; delta sync reduces routine match traffic to **~200–450 KB/match** (**~85–92% total wire reduction**).

---

## 3. Complete State Mutation Surface Map

| State Surface | Server Source | Protobuf Fields (`Types.proto`) | Visibility Scope | Client Consumer |
|---|---|---|---|---|
| **Match Header** | `Base.phase`, `turnPlayer`, `activePlayer` | `GameStateP.{phase, turnPlayer, activePlayer}` | Public | `GameBoard`, `BoardPhasePresentation`, `GameState.has_initiative()` |
| **Combat Rosters** | `Base.attackers`, `Base.blockers` | `GameStateP.{attackers, blockers}` | Public | `GameBoard`, `Card.gd`, `AiStrategy` |
| **Stack Zone** | `Base.stack` | `GameStateP.stack` (`repeated CardP`) | Public (redacted target candidates) | `GameBoard._sync_zone("Stack")`, `StackPile.gd` |
| **Player Scalars** | `Player.{energy, turnlyEnergy, maxEnergy, freePlayCredits, numOfStudiesLeft, clock}`, `Damagable.{health, shield}`, `deck.size()`, `hand.size()` | `Player.{deckSize, energy, maxEnergy, shield, handSize, health, time, freePlayCredits, studiesLeft}` | Public (own & opponent) | `InformationPanel`, `BoardPlayerPresentation`, `BoardDamageEvents`, `GameSocket.play_card()` |
| **Player Debt** | `Base.debtDue` | *Not yet serialized* (proposed `Player.debt = 17`) | Public | Future Debt HUD / `InformationPanel` |
| **Player Knowledge & Deck Colors** | `Player.knowledgePool`, `Deck.getDeckColors()` | `Player.knowledgePool` (Public), `Player.deckColors` (Owner-Only) | Mixed (`deckColors` owner-only) | `KnowledgeDisplay`, `InformationPanel` |
| **Player Hand (Self)** | `viewer.hand` | `Player.hand` (`repeated CardP`) | Owner-Only | `BoardZones`, `CardContainer`, `GameSocket` |
| **Opponent Hand (Revealed + Hidden Count)** | `opponent.hand` filtered by `cardVisibility.getRevealedCardsFor(viewerId)` | `opponent.hand` (revealed only, action flags/targets stripped), `opponent.handSize` | Per-Viewer Filtered (`OMEN-REVEAL-001`) | `BoardZones.sync_player_zones` (`OpponentHand`) |
| **Battlefield & Discard Zones** | `Player.playArea`, `Player.discardPile` | `Player.play`, `Player.discardPile` | Public (redacted target candidates) | `BoardZones` (`UnitArea`, `AssetArea`, `Discard`), `DiscardPile.gd`, `SelectionState.gd` |
| **Card Dynamic State** | `Card.{zone, controller, depleted, marked, counters, attachments, targets, keywords}` | `CardP.{Zone, controller, depleted, marked, counters, attachments, targets, abilityKeywords, numberedKeywords}` | Per-zone visibility | `CardContainer`, `CardScript.gd`, `TargetArrow.gd` |
| **Card Capability & Legality State** | `Playable`, `Studiable`, `Activatable`, `Damagable`/`Combat`, `Transforming` | `CardP.{playable, studiable, activatable, damagable, transforming}` | Actionability/targets viewer-scoped & redacted | `Card.gd`, `GameState.{can_attack, can_block, has_action}`, `BoardDamageEvents`, `GameBoard.populate_block_arrows` |
| **Pending Prompts & Temporary Reveals** | `Messaging.ask()`, `sendOptionalReplacementChoice()`, `revealCards()` | `SelectFrom`, `OrderCards`, `SelectXValue`, `AssignDamage`, `SelectKnowledge`, `OptionalReplacementChoice`, `RevealCards` | Recipient-Only (except `RevealCards` to both) | `GameSocket.decode_proto_message()` |

---

## 4. Proposed Protobuf Wire Contract (Additive, Zero Tag Reuse)

All changes are strictly additive in `Server/src/main/proto/`. No existing field numbers or enum values are modified or reused. No proto3 `optional` scalars or `map<>` fields are used so `godobuf` generates clean GDScript bindings.

### 4.1 `Types.proto` Additions

```protobuf
// Additive field on existing Player (next tag: 17)
message Player {
    // ... existing fields 1-16 unchanged ...
    int32 debt = 17; // Optional per Decision 5; reflects Base.getDebtDue(playerId)
}

// Additive field on existing GameStateP (next tag: 10)
message GameStateP {
    // ... existing fields 1-9 unchanged ...
    uint64 revision = 10; // Monotonic per-viewer state revision; 0 = unversioned/legacy
}

enum DeltaSide {
    DELTA_SIDE_UNSPECIFIED = 0;
    DELTA_SIDE_SELF = 1;
    DELTA_SIDE_OPPONENT = 2;
}

enum DeltaZone {
    DELTA_ZONE_UNSPECIFIED = 0;
    DELTA_ZONE_HAND = 1;
    DELTA_ZONE_PLAY = 2;
    DELTA_ZONE_DISCARD_PILE = 3;
    DELTA_ZONE_STACK = 4;
}

message Int32ValueP { int32 value = 1; }
message BoolValueP { bool value = 1; }
message StringValueP { string value = 1; }

message MatchHeaderDelta {
    Phase phase = 1;           // Always populated when header changes
    string turnPlayer = 2;     // Always populated when header changes
    string activePlayer = 3;   // Always populated when header changes
}

message CombatRosterDelta {
    repeated string attackers = 1;
    repeated string blockers = 2;
}

message KnowledgeListP {
    repeated KnowledgeGroup entries = 1;
}

message PlayerDelta {
    DeltaSide side = 1;
    Int32ValueP deckSize = 2;
    Int32ValueP energy = 3;
    Int32ValueP maxEnergy = 4;
    Int32ValueP shield = 5;
    Int32ValueP handSize = 6;
    Int32ValueP health = 7;
    Int32ValueP time = 8;
    Int32ValueP freePlayCredits = 9;
    Int32ValueP studiesLeft = 10;
    Int32ValueP debt = 11;
    KnowledgeListP knowledgePool = 12; // Present iff knowledgePool changed
    KnowledgeListP deckColors = 13;    // Present iff deckColors changed (SELF only)
}

message CardUpsertOp {
    DeltaSide side = 1; // Ignored for DELTA_ZONE_STACK
    DeltaZone zone = 2;
    int32 index = 3;    // Target 0-based index in zone (-1 = append)
    CardP card = 4;     // Full viewer-filtered CardP
}

message CardMoveOp {
    string cardId = 1;
    DeltaSide fromSide = 2;
    DeltaZone fromZone = 3;
    DeltaSide toSide = 4;
    DeltaZone toZone = 5;
    int32 toIndex = 6;       // Target 0-based index in destination zone (-1 = append)
    CardPatchOp patch = 7;   // Optional simultaneous field updates (e.g., zone/depleted/legality)
}

message CardRemoveOp {
    DeltaSide side = 1;
    DeltaZone zone = 2;
    string cardId = 3;
}

message StringListP { repeated string values = 1; }
message CounterListP { repeated CounterGroup values = 1; }
message KeywordListP { repeated KeywordP values = 1; }

message CardPatchOp {
    string cardId = 1;
    DeltaSide side = 2;
    DeltaZone zone = 3;
    BoolValueP depleted = 4;
    BoolValueP marked = 5;
    StringValueP zoneName = 6;
    StringValueP controller = 7;
    CounterListP counters = 8;
    StringListP targets = 9;
    StringListP attachments = 10;
    StringListP abilityKeywords = 11;
    KeywordListP numberedKeywords = 12;
    PlayableP playable = 13;
    BoolValueP clearPlayable = 14;
    StudiableP studiable = 15;
    BoolValueP clearStudiable = 16;
    ActivatableP activatable = 17;
    BoolValueP clearActivatable = 18;
    DamagableP damagable = 19;
    BoolValueP clearDamagable = 20;
    TransformingP transforming = 21;
    BoolValueP clearTransforming = 22;
}

message ZoneReorderOp {
    DeltaSide side = 1;
    DeltaZone zone = 2;
    repeated string cardIds = 3;
}

message StateDeltaOp {
    oneof op {
        MatchHeaderDelta header = 1;
        CombatRosterDelta combatRoster = 2;
        PlayerDelta player = 3;
        CardUpsertOp cardUpsert = 4;
        CardMoveOp cardMove = 5;
        CardRemoveOp cardRemove = 6;
        CardPatchOp cardPatch = 7;
        ZoneReorderOp zoneReorder = 8;
    }
}

message GameStateDeltaP {
    string gameId = 1;
    uint64 baseRevision = 2;
    uint64 newRevision = 3;
    repeated StateDeltaOp ops = 4;
}
```

### 4.2 `ServerGameMessages.proto` & `ClientGameMessages.proto` Additions

```protobuf
// ServerGameMessages.proto
message ApplyGameStateDeltaP {
    GameStateDeltaP delta = 1;
}

message ServerGameMessage {
    oneof payload {
        // ... existing tags 1-10 unchanged ...
        // tag 11 = TutorialStateUpdate (OMEN-TUTORIAL-002)
        ApplyGameStateDeltaP applyGameStateDeltaP = 12;
    }
}

// ClientGameMessages.proto
message RequestResync {
    uint64 lastKnownRevision = 1;
    string reason = 2;
}

message ClientGameMessage {
    oneof payload {
        // ... existing tags 1-16 unchanged ...
        // tag 17 = TutorialControl (OMEN-TUTORIAL-002)
        RequestResync requestResync = 18;
    }
}
```

### 4.3 Privacy-Safe Per-Viewer Delta Generation & `MatchExecutor` Integration

1. **Per-Viewer Baseline State (Match-Thread Owned):**
   - `Messaging` maintains `Map<UUID, ViewerSyncState>` (guarded strictly by `MatchExecutor` single-thread ownership), storing each viewer's `long revision` (starting at `1` on initial snapshot) and `Types.GameStateP lastPublishedSnapshot` (already filtered through `toGameState(viewerId, ...)`).
2. **Delta Computation Guarantee (Zero Privacy Leaks by Construction):**
   - On `updatePlayer(viewerId)`, the server computes `Types.GameStateP next = toGameState(viewerId, false).setRevision(prev.revision + 1).build()`.
   - Because `toGameState(viewerId, false)` already applies **all `OMEN-REVEAL-001` opponent-hand visibility rules** (`getRevealedCardIdsFor`, stripped opponent-hand action flags) and **all `hiddenCardIds` targeting-candidate redactions**, diffing `prev.snapshot` → `next` can **never** reference an unrevealed opponent-hand card UUID, a deck card UUID, or redacted targeting candidates.
   - If a previously revealed opponent-hand card is unrevealed (e.g., hidden Hand→Deck exit or indistinguishable-copy ambiguity), the diff naturally emits `CardRemoveOp(OPPONENT, HAND, cardId)` and `PlayerDelta(OPPONENT, handSize=...)` without leaking which card actually left.
   - If the serialized delta exceeds a fallback threshold (e.g., `deltaBytes >= 0.85 * fullSnapshotBytes` or no baseline exists), the server transparently emits `UpdateGameStateP` (full snapshot with `revision`) instead.
   - If `prev` and `next` are identical (no-op update), no redundant delta needs to be sent (or a minimal header/clock update only if clocks changed).
3. **Reconnect, Join & `OMEN-EVENT-001` Outbound Staging:**
   - Initial `NewGame` (profile socket) sets `revision = 1` and seeds `lastPublishedSnapshot` for that viewer.
   - Reconnect (`GameEndpoint.resendLastMessage()` / `Connections.getLastMessage()`): **never replays a raw delta**. If a `pendingDecision` is active, it replays that prompt (which carries a full `GameStateP` with the current `revision`); otherwise it emits a fresh full `UpdateGameStateP` with `revision = current + 1` and resets the viewer baseline.
   - `RequestResync` (`ClientGameMessage` tag `17`): routed on `GameServer.handleGameMessage()` **control lane** (alongside `Concede` and prompt responses, so it never blocks behind a suspended action or corrupts the action queue), immediately emits a fresh full `UpdateGameStateP` (or re-sends active `pendingDecision`) with `revision = current + 1`, and updates the viewer baseline.
   - `OMEN-EVENT-001` buffered outbound messages: `ViewerSyncState` advances only when outbound publication commits (or resets to full-snapshot fallback on abort), preventing revision drift if a staged transaction rolls back.
   - `AiEndpoint` / `AiVsAiEndpoint`: AI strategy (`AiStrategy`) continues to receive full `GameStateP` in-process (zero network cost for server-side AI), while human player/spectator WebSockets receive deltas.

---

## 5. Client-Side Ordered Delta Application & Resync Flow

### 5.1 `GameSocket.gd` Sequencing & Resync State Machine

- Track `_last_revision: int = 0` and `_resync_in_flight: bool = false`.
- **On `initialize_game_state(new_state)` (from `NewGame`) or any full snapshot (`UpdateGameStateP`, `SelectFrom`, `RevealCards`, `OrderCards`, `OptionalReplacementChoice`, `GameEnd`):**
  - Update `_last_revision = state.get_revision()` (when `> 0`), clear `_resync_in_flight = false`, and emit `update_game_state(state)` as today.
- **On `ApplyGameStateDeltaP`:**
  1. If `delta.get_gameId() != GS.gameId`: ignore (stale cross-match frame).
  2. If `delta.get_newRevision() <= _last_revision`: ignore (stale duplicate).
  3. If `GS.gameState == null` or `_last_revision == 0` or `delta.get_baseRevision() != _last_revision`:
     - **Revision gap detected!** Do NOT mutate `GS.gameState`.
     - If not `_resync_in_flight`, set `_resync_in_flight = true`, `GS.is_waiting = true`, and send `ClientGameMessage.requestResync(lastKnownRevision = _last_revision, reason = "revision_gap")`.
     - Return and await the authoritative full `UpdateGameStateP`.
  4. Otherwise (`delta.get_baseRevision() == _last_revision`):
     - Clone/materialize `var next_state = GameStateDeltaApplier.apply(GS.gameState, delta)` (pure, deterministic helper in `Client/src/GlobalScripts/GameStateDeltaApplier.gd`).
     - If `next_state == null` (defensive invariant violation, e.g., missing `cardId` in `CardMoveOp`/`CardPatchOp`): trigger `requestResync(reason = "apply_error")` and return.
     - Advance `_last_revision = delta.get_newRevision()`, and emit `update_game_state(next_state)`.

### 5.2 `GameState.gd` & `GameBoard.gd` Integration

- **`GameStateDeltaApplier.gd`:** Clones the current `Types.GameStateP` (via protobuf byte round-trip or shallow structural copy of zones/players) before applying `ops` in order so `_presented_state` and `new_state` in `GameBoard.gd` remain distinct snapshots!
  - **Why distinct snapshots matter:** `GameBoard.gd` passes `(new_state, _presented_state)` into `BoardDamageEvents.collect()` and `_queued_combat_states` during `_combat_presentation_busy` animations. Mutating `GS.gameState` in place would corrupt `_presented_state` and break lethal combat collision animations and `SFX.observe()` diffs.
- **`BoardZones.gd` & `CardContainer.gd`:** Continue reconciling zones by card ID and `to_bytes()` signature; unchanged zones return `null` immediately without recreating nodes or disconnecting hover/drag/arrow signals. All animations, previews, and UI controls remain intact.

---

## 6. Mandatory Delta Protocol Design Decisions (Awaiting User Sign-Off)

Per `AGENTS.md` §2 and `goals/OMEN-PROTO-003.md`, **Phase 2 implementation is gated on explicit user approval** of the following 5 design decisions:

### Decision 1 — Delta Generation Model: Structural Per-Viewer State-Diff vs. Event-Fact Deltas
- **Ambiguity:** Should server deltas be generated by diffing consecutive viewer-filtered `GameStateP` snapshots, or emitted directly from `OMEN-EVENT-001` `TypedFacts`?
- **Sources:** `Messaging.toGameState()`, `TypedFacts.java` (24 fact types), `Base.cardVisibility` (`OMEN-REVEAL-001`).
- **Options:**
  - **Option A (Recommended): Per-Viewer Structural State-Diff.** Compute `toGameState(viewerId, false)`, diff against `ViewerSyncState.lastPublishedSnapshot`, emit `GameStateDeltaP` (falling back to `UpdateGameStateP` if delta ≥ 85% of full size).
    - *Pros:* Guarantees 100% state equivalence with full snapshots by construction; automatically captures all derived legality flags (`canPlay`, `playTargets`, `canActivate`, `canAttack`, `canBlock`, `possibleBlockTargets`), clocks, phases, and `OMEN-REVEAL-001` ambiguity-clearing revocations; zero risk of leaking hidden zone info.
    - *Cons:* Server still constructs `toGameState()` in memory before diffing (CPU cost is negligible: ~0.1 ms/update; wire bandwidth drops 85–95%).
  - **Option B: Direct `TypedFacts` Event Deltas.** Translate `OMEN-EVENT-001` facts directly into wire deltas.
    - *Pros:* Avoids building `toGameState()` on routine updates.
    - *Cons:* High risk of client/server desync and privacy leaks—`TypedFacts` do not model derived targeting candidates, legality booleans, clocks, phase transitions, or reveal-ambiguity revocations; requires duplicating redaction and legality logic.
- **Recommendation:** **Option A** (Per-Viewer Structural State-Diff).

### Decision 2 — Revision Sequencing & Gap Resync Contract
- **Ambiguity:** Should state revisions be per-viewer or match-global, and how should revision gaps recover?
- **Sources:** `GameEndpoint.java`, `GameServer.handleGameMessage()`, `Connections.java`.
- **Options:**
  - **Option A (Recommended): Per-Viewer Monotonic `uint64` Revision + `ClientGameMessage.RequestResync` on Control Lane.** Each viewer has an independent monotonic sequence (`1, 2, 3...`). Any gap (`baseRevision != _last_revision`) or apply error sends `RequestResync` on the control lane; server responds with a full `UpdateGameStateP` (or active `pendingDecision`) at `revision + 1`.
    - *Pros:* Single-player updates (e.g., `IllegalGameActionException` calling `updatePlayer(playerId)` or recipient-only prompts) never create false revision gaps for the other player; fast, seamless recovery without dropping the WebSocket.
    - *Cons:* Adds one additive `ClientGameMessage` variant (`requestResync = 17`).
  - **Option B: Match-Global Revision.** One counter shared by both players.
    - *Cons:* Recipient-only messages (`updatePlayer`, prompts) skip numbers for the other player, causing spurious gap resyncs.
  - **Option C: Disconnect & Reconnect on Gap.**
    - *Cons:* Jarring UX, extra WebSocket handshake latency, risks transient connection error overlays.
- **Recommendation:** **Option A** (Per-Viewer Monotonic `uint64` + Control-Lane `RequestResync`).

### Decision 3 — Full-Snapshot Coexistence & Rollout Mode
- **Ambiguity:** Should `UpdateGameStateP` (full snapshot) remain permanently supported alongside `ApplyGameStateDeltaP`?
- **Sources:** `ServerGameMessages.proto`, `GameSocket.gd`, `AiStrategy.java`, `MatchReplayVerifier.java`.
- **Options:**
  - **Option A (Recommended): Permanent Dual-Mode Coexistence.** Keep `UpdateGameStateP` as the authoritative full-sync path for initial join (`NewGame`), reconnect (`resendLastMessage`), `RequestResync`, large-diff fallback (`delta >= 85%` of full), and `AiStrategy` / tutorial / replay tests; emit `ApplyGameStateDeltaP` for routine updates once a viewer baseline is established (with an optional JVM flag `-Dvisitor.proto.deltaEnabled=true` default-on kill switch).
    - *Pros:* Zero breaking changes to existing tests, tutorials, AI, or reconnect flows; safe instant rollback via property flag.
    - *Cons:* Client and server maintain both handlers (small, clean code surface).
  - **Option B: Delta-Only After `NewGame`.**
    - *Cons:* Breaks reconnect/resync simplicity and forces AI/replay consumers to maintain delta accumulators.
- **Recommendation:** **Option A** (Permanent Dual-Mode Coexistence with default-on kill switch).

### Decision 4 — Embedded State in Decision Prompts, `RevealCards`, and `GameEnd`
- **Ambiguity:** Should decision prompts (`SelectFrom`, `OrderCards`, `SelectXValue`, `AssignDamage`, `SelectKnowledge`, `OptionalReplacementChoice`), `RevealCards`, and `GameEnd` continue embedding a full `GameStateP` (with `revision`), or switch to deltas?
- **Sources:** `ServerGameMessages.proto`, `Connections.getLastMessage()`, `GameSocket.gd`.
- **Options:**
  - **Option A (Recommended): Keep Full `GameStateP` (with `revision`) in Prompts, `RevealCards`, and `GameEnd`.** Prompts are infrequent compared to `Pass`/combat/main-phase updates, and `Connections.getLastMessage()` replays `pendingDecision.getRequest()` verbatim on reconnect. Keeping full `GameStateP` inside prompts makes every prompt self-contained and reconnect-safe while advancing the viewer's `revision` baseline.
    - *Pros:* Zero prompt schema churn; reconnect during a pending prompt works out of the box without a two-message handshake.
    - *Cons:* Prompts remain ~2–19 KB (small fraction of total match frames).
  - **Option B: Replace/Omit `game` in Prompts with Preceding Delta.**
    - *Cons:* Breaks self-contained reconnect replay (`pendingDecision.getRequest()`) and requires multi-frame coordination on reconnect.
- **Recommendation:** **Option A** (Keep Full `GameStateP` + `revision` in Prompts, `RevealCards`, and `GameEnd`).

### Decision 5 — `CardPatchOp` Granularity & `Player.debt` Inclusion
- **Ambiguity:** (a) Should `CardPatchOp` patch changed dynamic fields without re-sending immutable card text (`name`, `set`, `description`, `types`, `subtypes`), or should card changes always send a full `CardP` upsert? (b) Should we add `int32 debt = 17` to `Types.Player` and `PlayerDelta` in Phase 2?
- **Sources:** `Types.proto`, `Card.toCardMessage()`, `Base.getDebtDue()`.
- **Options:**
  - **Option A (Recommended): Field-Level `CardPatchOp` + Additive `Player.debt = 17`.** On routine priority/legality flips (e.g., `canPlay` toggling on 5 hand cards and 4 units), `CardPatchOp` avoids re-sending ~1,500 B of unchanged `description`/`name`/`types` strings; full `CardUpsertOp` is used only when a card newly enters a visible zone or transforms. Adding `int32 debt = 17` closes the one player-resource gap in `Types.Player` while touching `Types.proto`.
    - *Pros:* Maximizes bandwidth savings (especially on `Pass` / priority flips where many cards toggle `canPlay`/`canActivate`/`canAttack`); exposes `debt` cleanly for future HUD display.
    - *Cons:* Slightly more field-patching logic in `GameStateDeltaApplier.gd` (covered by equivalence tests).
  - **Option B: Whole-`CardP` Upserts Only & Defer `Player.debt`.**
    - *Pros:* Simpler client applier.
    - *Cons:* Re-sends full card descriptions (~300 B/card) on every legality flip, reducing `Pass`-delta savings by ~30–40%.
- **Recommendation:** **Option A** (Field-Level `CardPatchOp` + Additive `Player.debt = 17`).

---

## 7. Phase 2–3 Verification Plan (Post-Approval)

Once Decisions 1–5 are approved:
1. **Schema & Bindings:** Update `Server/src/main/proto/{Types,ServerGameMessages,ClientGameMessages}.proto`, run Maven compile and `python3 Scripts/protocol_schema.py --generate`.
2. **Server Implementation:** Add per-viewer `ViewerSyncState` + `GameStateDeltaBuilder` in `Server/src/main/java/com/visitor/game/`, integrate with `Messaging.java`, `Connections.java`, `GameServer.java` (control-lane `RequestResync`), and `OMEN-EVENT-001` outbound staging.
3. **Client Implementation:** Add `GameStateDeltaApplier.gd`, update `GameSocket.gd` (revision check + automatic `RequestResync`), and verify `GameBoard.gd`/`BoardZones.gd` preserve all animations and controls.
4. **Consolidated Local Regressions:**
   - Server JUnit: delta-vs-snapshot byte-for-byte state equivalence across multi-turn matches, `OMEN-REVEAL-001` privacy/hidden-exit/indistinguishable-copy delta tests, reconnect & `RequestResync` tests, `OMEN-EVENT-001` rollback tests, and payload-size reduction assertions.
   - Client Godot headless: `suite_incremental_updates.gd`, `suite_zone_movement.gd`, plus new delta-apply, stale-duplicate, and revision-gap resync suites.
   - Integration & scripts: `Scripts/protocol_schema.py --check`, `python3 -B -W error -m unittest discover -s Scripts`, and `Scripts/run_backend_integration.py --port 0`.
