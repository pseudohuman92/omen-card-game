# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Full specs, approved gates, write scopes, checklists, and verification logs live in `goals/<GOAL-ID>.md`; historical snapshots live in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Max-Parallelism Wave Roadmap (2026-12-12 — P1 Front-Loaded, Zero Write Overlap)

- **Waves 0–11 + W12A/B Done:** 73+ goals merged on `main`, incl. `MODES-001` (`cc1e090`), `ALT-ART-STYLES-001` (`744d815`), `BALANCE-003` (`062df48`), `CLIENT-POLISH-002` (`9b0505a`), `AUDIO-003` (`1834520`), and `FACTION-006` Ph.1 (`458db06`, `FACTION-6-GATE`).
- **Wave 12 — Core Playability, Live Stability, Balance Patch & Account Entry (P1):**
  - **W12C (Active NOW):** `NET-TERMINOLOGY-001` (P1, keepalive + `Void`→`Discard` + `Cantrip/Ritual`)
  - **W12D (2× Parallel):** `AUTH-UI-001` (P1, Login Screen + Guest) **∥** `BALANCE-004` (P1, approved `BALANCE-003` card buffs/nerfs, Draft collation & AI tuning — 100% disjoint!)
  - **W12E (2× Parallel):** `HISTORY-001` (P1, Cloud decks, stats & replays) **∥** `FACTION-006` (P1 Ph.2A, Pale Court + Covenant Angelic/Infernal/Old-God canon `Lore/`/`Guides/` — 100% disjoint!)
- **Wave 13 — Faction 6 Engine, Cosmetics, Lore, Retention, Social & Puzzles:**
  - **W13A (2× Parallel):** `BOOSTER-OPENING-001` (Store/DeckBuilder/proto) **∥** `LORE-007` (Lore/Codex/MainMenu — 100% disjoint!)
  - **W13B:** `FACTION-006-ENGINE` (P1, Playable Pale Court `{T}` engine, `Veil N`/`Nocturne`, 14 cards, art & Client)
  - **W13C → W13F:** `PROGRESSION-001` → `BATTLE-PASS-001` → `SOCIAL-002` → `PUZZLES-001`
- **Wave 14 — Polish, Packaging & Online Toolchain (P2/P3):**
  - **W14A (2× Parallel):** `A11Y-001` (100% Client) **∥** `INFRA-002` (100% Server — online Jetty 12/Java 21/JUnit 5)
  - **W14B → W14C:** `I18N-001` → `CLIENT-PACKAGING-001` (final release gate)

## Goal Register (Ordered by Execution Wave)

| Goal ID | Pri | Wave / Status | Dependencies | Tracker |
| :--- | :-: | :--- | :--- | :--- |
| `OMEN-NET-TERMINOLOGY-001` | P1 | **W12C Active** — Idle WebSocket keepalive, `Void`→`Discard` rename (Rules/JSON/Server/Client) & eliminate `'Cantrip/Ritual Spell'` | `MODES-001`, `CLIENT-POLISH-002` (done) | [NET-TERM-001](goals/OMEN-NET-TERMINOLOGY-001.md) |
| `OMEN-AUTH-UI-001` | P1 | **W12D (∥ BALANCE-004)** — Dedicated Login Screen (Email/Password, Google/Discord/GitHub/itch.io seam & Play as Guest) | `OPS-001`, `UI-ASSETS-001` (done), `NET-TERMINOLOGY-001` | [AUTH-UI-001](goals/OMEN-AUTH-UI-001.md) |
| `OMEN-BALANCE-004` | P1 | **W12D (∥ AUTH-UI-001)** — Apply approved `BALANCE-003` Set 2 hybrid buffs, Blue soft nerf, Draft pair-normalized collation & AI heuristic tuning | `BALANCE-003` (done), `NET-TERMINOLOGY-001` | [BALANCE-004](goals/OMEN-BALANCE-004.md) |
| `OMEN-HISTORY-001` | P1 | **W12E (∥ FACTION-006)** — Cloud decks (in Deck Select), profile stats, match history & replay viewer | `DB-001`, `BO3-001`, `DECK-UX-001` (done), `AUTH-UI-001` | [HISTORY-001](goals/OMEN-HISTORY-001.md) |
| `OMEN-FACTION-006` | P1 | **W12E (∥ HISTORY-001)** — Ph.2A canon `Lore/`/`Guides/`: **The Pale Court** (`{T}`, owns Vampires) & re-anchor **Covenant** to Angelic/Infernal/Old Gods | `NET-TERMINOLOGY-001` | [FACTION-006](goals/OMEN-FACTION-006.md) |
| `OMEN-BOOSTER-OPENING-001` | P2 | **W13A (∥ LORE-007)** — Set-specific zero-duplicate cosmetic boosters, tear anim, proportional refund & `"Apply to All Eligible Cards"` | `STORE-001`, `TEXTLESS-001`, `UI-ASSETS-001` (done), `HISTORY-001` | [BOOSTER-001](goals/OMEN-BOOSTER-OPENING-001.md) |
| `OMEN-LORE-007` | P2 | **W13A (∥ BOOSTER-001)** — Glossary, Set 2 narrative arc, vignettes & in-client Codex (incl. Pale Court & Covenant canon) | `LORE-006`, `SET-001` (done), `FACTION-006` | [LORE-007](goals/OMEN-LORE-007.md) |
| `OMEN-FACTION-006-ENGINE` | P1 | **W13B** — Playable **The Pale Court** (`{T}`): engine `Veil N`/`Nocturne`, 14 cards + art, proto, Client borders/icons & starter deck | `FACTION-006`, `HISTORY-001` | [FACTION-006-ENG](goals/OMEN-FACTION-006-ENGINE.md) |
| `OMEN-PROGRESSION-001` | P2 | **W13C** — Daily quests, achievements, ranked leaderboards & monthly seasons | `RANK-001`, `RUNS-001`, `STORE-001` (done), `BOOSTER-OPENING-001` | [PROGRESSION-001](goals/OMEN-PROGRESSION-001.md) |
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
