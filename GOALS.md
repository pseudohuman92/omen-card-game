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


## Goal OMEN-CLIENT-002 — Behavior-preserving client cleanup

Status: completed (scoped behavior-preserving cleanup; headless verified). Scope: client maintainability, duplicated layout and display logic, no gameplay, visual or protocol changes.

- [x] Review handwritten client subsystems and identify safe cleanup candidates.
- [x] Consolidate duplicated card dimension measurement and player identity lookup; remove redundant label searches.
- [x] Preserve at least 233 assertions and 45 tutorial steps; all eight headless stages pass without script errors or timeouts.
- [x] Record remaining risks and review findings; avoid speculative deletion of scene-linked code.

First batch: shared card measurement helper, local label lookup reuse and avatar identity helper. Existing fallback dimensions, scaling, and selection semantics preserved. Verified run 47275960253 at 2254546f8e2b4a1daad4d563bc2a5372e23fe5d5390b1bc8bc940cd11def95fa: all eight stages passed, 233 assertions and 45 tutorial steps, 46 seconds. Second batch: shared target serialization and loop-invariant hand pivot calculation; subsequently verified. Baseline run 47275523252 at 393acc3; adaptive delay 107 seconds (2 minutes rounded).

Second batch verified: run 47276260418 at c64046f36a9b2d4568697342c5a1ff756b1864acd30b1511e84fa5d97c299da6, all eight stages passed, 233 assertions, 45 tutorial steps, 48 seconds. Third batch: consolidate identical endpoint match branches and faction mapping, reuse card image lookup. Subsequently verified. Further review of deck/draft/tutorial and board responsibilities remains.

Third batch verified: run 47276563941 at 7042d1f1f31cf9fdb2c3c81aa9dbb14f83a9afd60289694bcaac14b889547702, 233 assertions, 45 tutorial steps, all eight stages passed, 46 seconds. Reviewed deck coordinator, draft builder, tutorial lesson structure and board synchronization. Fourth batch reuses parsed draft quantities, display names and knowledge pool snapshot. No tutorial rule or lesson changes; large controller decomposition deferred because scene and live integration coverage is limited. Final verification passed.

Final evidence: run 47276906614 at 7e9e226d0b0662fa993cda13809962c85806adc58608606b4aeafdad8afcee83, all eight stages passed, 233/233 assertions, 45 tutorial steps, zero script errors and timeouts, 46 seconds summed stages. Cache miss saved. Review covered selected handwritten board, rendering, session, socket, deck, draft and tutorial controllers, not an exhaustive dead-code audit. Deferred: board/tutorial decomposition, socket lifecycle abstraction, draft row reuse and knowledge selection polling changes; require stronger scene, graphical and live integration coverage. No generated protocol or asset changes. No further continuation required for scoped goal.

## Goal OMEN-CLIENT-003 — Integration coverage and deferred architecture cleanup

Status: active. Preserve gameplay, visuals and protocol. No production connections or deployment.

- [x] Establish expanded headless and real-renderer regression baseline before refactoring.
- [ ] Add isolated backend integration and socket lifecycle coverage (profile, match, draft, disconnect and teardown).
- [ ] Add graphical layout and interaction checks for board, cards, tutorial and draft; capture and publish bounded screenshots and short GIFs at appropriate checkpoints for review.
- [ ] Separate board animation, rendering and synchronization responsibilities.
- [ ] Separate tutorial lesson data, simulation and presentation.
- [ ] Consolidate socket lifecycle while preserving endpoint-specific semantics.
- [ ] Reuse draft rows and reduce knowledge selection polling.
- [ ] Verify all original 233 assertions, added assertions, 45 tutorial steps and both renderer reports against final revision.

First batch: automatically run existing graphical suite separately on relevant pushes, retain headless reports and manual trigger, add three draft quantity boundary assertions. Expected minimum 236 assertions. Baseline verification pending; no architectural refactor yet. Graphical execution is not pixel-equivalence testing. Capture and publication implementation and actual evidence review remain pending. Backend integration still to implement. Last measured headless stages 46s; graphical runtime unknown, use five-minute fallback until measured.

Run 47277473933 at b81b8e4 passed both modes, 236 assertions and 45 tutorial steps; headless 47s, graphical 59s. Initial viewport capture implementation pending verification: menu, draft, tutorial checkpoints and short tutorial frame sequence encoded by ffmpeg, bounded hosted publication with manifest. Actual motion quality and connector image access unverified. Backend coverage and refactors remain pending.

Run 47278227698 at e5266f316c59e0e4e5834b4e8ca9386d70bd9f68f918b50e2f1174996b3e94d0 verified both renderers, 236 assertions, 45 steps, six PNGs and one GIF published. Actual menu, draft and tutorial images and GIF retrieved. New profile/draft loopback lifecycle tests pending; not a Java backend integration test. Serialized measured stages 48+63 seconds; next delay 171 seconds rounded to 3 minutes.

Run 47279476643 at cd5d656e4c46ddfb0f8f6c89516ce75ece1961d46458fcd903e0329a6f9e0835 verified 250 assertions in both modes, 45 tutorial steps and seven published captures. Added board hand, hover and active drag checkpoints plus visible hand-card assertion; expected 251 checks. Java backend integration still pending; no refactors yet.

Run 47280420789 at 5c51361c815eeac17cbf61ff6ec04962820dab05e9ca4da2df35a932cf58ab18 passed 251 assertions in both modes and 45 tutorial steps; ten evidence files published. Visual inspection found board/hover/drag captures obscured by loading panel because TestBoard skips production composition and socket initialization. New graphical-only fixture applies composition and hides loading/result overlays without network; adds overlay assertion. Pending verification; not a production defect. Java backend integration remains pending.
