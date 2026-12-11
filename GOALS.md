# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Active/planned goal specs, rulings, write scopes, checklists, and local verification logs live in `goals/<GOAL-ID>.md`; historical snapshots live in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Zero-Rework Max-Batch Wave Plan (Mode B, `Model: "pro"`, `--max-parallel 8`)

- **Wave 4A (Complete — 6/6):** `OMEN-EVENT-001` (`0695f69`), `OMEN-ART-GUIDE-001` (`b5a59eb`), `OMEN-MOBILE-EXPORT-001` (`799fb42`), `OMEN-LORE-001` (`bf4078b`), `OMEN-BALANCE-001` (`4d04dbd`), `OMEN-AUDIO-001` (`bddad20`).
- **Wave 4B (Complete — 5/5):** `OMEN-ENGINE-002` (`ed1b81f`), `OMEN-CLIENT-UI-KIT-001` (`2765b0d`), `OMEN-ART-004` (`ce01266`), `OMEN-LORE-002` (`9a33f24`), `OMEN-MECHANICS-001` (`14d6a5b`).
- **Wave 5A (2/3 Complete; 1 Awaiting Sign-Off):** `OMEN-PROTO-002` (`3e1bac5`), `OMEN-COLOR-PIE-001` (`7642542` + `6f8c548`); `OMEN-WEB-002` Phase 1 done (awaiting D1–D4 sign-off).
- **Wave 5B (Active — 5-way disjoint parallel):** `OMEN-MECHANICS-002` (`adbe121`, done); `OMEN-LORE-004` Phase 1 done (awaiting 4 rename sign-offs); Active: `OMEN-REVEAL-001` (P1 full impl) ‖ `OMEN-CLIENT-UI-001` (Phase 1 audit) ‖ `OMEN-QA-004` (Phase 1 audit) ‖ `OMEN-ENGINE-003` (Phase 1 audit) ‖ `OMEN-SET-001` (Phase 1 inventory).
- **Wave 6A (Serialized Proto & Card-Data Core):** `OMEN-PROTO-003` (P2 delta sync) → `OMEN-BALANCE-002` (P1 balance + Asset-removal + folded `CARDS-002`) → `OMEN-SET-001` (multicolored → Set 2).
- **Wave 6B (3-way parallel — UI Overhaul, Observability & Final Old Art Regen):** `OMEN-CLIENT-UI-001` (Phase 2 UI overhaul + post-draft `DeckBuilder`) ‖ `OMEN-SERVER-OBS-001` (logs, `/health`, shutdown) ‖ `OMEN-ART-003` (old card art regen, after final names/Set 2).
- **Wave 7 (Final Polish — Audio, Tutorial, Engine DSL, Tests, UX, AI, Social, Infra):** `OMEN-AUDIO-002` (Tier 1 SFX) ‖ `OMEN-ENGINE-003` (Phase 2 card DSL) → `OMEN-QA-004` (Phase 2 server test refactor); `OMEN-TUTORIAL-002`, `OMEN-CLIENT-UX-001`, `OMEN-AI-001` → `OMEN-AI-002`, `OMEN-SOCIAL-001`, `OMEN-INFRA-001`.

## Goal Register

