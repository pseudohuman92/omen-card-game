# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Active/planned goal specs, rulings, write scopes, checklists, and local verification logs live in `goals/<GOAL-ID>.md`; historical snapshots live in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Execution Order & Disjoint Wave Plan (Mode B)

- **Wave 3A (Quick P1 Unblockers — Complete):** `OMEN-ENGINE-004` (`1390a34`) ‖ `OMEN-CI-001` (`572d51c`) ‖ `OMEN-ART-002` (`88cac35`).
- **Wave 3B (Hardening & Hygiene — Complete):** `OMEN-TUTORIAL-001` (`44315c5`) ‖ `OMEN-CLIENT-HYGIENE-001` (`b0fcc69`) ‖ `OMEN-SERVER-001` (`68af7ce`).
- **Wave 4A (Event Core — Disjoint):** `OMEN-EVENT-001` (staged event engine) ‖ `OMEN-WEB-001` (site sync + folded `ART-001` `sync-art.py`) ‖ `OMEN-AUDIO-001` (design doc).
- **Wave 4B (Replay, UI & Mobile — Disjoint):** `OMEN-ENGINE-002` (deterministic replay) ‖ `OMEN-CLIENT-UI-001` (UI overhaul + post-draft `DeckBuilder`) ‖ `OMEN-MOBILE-EXPORT-001` (Android/iOS presets).
- **Wave 5A → 5B+ (Proto, Refactor & Downstream):** `OMEN-PROTO-002` → `OMEN-REVEAL-001` (kept separate, serialized) → `OMEN-ENGINE-003` / `OMEN-PROTO-003` + `OMEN-SERVER-OBS-001`, `OMEN-AI-001` → `OMEN-AI-002`, `OMEN-CLIENT-UX-001`, `OMEN-SOCIAL-001`, `OMEN-INFRA-001`.
- **Parallel safety:** Run `python3 .agents/scripts/goal_ctl.py plan <GOALS...>` before launches; never start Planned/Deferred goals without explicit authorization.

## Goal Register

