# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Full specs, approved gates, write scopes, checklists, and verification logs live in `goals/<GOAL-ID>.md`; historical snapshots live in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Restructured Wave Roadmap (Mode B, `Model: "pro"`, Impl Auto-Approved / Lore & Rules Escalated)

- **Waves 0–9B (Complete):** 55+ goals merged on `main`, incl. Wave 8 (`ART-003` 139/139), Wave 9A (`RANK-001`, `RUNS-001`, `BO3-001`), and Wave 9B (`EMOTES-001`, `CARD-VARIANTS-001`, `STORE-001`, `SOCIAL-001`, `INFRA-001` `b610a80`).
- **Wave 10 — Live Playability & Ops (5/5 Complete):** `WEB-003`, `DOCS-003`, `COHERENCE-001`, `VISUAL-FIXES-001`, `OPS-001` (`1cdb425`) done!
- **Wave 11 — Craft, Card Parity, Art, Core UX & Visual Audit (8/8 Complete):** `UI-ASSETS-001`, `ENGINE-005`, `ART-005`, `TEXTLESS-001`, `DECK-UX-001`, `QA-005`, `BOARD-UX-001`, `VISUAL-QA-001` (`da23b09`) done!
- **Wave 12 — Modes, Playtest Polish, History, Lore, Balance & Concepts:** **Active:** `MODES-001` → `CLIENT-POLISH-002` (11 playtest/icon/Discard/keepalive fixes) → `HISTORY-001` → `LORE-007` ∥ `BALANCE-003` → `FACTION-006` → `ALT-ART-STYLES-001`.
- **Wave 13 — Auth, Progression, Boosters, Battle Pass, Social & Puzzles:** `AUTH-UI-001` → `PROGRESSION-001` → `BOOSTER-OPENING-001` → `BATTLE-PASS-001` → `SOCIAL-002` → `PUZZLES-001`.
- **Wave 14 — Accessibility, Localization, Release Gate & Online Toolchain:** `A11Y-001` → `I18N-001` → `CLIENT-PACKAGING-001` (exports, >25 MB trim, final visual sweep) → `INFRA-002` (Jetty 12/Jakarta, Java 21, Protobuf plugin, JUnit 5).

## Goal Register (Ordered by Execution Wave)

