# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Active and resumed goal details, approved rulings, write scopes, acceptance checklists, and latest local verification evidence live in per-goal files under `goals/<GOAL-ID>.md`. Complete historical logs and pre-sharding snapshots live verbatim in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand deployment or implementation authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Execution Order & Parallel Conflict Matrix

- **Wave 2 (Next — Documentation & Test Updates, P1):** Prioritize test isolation/fixes and repo documentation before resuming core engine refactors. Do not start Planned, Proposed, Deferred, or Cancelled goals without explicit authorization.
  - **Parallel Track A (Tests):** `OMEN-QA-002` (selective test suites & offline client baseline) → `OMEN-QA-003` (interactive client-server playtest & fixes).
  - **Parallel Track B (Docs — disjoint from Track A):** `OMEN-DOCS-002` (codebase audit & Implementation Guide rewrite) → `OMEN-DOCS-001` (repo docs reorganization; serialize with `DOCS-002`), in parallel with `OMEN-RULES-001` (numbered rulebook) and `OMEN-AUDIT-001` (read-only repo analysis & goal proposals).
- **Wave 3+ (Core Engine, Protocol & Downstream):** `OMEN-EVENT-001` (P1) → `OMEN-ENGINE-002` / `OMEN-PROTO-002` / `OMEN-REVEAL-001` → `OMEN-ENGINE-003` / `OMEN-PROTO-003` → `OMEN-AI-001` → `OMEN-AI-002`; parallel UI/Art/Design tracks: `OMEN-CLIENT-UI-001`, `OMEN-ART-002`, `OMEN-TUTORIAL-001`, `OMEN-AUDIO-001`.
- **Parallel safety rule:** Run `python3 .agents/scripts/goal_ctl.py plan <GOAL-1> <GOAL-2> ...` before launching concurrent goals. Serialize overlapping prefixes (`DOCS-002` ↔ `DOCS-001`; `QA-002` ↔ `QA-003` ↔ `EVENT-001`).

## Goal Register

