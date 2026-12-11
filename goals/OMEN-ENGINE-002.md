# Goal: OMEN-ENGINE-002 — Deterministic Match Replay & Seeded Simulation Verification

- **Goal ID:** `OMEN-ENGINE-002`
- **Status:** `Planned` (Wave 4B; P1 deterministic replay foundation)
- **Priority:** `P1`
- **Branch:** `work/omen-engine-002`
- **Dependencies:** `OMEN-ENGINE-001` (done), `OMEN-EVENT-001` (preferred first so replay records unified event transitions)
- **Recommended Quota Track:** `Orchestrator` / `Claude Sonnet 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/server/MatchRecorder.java`
  - `Server/src/test/java/com/visitor/game/`
  - `goals/OMEN-ENGINE-002.md`
- **Conflicts With (Serialize):** `OMEN-EVENT-001`, `OMEN-ENGINE-003`, `OMEN-REVEAL-001`. Disjoint from `Client/`, `Website/`, `Card Art/`, `Guides/`.

## Scope & Standing Invariants

Audit `MatchRecorder` and all sources of match nondeterminism (`Random`, `UUID`, `HashSet`/`HashMap` iteration order, timestamps), add explicit RNG seed and ordered player-input recording, and build a deterministic replay verifier proving identical final game states from seed + recorded commands.

## Acceptance Criteria

- [ ] Audit `Server/src/main/java/com/visitor/game/` for nondeterminism and route all match RNG through an explicit seeded source recorded by `MatchRecorder`.
- [ ] Record canonical ordered player inputs and seeds cleanly without altering wire contracts or weakening `MatchStateInvariants`.
- [ ] Add automated replay verification tests replaying real matches from seed + recorded inputs and asserting identical state snapshots.
- [ ] Full impacted Server + Python + backend integration suites pass locally.
