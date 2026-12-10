# Goal: OMEN-TUTORIAL-001 — Server-Backed Interactive Tutorial Design

- **Goal ID:** `OMEN-TUTORIAL-001`
- **Status:** `Planned` (design-only; registered by user 2026-12-10; awaiting authorization to start design)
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

- [ ] Audit the existing client-simulated tutorial (`Client/src/Tutorial/`) and server match/protocol lifecycle (`Server/src/main/java/com/visitor/server/`, `Server/src/main/proto/`) via `omen-scout` to inventory reusable UI overlays, arrows, prompts, and server entry points.
- [ ] Design the step-by-step teaching curriculum (turn structure, Essence & persistent Knowledge, Units/Assets/Actions & Fast timing, combat/Shields/keywords, Transform & faction identity, win/loss conditions) grounded in approved `Guides/omen_cards.json` cards.
- [ ] Specify the server-backed tutorial architecture: deterministic scripted/seeded decks and board checkpoints, guided legal-move validation & scripted opponent responses, step/hint/highlight state synchronization, restart/skip/reconnect handling, and backward-compatible protocol additions (if any).
- [ ] Surface and escalate all material design decisions (e.g., guided free-play vs. strict scripted steps, discrete short scenarios vs. one continuous match, desktop + mobile touch prompt UX, persistence/completion tracking) with concrete options and recommendations.
- [ ] Deliver `Guides/docs/INTERACTIVE_TUTORIAL_DESIGN.md` with phased implementation milestones, verification/visual-evidence plan, and explicit separation of design approval from runtime implementation.