| Goal ID | Priority | Status | Dependencies | Tracker |
| :--- | :--- | :--- | :--- | :--- |
| `OMEN-REVEAL-001` | P1 | In Progress (**Wave 5B**: revealed-card visibility) | `PROTO-002` (done) | [REVEAL-001](goals/OMEN-REVEAL-001.md) |
| `OMEN-WEB-002` | P2 | Phase 1 Done / Awaiting Design Sign-Off (`D1`–`D4`) | `RULES-001`, `ART-GUIDE-001`, `LORE-002` (done) | [WEB-002](goals/OMEN-WEB-002.md) |
| `OMEN-LORE-004` | P2 | Phase 1 Done / Awaiting Sign-Off (4 renames) | `LORE-001`, `LORE-002`, `COLOR-PIE-001` (done) | [LORE-004](goals/OMEN-LORE-004.md) |
| `OMEN-PROTO-003` | P2 | Planned (**Wave 6A**: delta sync) | `EVENT-001`, `PROTO-002` (done), `REVEAL-001` | [PROTO-003](goals/OMEN-PROTO-003.md) |
| `OMEN-BALANCE-002` | P1 | In Progress (**Phase 1**: balance + folded `CARDS-002` diff table) | `BALANCE-001`, `EVENT-001`, `COLOR-PIE-001` (done) | [BALANCE-002](goals/OMEN-BALANCE-002.md) |
| `OMEN-SET-001` | P2 | In Progress (**Phase 1**: Set 2 multicolor inventory) | `SERVER-001` (done) | [SET-001](goals/OMEN-SET-001.md) |
| `OMEN-CLIENT-UI-001` | P2 | In Progress (**Phase 1**: UI screenshot audit) | `UI-KIT-001`, `ART-004` (done) | [UI-001](goals/OMEN-CLIENT-UI-001.md) |
| `OMEN-LORE-005` | P2 | In Progress (**Wave 5B**: develop OMEN lore further) | `LORE-002` (done) | [LORE-005](goals/OMEN-LORE-005.md) |
| `OMEN-LORE-006` | P2 | Planned (**Wave 6A**: lore renames, subtypes & modal flavor text) | `LORE-004`, `LORE-005` | [LORE-006](goals/OMEN-LORE-006.md) |
| `OMEN-SERVER-OBS-001` | P2 | Planned (**Wave 6B**: logs, `/health`, shutdown) | `SERVER-001` (done) | [OBS-001](goals/OMEN-SERVER-OBS-001.md) |
| `OMEN-ART-003` | P2 | Planned (**Wave 6B**: regen old art after `LORE-006`/`SET-001`) | `ART-002`, `ART-GUIDE-001` (done), `LORE-006`, `SET-001` | [ART-003](goals/OMEN-ART-003.md) |
| `OMEN-AUDIO-002` | P2 | Planned (**Wave 7**: Tier 1 SFX impl + fixes) | `AUDIO-001` (done) | [AUDIO-002](goals/OMEN-AUDIO-002.md) |
| `OMEN-ENGINE-003` | P2 | In Progress (**Phase 1**: rules & card-DSL audit) | `EVENT-001`, `ENGINE-002` (done) | [ENGINE-003](goals/OMEN-ENGINE-003.md) |
| `OMEN-QA-004` | P2 | In Progress (**Phase 1**: server test suite audit) | `EVENT-001` (done) | [QA-004](goals/OMEN-QA-004.md) |
| `OMEN-TUTORIAL-002` | P2 | Planned (**Wave 7**: 7-ch server tutorial) | `TUTORIAL-001` (done), `CLIENT-UI-001` | [TUTORIAL-002](goals/OMEN-TUTORIAL-002.md) |
| `OMEN-CLIENT-UX-001` | P2 | Planned (**Wave 7**: settings, Action Log, deck I/O) | `CLIENT-UI-001`, `PROTO-003` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-AI-001` | P2 | Planned (**Wave 7**: seeded AI-vs-AI sim) | `ENGINE-002` (done) | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-AI-002` | P2 | Planned (**Wave 7**: strategy AI/Draft) | `AI-001`, `REVEAL-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-SOCIAL-001` | P3 | Planned (**Wave 7**: private lobbies & spectator) | `PROTO-002` (done), `REVEAL-001` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-INFRA-001` | P3 | Planned (**Wave 7**: Java/Jetty/Maven/Proto) | `QA-001`, `PROTO-001` (done) | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-CLIENT-TOUCH-001` | P2 | Verified (Automated) / Pending Device Check | `MOBILE-EXPORT-001` (done) | [TOUCH-001](goals/OMEN-CLIENT-TOUCH-001.md) |
| `OMEN-SEC-001`, `NET-001`, `REPLAY-RECOVERY-001` | — | Deferred / Blocked (`NET-001` on `SEC-001`) | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-WEB-001`, `LORE-003`, `CARDS-002` | — | Closed (folded → `WEB-002`, `LORE-002`, `BALANCE-002`) | — | `goals/*.md` |
| `OMEN-PROTO-002`, `COLOR-PIE-001`, `MECHANICS-002` | — | Complete (Wave 5A/5B: `3e1bac5`, `7642542`, `adbe121`) | — | `goals/*.md` |
| `OMEN-ENGINE-002`, `CLIENT-UI-KIT-001`, `ART-004`, `LORE-002`, `MECHANICS-001` | — | Complete (Wave 4B: `ed1b81f`, `2765b0d`, `ce01266`, `9a33f24`, `14d6a5b`) | — | `goals/*.md` |
| `OMEN-EVENT-001`, `ART-GUIDE-001`, `MOBILE-EXPORT-001`, `LORE-001`, `BALANCE-001`, `AUDIO-001` | — | Complete (Wave 4A: `0695f69`, `b5a59eb`, `799fb42`, `bf4078b`, `4d04dbd`, `bddad20`) | — | `goals/*.md` |
| `OMEN-SERVER-001`, `CLIENT-HYGIENE-001`, `TUTORIAL-001` | — | Complete (Wave 3B: `68af7ce`, `b0fcc69`, `44315c5`) | — | `goals/*.md` |
| `OMEN-ART-002`, `CI-001`, `ENGINE-004` | — | Complete (Wave 3A: `88cac35`, `572d51c`, `1390a34`) | — | `goals/*.md` |
| `OMEN-DOCS-001`, `QA-003`, `QA-002`, `AUDIT-001`, `RULES-001`, `DOCS-002` | — | Complete (Wave 2; `ART-001` closed) | — | `goals/*.md` |
| `OMEN-CARDS-001`, `ENGINE-001`, `CLIENT-004`, `ART-QA-002`, `INFRA-PARALLEL-AGENTS` | — | Complete (Wave 1) | — | `goals/*.md` |
| `OMEN-QA-001`, `PROTO-001`, `CLIENT-001..003`, `CURSORS-001`, `POPUP-001`, `PREVIEW-001`, `KEYWORD-ICONS-001..002` | — | Complete (Wave 0) | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-CARD-TEST-001`, `OMEN-AGENT-001`, `OMEN-AGENT-002` | — | Retired / Cancelled | — | [HISTORY](GOALS_HISTORY.md) |
