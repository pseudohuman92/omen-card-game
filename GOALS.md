# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Active/resumed goal specs, rulings, write scopes, checklists, and local verification logs live in `goals/<GOAL-ID>.md`; historical snapshots live in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Execution Order & Parallel Conflict Matrix

- **Wave 2 (Docs & QA, P1 — Complete):** `QA-002`, `QA-003`, `DOCS-002`, `RULES-001`, `AUDIT-001`, `DOCS-001` all merged and verified. Do not start Planned/Proposed/Deferred goals without explicit authorization.
- **Wave 3+ (Engine, Protocol & Downstream):** `OMEN-ENGINE-004` / `OMEN-SERVER-001` / `OMEN-CI-001` (P1) & `OMEN-EVENT-001` (P1) → `ENGINE-002` / `PROTO-002` / `REVEAL-001` → `ENGINE-003` / `PROTO-003` → `AI-001` → `AI-002`; parallel UI/Art/Web/Design: `CLIENT-UI-001`, `ART-002`, `TUTORIAL-001`, `AUDIO-001`, `WEB-001`, `SERVER-OBS-001`.
- **Parallel safety:** Run `python3 .agents/scripts/goal_ctl.py plan <GOALS...>` before concurrent launches; serialize overlapping prefixes.

## Goal Register

