# OMEN implementation goals

## Goal OMEN-CLIENT-001 — Fully passing client regression baseline

Status: active (not complete). Priority: current stabilization task.
Scope: client regression, shared script errors, tutorial, test infrastructure and import cache. No new gameplay design, deployment or unrelated changes.

### Completion criteria and verified progress

- [x] Clean checkout, authoritative resource staging and Godot import succeed.
- [x] All isolated regression processes terminate normally without timeouts.
- [x] Independent suites execute with existing coverage retained; review semantic equivalence of migrated assertions before final acceptance.
- [x] At least the current baseline of 231 executed assertions passes with zero assertion failures.
- [x] Warm import cache hit demonstrated on unchanged inputs.
- [ ] Identify and correct underlying shared parse errors; no script errors in any suite.
- [ ] Tutorial completes all 45 steps without script errors.
- [ ] Final revision-matched report marks all eight stages passed, with no missing suites, no weakened assertions, and no timeouts; confirm migrated card header scaling coverage.

### Latest verified evidence

Report: reports/client-tests/latest.json on runner-reports.
Run: 47275249640. Revision: e7774283089b56e4cf2c13dbf9c3a8b062bcd30cc2f83dde6db8c08b2bcd5f4b. Overall: failed.
Headless cache: miss, saved; previous warm hit verified. Measured import/test stages: 47 seconds (excludes checkout, queue and publication).

| Stage | Checks | Seconds | Result |
| --- | --- | --- | --- |
| Import | — | 11 | Passed |
| Core regression | 84/84 | 5 | Parse error |
| Incremental updates | 32/32 | 3 | Parse error |
| Zone movement | 37/37 | 4 | Parse error |
| Card UI | 45/45 | 5 | Parse error |
| Draft builder | 3/3 | 3 | Passed |
| Audio | 32/32 | 6 | Passed |
| Tutorial | 45 steps | 4 | Parse error |

### Next actions

Identify the actual failing script and parser message; current parser-specific locations point to scene-instantiation callers, not a confirmed root cause. Improve bounded sanitized diagnostics or isolate dependencies if needed. Correct actionable defects, review affected tests, preserve coverage, commit and fast-forward push, then retrieve matching reports under the adaptive scheduling policy. Do not stop at diagnosis. Verify final clean baseline before closing this goal.

### Continuation state

Last tested implementation: e7774283089b56e4cf2c13dbf9c3a8b062bcd30cc2f83dde6db8c08b2bcd5f4b. Parser reason categories were empty; next verification pending for scene path extraction and two additional header alignment assertions. Root cause still unconfirmed. Next estimated delay after an implementation push: 107 seconds (2 minutes rounded); full workflow runtime unavailable. No continuation is created by this document alone.

## Goal maintenance

Keep active goals, acceptance criteria, evidence, remaining actions, expected revision and blockers current. Mark completion only when all criteria have verified evidence. Preserve completed goals as history. Goal records do not grant additional authorization beyond AGENTS.md and the user's approved scope.

Latest iteration: all 233 assertions passed. All five parser failures identify EnergyDisplay.tscn, which references absent res://icon.svg in a hidden avatar texture. Removed that missing texture reference while retaining avatar node, signals and display logic. Awaiting runtime verification.