| Goal ID | Priority | Status | Dependencies | Tracker |
| :--- | :--- | :--- | :--- | :--- |
| `OMEN-EVENT-001` | P1 | **Active** (Wave 4A; `ENGINE-004` done) | `QA-001`, `PROTO-001`, `ENGINE-004` (done) | [EVENT-001](goals/OMEN-EVENT-001.md) |
| `OMEN-WEB-001` | P2 | Planned (**Wave 4A**: site sync + `ART-001` `sync-art.py`) | `RULES-001` (done) | [WEB-001](goals/OMEN-WEB-001.md) |
| `OMEN-AUDIO-001` | P2 | Planned (**Wave 4A**: design-only SFX spec) | None | [AUDIO-001](goals/OMEN-AUDIO-001.md) |
| `OMEN-ENGINE-002` | P1 | Planned (**Wave 4B**: deterministic replay) | `ENGINE-001` (done), `EVENT-001` | [ENGINE-002](goals/OMEN-ENGINE-002.md) |
| `OMEN-CLIENT-UI-001` | P2 | Planned (**Wave 4B**: UI overhaul + reuse `DeckBuilder` post-draft; deploy trigger) | `CLIENT-HYGIENE-001` | [UI-001](goals/OMEN-CLIENT-UI-001.md) |
| `OMEN-MOBILE-EXPORT-001` | P3 | Planned (**Wave 4B**: Android/iOS presets & packaging) | `CLIENT-HYGIENE-001` | [MOBILE-001](goals/OMEN-MOBILE-EXPORT-001.md) |
| `OMEN-PROTO-002` | P1 | Planned (**Wave 5A**: 5 legacy `PendingDecision` prompts) | `EVENT-001` | [PROTO-002](goals/OMEN-PROTO-002.md) |
| `OMEN-REVEAL-001` | P1 | Planned (**Wave 5A**: revealed-card visibility; after `PROTO-002`) | `PROTO-002` | [REVEAL-001](goals/OMEN-REVEAL-001.md) |
| `OMEN-SERVER-OBS-001` | P2 | Planned (**Wave 5A/5B**: structured logs, `/health`, shutdown) | `SERVER-001` | [OBS-001](goals/OMEN-SERVER-OBS-001.md) |
| `OMEN-ENGINE-003` | P2 | Planned (**Wave 5B**: rules-engine refactor & card DSL) | `EVENT-001`, `ENGINE-002` | [ENGINE-003](goals/OMEN-ENGINE-003.md) |
| `OMEN-PROTO-003` | P2 | Planned (**Wave 5B**: delta client-server sync) | `EVENT-001`, `PROTO-002`, `REVEAL-001` | [PROTO-003](goals/OMEN-PROTO-003.md) |
| `OMEN-CLIENT-UX-001` | P2 | Planned (**Wave 5B**: settings, Action Log, deck I/O) | `CLIENT-UI-001`, `PROTO-003` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-AI-001` | P2 | Planned (**Wave 5B**: seeded AI-vs-AI sim harness) | `ENGINE-002` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-AI-002` | P2 | Planned (**Wave 5B+**: strategy-driven AI/Draft improvements) | `AI-001`, `REVEAL-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-SOCIAL-001` | P3 | Planned (**Wave 5B+**: private lobbies & spectator mode) | `SERVER-001`, `PROTO-002`, `REVEAL-001` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-INFRA-001` | P3 | Planned (narrowed: Java/Jetty/Jakarta/Maven/Protobuf) | `QA-001`, `PROTO-001` (done) | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-BALANCE-001` | P2 | Planned (analysis-only: card pool mechanics, cohesion & balance) | None | [BALANCE-001](goals/OMEN-BALANCE-001.md) |
| `OMEN-LORE-001` | P2 | Planned (analysis-only: game lore & flavor audit) | None | [LORE-001](goals/OMEN-LORE-001.md) |
| `OMEN-MECHANICS-001` | P2 | Planned (design-only: 5 new candidate mechanics per faction) | None | [MECHANICS-001](goals/OMEN-MECHANICS-001.md) |
| `OMEN-TUTORIAL-002` | P2 | Planned (implement server-backed 7-ch tutorial per `TUTORIAL-001`) | `TUTORIAL-001` (done), `CLIENT-UI-001` | [TUTORIAL-002](goals/OMEN-TUTORIAL-002.md) |
| `OMEN-ART-003` | P2 | Planned (regenerate old/letterboxed/low-res card art — `ART-002` Tier 3) | `ART-002` (done) | [ART-003](goals/OMEN-ART-003.md) |
| `OMEN-ART-004` | P2 | Planned (generate replacement Essence cost number icons) | `CLIENT-HYGIENE-001` (done) | [ART-004](goals/OMEN-ART-004.md) |
| `OMEN-CLIENT-UI-KIT-001` | P2 | Planned (design & create client UI asset kit) | `CLIENT-HYGIENE-001` (done) | [UI-KIT-001](goals/OMEN-CLIENT-UI-KIT-001.md) |
| `OMEN-ART-GUIDE-001` | P2 | Planned (revise art guidelines for distinct faction identities) | None | [ART-GUIDE-001](goals/OMEN-ART-GUIDE-001.md) |
| `OMEN-WEB-002` | P2 | Planned (modern card game webpage redesign) | `WEB-001` | [WEB-002](goals/OMEN-WEB-002.md) |
| `OMEN-SET-001` | P2 | Planned (move multicolored cards to Set 2; rulings first) | `SERVER-001` (done) | [SET-001](goals/OMEN-SET-001.md) |
| `OMEN-CLIENT-TOUCH-001` | P2 | Verified (Automated) / Pending External Device Check | `MOBILE-EXPORT-001` (for device test) | [TOUCH-001](goals/OMEN-CLIENT-TOUCH-001.md) |
| `OMEN-SEC-001` | P1 | Deferred by user | Explicit resumption + auth design | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-NET-001` | P2 | Planned (blocked by `SEC-001`) | `SEC-001`, `QA-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-REPLAY-RECOVERY-001` | — | Future / Deferred | Separate from `EVENT-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-SERVER-001`, `CLIENT-HYGIENE-001`, `TUTORIAL-001` | — | Complete (Wave 3B: `68af7ce`, `b0fcc69`, `44315c5`) | — | `goals/*.md` |
| `OMEN-ART-002`, `CI-001`, `ENGINE-004` | — | Complete (Wave 3A: `88cac35`, `572d51c`, `1390a34`) | — | `goals/*.md` |
| `OMEN-DOCS-001`, `QA-003`, `QA-002`, `AUDIT-001`, `RULES-001`, `DOCS-002` | — | Complete (Wave 2; `ART-001` closed → `WEB-001`/`CI-001`) | — | `goals/*.md` |
| `OMEN-CARDS-001`, `ENGINE-001`, `CLIENT-004`, `ART-QA-002`, `INFRA-PARALLEL-AGENTS` | — | Complete (Wave 1) | — | `goals/*.md` |
| `OMEN-QA-001`, `PROTO-001`, `CLIENT-001..003`, `CURSORS-001`, `POPUP-001`, `PREVIEW-001`, `KEYWORD-ICONS-001..002` | — | Complete (Wave 0) | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-CARD-TEST-001`, `OMEN-AGENT-001`, `OMEN-AGENT-002` | — | Retired / Cancelled | — | [HISTORY](GOALS_HISTORY.md) |

