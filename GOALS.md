# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Active and resumed goal details, approved rulings, write scopes, acceptance checklists, and latest local verification evidence live in per-goal files under `goals/<GOAL-ID>.md`. Complete historical logs and pre-sharding snapshots live verbatim in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand deployment or implementation authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Execution Order & Parallel Conflict Matrix

- **Priority order:** Resumed `OMEN-ENGINE-001` (P1), active `OMEN-EVENT-001` (P1), active `OMEN-CARDS-001` (P1), active read-only `OMEN-ART-QA-002` (P2). Do not start Planned, Proposed, Deferred, or Cancelled goals without explicit authorization.
- **Parallel safety rule:** Run `python3 .agents/scripts/goal_ctl.py plan <GOAL-1> <GOAL-2> ...` before launching concurrent goals.
  - **Serialize (shared core `Server/.../game/` write scope):** `OMEN-ENGINE-001` ↔ `OMEN-EVENT-001`.
  - **Safe to run in parallel (disjoint write scopes):**
    - One core server goal (`OMEN-ENGINE-001` **or** `OMEN-EVENT-001`) + independent `OMEN-CARDS-001` card-class batches (`Server/.../sets/base/` + `Server/src/test/.../sets/`) + `OMEN-ART-QA-002` (read-only audit / `Scripts/`) + any authorized Client-only goal (`Client/`).
- **Critical path:** `CLIENT-003` / `QA-001` / `PROTO-001` (complete) → `OMEN-ENGINE-001` (P1) → `OMEN-ENGINE-002` (P1) → `OMEN-AI-001` (P2) → `OMEN-AI-002` (P2). `OMEN-PROTO-002` & `OMEN-REVEAL-001` also depend on `OMEN-ENGINE-001`. `OMEN-ENGINE-003` depends on `OMEN-ENGINE-001`, `OMEN-EVENT-001`, and `OMEN-CARDS-001`.

## Goal Register

