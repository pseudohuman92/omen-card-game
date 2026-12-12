# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Full specs, approved gates, write scopes, checklists, and verification logs live in `goals/<GOAL-ID>.md`; historical snapshots live in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Max-Parallelism Wave Roadmap (2026-12-12 — P1 Front-Loaded, Zero Write Overlap)

- **Waves 0–11 (Complete):** 68+ goals merged on `main`, incl. Wave 10 (`OPS-001` `1cdb425`) and Wave 11 (`UI-ASSETS-001`..`VISUAL-QA-001` `da23b09`).
- **Wave 12 — Core Playability, Live Polish, Concepts & Auth:**
  - **W12A (2× Active NOW):** `MODES-001` (P1) **∥** `ALT-ART-STYLES-001` (P2, 2 style/cosmetics PDFs — 100% disjoint!)
  - **W12B (3× Parallel):** `CLIENT-POLISH-002` (P1, 15 pure-Client visual fixes) **∥** `BALANCE-003` (P2, Server AI sim) **∥** `FACTION-006` (P2, 6th faction proposal + art, `FACTION-6-GATE`)
  - **W12C → W12E (P1 Serialized Proto/Server):** `NET-TERMINOLOGY-001` → `AUTH-UI-001` → `HISTORY-001`
- **Wave 13 — Cosmetics, Lore, Soundtrack, Retention, Social & Puzzles (P2):**
  - **W13A (2× Parallel):** `BOOSTER-OPENING-001` (Store/DeckBuilder/proto) **∥** `LORE-007` (Lore/Codex/MainMenu — 100% disjoint!)
  - **W13B (2× Parallel):** `PROGRESSION-001` (Quests/Leaderboards/Seasons) **∥** `AUDIO-003` (Original Dark Low Fantasy Soundtrack — 100% disjoint!)
  - **W13C → W13E:** `BATTLE-PASS-001` → `SOCIAL-002` → `PUZZLES-001`
- **Wave 14 — Polish, Packaging & Online Toolchain (P2/P3):**
  - **W14A (2× Parallel):** `A11Y-001` (100% Client) **∥** `INFRA-002` (100% Server — online Jetty 12/Java 21/JUnit 5)
  - **W14B → W14C:** `I18N-001` → `CLIENT-PACKAGING-001` (final release gate)

## Goal Register (Ordered by Execution Wave)

