# Best-of-3 Match Variants & 15-Card Sideboarding Design (`OMEN-BO3-001`)

**Status:** Approved & Implemented (2026-12-11)  
**Authoritative Rulings:** `Guides/OMEN_Rules_Reference.md` (`BO3-1A`, `BO3-2`, `BO3-3A`, `BO3-4A`)

---

## 1. Approved Rules Summary

| Ruling | Decision | Invariant |
|---|---|---|
| **BO3-1A** | Combined 3-copy limit | Constructed Main Deck `>= 45` cards, optional Sideboard `0–15` cards, at most **3 copies per canonical card across Main + Sideboard combined** (legal sets only; no generated-only/tokens). |
| **BO3-2** | Loser automatically plays first | Game 1 starter is uniform random. In Games 2 & 3, the **loser of the previous game automatically plays first** (server-authoritative; no play/draw modal). |
| **BO3-3A** | Asymmetric Constructed swaps + 120s timer + auto-revert | Between games, players may perform asymmetric swaps keeping `main >= 45`, `sideboard <= 15`, and exact multiset equality `postMain ∪ postSideboard == registeredMain ∪ registeredSideboard`. 120-second server-authoritative timer auto-locks valid current/registered decks on expiry. Decks auto-revert to registered originals at match end. |
| **BO3-4A** | Draft Bo3 uses remaining 40-card pool as sideboard | Draft Bo3 registered pool is the player's immutable 40-card drafted pool; registered Main Deck is `30–40` cards and the remaining `40 - mainCount` (`0–10`) drafted cards are the Sideboard. Asymmetric swaps keep `30 <= main <= 40` and exact 40-card pool multiset equality, with the same 120s timer and auto-revert at match end. |

Best-of-1 (`BO1_CONSTRUCTED`, `AI_BO1_CONSTRUCTED`, `P2_DRAFT_GAME`, `AI_DRAFT_GAME`, Bo1 Tournament Runs) remains fully supported and wire-compatible.

---

## 2. Deck Format & Persistence

### 2.1 `.deck` File Format & Clipboard Format (Backward Compatible)
- Legacy Bo1 `.deck` files (line 1 = deck name, remaining lines = `qty;set.CardId`) continue to parse with an empty sideboard.
- Decks with sideboard cards append a `# Sideboard` section header followed by `qty;set.CardId` entries:
  ```text
  Ash Midrange
  3;base.BlitzRobbers
  ...
  # Sideboard
  2;base.FlameSweep
  ```
- When the sideboard is empty, `DeckSideboardFile.write_deck_file` and `DeckClipboard.format_deck_export` omit the `# Sideboard` header so existing Bo1 parsers remain unaffected.
- Parsers accept `# Sideboard`, `[Sideboard]`, `Sideboard:`, or `Sideboard` headers and atomically enforce `BO3-1A` (combined `<= 3` copies per canonical card) and `<= 15` sideboard cards.

### 2.2 Server Persistence (`OMEN-DB-001`)
- `SavedDeckRecord` adds immutable `List<String> sideboardEntries` (preserving the 6-arg constructor with default empty list).
- `DynamoDbDeckRepository` writes and reads optional DynamoDB list attribute `sideboardEntries` (legacy items without the attribute deserialize cleanly as empty lists).
- `InMemoryPersistenceProvider.InMemoryDeckRepository` preserves `sideboardEntries` directly.
- `TournamentRunRecord` and `DynamoDbTournamentRunRepository` add optional `sideboard` and `bestOfThree` attributes (defaulting to empty / `false` for existing Bo1 runs).

---

## 3. Server-Authoritative Series Architecture

### 3.1 Stable Series Identity & Single-Socket Multi-Game Lifecycle
- Each Bo3 match is managed by `com.visitor.server.Bo3Series` indexed in `GameServer.bo3Series` by a stable `UUID seriesId`.
- The same `seriesId` is used as the `Game(seriesId)` match UUID across Games 1, 2, and 3, and both players keep stable seat UUIDs (`seat1Id`, `seat2Id`).
- Clients open **one** WebSocket (`/games/{playerId}/{seriesId}` for PvP Bo3, `/ai/{playerId}/{seriesId}/{aiId}` for AI Bo3) and stay connected across Game 1 -> Sideboarding -> Game 2 -> Sideboarding -> Game 3.