| Goal ID | Priority | Status | Dependencies | Tracker / Detail |
| :--- | :--- | :--- | :--- | :--- |
| `OMEN-ENGINE-001` | P1 | Complete (2026-12-10; server 1255/1255, integration 120/120) | `QA-001`, `CLIENT-003` (done) | [goals/OMEN-ENGINE-001.md](goals/OMEN-ENGINE-001.md) |
| `OMEN-EVENT-001` | P1 | **Active** (production routing partial; now unblocked from `ENGINE-001`) | `QA-001`, `PROTO-001` (done) | [goals/OMEN-EVENT-001.md](goals/OMEN-EVENT-001.md) |
| `OMEN-CARDS-001` | P1 | **Active** (independent batches) | `PROTO-001` (done) | [goals/OMEN-CARDS-001.md](goals/OMEN-CARDS-001.md) |
| `OMEN-ART-QA-002` | P2 | Complete (2026-12-10, `b282854`) | None | [goals/OMEN-ART-QA-002.md](goals/OMEN-ART-QA-002.md) |
| `OMEN-INFRA-PARALLEL-AGENTS` | P1 | Complete (2026-12-10; Mode B default) | None | [goals/OMEN-INFRA-PARALLEL-AGENTS.md](goals/OMEN-INFRA-PARALLEL-AGENTS.md) |
| `OMEN-QA-002` | P1 | Planned (selective test isolation; registered 2026-12-10) | `QA-001`, `INFRA-PARALLEL-AGENTS` (done) | [goals/OMEN-QA-002.md](goals/OMEN-QA-002.md) |
| `OMEN-QA-003` | P1 | Planned (interactive client-server test & error fixes; registered 2026-12-10) | `QA-001`, `ENGINE-001`, `CLIENT-004` (done) | [goals/OMEN-QA-003.md](goals/OMEN-QA-003.md) |
| `OMEN-PROTO-002` | P1 | Planned (unblocked; `ENGINE-001` & `PROTO-001` done) | `OMEN-ENGINE-001`, `PROTO-001` (done) | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-PROTO-003` | P2 | Planned (change-based/delta client-server updates; registered 2026-12-10) | `PROTO-001` & `ENGINE-001` (done), `EVENT-001`, `PROTO-002` | [goals/OMEN-PROTO-003.md](goals/OMEN-PROTO-003.md) |
| `OMEN-ENGINE-002` | P1 | Planned (unblocked; `ENGINE-001` done) | `OMEN-ENGINE-001` (done) | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-REVEAL-001` | P1 | Planned (blocked + visibility rules) | `OMEN-ENGINE-001`, `PROTO-001` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-CARD-TEST-001` | P2 | Proposed (unapproved) | `OMEN-CARDS-001` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-AI-001` | P2 | Planned (blocked) | `OMEN-ENGINE-001`, `OMEN-ENGINE-002` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-AI-002` | P2 | Planned (blocked) | `OMEN-AI-001`, `OMEN-ENGINE-001`, `OMEN-CARDS-001` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-ENGINE-003` | P2 | Planned (full rules-engine refactor & streamlined card authoring; blocked) | `ENGINE-001` (done), `EVENT-001`, `CARDS-001` | [goals/OMEN-ENGINE-003.md](goals/OMEN-ENGINE-003.md) |
| `OMEN-ART-001` | P2 | Planned (deploy boundary; client fallback pending runtime check) | `CLIENT-003`, `QA-001` (done) | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-ART-002` | P2 | Planned (inspect card art & regenerate if necessary; registered 2026-12-10) | `OMEN-ART-QA-002` (done) | [goals/OMEN-ART-002.md](goals/OMEN-ART-002.md) |
| `OMEN-CLIENT-004` | P2 | Complete (2026-12-10; sound 74/74, regression pass, integration 120/120) | `CLIENT-003`, `QA-001` (done) | [goals/OMEN-CLIENT-004.md](goals/OMEN-CLIENT-004.md) |
| `OMEN-CLIENT-TOUCH-001` | P2 | **Active** (merged 2026-12-10; 65/65 touch + 120/120 integration; physical device check open) | None | [goals/OMEN-CLIENT-TOUCH-001.md](goals/OMEN-CLIENT-TOUCH-001.md) |
| `OMEN-CLIENT-UI-001` | P2 | Planned (UI audit & coherent overhaul with screenshots; registered 2026-12-10) | `CLIENT-003` (done), `CLIENT-004`, `CLIENT-TOUCH-001` | [goals/OMEN-CLIENT-UI-001.md](goals/OMEN-CLIENT-UI-001.md) |
| `OMEN-TUTORIAL-001` | P2 | Planned (design-only: server-backed interactive tutorial; registered 2026-12-10) | `PROTO-001` (done) | [goals/OMEN-TUTORIAL-001.md](goals/OMEN-TUTORIAL-001.md) |
| `OMEN-AUDIO-001` | P2 | Planned (design-only: new client sound effects set; registered 2026-12-10) | None | [goals/OMEN-AUDIO-001.md](goals/OMEN-AUDIO-001.md) |
| `OMEN-RULES-001` | P2 | Planned (docs-only: comprehensive numbered rulebook; registered 2026-12-10) | None | [goals/OMEN-RULES-001.md](goals/OMEN-RULES-001.md) |
| `OMEN-DOCS-001` | P2 | Planned (docs-only: revise, refactor & reorganize repo docs; registered 2026-12-10) | None | [goals/OMEN-DOCS-001.md](goals/OMEN-DOCS-001.md) |
| `OMEN-DOCS-002` | P2 | Planned (docs-only: full codebase audit & Implementation Guide rewrite; registered 2026-12-10) | None | [goals/OMEN-DOCS-002.md](goals/OMEN-DOCS-002.md) |
| `OMEN-AUDIT-001` | P2 | Planned (read-only: repo analysis & goal proposals; registered 2026-12-10) | None | [goals/OMEN-AUDIT-001.md](goals/OMEN-AUDIT-001.md) |
| `OMEN-NET-001` | P2 | Planned (blocked) | `OMEN-SEC-001`, `QA-001` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-INFRA-001` | P3 | Planned (deferred) | `QA-001`, `CLIENT-003`, `PROTO-001` (done) | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-SEC-001` | P1 | Deferred by user | Explicit resumption + auth design | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
| `OMEN-REPLAY-RECOVERY-001` | — | Future / Deferred by user | Separate from `OMEN-EVENT-001` | [GOALS_HISTORY.md](GOALS_HISTORY.md) |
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
