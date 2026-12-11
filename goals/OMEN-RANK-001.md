# Goal: OMEN-RANK-001 — Matchmaking Rank System

- **Goal ID:** `OMEN-RANK-001`
- **Status:** `Completed (Pending Merge — Wave 9A)` (approved by user 2026-12-11: **RANK-1A** Dark Low Fantasy rank tiers `Initiate -> Operative -> Analyst -> Warden -> Arbiter -> Sovereign -> Apex`)
- **Priority:** `P2`
- **Branch:** `work/omen-rank-001`
- **Dependencies:** `OMEN-SEC-001` (authenticated player identity), `OMEN-DB-001` (persistent player profiles & match logs)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/RANKED_MATCHMAKING_DESIGN.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/MainMenu/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `goals/OMEN-RANK-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/server/`, or `Server/src/main/java/com/visitor/persistence/` (`OMEN-SEC-001`, `OMEN-DB-001`, `OMEN-NET-001`, `OMEN-SOCIAL-001`).

## Scope & Standing Invariants

Add a server-authoritative ranked matchmaking & rating system for OMEN PvP play backed by `OMEN-DB-001` persistence:
1. **Rating & Ladder Model (`Server/`):** Implement deterministic MMR calculation (e.g., Glicko-2 or Elo with K-factor / provisional placement matches) + visible rank tiers/divisions, tracked separately for **Constructed PvP** and **Draft PvP** (never mutating rank on AI, Solitaire, or Tutorial matches).
2. **Skill-Based Queue Matching (`GameServer`):** Replace pure FIFO PvP queue pairing with an expanding-window MMR matcher (starts tight, widens smoothly with queue wait time so low-population queues still match promptly) while preventing self-matching or duplicate-queue exploits.
3. **Persistence & Protocol (`OMEN-DB-001` + `Server/src/main/proto/`):** Persist rating/RD/tier/wins/losses in `ProfileRepository` and pre/post-match rating deltas in `MatchSummary`; expose additive rank fields in `ServerMessages.proto` / `ServerGameMessages.proto` (never reuse tags; regenerate GDScript via `Scripts/protocol_schema.py --generate`).
4. **Client UI (`Client/`):** Display player rank tier/rating cleanly in `MainMenu` and show post-match rank delta on PvP `GameEnd` overlay (aligned with `OMEN-CLIENT-UI-001` Dark Low Fantasy styling; verified via `xvfb-run -a` captures inspected locally).

## Acceptance Criteria

- [x] Server computes deterministic MMR & tier updates on PvP match completion (Constructed & Draft tracked separately; AI/Solitaire/Tutorial excluded) and persists them through `OMEN-DB-001` repositories.
- [x] Expanding-window skill-based matchmaking pairs closest ratings first and widens deterministically over wait time with full unit test coverage.
- [x] Additive protobuf fields added without tag reuse (`Scripts/protocol_schema.py --check` passes) and Godot client renders rank badge + PvP post-match rank delta cleanly (`xvfb-run -a` verified).
- [x] Pass full local verification (`mvn -B -o test`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).

## Verification Summary (2026-12-11)

- `python3 Scripts/protocol_schema.py --check` — **PASS** (zero tag reuse, GDScript bindings in sync)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-rank-001` — **1,498 / 1,498 PASS** (0 failures, 0 errors, 0 skipped; incl. 11 new `RankedMatchmakingTest` tests)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all --root /tmp/omen-wt/omen-rank-001` — **11 / 11 PASS** (headless, incl. `suite_menu_and_assets.gd` rank UI & proto decode assertions)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python --root /tmp/omen-wt/omen-rank-001` — **78 / 78 PASS**
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-rank-001` — **120 / 120 PASS**
- `timeout 45s xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --rendering-driver opengl3 res://tests/rank_ui_visual_check.tscn` — **PASS** (`main_menu_rank_badge.png` and `game_end_pvp_rank_delta.png` visually inspected: Dark Low Fantasy `ui_panel_elevated` styling, clean contrast, zero overlap/clipping)
