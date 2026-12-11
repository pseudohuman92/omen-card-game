# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Full specs, approved gates, write scopes, checklists, and verification logs live in `goals/<GOAL-ID>.md`; historical snapshots live in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Wave Plan (Mode B, `Model: "pro"`, Impl Auto-Approved / Lore & Rules Escalated)

- **Waves 0–9A (Complete):** 50+ goals merged on `main`, incl. Wave 8 (`CLIENT-UX-001`, `ENGINE-003`, `THEMES-001`, `QA-004`, `ART-003` @ `59d9ec9` 139/139 art) & Wave 9A (`RANK-001` `2772b28`, `RUNS-001` `8fb8049`, `BO3-001` `c40f805`).
- **Wave 9B (1/5 Complete):** `EMOTES-001` (`6681784`) done; active: `CARD-VARIANTS-001` → `STORE-001` (`STORE-1A`) → `SOCIAL-001` → `INFRA-001`.
- **Wave 10 (Approved 2026-12-11):** Parallel now: `WEB-003` (Website v2 + Pages art sync), `DOCS-003` (272-card/Wave 9 docs); next: `COHERENCE-001`, `ART-005`, `OPS-001`.
- **Wave 11 (Approved 2026-12-11):** `HISTORY-001` (cloud decks/stats/replays), `LORE-007` (glossary/Telemetry Lab/Set 2 arc/Codex), `MODES-001` (Expanded default, 6×10 Sealed, Bo3/Set 2 AI), `CLIENT-UX-002`.
- **Wave 12 (Approved 2026-12-11):** `PROGRESSION-001`, `BALANCE-003`, `QA-005`, `PUZZLES-001`, `A11Y-001`, `CLIENT-PACKAGING-001`, `ENGINE-005`, `I18N-001`.

## Goal Register

