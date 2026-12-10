# Goal: OMEN-AUDIT-001 — Repository Analysis & Goal Proposal

- **Goal ID:** `OMEN-AUDIT-001`
- **Status:** `Planned` (read-only analysis & roadmap proposal; registered by user 2026-12-10; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-audit-001`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for wide read-only scans)
- **Declared Write Prefixes:**
  - `goals/OMEN-AUDIT-001.md`
  - `GOALS.md` (only upon explicit user approval of proposed goals)
- **Parallelism:** Read-only across the repository; fully disjoint from active Server/Client/Art implementation goals and safe to run in parallel with any wave.

## Scope & Standing Invariants

Conduct a thorough, evidence-backed read-only audit of the entire OMEN repository (`Server/`, `Client/`, `Server/src/main/proto/`, `Scripts/`, `Guides/`, `Website/`, `Card Art/`, `.agents/`, `.github/`) to uncover technical debt, missing gameplay/UX/tooling capabilities, reliability/security/performance gaps, and high-leverage improvements not already covered by `GOALS.md`, then synthesize a prioritized set of concrete proposed goals for user review.

- **Non-negotiable invariants:**
  - Read-only analysis — do not modify production code, assets, or deployment configs during this goal.
  - Cross-check all existing goals in `GOALS.md` and `goals/*.md` so proposed goals are genuinely net-new (or explicitly flag consolidations/splits of existing goals).
  - Never register proposed goals as active/authorized without explicit user approval; present rationale, priority, dependencies, write prefixes, and effort/impact trade-offs clearly.

## Acceptance Criteria

- [ ] Audit all major subsystems (`Server/`, `Client/`, `proto/`, `Scripts/`, `Guides/`, `Website/`, `Card Art/`, `.agents/`) using targeted scouts and deterministic checks, citing exact file paths and concrete evidence for every finding.
- [ ] Cross-reference findings against `GOALS.md` and `goals/*.md` to filter out already-tracked work and identify true gaps, risk areas, and high-ROI opportunities.
- [ ] Produce a structured, prioritized list of suggested goals (each with proposed Goal ID, Priority, Problem/Evidence, Scope, Dependencies, Write Prefixes, Acceptance Criteria, and Parallelism fit) in `goals/OMEN-AUDIT-001.md` (and a concise summary for the user).
- [ ] Present the proposed goals to the user for approval before adding any approved items to `GOALS.md`.
