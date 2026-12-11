# Goal: OMEN-AI-002 — Strategy Match AI & Draft AI Improvements

- **Goal ID:** `OMEN-AI-002`
- **Status:** `Ready for Merge` (Wave 7; P2 — all criteria verified locally on `work/omen-ai-002`)
- **Priority:** `P2`
- **Branch:** `work/omen-ai-002`
- **Dependencies:** `OMEN-AI-001` (done, `df026d7`), `OMEN-REVEAL-001` (done, `fbeb327`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/java/com/visitor/ai/`
  - `Server/src/main/java/com/visitor/game/` (`AiStrategy.java`, `DraftAi.java`, `Draft.java`)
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

- [x] Audit current `AiStrategy` and `DraftAi` decision weaknesses and record transferable CCG strategy principles, OMEN-specific adaptations, and reproducible baseline vs. improved paired seeded benchmarks in `Guides/docs/AI_STRATEGY_BENCHMARK.md`.
- [x] Improve match AI decisions (`AiStrategy`): resource & Study planning (curve/Knowledge bottlenecks), sequencing & `Fast` timing, threat assessment & targeting (lethal/shield/deadly/transform awareness), combat math (profitable attacks, blocks, `Evasive`/`Trample`/`FirstStrike`/`Retaliate`), and card advantage/tempo.
- [x] Improve draft AI decisions (`DraftAi`): card evaluation, Knowledge/faction commitment, mana curve, removal/synergy valuation, and 30–40 card draft deck construction (`DraftAi.buildDeck` / `buildDecklist`, wired into `Draft.getAiDecklist()`).
- [x] Add legality, hidden-information boundary, deterministic decision, and paired-seed benchmark regression tests under `Server/src/test/java/com/visitor/AiStrategyAndDraftTest.java`, verifying measurable win-rate improvement vs. baseline with zero illegal actions and fast decision latency.
- [x] Pass full local verification (`mvn -B -o test`, `Scripts/` Python tests) with zero weakened assertions.

## Benchmark & Local Verification Evidence (2026-12-11)

- **Paired-Seed Match Benchmark (`AiStrategyBenchmark --seed 20261211 --seeds-per-pair 2`, 60 matches across all 5 faction decks with swapped P1/P2 seats on identical seeds):**
  - `IMPROVED` **36 – 24** `BASELINE` (0 draws) -> **60.0% win rate (+20.0% net margin)**
  - Seats: `IMPROVED` as P1 = **17–13 (56.7%)**, `IMPROVED` as P2 = **19–11 (63.3%)**
  - Factions: Blue 7–5, Green 9–3, Purple 7–5, Red 7–5, Yellow 6–6
  - Safety: `illegal=0`, `invariantViolations=0`, `stalls=0`, `exceptions=0`
  - Performance: `avgTurns=17.20`, `avgCommands=262.5`, `avgMatchMs=2800.7`, `avgDecisionMs=10.67`
- **Draft AI Quality Benchmark (6 seeded 20-round drafts):**
  - Deck Size: **30.0** (`IMPROVED`) vs **40.0** (`BASELINE`)
  - On-Color Rate (2-color core): **74.4%** (`IMPROVED`) vs **56.7%** (`BASELINE`, **+17.7%**)
  - Early Curve (`cost <= 3`): **75.0%** (`IMPROVED`) vs **72.5%** (`BASELINE`, **+2.5%**)
- **Local Verification Commands:**
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-ai-002` -> **PASS (`tests=1386, failures=0, errors=0, skipped=0, elapsed=60.7s`)**
  - `python3 -B -W error -m unittest discover -s Scripts -v` -> **PASS (`77 tests in 4.986s, OK`)**