| Goal ID | Pri | Status | Dependencies | Tracker |
| :--- | :-: | :--- | :--- | :--- |
| `OMEN-CARD-VARIANTS-001` | P3 | Active (Wave 9B: alt art & foiling) | `CLIENT-ANIM-001`, `LORE-006`, `DB-001`, `SET-001` (done) | [VARIANTS-001](goals/OMEN-CARD-VARIANTS-001.md) |
| `OMEN-WEB-003` | P1 | Active (Wave 10A: Website v2, Pages art sync, Deckbuilder, SEO) | `ART-003`, `BO3-001`, `EMOTES-001` (done) | [WEB-003](goals/OMEN-WEB-003.md) |
| `OMEN-DOCS-003` | P2 | Active (Wave 10A: 272-card & Wave 9 spec/README sync) | `BO3-001`, `RUNS-001`, `EMOTES-001` (done) | [DOCS-003](goals/OMEN-DOCS-003.md) |
| `OMEN-STORE-001` | P3 | Approved (Wave 9B: `STORE-1A` cosmetics store) | `SEC-001`, `DB-001`, `THEMES-001`, `EMOTES-001` (done), `CARD-VARIANTS-001` | [STORE-001](goals/OMEN-STORE-001.md) |
| `OMEN-SOCIAL-001` | P3 | Approved (Wave 9B: private lobbies & spectator) | `SERVER-001`, `PROTO-002`, `REVEAL-001` (done) | [SOCIAL-001](goals/OMEN-SOCIAL-001.md) |
| `OMEN-INFRA-001` | P3 | Approved (Wave 9B: Java/Jetty/Maven/Proto) | `QA-001`, `PROTO-001` (done) | [INFRA-001](goals/OMEN-INFRA-001.md) |
| `OMEN-COHERENCE-001` | P1 | Approved (Wave 10A: parity/bugfixes/theme/touch/audio) | `EMOTES-001` (done), `CARD-VARIANTS-001` | [COHERENCE-001](goals/OMEN-COHERENCE-001.md) |
| `OMEN-ART-005` | P2 | Approved (Wave 10A–11: UI/cosmetic art + 74→`750×1050`) | `ART-003` (done), `CARD-VARIANTS-001`, `STORE-001` | [ART-005](goals/OMEN-ART-005.md) |
| `OMEN-OPS-001` | P1 | Approved (Wave 10B: 90s/60s grace, 45→15s Draft timer, accounts) | `SEC-001`, `BO3-001`, `RUNS-001` (done) | [OPS-001](goals/OMEN-OPS-001.md) |
| `OMEN-HISTORY-001` | P1 | Approved (Wave 11A: cloud decks, stats, history & replays) | `DB-001`, `BO3-001` (done), `COHERENCE-001` | [HISTORY-001](goals/OMEN-HISTORY-001.md) |
| `OMEN-LORE-007` | P2 | Approved (Wave 11A: glossary, Telemetry Lab, Set 2 arc, Codex) | `LORE-006`, `SET-001` (done) | [LORE-007](goals/OMEN-LORE-007.md) |
| `OMEN-MODES-001` | P1 | Approved (Wave 11B: Expanded default, 6×10 Sealed, Bo3/Set 2 AI) | `SET-001`, `BO3-001`, `RUNS-001` (done) | [MODES-001](goals/OMEN-MODES-001.md) |
| `OMEN-CLIENT-UX-002` | P1 | Approved (Wave 11B: analytics, search, Void viewer, post-game) | `BO3-001`, `RUNS-001` (done), `COHERENCE-001` | [UX-002](goals/OMEN-CLIENT-UX-002.md) |
| `OMEN-PROGRESSION-001` | P2 | Approved (Wave 12A: quests, achievements, leaderboards, seasons) | `RANK-001`, `RUNS-001` (done), `STORE-001`, `HISTORY-001` | [PROGRESSION-001](goals/OMEN-PROGRESSION-001.md) |
| `OMEN-BALANCE-003` | P2 | Approved (Wave 12A: 272-card/Draft/Bo3 balance sim audit) | `MODES-001` | [BALANCE-003](goals/OMEN-BALANCE-003.md) |
| `OMEN-QA-005` | P2 | Approved (Wave 12A: visual diffing, 272-card fuzzer, soak) | `OPS-001`, `COHERENCE-001` | [QA-005](goals/OMEN-QA-005.md) |
| `OMEN-PUZZLES-001` | P2 | Approved (Wave 12B: 12–15 Set 1+2 tactical puzzles) | `TUTORIAL-002`, `SET-001` (done) | [PUZZLES-001](goals/OMEN-PUZZLES-001.md) |
| `OMEN-A11Y-001` | P2 | Approved (Wave 12B: text scale, glyphs, keyboard/gamepad, audio) | `COHERENCE-001`, `CLIENT-UX-002` | [A11Y-001](goals/OMEN-A11Y-001.md) |
| `OMEN-CLIENT-PACKAGING-001` | P2 | Approved (Wave 12B: export fixes, web keyboard, 27.3 MB trim) | `ART-005`, `CLIENT-UX-002` | [PACKAGING-001](goals/OMEN-CLIENT-PACKAGING-001.md) |
| `OMEN-ENGINE-005` | P3 | Approved (Wave 12B: full Set 2/Set 1 DSL migration) | `ENGINE-003` (done), `INFRA-001` | [ENGINE-005](goals/OMEN-ENGINE-005.md) |
| `OMEN-I18N-001` | P3 | Approved (Wave 12B: `tr()` localization & pseudo-locale QA) | `CLIENT-UX-002`, `A11Y-001` | [I18N-001](goals/OMEN-I18N-001.md) |
| `OMEN-REPLAY-RECOVERY-001` | — | Deferred | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-EMOTES-001`, `ART-003`, `BO3-001`, `RUNS-001`, `RANK-001`, `QA-004`, `THEMES-001`, `ENGINE-003`, `CLIENT-UX-001`, `NET-001`, `SET-001`, `DB-001`, `SEC-001`, `CLIENT-ANIM-001`, `LORE-006`, `PROTO-003`, `BALANCE-002`, `WEB-002`, `AUDIO-002`, `TUTORIAL-002`, `AI-001`, `AI-002`, `CLIENT-UI-001`, `SERVER-OBS-001`, `CLIENT-TOUCH-001` | — | Complete (Waves 6–9B: `6681784`..`b6d5350`; `TOUCH-001` closed) | — | `goals/*.md` |
| `OMEN-PROTO-002`, `COLOR-PIE-001`, `MECHANICS-002`, `LORE-004`, `REVEAL-001`, `LORE-005`, `ENGINE-002`, `CLIENT-UI-KIT-001`, `ART-004`, `LORE-002`, `MECHANICS-001`, `EVENT-001`, `ART-GUIDE-001`, `MOBILE-EXPORT-001`, `LORE-001`, `BALANCE-001`, `AUDIO-001`, `SERVER-001`, `CLIENT-HYGIENE-001`, `TUTORIAL-001`, `ART-002`, `CI-001`, `ENGINE-004`, `DOCS-001..002`, `QA-001..003`, `AUDIT-001`, `RULES-001`, `CARDS-001`, `ENGINE-001`, `CLIENT-001..004`, `ART-QA-002`, `INFRA-PARALLEL-AGENTS`, `PROTO-001`, `CURSORS-001`, `POPUP-001`, `PREVIEW-001`, `KEYWORD-ICONS-001..002` | — | Complete (Waves 0–5; `WEB-001`/`LORE-003`/`CARDS-002`/`ART-001` closed; `CARD-TEST-001`/`AGENT-001..002` retired) | — | [HISTORY](GOALS_HISTORY.md) |
