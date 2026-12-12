# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Full specs, approved gates, write scopes, checklists, and verification logs live in `goals/<GOAL-ID>.md`; historical snapshots live in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Restructured Wave Roadmap (Mode B, `Model: "pro"`, Impl Auto-Approved / Lore & Rules Escalated)

- **Waves 0–9B (Complete):** 55+ goals merged on `main`, incl. Wave 8 (`ART-003` 139/139), Wave 9A (`RANK-001`, `RUNS-001`, `BO3-001`), and Wave 9B (`EMOTES-001`, `CARD-VARIANTS-001`, `STORE-001`, `SOCIAL-001`, `INFRA-001` `b610a80`).
- **Wave 10 — Live Playability & Ops (3/5 Complete):** `WEB-003`, `DOCS-003`, `COHERENCE-001` (`bce5976`) done; active: `CLIENT-VISUAL-FIXES-001` (20 Client fixes) → `OPS-001` (reconnect grace, Draft timer, accounts, auto GitHub Pages deploy).
- **Wave 11 — Craft, Card Parity, Art, Core UX & Visual Audit:** **11A:** `UI-ASSETS-001` ∥ `ENGINE-005` (272-card DB/class-name parity & DSL) → **11B:** `ART-005` → `TEXTLESS-VARIANTS-001` → **11C:** `DECK-UX-001` (Deck Select, example decks, analytics) → `BOARD-UX-001` (`x N` play-area stacking, Void, Post-Game) → **11D:** `VISUAL-QA-001` ∥ `QA-005`.
- **Wave 12 — Modes, Cloud History, Lore & Balance:** `MODES-001` (Expanded, Sealed, AI) → `HISTORY-001` (cloud decks/stats/replays) → `LORE-007` (Codex/Set 2 arc) ∥ `BALANCE-003` (272-card sim audit; card edits escalate).
- **Wave 13 — Progression, Social & Puzzles:** `PROGRESSION-001` (quests/achievements/seasons) → `SOCIAL-002` (friends & direct challenge) → `PUZZLES-001` (12–15 tactical puzzles).
- **Wave 14 — Accessibility, Localization, Release Gate & Online Toolchain:** `A11Y-001` → `I18N-001` → `CLIENT-PACKAGING-001` (exports, >25 MB trim, final visual sweep) → `INFRA-002` (Jetty 12/Jakarta, Java 21, Protobuf plugin, JUnit 5).

## Goal Register (Ordered by Execution Wave)

