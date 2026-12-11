# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Active/planned goal specs, rulings, write scopes, checklists, and local verification logs live in `goals/<GOAL-ID>.md`; historical snapshots live in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Zero-Rework Max-Batch Wave Plan (Mode B, `Model: "pro"`, `--max-parallel 8`)

- **Wave 4A (Complete — 6/6):** `OMEN-EVENT-001` (`0695f69`), `OMEN-ART-GUIDE-001` (`b5a59eb`), `OMEN-MOBILE-EXPORT-001` (`799fb42`), `OMEN-LORE-001` (`bf4078b`), `OMEN-BALANCE-001` (`4d04dbd`), `OMEN-AUDIO-001` (`bddad20`).
- **Wave 4B (5-way parallel — Replay, UI/Icon Assets, Mechanics & Unified Lore):** `OMEN-ENGINE-002` (P1 replay) ‖ `OMEN-CLIENT-UI-KIT-001` (UI kit) ‖ `OMEN-ART-004` (Essence icons) ‖ `OMEN-MECHANICS-001` (5 mechanics/faction) ‖ `OMEN-LORE-002` (Aegis org lore + folded `LORE-003` canon hygiene).
- **Wave 5A (Proto Modernization ‖ Modern Website):** `OMEN-PROTO-002` (P1 5 legacy prompts) ‖ `OMEN-WEB-002` (modern site + folded `WEB-001`, with Aegis org lore) → `OMEN-REVEAL-001` (P1) → `OMEN-PROTO-003` (P2 delta sync).
- **Wave 5B (Serialized Card-Data Chain — Before Old Art Regen):** `OMEN-BALANCE-002` (P1 balance/interaction + folded `CARDS-002` text/tokens) → `OMEN-LORE-004` (card re-theming + canonical cycle) → `OMEN-SET-001` (multicolored → Set 2).
- **Wave 6A (3-way parallel — Client UI Overhaul, Observability & Final Old Art Regen):** `OMEN-CLIENT-UI-001` (UI overhaul + post-draft `DeckBuilder`, consuming `UI-KIT-001` + `ART-004`) ‖ `OMEN-SERVER-OBS-001` (logs, `/health`, shutdown) ‖ `OMEN-ART-003` (old card art regen, after final names/Set 2).
- **Wave 6B (Audio, Tutorial, Engine DSL, Test Refactor, AI, Social & Infra):** `OMEN-AUDIO-002` (Tier 1 SFX) ‖ `OMEN-ENGINE-003` (card DSL) → `OMEN-QA-004` (server test refactor); `OMEN-TUTORIAL-002` (7-ch tutorial), `OMEN-CLIENT-UX-001`, `OMEN-AI-001` → `OMEN-AI-002`, `OMEN-SOCIAL-001`, `OMEN-INFRA-001`.

## Goal Register

