# Goal: OMEN-QA-003 — Interactive Client-Server Playtest & Error Remediation

- **Goal ID:** `OMEN-QA-003`
- **Status:** `Planned` (registered by user 2026-12-10; P1)
- **Priority:** `P1`
- **Branch:** `work/omen-qa-003`
- **Dependencies:** `OMEN-QA-001` (done), `OMEN-ENGINE-001` (done), `OMEN-CLIENT-004` (done)
- **Recommended Quota Track:** `Orchestrator (Neon Medium -> Hydrogen Medium)` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/`
  - `Client/tests/`
  - `goals/OMEN-QA-003.md`
- **Conflicts With (Serialize):** Any active goal editing `Server/` or `Client/` (`OMEN-CARDS-001`, `OMEN-EVENT-001`, `OMEN-QA-002`, `OMEN-CLIENT-UI-001`); run cleanly after active Server/Client branches land so fixes target current `main`.

## Scope & Standing Invariants

Exercise the real Godot client interactively against an isolated local OMEN rules engine (`mvn jetty:run` on ephemeral `--port 0`, rendered under `xvfb-run -a` with real viewport captures) across end-to-end player flows (login, collection, deck builder, draft, matchmaking/AI match, playing Units/Assets/Actions/Fast, targeting, combat, Transform, popups, card previews, reconnect, match completion), capture and diagnose every client GDScript/UI/runtime error and server exception/legality defect observed, fix confirmed defects in production code, and lock each fix with real-engine regressions.

- **Non-negotiable invariants:** Never use production services (`wss://omen.atalaymertileri.com`), never weaken existing assertions, preserve `Client/AGENTS.md` approved resting hand height and desktop/touch controls, inspect captured viewport frames locally before sign-off, and halt for explicit approval if any fix touches deployment-triggering paths (`Website/**`, `Guides/omen_cards.json`, `Client/assets/**`).

## Acceptance Criteria

- [ ] Launch an isolated local rules engine (`--port 0`) and drive the real Godot 4.7.2 client (`xvfb-run -a`) interactively through full player flows: Startup/Login, Main Menu, Collection/Deck Builder, Draft, live Match vs. AI (opening hand/redraw, resource/Knowledge play, Units/Assets/Actions/Fast, targeting/combat/Shields/lethal, card previews, popups, options, reconnect, and match teardown).
- [ ] Capture and inspect server logs, Godot runtime/script error logs, and real `xvfb-run -a` viewport screenshots at key gameplay checkpoints to inventory every client error, UI/interaction glitch, protocol mismatch, and server exception/state defect.
- [ ] Fix all confirmed client and server defects in coherent production batches (escalating any material unresolved gameplay/UX design decisions before implementing dependent behavior).
- [ ] Author consolidated server and client/integration regressions covering every discovered defect without weakening existing assertions.
- [ ] Pass full local verification (`mvn -B -o test`, headless & `xvfb-run -a` client suites, `Scripts/run_backend_integration.py --port 0` `120/120`, and `python3 -B -W error -m unittest discover -s Scripts -v`) with zero unexpected server exceptions or Godot script errors.
