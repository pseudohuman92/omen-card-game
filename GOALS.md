# OMEN implementation goals

## Goal OMEN-CLIENT-001 — Fully passing client regression baseline

Status: completed (headless regression baseline verified).
Scope: client regression, shared script errors, tutorial, test infrastructure and import cache. No new gameplay design, deployment or unrelated changes.

### Completion criteria and verified progress

- [x] Clean checkout, authoritative resource staging and Godot import succeed.
- [x] All isolated regression processes terminate normally without timeouts.
- [x] Independent suites execute with existing coverage retained; review semantic equivalence of migrated assertions before final acceptance.
- [x] At least the current baseline of 233 executed assertions passes with zero assertion failures.
- [x] Warm import cache hit demonstrated on unchanged inputs.
- [x] Identify and correct underlying shared parse errors; no script errors in any suite.
- [x] Tutorial completes all 45 steps without script errors.
- [x] Final revision-matched report marks all eight stages passed, with no missing suites, no weakened assertions, and no timeouts; confirm migrated card header scaling coverage.

### Latest verified evidence

Run 47275523252, revision 393acc3fa58015324c805c6ad738df41f078636a6da3b71cb2b3ee3b39213d9b. Overall: passed, all eight stages. 233/233 assertions, 45 tutorial steps, zero script errors and timeouts. Import 17s, core 5s, incremental 3s, zone 4s, card UI 5s, draft 3s, audio 6s, tutorial 4s. Total measured stages 47s. Cache miss after scene change, saved successfully; warm reuse previously verified at run 47273762234. Both additional header alignment assertions passed. Missing hidden avatar icon.svg dependency removed; all five parse failures resolved. Graphical rendering and live backend integration are outside this headless baseline.

### Continuation state

Completed; no further continuation required for this goal.

## Goal maintenance

Keep active goals, acceptance criteria, evidence, remaining actions, expected revision and blockers current. Mark completion only when all criteria have verified evidence. Preserve completed goals as history. Goal records do not grant additional authorization beyond AGENTS.md and the user's approved scope.

