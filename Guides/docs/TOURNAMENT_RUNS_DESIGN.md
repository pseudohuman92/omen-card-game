# OMEN 7-Win / 3-Loss Tournament Runs Design (`OMEN-RUNS-001`)

**Status:** Approved (`RUN-1B`, 2026-12-11)  
**Scope:** Server-authoritative 7-win / 3-loss Tournament Runs for **Constructed** and **Draft**, durable `OMEN-DB-001` persistence across logout/reconnect, record-based expanding-window matchmaking, atomic idempotent match settlement, additive protobuf wire contract, and Dark Low Fantasy Godot client UI.

---

## 1. Approved Rules & Lifecycle (`RUN-1B`)

Tournament Runs give players a high-stakes multi-match gauntlet for both Constructed and Draft play:

| Parameter | Constructed Run (`RUN_FORMAT_CONSTRUCTED`) | Draft Run (`RUN_FORMAT_DRAFT`) |
|---|---|---|
| **Victory Goal (Trophy)** | **7 Wins** (`COMPLETED_TROPHY`) | **7 Wins** (`COMPLETED_TROPHY`) |
| **Elimination Limit** | **3 Losses** (`ELIMINATED`) | **3 Losses** (`ELIMINATED`) |
| **Early Exit** | Explicit `ResignRun` (`RESIGNED`, blocked while in-match) | Explicit `ResignRun` (`RESIGNED`, blocked while in-match) |
| **Entry Deck / Pool** | Legal Constructed deck (`>= 45` cards, `<= 3` copies per card, active legal set(s), zero generated-only/token cards) | Server-authoritative 40-card pool from a completed `Draft` owned by this session + initial `30–40` card active deck drawn strictly from that pool |
| **Deck Mutability (`RUN-1B`)** | **LOCKED** for the entire run (`UpdateDraftRunDeck` rejected) | **Editable between matches** strictly from the same immutable 40-card drafted pool (`30–40` cards, multiset subset); edits rejected while queued or in an active match |
| **Concurrency Cap** | At most **1 `ACTIVE`** Constructed Run per player | At most **1 `ACTIVE`** Draft Run per player (may coexist with an active Constructed Run) |
| **Matchmaking Pool** | Constructed Run vs. Constructed Run only | Draft Run vs. Draft Run only |

### State Machine

```text
StartRun (validated) ──► ACTIVE
                           │
        ┌──────────────────┼──────────────────┬────────────────────────┐
        ▼                  ▼                  ▼                        ▼
   wins == 7          losses == 3        ResignRun              UpdateDraftRunDeck
        │                  │          (not in-match)         (DRAFT only, idle only)
        ▼                  ▼                  ▼                        │
 COMPLETED_TROPHY     ELIMINATED          RESIGNED                     └──► ACTIVE (version + 1)
```

Terminal states (`COMPLETED_TROPHY`, `ELIMINATED`, `RESIGNED`) are immutable: no further matches can be queued, no deck edits are accepted, and stale match callbacks are ignored idempotently.

---

## 2. Server Validation & Anti-Tampering Invariants

1. **Constructed Deck Validation (`TournamentRunValidator`):**
   - Delegates directly to `Deck.validateConstructedDecklist(...)` enforcing minimum 45 cards, max 3 copies per canonical card, active legal set membership, and generated-only/token prohibition.
   - Canonicalizes and merges entries into sorted `"qty;set.CardName"` lines before persistence.
2. **Draft Pool Provenance (`StartRun` with `RUN_FORMAT_DRAFT`):**
   - The server NEVER accepts a client-fabricated draft pool. It looks up the completed `Draft` by `draftId`, verifies `draft.isCompleted()` and seat ownership by the authenticated `sessionId`, prevents double-claiming the same draft seat, extracts the server-owned 40-card pool, validates the submitted `30–40` card active deck against that pool multiset, and persists both `draftPool` (immutable 40 cards) and `activeDeck` (`30–40` cards).
   - Completed `AI_DRAFT` instances are evicted once claimed; 2-human `P2_DRAFT` instances track per-session claims and evict once all human seats have claimed (or on disconnect/TTL).
3. **Between-Match Draft Edits (`UpdateDraftRunDeck`, `RUN-1B`):**
   - Allowed ONLY when `run.format == DRAFT`, `run.status == ACTIVE`, the run is NOT currently queued in `RunMatchmakingQueue`, and the run is NOT currently participating in a live `Game`.
   - Every edit is validated server-side against `run.draftPool`: every card must exist in `draftPool`, quantity must be `>= 1` and `<= poolCount(card)`, and total deck size must be `30..40`.
   - Attempting `UpdateDraftRunDeck` on a Constructed Run, non-active run, queued run, or in-match run is rejected with `RunStateUpdate(rejected = true, errorMessage = ..., run = unchangedRun)`.
