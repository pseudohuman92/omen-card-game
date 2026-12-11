# Goal: OMEN-TUTORIAL-001 — Server-Backed Interactive Tutorial Design

- **Goal ID:** `OMEN-TUTORIAL-001`
- **Status:** `Design Complete — Approved (DD-1..DD-6)` (design-only specification delivered in `Guides/docs/INTERACTIVE_TUTORIAL_DESIGN.md`; user approved all 6 recommended rulings DD-1..DD-6 on 2026-12-10; runtime implementation remains separate until scheduled)
- **Priority:** `P2`
- **Branch:** `work/omen-tutorial-001`
- **Dependencies:** `OMEN-PROTO-001` (complete)
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Medium)` / `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for existing tutorial & protocol audit)
- **Declared Write Prefixes:**
  - `Guides/docs/INTERACTIVE_TUTORIAL_DESIGN.md`
  - `goals/OMEN-TUTORIAL-001.md`
- **Parallelism:** Design-only documentation scope; 100% disjoint from Server/Client/Scripts implementation goals and safe to run in parallel with any active goal once authorized.

## Scope & Boundaries

Design an authoritative **server-backed interactive tutorial** to teach OMEN gameplay, replacing or upgrading the current client-simulated tutorial (`Client/src/Tutorial/TutorialGameSocket.gd`) so players learn against real server rules legality and match state.

- **Design-only authorization boundary:** Produces an approved specification and phased implementation plan in `Guides/docs/INTERACTIVE_TUTORIAL_DESIGN.md`. Does **not** authorize runtime server, protocol, or client code changes (implementation will be registered/authorized separately after design approval).
- **Rules alignment:** Must use approved cards and rules from `Guides/omen_cards.json` and `Guides/OMEN_Rules_Reference.md` (Action + Fast supertype; persistent Knowledge; no retired Research/Graft; no invented mechanics).

## Acceptance Criteria

- [x] Audit the existing client-simulated tutorial (`Client/src/Tutorial/`) and server match/protocol lifecycle (`Server/src/main/java/com/visitor/server/`, `Server/src/main/proto/`) to inventory reusable UI overlays, arrows, prompts, and server entry points.
- [x] Design the step-by-step teaching curriculum (turn structure, Essence & persistent Knowledge, Units/Assets/Actions & Fast timing, combat/Shields/keywords, Transform & faction identity, win/loss conditions) grounded in approved `Guides/omen_cards.json` cards.
- [x] Specify the server-backed tutorial architecture: deterministic scripted/seeded decks and board checkpoints, guided legal-move validation & scripted opponent responses, step/hint/highlight state synchronization, restart/skip/reconnect handling, and backward-compatible protocol additions (if any).
- [x] Surface and escalate all material design decisions (e.g., guided free-play vs. strict scripted steps, discrete short scenarios vs. one continuous match, desktop + mobile touch prompt UX, persistence/completion tracking) with concrete options and recommendations.
- [x] Deliver `Guides/docs/INTERACTIVE_TUTORIAL_DESIGN.md` with phased implementation milestones, verification/visual-evidence plan, and explicit separation of design approval from runtime implementation.

## Approved Design Decisions (User Approved 2026-12-10)

Full options, trade-offs, and recommendations are documented in `Guides/docs/INTERACTIVE_TUTORIAL_DESIGN.md` Section 4 (all 6 recommended options approved by user 2026-12-10):
- **DD-1 (Step Enforcement):** **Approved — Hybrid** (strict scripted `TutorialStepGuard` in Ch. 1–6; guided free-play skirmish in Ch. 7).
- **DD-2 (Match Continuity):** **Approved — Discrete Short Scenario Checkpoints** with Chapter Selector inside one tutorial WebSocket session.
- **DD-3 (Desktop + Mobile Touch UX):** **Approved — Adaptive Responsive Layout** (380px docked left panel on desktop; collapsible top banner on narrow/touch viewports; unified tap/drag copy via `TouchInput`).
- **DD-4 (Progress Persistence):** **Approved — Local Client Config (`user://tutorial_progress.cfg`)** for Phase 1, decoupled for future server-side profile storage.
- **DD-5 (Protocol Surface):** **Approved — Dedicated Additive Protobuf Messages** (`GameType.TUTORIAL = 8`, `JoinQueue.tutorialScenarioId = 5`, `TutorialControl = 17`, `TutorialStateUpdate = 11`).
- **DD-6 (Offline Fallback):** **Approved — Server-Only** (retire broken `TutorialGameSocket` simulation so players never learn stale/contradictory rules).

## Local Verification (2026-12-10)

- Card ID/name verification against `Guides/omen_cards.json`: **31 / 31 unique `base.*` card IDs verified, 0 missing**.
- `python3 -B -W error -m unittest discover -s Scripts -v`: **59 / 59 tests passed** (`OK`, 1.85s).
- `python3 .agents/scripts/goal_ctl.py verify OMEN-TUTORIAL-001 --cwd /tmp/omen-wt/omen-tutorial-001`: verified after final edits.