| Goal ID | Priority | Status | Dependencies | Tracker |
| :--- | :--- | :--- | :--- | :--- |
| `OMEN-EVENT-001` | P1 | **Active** (Wave 3; unblocked) | `QA-001`, `PROTO-001` (done) | [EVENT-001](goals/OMEN-EVENT-001.md) |
| `OMEN-CLIENT-TOUCH-001` | P2 | **Active** (merged; physical device check open) | None | [TOUCH-001](goals/OMEN-CLIENT-TOUCH-001.md) |
| `OMEN-ENGINE-004` | P1 | Planned (Citadel, Retaliate, dead hooks) | None | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-SERVER-001` | P1 | Planned (deck legality, draft leak, starters) | None | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-CI-001` | P1 | Planned (retire `runner-reports` CI & script) | None | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-PROTO-002` | P1 | Planned (Wave 3; unblocked) | `ENGINE-001`, `PROTO-001` (done) | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-ENGINE-002` | P1 | Planned (Wave 3; unblocked) | `ENGINE-001` (done) | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-REVEAL-001` | P1 | Planned (Wave 3; visibility rules) | `ENGINE-001`, `PROTO-001` (done) | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-ENGINE-003` | P2 | Planned (Wave 3; rules-engine refactor) | `ENGINE-001`, `CARDS-001`, `EVENT-001` | [ENGINE-003](goals/OMEN-ENGINE-003.md) |
| `OMEN-PROTO-003` | P2 | Planned (Wave 3; delta client-server sync) | `EVENT-001`, `PROTO-002` | [PROTO-003](goals/OMEN-PROTO-003.md) |
| `OMEN-CLIENT-UI-001` | P2 | Planned (Wave 4; UI audit & overhaul) | `CLIENT-003`, `CLIENT-004`, `TOUCH-001` | [UI-001](goals/OMEN-CLIENT-UI-001.md) |
| `OMEN-ART-002` | P2 | Planned (Wave 4; inspect & regen card art) | `ART-QA-002` (done) | [ART-002](goals/OMEN-ART-002.md) |
| `OMEN-ART-001` | P2 | Planned (deploy boundary; client fallback) | `CLIENT-003`, `QA-001` (done) | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-TUTORIAL-001` | P2 | Planned (Wave 4; design-only tutorial) | `PROTO-001` (done) | [TUTORIAL-001](goals/OMEN-TUTORIAL-001.md) |
| `OMEN-AUDIO-001` | P2 | Planned (Wave 4; design-only SFX set) | None | [AUDIO-001](goals/OMEN-AUDIO-001.md) |
| `OMEN-WEB-001` | P2 | Planned (website sync & checks; deploy trigger) | `RULES-001` (done) | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-CLIENT-UX-001` | P2 | Planned (settings, Action Log, deck I/O) | `CLIENT-UI-001` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-CLIENT-HYGIENE-001` | P2 | Planned (`.tmp`/bloat/nameplate; deploy trigger) | `CLIENT-UI-001`, `ART-001` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-SERVER-OBS-001` | P2 | Planned (structured logs, `/health`, shutdown) | None | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-AI-001` | P2 | Planned (blocked) | `ENGINE-001`, `ENGINE-002` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-AI-002` | P2 | Planned (blocked) | `AI-001`, `ENGINE-001`, `CARDS-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-CARD-TEST-001` | P2 | Proposed (unapproved) | `CARDS-001` (done) | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-NET-001` | P2 | Planned (blocked) | `SEC-001`, `QA-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-INFRA-001` | P3 | Planned (deferred) | `QA-001`, `CLIENT-003`, `PROTO-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-MOBILE-EXPORT-001` | P3 | Planned (Android/iOS presets & packaging) | `CLIENT-HYGIENE-001`, `TOUCH-001` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-SOCIAL-001` | P3 | Planned (private lobbies & spectator mode) | `SERVER-001`, `PROTO-002` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-SEC-001` | P1 | Deferred by user | Explicit resumption + auth design | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-REPLAY-RECOVERY-001` | — | Future / Deferred | Separate from `EVENT-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-DOCS-001` | P1 | Complete (`0ab6025`; 184 links, 14 aliases, 0 deletions) | `DOCS-002` | [DOCS-001](goals/OMEN-DOCS-001.md) |
| `OMEN-QA-003` | P1 | Complete (`bb1477e`; 6 fixes, 1287 Srv, 11 Cli, 120 Int) | `QA-002`, `ENGINE-001`, `CLIENT-004` | [QA-003](goals/OMEN-QA-003.md) |
| `OMEN-QA-002` | P1 | Complete (`64d33ef`; 1284 Srv, 11 Cli, 120 Int, 66 Py) | `QA-001`, `INFRA-PARALLEL-AGENTS` | [QA-002](goals/OMEN-QA-002.md) |
| `OMEN-AUDIT-001` | P1 | Complete (`45ffbf7`; 9 proposals registered) | None | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-RULES-001` | P1 | Complete (`6e2b78b`; 306 rules, 61/61 Py) | None | [RULES-001](goals/OMEN-RULES-001.md) |
| `OMEN-DOCS-002` | P1 | Complete (`c153744`; Impl Guide rewrite) | None | [DOCS-002](goals/OMEN-DOCS-002.md) |
| `OMEN-CARDS-001` | P1 | Complete (1284/1284, int 120/120) | `PROTO-001` | [CARDS-001](goals/OMEN-CARDS-001.md) |
| `OMEN-ENGINE-001` | P1 | Complete (1255/1255, int 120/120) | `QA-001`, `CLIENT-003` | [ENGINE-001](goals/OMEN-ENGINE-001.md) |
| `OMEN-CLIENT-004` | P2 | Complete (74/74, int 120/120) | `CLIENT-003`, `QA-001` | [CLIENT-004](goals/OMEN-CLIENT-004.md) |
| `OMEN-ART-QA-002` | P2 | Complete (`b282854`) | None | [ART-QA-002](goals/OMEN-ART-QA-002.md) |
| `OMEN-INFRA-PARALLEL-AGENTS` | P1 | Complete (Mode B default) | None | [INFRA-PAR](goals/OMEN-INFRA-PARALLEL-AGENTS.md) |
| `OMEN-QA-001`, `PROTO-001`, `CLIENT-001..003`, `CURSORS-001`, `POPUP-001`, `PREVIEW-001`, `KEYWORD-ICONS-001..002` | — | Complete (legacy Wave 0) | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-AGENT-001`, `OMEN-AGENT-002` | — | Cancelled | — | [HISTORY](GOALS_HISTORY.md) |