4. **Atomic Idempotent Match Settlement:**
   - `GameServer.GameMetadata` stores `Map<UUID, UUID> seatRunIds` linking each human match seat to its active `runId`.
   - On match termination (`GameEnd` enrichment and/or `GameServer.removeGame`), `GameServer.settleRunMatch(...)` guards settlement per `matchId` via `ConcurrentHashMap.computeIfAbsent` AND `TournamentRunRepository.recordMatchOutcome(...)` verifies `run.status == ACTIVE` and `!run.matchIds.contains(matchId)`.
   - Duplicate result callbacks, reconnect resends, or stale callbacks after resign/completion cannot double-record wins or losses.
   - Run matches launch with `GameType.BO1_CONSTRUCTED` (Constructed Run) or `GameType.P2_DRAFT_GAME` (Draft Run) and route through the existing `/games/{playerId}/{gameId}` WebSocket flow cleanly without affecting non-run Ranked/Casual/Draft queues.

---

## 3. Record-Based Expanding-Window Matchmaking (`RunMatchmakingQueue`)

Constructed Runs and Draft Runs each use a dedicated `RunMatchmakingQueue` with an injectable `LongSupplier clockMillis`:

- **Record Metric:** Signed record differential $D = \text{wins} - \text{losses} \in [-2, +6]$.
- **Expanding Window:**
  - $t = 0\text{s}$: $|D_A - D_B| \le 0$ (exact differential match).
  - Widens by $+1$ differential every $15\text{s}$ of wait time:
    $$W_{\text{run}}(t) = \left\lfloor \frac{\max(0, t_{\text{ms}})}{15{,}000} \right\rfloor$$
  - After $120\text{s}$, window becomes unbounded (`Integer.MAX_VALUE`) so low-population queues never stall.
- **Compatibility:** Two entries $A, B$ pair at time $T$ iff:
  1. $A.\text{format} == B.\text{format}$
  2. Distinct `sessionId` and distinct `runId` (self-matching impossible)
  3. $|D_A - D_B| \le \max(W_{\text{run}}(T - t_A), W_{\text{run}}(T - t_B))$
- **Tie-Breaking Priority:**
  1. Minimum $|D_A - D_B|$ (closest record differential)
  2. Minimum $|W_A - W_B| + |L_A - L_B|$ (exact record preferred, e.g., `2–1` prefers `2–1` over `1–0`)
  3. Earliest enqueue timestamp (`min(t_A, t_B)` — longest waiting player prioritized)
- **Queue Hygiene:** Duplicate queue requests for the same session/run are ignored; profile disconnect immediately removes the player from run queues without altering persisted run state; `GameServer.tryPairQueuedPlayers()` sweeps both run queues alongside ranked queues every 2 seconds.

---

## 4. Persistence Schema (`OMEN-DB-001`)

### Domain Record (`TournamentRunRecord`)

| Attribute | Type | Description |
|---|---|---|
| `playerId` (PK) | `String` (UUID) | Owning persistent account / `sessionId` |
| `runId` (SK) | `String` (UUID) | Unique run identifier |
| `format` | `String` (`CONSTRUCTED` \| `DRAFT`) | Run format |
| `status` | `String` (`ACTIVE` \| `COMPLETED_TROPHY` \| `ELIMINATED` \| `RESIGNED`) | Current lifecycle status |
| `wins` | `Number` (`0..7`) | Current win count |
| `losses` | `Number` (`0..3`) | Current loss count |
| `activeDeck` | `List<String>` | Canonical `"qty;set.CardName"` active deck (locked deck for Constructed; editable 30–40 card deck for Draft) |
| `draftPool` | `List<String>` | Canonical 40-card immutable drafted pool (`DRAFT` only; empty for `CONSTRUCTED`) |
| `matchIds` | `List<String>` | Ordered list of settled match UUIDs (audit trail + idempotency set) |
| `sourceDraftId` | `String` (optional UUID) | Origin `Draft` ID for Draft Runs |
| `createdAtEpochMs` | `Number` | Creation timestamp |
| `updatedAtEpochMs` | `Number` | Last mutation timestamp |
| `completedAtEpochMs` | `Number` | Terminal timestamp (`0` while `ACTIVE`) |
| `version` | `Number` | Monotonic optimistic-locking revision (starts at `1`) |