| Goal ID | Pri | Wave / Status | Dependencies | Tracker |
| :--- | :-: | :--- | :--- | :--- |
| `OMEN-MODES-001` | P1 | **W12A Active (∥ ALT-ART)** — Expanded default, 6×10 Sealed, `CancelQueue`, Bo3/Set 2 AI & activated/triggered stack rule audit | `SET-001`, `BO3-001`, `RUNS-001`, `VISUAL-QA-001` (done) | [MODES-001](goals/OMEN-MODES-001.md) |
| `OMEN-ALT-ART-STYLES-001` | P2 | **W12A Active (∥ MODES-001)** — 16–18 distinct alt-art styles PDF + purchasable cosmetics catalog PDF (with generated examples) | `ART-005`, `TEXTLESS-001` (done) | [ALT-ART-001](goals/OMEN-ALT-ART-STYLES-001.md) |
| `OMEN-CLIENT-POLISH-002` | P1 | **W12B (∥ BALANCE, FACTION-6)** — 15 pure-Client fixes: Deck back, Knowledge/inline-faction/Keyword/Attack icons, neutral Essence frame, text-box bg, flush outer borders, pop-out parallax, left Studied, keyword dedup, autopass, depleted tilt, playable glow, no `'Knowledge'` label | `ART-005`, `VISUAL-QA-001` (done), `MODES-001` | [POLISH-002](goals/OMEN-CLIENT-POLISH-002.md) |
| `OMEN-BALANCE-003` | P2 | **W12B (∥ POLISH, FACTION-6)** — 272-card/Draft/Bo3 balance sim audit (escalates card edits) | `MODES-001` | [BALANCE-003](goals/OMEN-BALANCE-003.md) |
| `OMEN-FACTION-006` | P2 | **W12B (∥ POLISH, BALANCE; Design Gate)** — 6th faction (fantasy/supernatural races): lore, example art & mechanical identity (`FACTION-6-GATE`) | `ART-005` (done), `MODES-001` | [FACTION-006](goals/OMEN-FACTION-006.md) |
| `OMEN-NET-TERMINOLOGY-001` | P1 | **W12C** — Idle WebSocket keepalive, `Void`→`Discard` rename (Rules/JSON/Server/Client) & eliminate `'Cantrip/Ritual Spell'` | `MODES-001`, `CLIENT-POLISH-002` | [NET-TERM-001](goals/OMEN-NET-TERMINOLOGY-001.md) |
| `OMEN-AUTH-UI-001` | P1 | **W12D** — Dedicated Login Screen (Email/Password, Google/Discord/GitHub/itch.io seam & Play as Guest) | `OPS-001`, `UI-ASSETS-001` (done), `NET-TERMINOLOGY-001` | [AUTH-UI-001](goals/OMEN-AUTH-UI-001.md) |
| `OMEN-HISTORY-001` | P1 | **W12E** — Cloud decks (in Deck Select), profile stats, match history & replay viewer | `DB-001`, `BO3-001`, `DECK-UX-001` (done), `AUTH-UI-001` | [HISTORY-001](goals/OMEN-HISTORY-001.md) |
| `OMEN-BOOSTER-OPENING-001` | P2 | **W13A (∥ LORE-007)** — Set-specific zero-duplicate cosmetic boosters, tear anim, proportional refund & `"Apply to All Eligible Cards"` | `STORE-001`, `TEXTLESS-001`, `UI-ASSETS-001` (done), `HISTORY-001` | [BOOSTER-001](goals/OMEN-BOOSTER-OPENING-001.md) |
| `OMEN-LORE-007` | P2 | **W13A (∥ BOOSTER-001)** — Glossary, Set 2 narrative arc, vignettes & in-client Codex | `LORE-006`, `SET-001` (done), `NET-TERMINOLOGY-001` | [LORE-007](goals/OMEN-LORE-007.md) |
| `OMEN-PROGRESSION-001` | P2 | **W13B (∥ AUDIO-003)** — Daily quests, achievements, ranked leaderboards & monthly seasons | `RANK-001`, `RUNS-001`, `STORE-001` (done), `BOOSTER-OPENING-001` | [PROGRESSION-001](goals/OMEN-PROGRESSION-001.md) |
| `OMEN-AUDIO-003` | P2 | **W13B (∥ PROGRESSION-001)** — Original Dark Low Fantasy soundtrack (8 looping `.ogg` themes + 2 stingers, mastered & audited) | `AUDIO-002`, `COHERENCE-001` (done) | [AUDIO-003](goals/OMEN-AUDIO-003.md) |
| `OMEN-BATTLE-PASS-001` | P2 | **W13C** — Seasonal cosmetics-only Battle Pass (Free/Premium, XP, Cosmetic Wildcards, boosters & variants) | `BOOSTER-OPENING-001`, `PROGRESSION-001` | [BATTLE-PASS-001](goals/OMEN-BATTLE-PASS-001.md) |
| `OMEN-SOCIAL-002` | P2 | **W13D** — Friends list, live presence, direct challenge & friend spectate | `SOCIAL-001`, `OPS-001` (done), `BATTLE-PASS-001` | [SOCIAL-002](goals/OMEN-SOCIAL-002.md) |
| `OMEN-PUZZLES-001` | P2 | **W13E** — 12–15 Set 1+2 tactical puzzles, deterministic server proofs & hints | `TUTORIAL-002`, `SET-001` (done), `SOCIAL-002` | [PUZZLES-001](goals/OMEN-PUZZLES-001.md) |
| `OMEN-A11Y-001` | P2 | **W14A (∥ INFRA-002)** — Text scale, faction glyphs, keyboard/gamepad nav & adaptive audio (100% Client) | `UI-ASSETS-001`, `DECK-UX-001`, `BOARD-UX-001` (done), `CLIENT-POLISH-002` | [A11Y-001](goals/OMEN-A11Y-001.md) |
| `OMEN-INFRA-002` | P3 | **W14A (∥ A11Y-001)** — Jetty 12 EE10 (Jakarta), Java 21 LTS, Protobuf plugin & JUnit 5 (100% Server, online) | `INFRA-001`, `ENGINE-005` (done) | [INFRA-002](goals/OMEN-INFRA-002.md) |
| `OMEN-I18N-001` | P3 | **W14B** — `tr()` localization & `en-XA` pseudo-locale visual QA | `A11Y-001` | [I18N-001](goals/OMEN-I18N-001.md) |
| `OMEN-CLIENT-PACKAGING-001` | P2 | **W14C Release Gate** — Export presets, Web/itch.io, >25 MB trim & final visual sweep | `A11Y-001`, `I18N-001` | [PACKAGING-001](goals/OMEN-CLIENT-PACKAGING-001.md) |
| `OMEN-REPLAY-RECOVERY-001` | — | Deferred | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-VISUAL-QA-001`..`CLIENT-TOUCH-001` (42 goals) | — | Complete (Waves 6–11: `da23b09`..`b6d5350`; `TOUCH-001` closed) | — | `goals/*.md` |
| `OMEN-PROTO-002`..`KEYWORD-ICONS-002` (37 goals) | — | Complete (Waves 0–5; `WEB-001`/`LORE-003`/`CARDS-002`/`ART-001` closed; `CARD-TEST-001`/`AGENT-001..002` retired) | — | [HISTORY](GOALS_HISTORY.md) |
