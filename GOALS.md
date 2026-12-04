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
Run: 47274499377. Revision: c4fa0bb98c7fd03d506d1081cd947076c711c01c2d044f87d9ef2fed01a364b6. Overall: failed.
Headless cache: hit. Measured import/test stages: 41 seconds (excludes checkout, queue and publication).

| Stage | Checks | Seconds | Result |
| --- | --- | --- | --- |
| Import | — | 11 | Passed |
| Core regression | 84/84 | 5 | Parse error |
| Incremental updates | 32/32 | 3 | Parse error |
| Zone movement | 37/37 | 4 | Parse error |
| Card UI | 43/43 | 5 | Parse error |
| Draft builder | 3/3 | 3 | Passed |
| Audio | 32/32 | 6 | Passed |
| Tutorial | 45 steps | 4 | Parse error |

### Next actions

Identify the actual failing script and parser message; current parser-specific locations point to scene-instantiation callers, not a confirmed root cause. Improve bounded sanitized diagnostics or isolate dependencies if needed. Correct actionable defects, review affected tests, preserve coverage, commit and fast-forward push, then retrieve matching reports under the adaptive scheduling policy. Do not stop at diagnosis. Verify final clean baseline before closing this goal.

### Continuation state

Last tested implementation: c4fa0bb98c7fd03d506d1081cd947076c711c01c2d044f87d9ef2fed01a364b6. Parser reason categories were empty; next verification pending for scene path extraction and two additional header alignment assertions. Root cause still unconfirmed. Next estimated delay after an implementation push: 101 seconds (2 minutes rounded); full workflow runtime unavailable. No continuation is created by this document alone.

## Goal maintenance

Keep active goals, acceptance criteria, evidence, remaining actions, expected revision and blockers current. Mark completion only when all criteria have verified evidence. Preserve completed goals as history. Goal records do not grant additional authorization beyond AGENTS.md and the user's approved scope.
