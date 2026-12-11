# Goal: OMEN-BO3-001 — Best-of-3 Match Variants & 15-Card Sideboarding

- **Goal ID:** `OMEN-BO3-001`
- **Status:** `Completed (Ready for Merge)` (rules approved by user 2026-12-11: **BO3-1A** max 3 copies across main+sideboard combined, **BO3-2** loser of previous game automatically plays first, **BO3-3A** asymmetric swaps keeping main ≥45 & sideboard ≤15 + 120s timer + auto-revert, **BO3-4A** Draft Bo3 uses remaining 40-card drafted pool as sideboard)
- **Priority:** `P2`
- **Branch:** `work/omen-bo3-001`
- **Dependencies:** `OMEN-SEC-001`, `OMEN-DB-001`, `OMEN-RANK-001`, `OMEN-RUNS-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/OMEN_Rules_Reference.md`
  - `Guides/docs/BO3_SIDEBOARD_DESIGN.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/DeckBuilder/`
  - `Client/src/GameBoard/`
  - `Client/src/MainMenu/`
  - `Client/tests/`
  - `goals/OMEN-BO3-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/server/`, or `Client/src/DeckBuilder/`.

## Scope & Standing Invariants

Add **Best-of-3 (Bo3)** match variants with **15-card sideboards** across Constructed (and optionally Draft / Tournament Runs), preserving Bo1 as a supported mode:
1. **Phase 1 — Rules Design Gate (Explicit User Approval Required per Standing Directive):**
   - Escalate rules-level Bo3 & sideboarding decisions before editing `Guides/OMEN_Rules_Reference.md` or production code:
     1. **Copy-Limit Rule (`BO3-1A` — Approved):** Max 3 copies per canonical card across `main deck + 15-card sideboard` combined.
     2. **Game 2 / Game 3 Starting Player (`BO3-2` — Approved):** Loser of the immediately preceding game automatically plays first (deterministic server-authoritative starting player; no extra play/draw modal).
     3. **Between-Game Sideboarding Rules (`BO3-3A` — Approved):** Free asymmetric swaps keeping ≥45 main-deck cards, ≤15 sideboard cards, and exact registered pool multiset equality; 120s server-authoritative timer auto-locking valid current/registered deck on expiry; automatic revert to registered main deck + sideboard at match end.
     4. **Draft Bo3 (`BO3-4A` — Approved):** Uses the immutable 40-card drafted pool as the registered pool (30–40 main deck, remaining 0–10 drafted cards as sideboard), asymmetric swaps within the same 120s timer, and auto-revert at match end.
2. **Phase 2 — Server, Protocol & Client Implementation:**
   - **Deck Format & Validation (`Server/` + `DeckBuilder`):** Backward-compatible `.deck` `# Sideboard` section, `Deck.validateConstructedDeckWithSideboard`, `Bo3SideboardValidator`, `SavedDeckRecord`/`DynamoDbDeckRepository`, and `TournamentRunRecord`/`DynamoDbTournamentRunRepository`.
   - **Bo3 Series Orchestration (`Server/`):** `Bo3Series` + `GameServer` + `Game.addPlayers(..., forcedStartingPlayerId)` + `Base.ownerServer` + `Messaging` + `GameEndpoint`/`AiEndpoint`/`GeneralEndpoint` managing Game 1 → Sideboarding → Game 2 → Sideboarding → Game 3 over one stable WebSocket & `seriesId`, settling `OMEN-RANK-001` and `OMEN-RUNS-001` atomically once per completed Bo3 match, and supporting `BO3_CONSTRUCTED`, `AI_BO3_CONSTRUCTED`, `P2_BO3_DRAFT_GAME`, `AI_BO3_DRAFT_GAME`, and optional Bo3 Tournament Runs.
   - **Additive Protocol & Client Sideboarding UI (`Proto` + `Client/`):** Additive tags only (zero tag reuse; regenerated via `Scripts/protocol_schema.py --generate`), `MainMenu` Bo1/Bo3 toggle, `DeckBuilder` Main/Sideboard tabs + swap controls + clipboard `# Sideboard`, `GameBoard` series score pill, `SideboardOverlay` (120s countdown, `BO3-2` starter badge, Constructed & Draft bounds, Reset/Ready/Forfeit), and `RankedProfileSocket`/`RankedGameSocket` transport.

## Acceptance Criteria

- [x] **Phase 1:** Escalate Bo3 & 15-card sideboarding rules decisions and record approved rulings (`BO3-1A`, `BO3-2`, `BO3-3A`, `BO3-4A`) in `Guides/OMEN_Rules_Reference.md` and `Guides/docs/BO3_SIDEBOARD_DESIGN.md`.
- [x] **Phase 2:** Server-authoritative Bo3 series lifecycle (`Bo3Series`, `Bo3SideboardValidator`, `GameServer`, `Game`, `Messaging`, persistence), 15-card Constructed & 40-card Draft sideboard legality & asymmetric swap validation, 120s timed between-game sideboarding, deterministic loser-first Game 2/3 transitions, forfeit/reconnect, auto-revert, and single atomic Rank/Run settlement implemented and tested (`Bo3SeriesAndSideboardTest`: 17/17 pass).
- [x] Additive protobuf messages added without tag reuse (`Scripts/protocol_schema.py --check` passes); `MainMenu`, `DeckBuilder`, `GameBoard`, and `SideboardOverlay` support Bo3 matches, 15-card sideboards, and between-game sideboarding (`suite_bo3_sideboard.gd` + 5 `xvfb-run -a` 1920×1080 screenshots visually verified).
- [x] Pass full local verification (`goal_ctl.py verify OMEN-BO3-001`, `mvn -B -o test`, all 11 `Client/` headless suites, `Scripts/run_backend_integration.py --port 0` including live `_bo3_sideboard_smoke()`, `Scripts/` Python tests).

## Local Verification (2026-12-11)

- `python3 Scripts/protocol_schema.py --generate && python3 Scripts/protocol_schema.py --check` → PASS (exit 0)
- `OMEN_BO3_SHOTS_DIR=/tmp/omen-bo3-screenshots xvfb-run -a godot --path /tmp/omen-wt/omen-bo3-001/Client --resolution 1920x1080 res://tests/bo3_ui_visual_check.tscn` → `BO3_VISUAL_CAPTURE_OK` (5 PNGs visually inspected)
- `python3 .agents/scripts/goal_ctl.py verify OMEN-BO3-001 --cwd /tmp/omen-wt/omen-bo3-001` → `VERIFY_COMPLETE | goal=OMEN-BO3-001 | status=PASS`:
  - `python(test_*.py)`: 78 tests, 0 failures, 0 errors (re-verified after reverting out-of-prefix `Scripts/` edits: 78/78 PASS)
  - `protocol`: schema_rc=0, 4 tests, 0 failures
  - `server`: 1537 tests (incl. 17 in `Bo3SeriesAndSideboardTest`), 0 failures, 0 errors
  - `client` (11/11 headless suites, incl. `deck_collection` 85 checks / 0 failures covering `suite_bo3_sideboard.gd`): PASS
  - `integration:full` (`--port 0`, incl. live `_bo3_sideboard_smoke()`): 136 checks, 0 failures