### Table & Providers
- **DynamoDB Table:** `<tablePrefix>runs` (PK: `playerId`, SK: `runId`), wired into `PersistenceConfig.runsTable()`, `PersistenceProvider.runs()`, `InMemoryPersistenceProvider`, and `DynamoDbPersistenceProvider`.
- **Atomic Updates:**
  - `InMemoryTournamentRunRepository` mutates runs inside `ConcurrentHashMap.compute(...)`.
  - `DynamoDbTournamentRunRepository` performs optimistic-concurrency `PutItem` with `ConditionExpression: version = :expectedVersion` (bounded retry on contention) so concurrent match callbacks or rapid edits never lose updates or double-count W/L.
- **Reconnect / Restart Resume:** On authenticated `/profiles` login, `GameServer` loads `persistenceProvider.runs().listActiveByPlayer(sessionId)` and embeds active runs in `LoginResponse.activeRuns`; clients can also refresh full active + recent completed history at any time via `GetActiveRuns`.

---

## 5. Additive Protocol Wire Contract (`Server/src/main/proto/`)

All protocol additions are strictly additive with zero field-tag reuse:

- **`Types.proto`:** `RunFormat` enum, `RunStatus` enum, `RunStateP` message (tags `1..16`).
- **`ClientMessages.proto`:**
  - `StartRun` (`format=1`, `decklist=2`, `draftId=3`) — `ClientMessage.startRun = 6`
  - `QueueRunMatch` (`runId=1`) — `ClientMessage.queueRunMatch = 7`
  - `CancelRunQueue` (`runId=1`) — `ClientMessage.cancelRunQueue = 8`
  - `ResignRun` (`runId=1`) — `ClientMessage.resignRun = 9`
  - `GetActiveRuns` — `ClientMessage.getActiveRuns = 10`
  - `UpdateDraftRunDeck` (`runId=1`, `decklist=2`) — `ClientMessage.updateDraftRunDeck = 11`
- **`ServerMessages.proto`:**
  - `LoginResponse`: adds `repeated RunStateP activeRuns = 8;`
  - `NewGame`: adds `string runId = 4;` and `RunFormat runFormat = 5;`
  - `RunStateUpdate` (`run=1`, `errorMessage=2`, `rejected=3`) — `ServerMessage.runStateUpdate = 5`
  - `ActiveRunsResponse` (`activeRuns=1`, `recentCompletedRuns=2`) — `ServerMessage.activeRunsResponse = 6`
- **`ServerGameMessages.proto`:**
  - `GameEnd`: adds `RunStateP runUpdate = 5;`

Client GDScript bindings are regenerated exclusively via `python3 Scripts/protocol_schema.py --generate` and verified with `--check`.

---

## 6. Client UI Flow (`Client/src/Runs/`, `MainMenu/`, `DeckBuilder/`, `Draft/`)

- **Dark Low Fantasy Aesthetic:** Built with `MainTheme.tres`, `ui_panel_elevated.tres`, `ui_panel_standard.tres`, `ui_panel_inset.tres`, `ui_panel_modal.tres`, `ui_divider_ornate_h.tres`, obsidian/slate surfaces, tarnished amber-brass win pips, and ash-crimson loss pips.
- **Entry Points:**
  1. `MainMenu` → **"TOURNAMENT RUNS"** button (shows active run record summary when an active run is cached).
  2. Post-draft `DeckBuilder` → **"ENTER 7-WIN DRAFT RUN"** button alongside existing **"PLAY DRAFT DECK"** (preserving single-match draft flow).
- **Tournament Runs Screen (`Client/src/Runs/TournamentRuns.tscn`):**
  - Constructed / Draft format tabs with active record badges.
  - **7-Win Pip Track** (`I..VII`, tarnished brass/gold) and **3-Loss Pip Track** (ash-crimson strikes).
  - Deck panel displaying card rows, copy counts, faction accents, and lock status badge (**DECK LOCKED** for Constructed; **EDITABLE BETWEEN MATCHES** + unused pool summary for Draft).
  - **Actions:** `Play Next Match` (routes through `RankedProfileSocket` → `QueueRunMatch` → `GameBoard`), `Edit Deck` (Draft Run only, opens `DeckBuilder` constrained strictly to the run's 40-card drafted pool and pre-selected to its current 30–40 card active deck), and `Resign Run` (with confirmation modal).
  - **Completion Summary Modal:** Displays Trophy (`7W`), Elimination (`3L`), or Resigned summary with final pip display and one-click return/new-run action.
