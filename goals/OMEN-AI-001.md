# Goal: OMEN-AI-001 — Automated Seeded AI-vs-AI Gameplay Simulations

- **Goal ID:** `OMEN-AI-001`
- **Status:** `In Progress` (Wave 6B/7; P2 — unblocked by `OMEN-ENGINE-002`)
- **Priority:** `P2`
- **Branch:** `work/omen-ai-001`
- **Dependencies:** `OMEN-ENGINE-001` (done), `OMEN-ENGINE-002` (done, `ed1b81f`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-AI-001.md`
- **Conflicts With (Serialize):** Any goal modifying `Server/src/main/java/com/visitor/ai/` or `Server/src/test/java/com/visitor/`. 100% disjoint from `Client/`, `Guides/`, `Lore/`, `Website/`, `Card Art/`.

## Scope & Standing Invariants

Build a deterministic, unattended seeded AI-vs-AI gameplay simulation harness on top of `OMEN-ENGINE-002` (`MatchRng`, `MatchRecorder`, `MatchReplayVerifier`) and `MatchStateInvariants`:
1. **Unattended Seeded AI-vs-AI Runner:** Run reproducible batches of seeded AI-vs-AI matches across all 5 representative faction decks (`Client/decks/*.deck` or canonical mono-faction decks), with configurable seed ranges and turn/command stall limits.
2. **Stall, Illegal Action & Invariant Detection:** Detect stalls, illegal AI commands, exceptions, and `MatchStateInvariants` / perspective-privacy violations; preserve full deterministic replay evidence (`MatchReplayLog`) on any failure for instant reproduction.
3. **Structured Telemetry Report:** Collect and report per-faction win rates, average turn/command duration, stall/error counts, and card-play usage stats (explicitly distinguishing AI performance from card balance).
4. **Consolidated Regressions:** Add fast, deterministic JUnit regressions verifying multi-faction seeded batch execution, stall/invariant checks, failure-replay preservation, and identical-seed reproducibility.

## Acceptance Criteria

- [ ] Establish unattended seeded AI-versus-AI simulation runner under `Server/src/main/java/com/visitor/ai/` (reusing `MatchRng`, `MatchRecorder`, `MatchReplayVerifier`, and `MatchStateInvariants`).
- [ ] Exercise representative decks across all 5 factions (`Blue`, `Green`, `Purple`, `Red`, `Yellow`).
- [ ] Detect stalls, illegal actions, and invariant violations, preserving full deterministic replay evidence on failure.
- [ ] Collect and output win rates, match duration, and card usage telemetry (distinguishing AI behavior from balance).
- [ ] Pass full local verification (`mvn -B -o test`, `Scripts/` Python tests) with zero weakened assertions.