| Goal ID | Priority | Status | Dependencies | Tracker / Detail |
| :--- | :--- | :--- | :--- | :--- |
| `OMEN-QA-002` | P1 | Complete (2026-12-10, `64d33ef`; 1284 Srv, 11/11 Cli, 120/120 Int, 66/66 Py) | `QA-001`, `INFRA-PARALLEL-AGENTS` (done) | [goals/OMEN-QA-002.md](goals/OMEN-QA-002.md) |
| `OMEN-DOCS-002` | P1 | Complete (2026-12-10, `c153744`; 61/61 Py) | None | [goals/OMEN-DOCS-002.md](goals/OMEN-DOCS-002.md) |
| `OMEN-RULES-001` | P1 | Complete (2026-12-10, `6e2b78b`; 306 rules, 61/61 Py) | None | [goals/OMEN-RULES-001.md](goals/OMEN-RULES-001.md) |
| `OMEN-DOCS-001` | P1 | Planned (**Wave 2**: repo docs reorg; after `DOCS-002`) | `OMEN-DOCS-002` | [goals/OMEN-DOCS-001.md](goals/OMEN-DOCS-001.md) |
| `OMEN-AUDIT-001` | P1 | **Active** (report landed `45ffbf7`; awaiting proposal approval) | None | [goals/OMEN-AUDIT-001.md](goals/OMEN-AUDIT-001.md) |
| `OMEN-QA-003` | P1 | Complete (2026-12-10, `bb1477e`; 6 fixes, 1287 Srv, 11/11 Cli, 120/120 Int, 66/66 Py) | `QA-002`, `ENGINE-001`, `CLIENT-004` | [goals/OMEN-QA-003.md](goals/OMEN-QA-003.md) |
| `OMEN-EVENT-001` | P1 | **Active** (Wave 3; unblocked from `ENGINE-001`) | `QA-001`, `PROTO-001` (done) | [goals/OMEN-EVENT-001.md](goals/OMEN-EVENT-001.md) |
| `OMEN-PROTO-002` | P1 | Planned (Wave 3; unblocked) | `ENGINE-001`, `PROTO-001` (done) | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-ENGINE-002` | P1 | Planned (Wave 3; unblocked) | `ENGINE-001` (done) | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-REVEAL-001` | P1 | Planned (Wave 3; visibility rules) | `ENGINE-001`, `PROTO-001` (done) | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-ENGINE-003` | P2 | Planned (Wave 3; rules-engine refactor) | `ENGINE-001`, `CARDS-001` (done), `EVENT-001` | [goals/OMEN-ENGINE-003.md](goals/OMEN-ENGINE-003.md) |
| `OMEN-PROTO-003` | P2 | Planned (Wave 3; delta client-server sync) | `EVENT-001`, `PROTO-002` | [goals/OMEN-PROTO-003.md](goals/OMEN-PROTO-003.md) |
| `OMEN-CLIENT-TOUCH-001` | P2 | **Active** (merged; physical device check open) | None | [goals/OMEN-CLIENT-TOUCH-001.md](goals/OMEN-CLIENT-TOUCH-001.md) |
| `OMEN-CLIENT-UI-001` | P2 | Planned (Wave 4; UI audit & overhaul) | `CLIENT-003`, `CLIENT-004`, `TOUCH-001` | [goals/OMEN-CLIENT-UI-001.md](goals/OMEN-CLIENT-UI-001.md) |
| `OMEN-ART-002` | P2 | Planned (Wave 4; inspect & regenerate card art) | `OMEN-ART-QA-002` (done) | [goals/OMEN-ART-002.md](goals/OMEN-ART-002.md) |
| `OMEN-ART-001` | P2 | Planned (deploy boundary; client fallback) | `CLIENT-003`, `QA-001` (done) | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-TUTORIAL-001` | P2 | Planned (Wave 4; design-only server tutorial) | `PROTO-001` (done) | [goals/OMEN-TUTORIAL-001.md](goals/OMEN-TUTORIAL-001.md) |
| `OMEN-AUDIO-001` | P2 | Planned (Wave 4; design-only SFX set) | None | [goals/OMEN-AUDIO-001.md](goals/OMEN-AUDIO-001.md) |
| `OMEN-AI-001` | P2 | Planned (blocked) | `ENGINE-001`, `ENGINE-002` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-AI-002` | P2 | Planned (blocked) | `AI-001`, `ENGINE-001`, `CARDS-001` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-CARD-TEST-001` | P2 | Proposed (unapproved) | `OMEN-CARDS-001` (done) | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-NET-001` | P2 | Planned (blocked) | `OMEN-SEC-001`, `QA-001` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-INFRA-001` | P3 | Planned (deferred) | `QA-001`, `CLIENT-003`, `PROTO-001` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-SEC-001` | P1 | Deferred by user | Explicit resumption + auth design | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-REPLAY-RECOVERY-001` | — | Future / Deferred by user | Separate from `OMEN-EVENT-001` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-CARDS-001` | P1 | Complete (2026-12-10; 1284/1284, int 120/120) | `PROTO-001` | [goals/OMEN-CARDS-001.md](goals/OMEN-CARDS-001.md) |
| `OMEN-ENGINE-001` | P1 | Complete (2026-12-10; 1255/1255, int 120/120) | `QA-001`, `CLIENT-003` | [goals/OMEN-ENGINE-001.md](goals/OMEN-ENGINE-001.md) |
| `OMEN-CLIENT-004` | P2 | Complete (2026-12-10; 74/74, int 120/120) | `CLIENT-003`, `QA-001` | [goals/OMEN-CLIENT-004.md](goals/OMEN-CLIENT-004.md) |
| `OMEN-ART-QA-002` | P2 | Complete (2026-12-10, `b282854`) | None | [goals/OMEN-ART-QA-002.md](goals/OMEN-ART-QA-002.md) |
| `OMEN-INFRA-PARALLEL-AGENTS` | P1 | Complete (2026-12-10; Mode B default) | None | [goals/OMEN-INFRA-PARALLEL-AGENTS.md](goals/OMEN-INFRA-PARALLEL-AGENTS.md) |
| `OMEN-QA-001` | P0 | Complete | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-PROTO-001` | P1 | Complete | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-CLIENT-001` | — | Complete | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-CLIENT-002` | — | Complete | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-CLIENT-003` | — | Complete | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-CLIENT-CURSORS-001` | — | Complete | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-CLIENT-POPUP-001` | — | Complete (2026-12-10) | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-CLIENT-PREVIEW-001` | — | Complete (2026-12-10) | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-KEYWORD-ICONS-001` | — | Complete (2026-12-10) | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-KEYWORD-ICONS-002` | — | Complete (2026-12-10, `3c71ef3`) | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-AGENT-001` | — | Cancelled | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-AGENT-002` | — | Cancelled | — | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
