# Goal: OMEN-AI-002 — Strategy Match AI & Draft AI Improvements

- **Goal ID:** `OMEN-AI-002`
- **Status:** `In Progress` (Wave 7; P2 — unblocked by `OMEN-AI-001` & `OMEN-REVEAL-001`)
- **Priority:** `P2`
- **Branch:** `work/omen-ai-002`
- **Dependencies:** `OMEN-AI-001` (done, `df026d7`), `OMEN-REVEAL-001` (done, `fbeb327`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/ai/`
  - `Server/src/test/java/com/visitor/`
  - `Guides/docs/AI_STRATEGY_BENCHMARK.md`
  - `goals/OMEN-AI-002.md`
- **Conflicts With (Serialize):** Any goal modifying `Server/src/main/java/com/visitor/ai/` or `Server/src/test/java/com/visitor/`. 100% disjoint from `Client/`, `Server/src/main/proto/`, `Website/`, `Card Art/`.

## Scope & Standing Invariants

Improve `AiStrategy` (match play) and `DraftAi` (draft picks & draft deck construction) using proven CCG tactical principles adapted strictly to OMEN mechanics (persistent Knowledge, Essence refresh, `Shield` absorption, `Debt`, `Fast` timing, `Killer`, `Trample`, `Deadly`, `Evasive`, `Retaliate`, `Command`, `Transform`), while strictly preserving:
- 100% server-authoritative legality (`MatchExecutor` parity)
- 100% hidden-information boundaries (using ONLY viewer-visible state / `OMEN-REVEAL-001` authorized reveals — never peeking at unrevealed opponent hand or library)
- 100% deterministic seeded reproducibility (`MatchRng` / `AiMatchSimulator`)

## Acceptance Criteria

- [ ] Audit current `AiStrategy` and `DraftAi` decision weaknesses and record transferable CCG strategy principles, OMEN-specific adaptations, and reproducible baseline vs. improved paired seeded benchmarks in `Guides/docs/AI_STRATEGY_BENCHMARK.md`.
- [ ] Improve match AI decisions (`AiStrategy`): resource & Study planning (curve/Knowledge bottlenecks), sequencing & `Fast` timing, threat assessment & targeting (lethal/shield/deadly/transform awareness), combat math (profitable attacks, blocks, `Evasive`/`Trample`/`FirstStrike`/`Retaliate`), and card advantage/tempo.
- [ ] Improve draft AI decisions (`DraftAi`): card evaluation, Knowledge/faction commitment, mana curve, removal/synergy valuation, and 30–40 card draft deck construction.
- [ ] Add legality, hidden-information boundary, deterministic decision, and paired-seed benchmark regression tests under `Server/src/test/java/com/visitor/`, verifying measurable win-rate improvement vs. baseline with zero illegal actions and fast decision latency.
- [ ] Pass full local verification (`mvn -B -o test`, `Scripts/` Python tests) with zero weakened assertions.