| Goal ID | Priority | Status | Dependencies | Tracker |
| :--- | :--- | :--- | :--- | :--- |
| `OMEN-ENGINE-002` | P1 | Planned (**Wave 4B**: deterministic replay) | `ENGINE-001`, `EVENT-001` (done) | [ENGINE-002](goals/OMEN-ENGINE-002.md) |
| `OMEN-CLIENT-UI-KIT-001` | P2 | Planned (**Wave 4B**: client UI asset kit) | `CLIENT-HYGIENE-001`, `ART-GUIDE-001` (done) | [UI-KIT-001](goals/OMEN-CLIENT-UI-KIT-001.md) |
| `OMEN-ART-004` | P2 | Planned (**Wave 4B**: Essence cost icons) | `CLIENT-HYGIENE-001`, `ART-GUIDE-001` (done) | [ART-004](goals/OMEN-ART-004.md) |
| `OMEN-MECHANICS-001` | P2 | Planned (**Wave 4B**: 5 mechanics/faction) | `BALANCE-001`, `LORE-001` (done) | [MECHANICS-001](goals/OMEN-MECHANICS-001.md) |
| `OMEN-LORE-002` | P2 | Planned (**Wave 4B**: Aegis org lore + folded `LORE-003`) | `LORE-001`, `ART-GUIDE-001` (done) | [LORE-002](goals/OMEN-LORE-002.md) |
| `OMEN-PROTO-002` | P1 | Planned (**Wave 5A**: 5 legacy prompts) | `EVENT-001` (done) | [PROTO-002](goals/OMEN-PROTO-002.md) |
| `OMEN-WEB-002` | P2 | Planned (**Wave 5A**: modern site + folded `WEB-001`) | `RULES-001`, `ART-GUIDE-001` (done), `LORE-002` | [WEB-002](goals/OMEN-WEB-002.md) |
| `OMEN-REVEAL-001` | P1 | Planned (**Wave 5A**: revealed-card visibility) | `PROTO-002` | [REVEAL-001](goals/OMEN-REVEAL-001.md) |
| `OMEN-PROTO-003` | P2 | Planned (**Wave 5A**: delta sync) | `EVENT-001` (done), `PROTO-002`, `REVEAL-001` | [PROTO-003](goals/OMEN-PROTO-003.md) |
| `OMEN-BALANCE-002` | P1 | Planned (**Wave 5B**: balance + folded `CARDS-002`) | `BALANCE-001`, `EVENT-001` (done) | [BALANCE-002](goals/OMEN-BALANCE-002.md) |
| `OMEN-LORE-004` | P2 | Planned (**Wave 5B**: card re-theming + canon cycle) | `LORE-001` (done), `LORE-002` | [LORE-004](goals/OMEN-LORE-004.md) |
| `OMEN-SET-001` | P2 | Planned (**Wave 5B**: multicolored → Set 2) | `SERVER-001` (done) | [SET-001](goals/OMEN-SET-001.md) |
| `OMEN-CLIENT-UI-001` | P2 | Planned (**Wave 6A**: UI overhaul + post-draft `DeckBuilder`) | `UI-KIT-001`, `ART-004` | [UI-001](goals/OMEN-CLIENT-UI-001.md) |
| `OMEN-SERVER-OBS-001` | P2 | Planned (**Wave 6A**: logs, `/health`, shutdown) | `SERVER-001` (done) | [OBS-001](goals/OMEN-SERVER-OBS-001.md) |
| `OMEN-ART-003` | P2 | Planned (**Wave 6A**: regen old art after `LORE-004`/`SET-001`) | `ART-002`, `ART-GUIDE-001` (done), `LORE-004`, `SET-001` | [ART-003](goals/OMEN-ART-003.md) |
| `OMEN-AUDIO-002` | P2 | Planned (**Wave 6B**: Tier 1 SFX impl + fixes) | `AUDIO-001` (done) | [AUDIO-002](goals/OMEN-AUDIO-002.md) |
| `OMEN-ENGINE-003` | P2 | Planned (**Wave 6B**: rules refactor & card DSL) | `EVENT-001` (done), `ENGINE-002` | [ENGINE-003](goals/OMEN-ENGINE-003.md) |
| `OMEN-QA-004` | P2 | Planned (**Wave 6B**: refactor server tests) | `EVENT-001` (done) | [QA-004](goals/OMEN-QA-004.md) |
| `OMEN-TUTORIAL-002` | P2 | Planned (**Wave 6B**: 7-ch server tutorial) | `TUTORIAL-001` (done), `CLIENT-UI-001` | [TUTORIAL-002](goals/OMEN-TUTORIAL-002.md) |
| `OMEN-CLIENT-UX-001` | P2 | Planned (**Wave 6B**: settings, Action Log, deck I/O) | `CLIENT-UI-001`, `PROTO-003` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-AI-001` | P2 | Planned (**Wave 6B**: seeded AI-vs-AI sim) | `ENGINE-002` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-AI-002` | P2 | Planned (**Wave 6B**: strategy AI/Draft) | `AI-001`, `REVEAL-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-SOCIAL-001` | P3 | Planned (**Wave 6B**: private lobbies & spectator) | `PROTO-002`, `REVEAL-001` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-INFRA-001` | P3 | Planned (**Wave 6B**: Java/Jetty/Maven/Proto) | `QA-001`, `PROTO-001` (done) | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-CLIENT-TOUCH-001` | P2 | Verified (Automated) / Pending Device Check | `MOBILE-EXPORT-001` (done) | [TOUCH-001](goals/OMEN-CLIENT-TOUCH-001.md) |
| `OMEN-SEC-001`, `NET-001`, `REPLAY-RECOVERY-001` | — | Deferred / Blocked (`NET-001` on `SEC-001`) | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-WEB-001`, `LORE-003`, `CARDS-002` | — | Closed (folded → `WEB-002`, `LORE-002`, `BALANCE-002`) | — | `goals/*.md` |
| `OMEN-EVENT-001`, `ART-GUIDE-001`, `MOBILE-EXPORT-001`, `LORE-001`, `BALANCE-001`, `AUDIO-001` | — | Complete (Wave 4A: `0695f69`, `b5a59eb`, `799fb42`, `bf4078b`, `4d04dbd`, `bddad20`) | — | `goals/*.md` |
| `OMEN-SERVER-001`, `CLIENT-HYGIENE-001`, `TUTORIAL-001` | — | Complete (Wave 3B: `68af7ce`, `b0fcc69`, `44315c5`) | — | `goals/*.md` |
| `OMEN-ART-002`, `CI-001`, `ENGINE-004` | — | Complete (Wave 3A: `88cac35`, `572d51c`, `1390a34`) | — | `goals/*.md` |
| `OMEN-DOCS-001`, `QA-003`, `QA-002`, `AUDIT-001`, `RULES-001`, `DOCS-002` | — | Complete (Wave 2; `ART-001` closed) | — | `goals/*.md` |
| `OMEN-CARDS-001`, `ENGINE-001`, `CLIENT-004`, `ART-QA-002`, `INFRA-PARALLEL-AGENTS` | — | Complete (Wave 1) | — | `goals/*.md` |
| `OMEN-QA-001`, `PROTO-001`, `CLIENT-001..003`, `CURSORS-001`, `POPUP-001`, `PREVIEW-001`, `KEYWORD-ICONS-001..002` | — | Complete (Wave 0) | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-CARD-TEST-001`, `OMEN-AGENT-001`, `OMEN-AGENT-002` | — | Retired / Cancelled | — | [HISTORY](GOALS_HISTORY.md) |