| Goal ID | Pri | Wave / Status | Dependencies | Tracker |
| :--- | :-: | :--- | :--- | :--- |
| `OMEN-MODES-001` | P1 | **W12A Active** — Expanded default, 6×10 Sealed, `CancelQueue`, Bo3/Set 2 AI & activated/triggered stack rule audit | `SET-001`, `BO3-001`, `RUNS-001`, `VISUAL-QA-001` (done) | [MODES-001](goals/OMEN-MODES-001.md) |
| `OMEN-CLIENT-POLISH-002` | P1 | **W12B Next** — 11 live-playtest fixes (idle keepalive, Void→Discard + deck card back, Cantrip/Ritual Spell fix, larger Knowledge icons, high-contrast Keyword/Attack icons, ornate neutral Essence frame, left Studied, in-text keyword dedup, always-on autopass, slight depleted rotation) | `ART-005`, `VISUAL-QA-001` (done), `MODES-001` | [POLISH-002](goals/OMEN-CLIENT-POLISH-002.md) |
| `OMEN-HISTORY-001` | P1 | **W12C** — cloud decks (in Deck Select), profile stats, match history & replay viewer | `DB-001`, `BO3-001` (done), `DECK-UX-001`, `MODES-001` | [HISTORY-001](goals/OMEN-HISTORY-001.md) |
| `OMEN-LORE-007` | P2 | **W12D (∥ BALANCE-003)** — glossary, Set 2 arc & Codex | `LORE-006`, `SET-001` (done), `HISTORY-001` | [LORE-007](goals/OMEN-LORE-007.md) |
| `OMEN-BALANCE-003` | P2 | **W12D (∥ LORE-007)** — 272-card/Draft/Bo3 balance sim audit | `MODES-001`, `ENGINE-005` | [BALANCE-003](goals/OMEN-BALANCE-003.md) |
| `OMEN-FACTION-006` | P2 | **W12E (Design Gate)** — 6th faction (fantasy/supernatural races): lore, example art & mechanical identity | `LORE-007`, `BALANCE-003` | [FACTION-006](goals/OMEN-FACTION-006.md) |
| `OMEN-ALT-ART-STYLES-001` | P2 | **W12E** — 16–18 distinct alt-art styles PDF + purchasable cosmetics catalog PDF (with examples) | `ART-005`, `TEXTLESS-001` (done), `LORE-007` | [ALT-ART-001](goals/OMEN-ALT-ART-STYLES-001.md) |
| `OMEN-AUTH-UI-001` | P1 | **W13A** — dedicated Login Screen (Email/Password, Google/Discord/GitHub/itch.io seam & Play as Guest) | `OPS-001`, `UI-ASSETS-001` (done), `HISTORY-001` | [AUTH-UI-001](goals/OMEN-AUTH-UI-001.md) |
| `OMEN-PROGRESSION-001` | P2 | **W13B** — quests, achievements, leaderboards & monthly seasons | `RANK-001`, `RUNS-001`, `STORE-001` (done), `HISTORY-001`, `BOARD-UX-001` | [PROGRESSION-001](goals/OMEN-PROGRESSION-001.md) |
| `OMEN-BOOSTER-OPENING-001` | P2 | **W13C** — set-specific cosmetic booster screen, tear anim & 5 unowned alt-art/foil reveals | `STORE-001`, `TEXTLESS-001`, `UI-ASSETS-001` (done), `PROGRESSION-001` | [BOOSTER-001](goals/OMEN-BOOSTER-OPENING-001.md) |
| `OMEN-BATTLE-PASS-001` | P2 | **W13D** — seasonal cosmetics-only Battle Pass (Free/Premium, XP, wildcards, boosters & variants) | `PROGRESSION-001`, `BOOSTER-OPENING-001` | [BATTLE-PASS-001](goals/OMEN-BATTLE-PASS-001.md) |
| `OMEN-SOCIAL-002` | P2 | **W13E** — friends list, live presence, direct challenge & friend spectate | `SOCIAL-001` (done), `OPS-001`, `UI-ASSETS-001` | [SOCIAL-002](goals/OMEN-SOCIAL-002.md) |
| `OMEN-PUZZLES-001` | P2 | **W13F** — 12–15 Set 1+2 tactical puzzles & hints | `TUTORIAL-002`, `SET-001` (done), `UI-ASSETS-001` | [PUZZLES-001](goals/OMEN-PUZZLES-001.md) |
| `OMEN-A11Y-001` | P2 | **W14A** — text scale, glyphs, keyboard/gamepad & adaptive audio | `UI-ASSETS-001`, `DECK-UX-001`, `BOARD-UX-001` | [A11Y-001](goals/OMEN-A11Y-001.md) |
| `OMEN-I18N-001` | P3 | **W14B** — `tr()` localization & pseudo-locale QA | `DECK-UX-001`, `BOARD-UX-001`, `A11Y-001` | [I18N-001](goals/OMEN-I18N-001.md) |
| `OMEN-CLIENT-PACKAGING-001` | P2 | **W14C Release Gate** — export presets, Web/itch.io, >25 MB trim & final visual sweep | `ART-005`, `VISUAL-QA-001`, `DECK-UX-001`, `BOARD-UX-001`, `A11Y-001`, `I18N-001` | [PACKAGING-001](goals/OMEN-CLIENT-PACKAGING-001.md) |
| `OMEN-INFRA-002` | P3 | **W14C Online** — Jetty 12 EE10 (Jakarta), Java 21 LTS, Protobuf plugin & JUnit 5 | `INFRA-001` (done), `ENGINE-005` | [INFRA-002](goals/OMEN-INFRA-002.md) |
| `OMEN-REPLAY-RECOVERY-001` | — | Deferred | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-VISUAL-QA-001`, `BOARD-UX-001`, `QA-005`, `DECK-UX-001`, `TEXTLESS-001`, `ART-005`, `ENGINE-005`, `UI-ASSETS-001`, `OPS-001`, `CLIENT-VISUAL-FIXES-001`, `COHERENCE-001`, `INFRA-001`, `SOCIAL-001`, `STORE-001`, `DOCS-003`, `WEB-003`, `CARD-VARIANTS-001`, `EMOTES-001`, `ART-003`, `BO3-001`, `RUNS-001`, `RANK-001`, `QA-004`, `THEMES-001`, `ENGINE-003`, `CLIENT-UX-001`, `NET-001`, `SET-001`, `DB-001`, `SEC-001`, `CLIENT-ANIM-001`, `LORE-006`, `PROTO-003`, `BALANCE-002`, `WEB-002`, `AUDIO-002`, `TUTORIAL-002`, `AI-001`, `AI-002`, `CLIENT-UI-001`, `SERVER-OBS-001`, `CLIENT-TOUCH-001` | — | Complete (Waves 6–11: `da23b09`..`b6d5350`; `TOUCH-001` closed) | — | `goals/*.md` |
| `OMEN-PROTO-002`, `COLOR-PIE-001`, `MECHANICS-002`, `LORE-004`, `REVEAL-001`, `LORE-005`, `ENGINE-002`, `CLIENT-UI-KIT-001`, `ART-004`, `LORE-002`, `MECHANICS-001`, `EVENT-001`, `ART-GUIDE-001`, `MOBILE-EXPORT-001`, `LORE-001`, `BALANCE-001`, `AUDIO-001`, `SERVER-001`, `CLIENT-HYGIENE-001`, `TUTORIAL-001`, `ART-002`, `CI-001`, `ENGINE-004`, `DOCS-001..002`, `QA-001..003`, `AUDIT-001`, `RULES-001`, `CARDS-001`, `ENGINE-001`, `CLIENT-001..004`, `ART-QA-002`, `INFRA-PARALLEL-AGENTS`, `PROTO-001`, `CURSORS-001`, `POPUP-001`, `PREVIEW-001`, `KEYWORD-ICONS-001..002` | — | Complete (Waves 0–5; `WEB-001`/`LORE-003`/`CARDS-002`/`ART-001` closed; `CARD-TEST-001`/`AGENT-001..002` retired) | — | [HISTORY](GOALS_HISTORY.md) |
