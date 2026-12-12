# Goal: OMEN-PROGRESSION-001 — Daily Quests, Achievements, Ranked Leaderboards & Seasonal Rollover

- **Goal ID:** `OMEN-PROGRESSION-001`
- **Status:** `Approved / Queued (Wave 13B)` (product/rules gate approved by user 2026-12-11: monthly Ranked seasons with soft-MMR compression, archived past-season peaks, and non-P2W cosmetic-currency quests/achievements/season rewards feeding `OMEN-STORE-001`)
- **Priority:** `P2`
- **Branch:** `work/omen-progression-001`
- **Dependencies:** `OMEN-RANK-001` (done), `OMEN-RUNS-001` (done), `OMEN-STORE-001` (done), `OMEN-HISTORY-001`, `OMEN-CLIENT-UX-002`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/PROGRESSION_AND_SEASONS_DESIGN.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/progression/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/MainMenu/`
  - `Client/src/Profile/`
  - `Client/src/Progression/`
  - `Client/tests/`
  - `goals/OMEN-PROGRESSION-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/` or `Server/src/main/java/com/visitor/{server,persistence}/`.

## Scope & Standing Invariants

1. **Daily/Weekly Quests & Achievements (`Server/` + `OMEN-DB-001`):** Authoritative server-tracked quest slots (3 rolling daily slots, 1 daily reroll, mechanic/faction/format objectives) and permanent milestone achievements awarding strictly cosmetic currency + profile titles/badges via idempotent atomic ledger grants.
2. **Ranked Leaderboards & Monthly Season Rollover:** Top-100 & surrounding-rank paginated leaderboard endpoint, monthly season boundary with soft-MMR compression (`1000 + 0.5 * (mmr - 1000)`), archived past-season peak badges, and end-of-season cosmetic payouts.
3. **Client Progression UI:** Dark Low Fantasy Quest Drawer, Achievement Showcase, and Ranked Leaderboard modal linked from `MainMenu` / `Profile` (`xvfb-run -a` verified).

## Acceptance Criteria

- [ ] Quests and achievements advance strictly from server-authoritative gameplay events with idempotent cosmetic-currency payouts persisted via `OMEN-DB-001`.
- [ ] Ranked Leaderboard and monthly Season Rollover (soft MMR reset + peak archive + reward claim) work cleanly and deterministically in unit & integration tests.
- [ ] Quest Drawer, Achievements, and Leaderboard UI verified via `xvfb-run -a` and full local test suites.