### 3.2 State Machine
1. **`SERIES_PHASE_PLAYING` (Game 1):**
   - `GameServer` validates decks/sideboards (`Bo3SideboardValidator`), creates `Bo3Series`, starts Game 1 with random starter, and sends `ServerMessages.NewGame` carrying `SeriesStateP(bestOf=3, currentGameNumber=1, 0-0, PLAYING)`.
2. **Intermediate Game End (`Game 1`, or `Game 2` when tied `1–1`):**
   - `Messaging.gameEnd()` invokes `GameServer.onBo3GameEnded(...)` instead of closing sockets.
   - `Bo3Series` increments the winner's score and sets `nextStartingPlayerId = gameLoserSeatId` (`BO3-2`).
   - Each player receives `ServerGameMessages.GameEnd` with `series` populated and `seriesComplete = false` (no `RankUpdateP` or `RunStateP`). WebSockets remain open (`terminalSent` stays `false`).
   - The completed `Game` instance is closed cleanly (after transferring its live endpoints to `Bo3Series` and clearing its `connections` map).
   - `Bo3Series` transitions to **`SERIES_PHASE_SIDEBOARDING`**, starts the 120-second server-authoritative timer (`ScheduledExecutorService`), immediately marks any AI seat ready, and sends each human player their perspective `SideboardUpdate`.