| Goal ID | Pri | Wave / Status | Dependencies | Tracker |
| :--- | :-: | :--- | :--- | :--- |
| `OMEN-CLIENT-VISUAL-FIXES-001` | P1 | **W10B Active** — 20 Client fixes (studied, hand reorder, hover, SquareCard/focal crop, depleted, tokens, art hash, Forecast, phase/msg, dmg/Debt, DeckBuilder/larger coll/top filters, Draft, borders, Web text) | `COHERENCE-001` (done) | [VISUAL-FIXES-001](goals/OMEN-CLIENT-VISUAL-FIXES-001.md) |
| `OMEN-OPS-001` | P1 | **W10C** — 90s/60s reconnect grace, 45→15s Draft timer, accounts & auto GitHub Pages deploy | `SEC-001`, `BO3-001`, `RUNS-001` (done), `VISUAL-FIXES-001` | [OPS-001](goals/OMEN-OPS-001.md) |
| `OMEN-UI-ASSETS-001` | P1 | **W11A (∥ ENGINE-005)** — PNG/9-patch asset-based buttons, menus & modals | `UI-KIT-001`, `THEMES-001` (done), `VISUAL-FIXES-001`, `OPS-001` | [UI-ASSETS-001](goals/OMEN-UI-ASSETS-001.md) |
| `OMEN-ENGINE-005` | P2 | **W11A (∥ UI-ASSETS-001)** — 272-card DB/impl & class-name parity audit, DSL migration & cleanup | `ENGINE-003`, `INFRA-001` (done), `OPS-001` | [ENGINE-005](goals/OMEN-ENGINE-005.md) |
| `OMEN-ART-005` | P1 | **W11B** — UI/cosmetic art pack, cleanup & 74→`750×1050` (272/272) | `ART-003`, `VARIANTS-001`, `STORE-001` (done), `UI-ASSETS-001` | [ART-005](goals/OMEN-ART-005.md) |
| `OMEN-TEXTLESS-VARIANTS-001` | P2 | **W11B** — full-art textless & 3D parallax card cosmetic variants | `VARIANTS-001`, `STORE-001` (done), `ART-005` | [TEXTLESS-001](goals/OMEN-TEXTLESS-VARIANTS-001.md) |
| `OMEN-DECK-UX-001` | P1 | **W11C** — in-game Deck Selection Screen (no OS dialog), 10–15 example decks, analytics & search | `UI-ASSETS-001`, `ART-005`, `TEXTLESS-001` | [DECK-UX-001](goals/OMEN-DECK-UX-001.md) |
| `OMEN-BOARD-UX-001` | P1 | **W11C** — play-area `x N` card stacking, Void viewer, Post-Game Summary & onboarding | `UI-ASSETS-001`, `DECK-UX-001` | [BOARD-UX-001](goals/OMEN-BOARD-UX-001.md) |
| `OMEN-VISUAL-QA-001` | P1 | **W11D (∥ QA-005)** — full client screenshot audit, defect fixes & visual diff gate | `VISUAL-FIXES-001`, `UI-ASSETS-001`, `ART-005`, `TEXTLESS-001`, `DECK-UX-001`, `BOARD-UX-001` | [VISUAL-QA-001](goals/OMEN-VISUAL-QA-001.md) |
| `OMEN-QA-005` | P2 | **W11D (∥ VISUAL-QA-001)** — Server 272-card fuzzer, soak & `test_impact.py` | `OPS-001`, `ENGINE-005` | [QA-005](goals/OMEN-QA-005.md) |
| `OMEN-MODES-001` | P1 | **W12A** — Expanded default, 6×10 Sealed, `CancelQueue`, Bo3/Set 2 AI | `SET-001`, `BO3-001`, `RUNS-001` (done), `VISUAL-QA-001` | [MODES-001](goals/OMEN-MODES-001.md) |
| `OMEN-HISTORY-001` | P1 | **W12B** — cloud decks (in Deck Select), profile stats, match history & replay viewer | `DB-001`, `BO3-001` (done), `DECK-UX-001`, `MODES-001` | [HISTORY-001](goals/OMEN-HISTORY-001.md) |
| `OMEN-LORE-007` | P2 | **W12C (∥ BALANCE-003)** — glossary, Set 2 arc & Codex | `LORE-006`, `SET-001` (done), `HISTORY-001` | [LORE-007](goals/OMEN-LORE-007.md) |
| `OMEN-BALANCE-003` | P2 | **W12C (∥ LORE-007)** — 272-card/Draft/Bo3 balance sim audit | `MODES-001`, `ENGINE-005` | [BALANCE-003](goals/OMEN-BALANCE-003.md) |
| `OMEN-PROGRESSION-001` | P2 | **W13A** — quests, achievements, leaderboards & monthly seasons | `RANK-001`, `RUNS-001`, `STORE-001` (done), `HISTORY-001`, `BOARD-UX-001` | [PROGRESSION-001](goals/OMEN-PROGRESSION-001.md) |
| `OMEN-SOCIAL-002` | P2 | **W13B** — friends list, live presence, direct challenge & friend spectate | `SOCIAL-001` (done), `OPS-001`, `UI-ASSETS-001` | [SOCIAL-002](goals/OMEN-SOCIAL-002.md) |
| `OMEN-PUZZLES-001` | P2 | **W13C** — 12–15 Set 1+2 tactical puzzles & hints | `TUTORIAL-002`, `SET-001` (done), `UI-ASSETS-001` | [PUZZLES-001](goals/OMEN-PUZZLES-001.md) |
| `OMEN-A11Y-001` | P2 | **W14A** — text scale, glyphs, keyboard/gamepad & adaptive audio | `UI-ASSETS-001`, `DECK-UX-001`, `BOARD-UX-001` | [A11Y-001](goals/OMEN-A11Y-001.md) |
| `OMEN-I18N-001` | P3 | **W14B** — `tr()` localization & pseudo-locale QA | `DECK-UX-001`, `BOARD-UX-001`, `A11Y-001` | [I18N-001](goals/OMEN-I18N-001.md) |
| `OMEN-CLIENT-PACKAGING-001` | P2 | **W14C Release Gate** — export presets, Web/itch.io, >25 MB trim & final visual sweep | `ART-005`, `VISUAL-QA-001`, `DECK-UX-001`, `BOARD-UX-001`, `A11Y-001`, `I18N-001` | [PACKAGING-001](goals/OMEN-CLIENT-PACKAGING-001.md) |
| `OMEN-INFRA-002` | P3 | **W14C Online** — Jetty 12 EE10 (Jakarta), Java 21 LTS, Protobuf plugin & JUnit 5 | `INFRA-001` (done), `ENGINE-005` | [INFRA-002](goals/OMEN-INFRA-002.md) |
| `OMEN-REPLAY-RECOVERY-001` | — | Deferred | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-COHERENCE-001`, `INFRA-001`, `SOCIAL-001`, `STORE-001`, `DOCS-003`, `WEB-003`, `CARD-VARIANTS-001`, `EMOTES-001`, `ART-003`, `BO3-001`, `RUNS-001`, `RANK-001`, `QA-004`, `THEMES-001`, `ENGINE-003`, `CLIENT-UX-001`, `NET-001`, `SET-001`, `DB-001`, `SEC-001`, `CLIENT-ANIM-001`, `LORE-006`, `PROTO-003`, `BALANCE-002`, `WEB-002`, `AUDIO-002`, `TUTORIAL-002`, `AI-001`, `AI-002`, `CLIENT-UI-001`, `SERVER-OBS-001`, `CLIENT-TOUCH-001` | — | Complete (Waves 6–10A: `bce5976`..`b6d5350`; `TOUCH-001` closed) | — | `goals/*.md` |
| `OMEN-PROTO-002`, `COLOR-PIE-001`, `MECHANICS-002`, `LORE-004`, `REVEAL-001`, `LORE-005`, `ENGINE-002`, `CLIENT-UI-KIT-001`, `ART-004`, `LORE-002`, `MECHANICS-001`, `EVENT-001`, `ART-GUIDE-001`, `MOBILE-EXPORT-001`, `LORE-001`, `BALANCE-001`, `AUDIO-001`, `SERVER-001`, `CLIENT-HYGIENE-001`, `TUTORIAL-001`, `ART-002`, `CI-001`, `ENGINE-004`, `DOCS-001..002`, `QA-001..003`, `AUDIT-001`, `RULES-001`, `CARDS-001`, `ENGINE-001`, `CLIENT-001..004`, `ART-QA-002`, `INFRA-PARALLEL-AGENTS`, `PROTO-001`, `CURSORS-001`, `POPUP-001`, `PREVIEW-001`, `KEYWORD-ICONS-001..002` | — | Complete (Waves 0–5; `WEB-001`/`LORE-003`/`CARDS-002`/`ART-001` closed; `CARD-TEST-001`/`AGENT-001..002` retired) | — | [HISTORY](GOALS_HISTORY.md) |
