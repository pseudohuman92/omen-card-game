# Goal: OMEN-PUZZLES-001 — Interactive Tactical Puzzles & Lethal Challenges

- **Goal ID:** `OMEN-PUZZLES-001`
- **Status:** `Approved / Queued (Wave 13C)` (content/rules gate approved by user 2026-12-11: 12–15 curated Set 1 + Set 2 puzzles across Beginner/Intermediate/Master tiers)
- **Priority:** `P2`
- **Branch:** `work/omen-puzzles-001`
- **Dependencies:** `OMEN-TUTORIAL-002` (done), `OMEN-SET-001` (done), `OMEN-UI-ASSETS-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/PUZZLES_DESIGN.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/Puzzles/`
  - `Client/src/MainMenu/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `goals/OMEN-PUZZLES-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/` or `Client/src/GameBoard/`.

## Scope & Standing Invariants

Build a server-authoritative **Tactical Puzzles** mode (`PuzzleScenarioCatalog` reusing `TutorialScenarioCatalog` & deterministic `MatchExecutor` state setup) featuring 12–15 curated single-turn/multi-step scenarios teaching advanced OMEN mechanics (Turn-Start Aegis Transform ordering, Fast response stacks, `Shrapnel`/`Lien`/`Lockdown`/`Displace`, Shield absorption vs `survives damage`, Debt, Alternate Victory), progressive 2-tier hints, instant retry, persistent completion tracking, and a Dark Low Fantasy Puzzle Select screen linked from `MainMenu`.

## Acceptance Criteria

- [ ] All 12–15 curated puzzles have deterministic Server JUnit proofs validating both the exact winning line and rejection of naive suboptimal lines.
- [ ] Instant retry, progressive hints, and completion persistence work across reconnects; Puzzle Select & HUD pass `xvfb-run -a` visual inspection and full local suites.