3. **Between-Game Sideboarding (`SERIES_PHASE_SIDEBOARDING`):**
   - Inbound `ClientGameMessages.SubmitSideboard` is validated by `Bo3SideboardValidator`:
     - Rejects post-ready tampering (`seat.ready == true`).
     - Rejects submissions outside `SERIES_PHASE_SIDEBOARDING`.
     - Rejects malformed/unknown/generated-only cards, size bound violations (`main < 45` or `sb > 15` in Constructed; `main < 30` or `main > 40` in Draft), or multiset mismatch against `registeredPool`.
     - Valid non-ready updates persist as `currentMainDeck`/`currentSideboard` (preserved if the timer expires).
     - Valid `ready = true` updates lock the seat and notify the opponent (`opponentReady = true`) without leaking any deck contents.
   - When both seats are ready, OR when the 120-second timer expires (auto-locking any unready seat's valid current/registered deck), `GameServer` launches Game 2 / Game 3.
4. **Game 2 / Game 3 Launch (`BO3-2`):**
   - Creates a fresh `Game(seriesId)` with distinct replay log filename, seats created using each player's locked `currentMainDeck`, and calls `nextGame.addPlayers(p1, p2, series.getNextStartingPlayerId())` so the previous game's loser automatically plays first.
   - Attaches the live WebSocket endpoints, registers `nextGame` in `GameServer.games`, and sends `ServerGameMessages.SeriesNextGame` (containing `SeriesStateP` + Game 2/3 initial `GameStateP` at revision 1) to each human player (and dispatches the initial AI prompt if AI plays first).
5. **Series Completion (`2–0`, `2–1`, or `ForfeitSeries` / Concede during Sideboarding):**
   - Cancels any pending sideboard timer.
   - **Auto-Reverts** both seats' active decks to `registeredMainDeck` + `registeredSideboard` (`BO3-3A`, `BO3-4A`).
   - Settles Ranked MMR (`OMEN-RANK-001`) for `BO3_CONSTRUCTED` (Constructed ladder) / `P2_BO3_DRAFT_GAME` (Draft ladder) and Tournament Runs (`OMEN-RUNS-001`) **exactly once** per completed Bo3 match using `seriesId` as the atomic idempotency key.
   - Sends final `ServerGameMessages.GameEnd` with `seriesComplete = true`, final `SeriesStateP`, `RankUpdateP`, and `RunStateP`, logs match summary, and closes connections.

### 3.3 Reconnect & Concurrency Safety
- `GameServer.addAuthenticatedConnection` inspects `bo3Series` so profile logins during sideboarding report the active `seriesId`/`seatId`.
- `GameServer.addAuthenticatedGameConnection` and `addAuthenticatedAiConnection` accept connections during both `SERIES_PHASE_PLAYING` and `SERIES_PHASE_SIDEBOARDING`, replaying the current `SideboardUpdate` when reconnecting mid-sideboard.
- `RequestResync` during sideboarding replies with a fresh `SideboardUpdate` carrying up-to-date `remainingSeconds`.
- `Bo3ConstructedQueue` and `P2Bo3DraftGameQueue` are isolated from Bo1 queues so Bo1 and Bo3 players never cross-match.

---

## 4. Additive Wire Protocol (Zero Tag Reuse)

| File | Message / Enum | Additive Tags |
|---|---|---|
| `Types.proto` | `GameType` | `BO3_CONSTRUCTED = 9`, `AI_BO3_CONSTRUCTED = 10`, `P2_BO3_DRAFT_GAME = 11`, `AI_BO3_DRAFT_GAME = 12` |
| `Types.proto` | `RunStateP` | `repeated string sideboard = 17`, `bool bestOfThree = 18` |
| `Types.proto` | New types | `enum SeriesPhase`, `message SeriesStateP`, `message SideboardStateP` |
| `ClientMessages.proto` | `JoinQueue` | `repeated string sideboard = 6`, `repeated string aiSideboard = 7` |
| `ClientMessages.proto` | `StartRun` | `repeated string sideboard = 4`, `bool bestOfThree = 5` |
| `ServerMessages.proto` | `NewGame` | `SeriesStateP series = 6` |
| `ClientGameMessages.proto` | `ClientGameMessage.payload` | `SubmitSideboard submitSideboard = 20`, `ForfeitSeries forfeitSeries = 21` |
| `ServerGameMessages.proto` | `GameEnd` | `SeriesStateP series = 6`, `bool seriesComplete = 7` |
| `ServerGameMessages.proto` | `ServerGameMessage.payload` | `SideboardUpdate sideboardUpdate = 13`, `SeriesNextGame seriesNextGame = 14` |

Note: `GameStateP` is intentionally left untouched so `GameStateDeltaApplier` remains 100% compatible; series metadata travels on `NewGame`, `GameEnd`, `SideboardUpdate`, and `SeriesNextGame`.

---

## 5. Client UI (Dark Low Fantasy)

- **MainMenu (`Client/src/MainMenu/`):** Segmented `BO1` / `BO3 · SIDEBOARD` format toggle updates Constructed queue & Solitaire buttons cleanly while preserving Bo1 defaults. `Bo3StateStore` stores format/sideboard/series state on `GS` metadata; `RankedProfileSocket` serializes sideboards in `JoinQueue` and decodes `NewGame.series`.
- **DeckBuilder (`Client/src/DeckBuilder/`):** Constructed mode adds `MAIN (N)` / `SIDEBOARD (M / 15)` tabs, per-row `→ SB` / `→ Main` movement controls, BO3-1A combined 3-copy enforcement across Main + Sideboard, `<= 15` sideboard limit, `.deck` save/load with `# Sideboard`, and clipboard export/import. Post-draft DeckBuilder adds a `PLAY DRAFT Bo3` action alongside Bo1 Draft.
- **GameBoard (`Client/src/GameBoard/`):**
  - Displays a Brass/Obsidian **Series Score Pill** (e.g., `Bo3 · GAME 2 · 1–0`) during Bo3 matches without overlapping hands, decks, or phase indicators.
  - Mounts `SideboardOverlay` between games with a 120s live countdown timer, `YOU PLAY FIRST` / `OPPONENT PLAYS FIRST` badge (`BO3-2`), asymmetric Main ↔ Sideboard swap controls, live legality indicator (`>= 45` Constructed / `30–40` Draft), `RESET TO REGISTERED`, `READY / LOCK IN`, and `FORFEIT MATCH`.
  - `RankedGameSocket` handles `SideboardUpdate`, intermediate vs final `GameEnd`, `SeriesNextGame`, and Bo3 WebSocket URL resolution seamlessly on the same connection.
