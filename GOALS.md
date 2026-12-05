# OMEN implementation goals

## Goal maintenance

Keep active goals, acceptance criteria, evidence, remaining actions, expected revision and blockers current. Update GOALS.md immediately whenever a milestone is achieved, recording revision-matched evidence and the next actionable milestone before proceeding; do not defer updates until the entire goal is complete. Mark completion only when all criteria have verified evidence. Preserve completed goals as history. Goal records do not grant additional authorization beyond AGENTS.md and the user's approved scope.

## Dependency-ordered execution roadmap

Keep ENGINE-001 active until closure. This is recommended sequencing, not new implementation authorization or a change to existing priorities. Hard prerequisites must be verified; preferred sequencing avoids rework without blocking independent scoped work. Deferred and cancelled goals remain inactive.

| Stage | Goals | Prerequisites / sequencing |
| --- | --- | --- |
| 0 | CLIENT-001, CLIENT-002, CLIENT-003, CLIENT-CURSORS-001, QA-001 | Completed foundations |
| 1 | ENGINE-001 | Active; finish invariants and final acceptance |
| 2 | PROTO-001 | Shared schema before new visibility protocol |
| 3 | ENGINE-002, REVEAL-001, PROTO-002 | Engine invariants; REVEAL and PROTO-002 also require PROTO-001 |
| 4 | CARDS-001, AI-001 | Card correctness; simulations require deterministic replay |
| 5 | AI-002, ENGINE-003 | Benchmark before tuning; adequate card coverage before refactoring |
| Independent | ART-001 | Deployment approval boundary |
| Later | INFRA-001 | Verification foundations; prefer protocol consolidation first |
| Deferred | SEC-001 | Explicit resumption and authentication design |
| Blocked | NET-001 | SEC-001 and QA-001 |
| Cancelled | AGENT-001, AGENT-002 | Do not resume |

## Goal OMEN-ENGINE-001 — Rules-engine invariants

Status: active. Priority: P1.
Dependency order: QA-001 and CLIENT-003 (complete).
Scope/dependencies: Preserve approved rules. User-directed temporary CI policy: server regression remains automatic; client and standalone integration workflows are manual-only during ENGINE-001. Restore their original automatic push triggers at final implementation revision and require full manual dual-renderer client and standalone integration verification before closure.
Evidence: first confirmed defect: ordinary attacker declarations accepted enemy damageable battlefield cards contrary to rules reference section 5. Restrict to opposing player; Killer remains separate activation. Added atomic mixed-declaration rejection, Killer keyword non-bypass and valid multi-attacker acceptance test. Verified at e2dfe4dd: server 47436355215 passed 147/147, graphical 47436355104 passed 295 non-tutorial and 128 live checks, integration 47436355031 passed 118/118. Tutorial deferred. Initial invariant register: unique live card identity and zone membership; controller/owner consistency; nonnegative payable resources; valid initiative and pending decisions; rejected commands preserve state; terminal matches reject further mutation. These are audit targets, not yet verified globally. Expected revision: implementation commit. Blockers: none established; dependencies above apply.

- [ ] Define explicit match-state invariants.
- [ ] Verify unique card identities, zone consistency and ownership.
- [ ] Verify resource and initiative legality, pending decisions and information hiding.
- [ ] Verify Transform identity and match termination.
- [ ] Introduce property-based or model-based testing.
- [ ] Test consistency after rejected commands and unexpected exceptions.
- [ ] Final full server, headless and graphical client, and standalone integration acceptance on the final implementation revision; restore automatic client and integration push triggers before closure.

ENGINE-001 terminal batch: original run 47451803774 at adb7514b failed verify with no publication (612s; precise cause unestablished). Full subsequent report 47452623425 at 19d974a9 passed 158/158, zero failures/errors/skips; compare confirms only AGENTS.md changed between revisions and only documentation changed subsequently. Next batch stops permanent and temporary checkers on the same card after terminal result, with one regression. Expected 159 tests. Server-only policy retained; no deployment.

ENGINE-001 checker batch: expected c1f289f7 workflow 47457481386 succeeded (95s); latest full report 47457816469 at 94cacb07 passed 159/159, no failures/errors/skips. Compare shows only Card Art changes. Next batch guards each Playable resolution stage against terminal state, including placement and after-resolution effects; two regression tests. Expected 161 tests. Individual multi-target effect internals and simultaneous terminal checkpoints remain separate audit targets. Server-only policy retained.

ENGINE-001 resolution stages verified at c224c16c: full server 47458409892 passed 161/161, 95s end-to-end. Next batch stops sequential per-target callbacks after terminal result, including captured effect snapshots, and clears live target selections in finally after unexpected exceptions. Two regression tests; expected 163. No rollback guarantee or simultaneous checkpoint redesign implied. Server-only policy retained.

ENGINE-001 sequential effect batch verified at 07eaf028: full server 47458695315 passed 163/163, 94s end-to-end. Next batch rejects direct client-action entry points using shared requirePlayer after match termination, including trusted play/study paths; queued actions already guarded by executor. One regression checks rejected pass, play and study without state mutation. Expected 164 tests. Does not claim all internal mutators are terminal-safe. Server-only policy retained.

ENGINE-001 direct terminal commands verified at 1db09f8e: full server 47458976192 passed 164/164, 95s end-to-end. Next batch prevents internal stack insertion after terminal state, preserving pass count, zone and stack membership; one regression. Expected 165 tests. Broader exception recovery and simultaneous terminal checkpoints remain open. Server-only policy retained.

ENGINE-001 terminal stack insertion verified at c030c967: full server 47459334568 passed 165/165, 95s end-to-end. Next batch clears transient currentlyResolving reference in finally after resolution or event-processing exceptions; one regression checks failed resolution cannot leave a phantom lookup. Expected 166 tests. Does not guarantee rollback or recovery of a partially mutated match; broader exception policy remains open. Server-only policy retained.

ENGINE-001 resolving exception cleanup verified at 8e13e185: full server 47459613778 passed 166/166, 98s end-to-end. Next batch makes same-player trigger registration idempotent to prevent duplicate callbacks; one regression verifies repeated registration and deregistration. Expected 167 tests. Cross-controller registration and broader exception recovery remain separate audit targets. Server-only policy retained.

ENGINE-001 duplicate registration verified at 3ac4906a: full server 47460199067 passed 167/167, 96s end-to-end. Next batch ensures explicit re-registration under another controller removes the old subscription while preserving registration order within the new controller; one regression checks membership and callback order. Expected 168 tests. Actual zone transfer lifecycle and controller changes during event dispatch remain separate audit targets; fixture isolates registration. Server-only policy retained.

ENGINE-001 cross-controller registration verified at 67826b4b: full server 47460541888 passed 168/168, 93s end-to-end. Next batch tracks visited card UUIDs per event to prevent a card re-registered under the opponent during dispatch from processing the same event twice. Preserve existing two-list snapshot timing and nested event independence. One regression isolates registration movement and verifies subsequent event order; expected 169 tests. Actual zone transfer lifecycle remains open. Server-only policy retained.

ENGINE-001 event dispatch verified at 00822d48: full server 47460839928 passed 169/169, 94s end-to-end. Next batch fixes bulk discard consuming its input list through UUIDHelper, losing health restoration and discard event payload. Use copied selection and actual discarded list. One regression checks selection preservation, health and zones; expected 170 tests. Event payload not independently asserted yet. Server-only policy retained.

ENGINE-001 bulk discard verified at ced563af: full server 47461645023 passed 170/170, 93s end-to-end. Next batch guards single-card discard against missing and foreign hand cards before extraction, preserving no-op behavior for ineligible targets. Add one regression and explicit bulk discard event payload assertions. Expected 171 tests. Bulk invalid selection atomicity remains open. Server-only policy retained.

ENGINE-001 single discard and bulk payload verified at f8cd0ac9: full server 47462048715 passed 171/171, 95s end-to-end. Next batch validates entire explicit bulk discard selection before mutation; foreign, duplicate and null entries reject the whole batch as a no-op, consistent with single discard. One regression checks snapshot, events and zones. Expected 172 tests. Lower-level Player discard methods remain trusted paths. Server-only policy retained.

ENGINE-001 bulk discard: expected c970536a workflow 47462344440 succeeded in 94s; subsequent full report 47462433762 at b7e1273a passed 172/172 in 137s. Compare to current HEAD shows website/deployment files only, no server changes. Next batch guards specific-ID draw against missing and foreign deck cards, preventing controller/zone mismatch; one regression checks invalid no-ops and valid draw. Expected 173 tests. Explicit cross-controller transfers remain separate actions; no change to ordinary draw or deck-out rules. Server-only policy retained.

User-directed batch cadence: implement multiple related invariant corrections and regressions per verification cycle, preferably completing a coherent invariant family before full server CI. Preserve final acceptance and temporary server-only policy.

ENGINE-001 specific draw verified at 0e426bed: full server 47462868182 passed 173/173 in 149s. Larger zone/hand batch: reject duplicate live-card and foreign-controller direct draws, avoid empty discard events and zero-count selection, stop loot after terminal draw, guard missing-card deck and hand moves. Four regressions; expected 177 tests. Direct draw assumes unplaced card is not currently resolving; review call sites if CI exposes a legitimate exception. Ownership transfer lifecycle and model-based testing remain open. Server-only policy retained.

ENGINE-001 hand/deck batch at c4868163: run 47463321489 compiled but reported 177 tests, one error in ZoneAndDeckRoutingTest (protobuf category), 95s end-to-end. Exact exception unavailable in summary. Identified terminal loot fixture bypasses match executor, so gameEnd queues asynchronously and loot can request a decision off-thread. Correct fixture to execute on match owner and join. Expected 177 tests; do not mark prior batch verified until rerun. Larger subsequent batch deferred until baseline restored. Server-only policy retained.

ENGINE-001 hand/deck batch verified: expected e2378d7b workflow 47463626424 succeeded; subsequent full report 47463704081 at ae64eabc passed 177/177 in 159s, website-only changes. Next zone mutation batch fixes fresh-copy constructor UUID signature and constructs before extraction, limits restore to discard and handles missing restoration, restricts cancellation to actual stack membership, guards empty random discard. Three regressions; expected 180 tests. Restore discard-only and cancel stack-only assumptions require call-site compatibility verification; no new rules intended. Controller transfer lifecycle and model-based testing remain open. Server-only policy retained.

ENGINE-001 restoration batch verified at 8dfe2c21: full server 47464057878 passed 180/180 in 141s. Next batch validates possession/donation destination before extraction, rejects missing sources, uses common insertion health restoration, and fixes zone membership predicate for missing IDs and player targets. Three regressions; expected 183 tests. Battlefield departure/entry trigger lifecycle and gainControlFromZone semantics remain open; no new ownership model. Server-only policy retained.

ENGINE-001 transfer validation: expected 0e928d7d run 47464555081 cancelled; full report 47464586630 at 88b64cd5 passed 183/183 in 157s; compare confirms website-only changes. Next batch routes gainControlFromZone through validated possession preserving existing source selection semantics, applies battlefield departure cleanup and moves existing trigger registrations on battlefield controller change. Three regressions; expected 186 tests. Entry from non-play zones and continuous effects on control change require separate rules/call-site audit; deferred deregistration semantics preserved. Server-only policy retained.

ENGINE-001 battlefield transfer verified at 0ce2dc5a: full server 47464954637 passed 186/186 in 128s. Next batch guards terminal hand/deck/restore/cancel operations and nonpositive draws; introduces seeded 100-step zone transfer reference model with valid and rejected operations. Three regressions; expected 189 tests. Shared production changes require full server selection. Model covers a limited zone family, not all gameplay; terminal guard coverage not global. Server-only policy retained.

ENGINE-001 terminal zones and seeded transfer model verified at 0d485125: full server 47465350887 passed 189/189 in 152s. Next batch makes timing legality predicates terminal-safe and null-safe before initiative initialization, with three regressions including phase/priority reference matrix. Expected 192 tests. Shared Checkers changes require full server verification. Resource payment and pending decision audit remain open; no change to approved timing windows. Server-only policy retained.

ENGINE-001 timing verified at d6434774: full server 47465870757 passed 192/192 in 95s. Next resource payment batch validates essence and study deductions before mutation and rejects negative/unknown-player essence eligibility. Two regressions for invalid and exact payments; expected 194 tests. Existing temporary-first deduction unchanged. Direct removal is treated as payment; effect call-site compatibility remains to verify. Pending decision audit next; no protocol changes. Shared production changes require full server selection. Server-only policy retained.

User-authorized CI correction: classify Website/ and exact website-only workflow paths as unrelated to server verification, retaining historical evidence compatibility, failed/missing baseline recovery, mixed-change selection and manual full dispatch. Two selector regressions added; verification pending. ENGINE-001 server-only policy unchanged.

ENGINE-001 resource and CI selector batch verified at d1e0426f: full server 47466449675 passed 194/194 in 99s; selector regressions passed, actual website-only skip still to observe. Next batch rejects null pending replies and malformed duplicate order requests; adds numeric cancellation/wrong-type and perspective privacy regressions for snapshots and private numeric prompts. Expected 196 tests. No protocol changes; same-type stale reply correlation remains unresolved. Full server verification required for shared production change. Server-only policy retained.

User-directed follow-up: same-type delayed response correlation is tracked separately in OMEN-PROTO-002 after shared schema consolidation. Existing server-side decision validation remains in ENGINE-001; do not claim stale-response correlation is already fixed. Full server report 47466892987 at 38869526 passed 196/196 with zero failures/errors/skips.

ENGINE-001 pending replies/privacy verified at 38869526: full server 47466892987 passed 196/196 in 95s. Next exception consistency batch clears all playable resolution target groups on exit (including skipped groups), clears activation selections on failure, and stops activation payment after terminal additional costs. Two regressions; expected 198 tests. No rollback of already applied effects implied. Shared production changes require full server verification. PROTO-002 remains separate; server-only policy retained.

## Goal OMEN-PROTO-001 — Deduplicate shared protocol schemas

Status: planned. Priority: unassigned; do not interrupt active ENGINE-001.
Dependency order: QA-001 and CLIENT-003 (complete); sequence after active ENGINE-001.
Scope: eliminate independently maintained duplicate .proto definitions across the Godot client and Java server. Use one authoritative schema source, respecting the existing protocol submodule and generation workflow. Generated language-specific bindings may remain separate; do not conflate generated code with duplicate schema sources. Preserve wire compatibility, field numbers, message and enum definitions, and runtime behavior.
Expected revision: implementation commit. Blockers: any required protocol submodule push or deployment requires separate explicit authorization.

- [ ] Inventory client/server schema copies, submodule references, generation scripts and build/export dependencies; identify drift before consolidation.
- [ ] Make both client and server consume the same pinned authoritative schema source without manually maintained copies.
- [ ] Update generation, clean-checkout builds, CI staging and documentation as necessary; preserve supported client exports and Maven protobuf generation.
- [ ] Add automated checks preventing schema drift and verify generated bindings against the shared source.
- [ ] Verify clean-checkout generation, full server regression, client headless and graphical regression, and standalone protocol/backend integration at the final revision.
- [ ] Preserve existing protocol compatibility and avoid unrelated schema redesign or deployment.

Ponytail audit reinforces existing schema deduplication criteria; no additional protocol redesign.

## Goal OMEN-PROTO-002 — Correlate decision prompts and responses

Status: planned. Priority: unassigned; do not interrupt ENGINE-001.
Dependency order: ENGINE-001 and PROTO-001; shared schema consolidation preferred before introducing new fields.
Scope: prevent delayed replies to earlier match decisions from satisfying later compatible prompts. Coordinate server, client, AI and protocol bindings without changing gameplay rules.
Evidence: PendingDecision currently validates sender, payload type and permitted values but lacks unique prompt correlation. Existing server-side checks passed in the 196-test full report at 38869526 (run 47466892987).
- [ ] Assign a unique nonempty identifier to each outstanding match decision; preserve it when replaying the same prompt after reconnect.
- [ ] Echo the identifier captured from the originating prompt in every response for card selection, card ordering, numeric selection, damage assignment and knowledge selection, including AI and test clients.
- [ ] Reject missing, mismatched, stale, duplicate, wrong-player and wrong-type responses without completing or mutating the current decision.
- [ ] Preserve existing target/value validation, cancellation, timeout, concession and serialized execution behavior.
- [ ] Preserve existing protobuf tags; regenerate affected Java and Godot bindings using the supported generation workflow, not manual generated-code edits.
- [ ] Test two successive compatible prompts with a delayed first response, reconnect replay, valid responses for all five types, and AI response correlation.
- [ ] Pass revision-matched full server, headless and graphical client, and standalone integration verification before closure.
Blockers: Godot binding generation must be executed in a supported environment; no implementation committed yet. Coordinate client/server compatibility for rollout; deployment requires separate approval.

## Goal OMEN-ENGINE-002 — Deterministic match replay

Status: planned. Priority: P1.
Dependency order: ENGINE-001; prefer PROTO-001 first if schema changes are needed.
Scope/dependencies: Depends on ENGINE-001 invariants.
Evidence: none yet. Expected revision: not assigned. Blockers: none established; dependencies above apply.

- [ ] Audit MatchRecorder and sources of nondeterminism.
- [ ] Record initial configuration, random seeds, decisions and external inputs.
- [ ] Implement deterministic replay and compare state at resolution checkpoints.
- [ ] Reproduce failed automated matches.
- [ ] Verify replay privacy and version compatibility.

## Goal OMEN-REVEAL-001 — Persistent revealed-card visibility

Status: planned. Priority: unassigned; do not interrupt active ENGINE-001.
Dependency order: ENGINE-001 and PROTO-001; resolve visibility rules before implementation.
Scope: reduce player memory burden by tracking cards already revealed to the opponent (for example, through an effect inspecting a hand) and continuing to show those cards openly while their identity remains unambiguously known. Add authoritative revealed state to cards and viewer-appropriate protocol serialization and client presentation. Clear revealed state whenever an opponent can no longer reliably identify the specific card, including shuffling into a deck or playing an indistinguishable copy that could have been the revealed card. Do not expose hidden instance IDs, private card characteristics, deck order or other information beyond what the opponent can legitimately know.
Expected revision: implementation commit. Blockers: define precise ambiguity and visibility transition rules before implementation where unspecified; any required external protocol repository push needs separate authorization. Coordinate with ENGINE-001 information-hiding invariants and PROTO-001 shared schema work.

- [ ] Specify reveal, retention and concealment transitions for hand inspection, draws, zone changes, shuffle, identical copies, public play, return to hand, creation, copying and Transform; resolve ambiguous cases with the user rather than inventing rules.
- [ ] Add authoritative per-card revealed state with opponent-specific visibility semantics; preserve stable identity internally and clear knowledge conservatively when tracking becomes ambiguous.
- [ ] Serialize legitimately known opponent cards openly in snapshots and reconnect state, without leaking unknown cards or identifiers that would allow tracking indistinguishable copies. Preserve existing protobuf field numbers and compatibility.
- [ ] Update client hand presentation to distinguish known/revealed cards from hidden cards, including concealment transitions and updates after reconnect.
- [ ] Add server and client regressions for reveal persistence, shuffle concealment, identical-card ambiguity, mixed known/unknown hands, both player perspectives, reconnect and information leakage.
- [ ] Verify full server, client headless/graphical and standalone integration acceptance, including visual evidence and hidden-information checks. No unrelated gameplay redesign or deployment.

## Goal OMEN-CARDS-001 — Card implementation completeness

Status: planned. Priority: P1.
Dependency order: ENGINE-001; prefer PROTO-001 and REVEAL-001 for cards requiring those features; independent card batches may proceed.
Scope/dependencies: Approved catalogue and rules only; no invented mechanics.
Evidence: none yet. Expected revision: not assigned. Blockers: none established; dependencies above apply.

- [ ] Recalculate current catalogue coverage and classify missing, obsolete and generated-only implementations.
- [ ] Implement outstanding approved cards and verify against rules.
- [ ] Add card-specific regression tests including Transform and alternate victories.
- [ ] Synchronize server, client, catalogue and artwork references.
- [ ] Enforce approved implementation completeness in CI; report artwork separately.

## Goal OMEN-AI-001 — Automated gameplay simulations

Status: planned. Priority: P2.
Dependency order: ENGINE-001 and ENGINE-002; expand representative coverage alongside CARDS-001.
Scope/dependencies: Depends on ENGINE-001 and ENGINE-002.
Evidence: none yet. Expected revision: not assigned. Blockers: none established; dependencies above apply.

- [ ] Establish unattended seeded AI-versus-AI simulations.
- [ ] Exercise representative decks and factions.
- [ ] Detect stalls and illegal actions; check invariants.
- [ ] Preserve replay evidence for failures.
- [ ] Collect win rates, duration and card usage; distinguish AI performance from balance.

## Goal OMEN-AI-002 — Research-driven match and draft AI improvement

Status: planned. Priority: unassigned; do not interrupt active ENGINE-001.
Dependency order: AI-001 benchmark harness and ENGINE-001; representative card coverage and REVEAL-001 semantics where relevant; research may precede prerequisites.
Scope: improve AiStrategy and DraftAi using documented internet research into effective collectible card game strategies (including Magic: The Gathering and Eternal where transferable). Adapt findings to approved OMEN mechanics rather than importing incompatible rules. Coordinate with OMEN-AI-001 simulation coverage; preserve legal actions, hidden information boundaries and deterministic reproducibility.
Expected revision: implementation commit. Blockers: none established; research and baseline evaluation pending.

- [ ] Research credible strategy guides, competitive play analyses and relevant game-AI literature; record sources, transferable principles and OMEN-specific limitations.
- [ ] Establish reproducible match and draft AI baselines using fixed seeds and representative decks/card pools.
- [ ] Improve match decisions: resource and study planning, sequencing, initiative, threat assessment, targeting, combat, card advantage and tempo.
- [ ] Improve draft decisions: card evaluation, knowledge requirements, curve, faction commitment, synergy, removal, signals where applicable and deck construction.
- [ ] Add legality, hidden-information, deterministic decision and performance regression tests.
- [ ] Compare improved AI against the existing baseline using paired seeded simulations, reporting win rates, draft deck quality, illegal actions and decision latency; define measurable acceptance thresholds before tuning.
- [ ] Verify full server regression and relevant isolated client/backend integration before closure. No external AI service, autonomous agent deployment or gameplay rule changes implied.

## Goal OMEN-ENGINE-003 — Rules-engine architecture cleanup

Status: planned. Priority: P2.
Dependency order: QA-001, ENGINE-001 and adequate CARDS-001 coverage; prefer replay and simulation safeguards.
Scope/dependencies: Depends on QA-001, ENGINE-001 and adequate card coverage.
Evidence: none yet. Expected revision: not assigned. Blockers: none established; dependencies above apply.

- [ ] Map rules-layer dependencies and shared mutable state.
- [ ] Establish behavior-preserving extraction boundaries.
- [ ] Separate turn progression, combat, effects and event processing.
- [ ] Separate serialization from gameplay mutation.
- [ ] Preserve authoritative legality and serialized execution.
- [ ] Verify each extraction independently and preserve existing rules and card behavior.

Ponytail audit follow-up (partial source review at 00822d48; validate call sites before removal):
- [ ] Simplify rules inheritance and trivial CardDelegators/PlayerDelegators wrappers while preserving ordering.
- [ ] Evaluate standard ArrayList/HashMap replacements for custom Arraylist/Hashmap; preserve intentional iteration and mutation semantics.
- [ ] Simplify HelperFunctions conditional wrappers, UUIDHelper conversion overloads, HigherOrder counting, Predicates negation and CounterMap merge/contains/key iteration using standard Java APIs.
- [ ] Consolidate Putters top/bottom deck transfer and insertion overload lifecycle; simplify Checkers player membership lookup.
- [ ] Remove obsolete commented transformation and stack resolver implementations after confirming no needed documentation is lost.

## Goal OMEN-ART-001 — Repository-backed artwork distribution

Status: planned. Priority: unassigned; do not interrupt active ENGINE-001.
Dependency order: CLIENT-003 and QA-001 (complete); independent of engine work, subject to deployment approval.
Scope: replace Google Drive artwork downloading in both the Godot game client (including runtime downloads) and the website with artwork sourced from this repository's Card Art/ directory (set-specific images and existing placeholders). Audit all artwork download consumers; confirmed starting points are Website/sync-art.py and .github/workflows/pages.yml. Audit and migrate client runtime download URLs, manifests, cache population and refresh logic, as well as build-time staging. Preserve existing client staging conventions, exact display-name mappings, stable card IDs, image bytes and canvas dimensions. No artwork creation, deletion, or deployment authorization.
Evidence: Website/sync-art.py currently scans a public Drive folder and downloads missing PNGs; Pages assembly copies Client/assets/card-images if present and invokes the Drive script. Repository Card Art/ is the authoritative source; Client/assets/card-images is generated for verification.
Expected revision: implementation commit. Blockers: deployment-triggering paths require explicit deployment approval or an approved non-deploying publication approach before push.

- [ ] Audit artwork download paths in both the Godot client and website and identify any remaining Drive dependencies.
- [ ] Migrate client runtime artwork retrieval to repository-backed distribution, with no embedded credentials; preserve cache behavior, missing-image fallback and supported export platforms. Verify cold-cache and warm-cache loading and updated artwork retrieval.
- [ ] Replace Drive retrieval with deterministic repository-backed staging from Card Art/, preserving set/name layout and existing placeholder behavior.
- [ ] Ensure clean checkout/build uses repository artwork without Drive access or credentials; report missing artwork explicitly, without fabricating images.
- [ ] Add regression coverage for exact filename mapping, missing artwork, repeatability and preservation of source image bytes.
- [ ] Verify website assembly in isolation, catalogue coverage and client import, runtime download/cache and artwork rendering checks; confirm no Google Drive requests are needed.
- [ ] Obtain revision-matched acceptance evidence; do not deploy without explicit approval.

Ponytail audit reinforces removal of obsolete Drive scraping infrastructure after repository-backed staging is verified.

## Goal OMEN-INFRA-001 — Build and dependency modernization

Status: planned. Priority: P3.
Dependency order: QA-001 and CLIENT-003 (complete); prefer PROTO-001 first.
Scope/dependencies: Stage after verification foundations; no host or production changes.
Evidence: none yet. Expected revision: not assigned. Blockers: none established; dependencies above apply.

- [ ] Audit Java, Jetty, Maven and Protobuf dependencies and unsupported versions.
- [ ] Establish supported Java target and evaluate Jetty/Jakarta migration.
- [ ] Verify protocol compatibility.
- [ ] Reduce duplicated CI implementation and improve reproducibility.
- [ ] Update obsolete development documentation.
- [ ] Verify all relevant regression suites.

- [ ] Audit bundled Windows protoc distribution and remove redundant compiler files after verifying all build and generation consumers.

## Goal OMEN-SEC-001 — Authentication and session security

Status: deferred by user. Priority: P1. Do not resume until explicitly requested; preserve existing findings, regression coverage and unresolved authentication design dependency.
Dependency order: QA-001; explicit user resumption and authentication design approval required.
Scope/dependencies: Audit immediately; use QA-001 for integration verification.
Evidence: source audit found that `/drafts/{playerId}/{draftID}` passed caller-supplied UUIDs directly to `Draft.addConnection`. Draft startup counts registered connections, so an unknown UUID could occupy the second connection slot and start a two-player draft before the actual second participant connected. The implementation now checks draft-seat membership before registration and closes rejected WebSocket transports. Regression coverage verifies rejection, legitimate two-seat startup, and transport closure. Verification is pending for the expected revision recorded by the implementation commit. A separate profile identity gap remains: `/profiles/{playerId}` treats a caller-supplied name as identity, while the inspected protocol/client contains no credential or identity-provider contract. Do not invent an authentication scheme; resolve that design dependency before claiming player authentication or match-session ownership.
Expected revision: pending implementation commit. Blockers: authentication provider/credential contract is unspecified; broader identity and private-information criteria remain open.

- [ ] Audit WebSocket endpoints and session establishment.
- [ ] Verify independent player authentication and session ownership on reconnect.
- [ ] Prevent unauthorized match/draft access and commands.
- [ ] Test private-information isolation.
- [ ] Review transport security requirements.
- [ ] Resolve confirmed defects and add security regression tests.

## Goal OMEN-NET-001 — Network resilience and scalability

Status: planned. Priority: P2.
Dependency order: QA-001 and SEC-001; blocked by deferred security goal.
Scope/dependencies: Depends on QA-001 and SEC-001; isolated load tests only.
Evidence: none yet. Expected revision: not assigned. Blockers: none established; dependencies above apply.

- [ ] Establish concurrent-match performance baseline and evaluate per-match threads.
- [ ] Introduce appropriate bounded action/control queues.
- [ ] Investigate synchronous transmission and preserve outbound ordering.
- [ ] Establish message-size and rate limits.
- [ ] Verify slow clients, disconnects, executor shutdown and resource reclamation.
- [ ] Run controlled load and resilience tests.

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

Status: complete — approved scope verified; final independent visual inspection explicitly waived by user for this instance only. Tutorial reimplementation remains deferred outside completed scope. Preserve gameplay, visuals and protocol. No production connections or deployment.

- [x] Establish expanded headless and real-renderer regression baseline before refactoring.
- [x] Add isolated backend integration and socket lifecycle coverage (profile, match, draft, disconnect and teardown).
- [x] Add graphical layout and interaction checks for board, cards, tutorial and draft; capture and publish bounded screenshots and short GIFs at appropriate checkpoints for review.
- [x] Separate board animation, rendering and synchronization responsibilities.
- [ ] Deferred by user: tutorial lesson data, simulation and presentation (future reimplementation).
- [x] Resumed by user: fixing tutorial errors, including the step-15 coach/phase-bar clearance failure reported by graphical run 47407797300 at e1e3b08a73e3. Preserve tutorial assertions and report failures accurately; do not block unrelated CLIENT-003 milestones on deferred tutorial failures. Full tutorial automated acceptance verified; final visual inspection waived for this instance.
- [x] Consolidate socket lifecycle while preserving endpoint-specific semantics.
- [x] Reuse draft rows and reduce knowledge selection polling.
- [x] Verify non-tutorial original and added assertions in both renderer modes against final implementation revision.
- [x] Verify all 45 tutorial steps and full tutorial renderer acceptance (independent visual inspection waived for this instance).

First batch: automatically run existing graphical suite separately on relevant pushes, retain headless reports and manual trigger, add three draft quantity boundary assertions. Expected minimum 236 assertions. Baseline verification pending; no architectural refactor yet. Graphical execution is not pixel-equivalence testing. Capture and publication implementation and actual evidence review remain pending. Backend integration still to implement. Last measured headless stages 46s; graphical runtime unknown, use five-minute fallback until measured.

Run 47277473933 at b81b8e4 passed both modes, 236 assertions and 45 tutorial steps; headless 47s, graphical 59s. Initial viewport capture implementation pending verification: menu, draft, tutorial checkpoints and short tutorial frame sequence encoded by ffmpeg, bounded hosted publication with manifest. Actual motion quality and connector image access unverified. Backend coverage and refactors remain pending.

Run 47278227698 at e5266f316c59e0e4e5834b4e8ca9386d70bd9f68f918b50e2f1174996b3e94d0 verified both renderers, 236 assertions, 45 steps, six PNGs and one GIF published. Actual menu, draft and tutorial images and GIF retrieved. New profile/draft loopback lifecycle tests pending; not a Java backend integration test. Serialized measured stages 48+63 seconds; next delay 171 seconds rounded to 3 minutes.

Run 47279476643 at cd5d656e4c46ddfb0f8f6c89516ce75ece1961d46458fcd903e0329a6f9e0835 verified 250 assertions in both modes, 45 tutorial steps and seven published captures. Added board hand, hover and active drag checkpoints plus visible hand-card assertion; expected 251 checks. Java backend integration still pending; no refactors yet.

Run 47280420789 at 5c51361c815eeac17cbf61ff6ec04962820dab05e9ca4da2df35a932cf58ab18 passed 251 assertions in both modes and 45 tutorial steps; ten evidence files published. Visual inspection found board/hover/drag captures obscured by loading panel because TestBoard skips production composition and socket initialization. New graphical-only fixture applies composition and hides loading/result overlays without network; adds overlay assertion. Pending verification; not a production defect. Java backend integration remains pending.

OMEN-QA-001 supplies verified isolated backend coverage: integration run 47319028509 at 7ca7941ab9f2f0035fe1d9cfebda473cf7dd859ddf2417e41e807be623c28bb4 passed 106/106, including profile, match, draft, reconnect and teardown; server run 47317767561 passed 142/142 at its recorded revision. Automatic dual-renderer client regression restored by explicit user request. Next: establish fresh renderer baseline and inspect published graphical evidence before board extraction; preserve at least 251 headless and 252 graphical assertions and 45 tutorial steps per mode.

Server-backed dual-renderer run 47325579093 at 31f9254f921e733343c9091c7b68eaaa587312b0911d69fa01b617fd87e215ff failed Jetty startup in both modes after 6s; imports passed (12s/23s), no client assertions executed. Existing draft regression has confirmed missing JUnit assertion imports, corrected as a backend prerequisite; whether this caused Jetty startup failure is unverified. Add bounded sanitized backend startup/shutdown log excerpts to both client reports. Preserve all existing assertions and require live integration in both modes. Verification pending.

User-directed verification policy: client headless regression is manual-only; graphical regression remains automatic on relevant main pushes. Both retain isolated backend requirements and final revision-matched acceptance criteria.

Verified server 144/144 (47326288800), integration 106/106 (47326278848), and graphical 257/257 plus 106 live checks at 7cd61c2. Run 47327473228 at 8a756576def03562728e68abf96dd6a33fdb780a3114543c1fb2d79a066aab92 passed all ten graphical stages, 257 regression and 106 live checks, 45 tutorial steps; headless and its publication skipped as intended. Ten captures published; actual drag PNG still lacks preview because fixture supplies empty Control. Extract production preview builder and use it in regression with one added assertion. Expected 258 graphical checks; headless remains manual. Live gameplay captures and full visual acceptance remain open.

User-approved graphical acceptance requires actual server-backed gameplay, not synthetic fixtures. First implementation slice renders the authoritative main-phase hand through production board composition using the existing live socket, asserts nonempty rendered hand and requires live_board_hand evidence in publication. Expected at least 107 live graphical checks. Remaining live hover, drag, legal play, combat, turn, draft and terminal captures are open; tutorial simulation remains separate. Verification pending.

Change-impact CI first slice: tutorial-only and sound-asset-only pushes select their corresponding graphical suite, retain mandatory backend/live integration, use selection-aware evidence requirements, and publish a historical component ledger on runner-reports. Other changes conservatively run full regression. Manual headless unchanged. Server/integration selection and broader dependency mapping remain pending. Verification pending.

Server/integration impact selection first slice: existing JUnit test-class-only pushes select those classes with full compilation; other changes fall back to full. Integration excludes test-only, server docs, tutorial-only and audio-asset-only pushes; runtime changes retain all live checks. Manual dispatch full. Unified ledger and finer scenario mapping pending. Verification pending.

Verified full fallback at 8134cf3: server run 47329399048 144/144; integration 47329399071 106/106. Graphical run 47329200306 at ffc42cf passed 258 regression and 107 live checks, but publication job failed and Test Results.md absent. Correct unescaped space in ledger API URL and merge server/integration/graphical results with optimistic conflict retries and run-ID ordering. Narrow selection still unverified; production dependency and scenario mapping pending.

User authorized three self-hosted runner queues: server/catalogue/environment on omen-local, client renderers on omen-local-2, integration on omen-local-3. Hosted report publication unchanged. Parallel execution and runner readiness pending verification; headless remains manual-only.

Parallel verification verified at d1ab2479e15c4f5c44714dbe30cea0fdd21d7fa58d8ea381368505d984c5bfef: server 144/144, integration 106/106, graphical 258/258 plus 107 live checks, catalogue passed; three runner queues overlapped, headless skipped, unified Test Results.md contains 12 matching rows. Full publication completed in 178s. Narrow selection and production dependency mapping remain open.

Extracted shared client/server impact selectors and four automated selector regression tests covering union, unknown/shared paths, existing/deleted JUnit classes and empty input. Both workflows execute selector tests; selector changes trigger both workflows. Production dependency mapping and integration scenario isolation remain open. Verification pending.

Verified shared selector prerequisites at a8d6b7b: server 47333127496 144/144, graphical 47333127422 258/258 plus 107 live checks. Added isolated draft integration scenario, exact minimum 29 checks, scenario-aware report/ledger and selector regression. Full default preserved. Narrow execution and production Java mapping remain pending.

Expanded client subsystem impact mapping and added two selector regression methods covering dependencies, unions and shared fallback. Board, draft, deck builder, menu, audio helper and isolated test scenes now have explicit coverage sets; shared card rendering remains full. Verification pending. Previous 2a86744 full reports passed server 144, graphical 258 plus 107 live, integration 106; narrow draft revision 16e8db1 still requires report retrieval.

Verified 56ff60f graphical 258/258 plus 107 live, integration 106/106; seven selector prerequisites passed. Server verify succeeded but publication failed, exact counts unavailable. Historical 16e8db1 draft 29/29, scenario=draft, 7s execution, ledger retained. Add server report publication conflict retry (possible cause, not confirmed) and broaden shared sound controller dependency coverage. Narrow client execution still pending.

Verified 4e4830e server 144/144 with successful publication, graphical all seven suites, integration 106/106. Added explicit draft production Java mapping to two existing JUnit classes and eighth selector regression method with missing-target fallback. Narrow production execution pending. Cancelled agent goals unchanged.

Verified 3a73e0e: server 144/144, graphical 258/258 plus 107 live, integration 106/106; eight selector methods passed as prerequisites. Next isolated client sound regression change exercises narrow selection; production Java narrow execution follows after publication to avoid overwriting evidence.


Verified d1c1b2e: server 47345745338 145/145 (98s), graphical 47345745372 259/259 plus 107 live (182s), integration 47345745462 106/106 (156s), no unexpected diagnostics or exception frames. Durations are end-to-end. Previous d1383de test compilation failed because Card is abstract; anonymous subclass correction verified. This documentation-only commit exercises historical no-op gating; no new test passes should be published if all gates reuse. Narrow historical reuse remains pending.

Draft row reuse implementation: retain one row per immutable drafted pool key, refresh labels and button states in place, preserve sorting after catalogue recovery. Added two regression assertions for identity, node count and controls. Verified graphical run 47411857283 at 8b7752c9: draft 8/8, other non-tutorial regression checks 255/255, live 128/128; integration run 47411857281 passed 118/118. Tutorial step-15 failure remains deferred. Draft screenshot published; visual inspection pending.

Knowledge polling first slice: disable per-frame processing for snapshot-driven normal pools and avoid copying selection targets on unchanged frames; retain selection polling to preserve in-place array mutation semantics. Added regression assertion for normal pool processing. Verified at 92e49601: graphical run 47414605877 passed 264 non-tutorial assertions (33 incremental), 128 live checks; integration run 47414605870 passed 118/118. Tutorial failure remains deferred; graphical image inspection pending.

Board animation extraction: move collision, impact and flash implementations into existing BoardDamagePresentation while preserving board callbacks and timings. Two added regression assertions cover missing collision views and impact travel factor. Verified at 9f06a72f: graphical 47416408229 passed 266 non-tutorial assertions (39 zone movement), 128 live checks; integration 47416408287 passed 118/118. Inspected live_combat and draft PNGs: attacking card rotated, phase and information panels visible, draft quantities and controls visible without apparent duplicate rows. Draft fixture uses placeholders. Tutorial step-15 failure and exit leak diagnostics remain deferred.

Board arrow reconciliation extraction: move existing relationship deduplication and node reuse logic into BoardArrowPresentation, preserving board callbacks, colours and ownership. Added one regression assertion for duplicate relationships and identity. Verified at 63f595ed: graphical run 47417580562 passed 267 non-tutorial assertions (104 core), 128 live checks; integration 47417580534 passed 118/118. Inspected live_card_drag and live_draft PNGs: visible drag preview and three draft choices, one placeholder Tome. Deferred tutorial step-15 failure persists; four ObjectDB instances and two resources reported at exit, cause unverified.

Clock presentation extraction: move active-player elapsed-time deduction and zero clamp into BoardPlayerPresentation, retaining board snapshot and formatting interfaces. Two regression assertions cover active/inactive countdown and expiry. Verified on subsequent revision 0cd18b94: graphical 47423848129 passed 281 non-tutorial assertions (35 incremental), 128 live checks; standalone integration 47422263220 at ab3a54c7 passed 118/118. Original clock revision report not retrieved.

Socket transport consolidation batch: shared polling, packet draining, binary send and close-reason formatting across profile, match and draft adapters. Preserve endpoint-specific close and terminal semantics, draft offer deduplication and existing regression assertions. Two added assertions cover unopened sends and empty drains. Verified at 4bef7455: graphical 47425521123 passed 283 non-tutorial assertions, 128 live checks; integration 47425521195 passed 118/118. Tutorial failure remains deferred.

Next CLIENT-003 batch: consolidate connection initiation, close initiation and detached packet discard while preserving endpoint polling and timeout policies; extract board card geometry with existing callbacks and hover/movement transforms unchanged. Two new transport assertions; existing arrow and movement geometry coverage retained. Verification pending.

## Engineering roadmap — approved goal register

Priorities: P0 verification, P1 correctness/security/completeness, P2 scalability/maintainability, P3 infrastructure. New goals are planned, not started. Independent work may proceed in parallel where verification permits. Goal registration does not authorize implementation or deployment beyond the existing approval policy.

### OMEN-CLIENT-003 — current milestone update (P0)

Run 47281171170 at 2e5f762d5dc80cfc4fc8f26f46f325ad1cd6f7e3aabcbbacb8ef02b6e68ee6c9 passed all eight headless stages (251 assertions, 45 tutorial steps). Graphical card_ui_controls failed with one assertion and a null-instance diagnostic at tests/regression.gd:904; board_hand, card_hover and card_drag evidence is absent. Root cause is not confirmed. Next: diagnose and fix the graphical fixture, restore meaningful evidence and verify both renderers with at least 251 assertions plus added coverage and 45 tutorial steps. Coordinate real backend integration with QA-001 before major client refactoring. No new implementation in this documentation update.

Milestone verified: run 47283616852 at 1bda958449d5f844f1ac650e57436770dba72d03714ff6dba05bd8e527a5e0c7 passed all eight stages in both modes: 251 headless and 252 graphical assertions, 45 tutorial steps per mode, zero assertion failures. All ten evidence files published. Actual board_hand, card_hover and card_drag PNGs inspected: loading overlay absent, hover lift visible, drag source hidden with neighbour retained. Limitations: placeholder cards, partially clipped hand, empty drag preview; full visual acceptance remains open. Summed stage times: headless 50s, graphical 65s; lower-bound adaptive delay 175s (3 minutes rounded). Next milestone: isolated Java/Godot integration, followed by behavior-preserving refactors. No production deployment.

## Goal OMEN-QA-001 — Full-system integration testing

Status: complete. Priority: P0.
Scope/dependencies: Coordinate backend integration with CLIENT-003; isolated Java/Godot environment only. No production endpoint, services or deployment.
Evidence: loopback-only OMEN_TEST_PORT fence and five endpoint-isolation assertions passed in client run 47285284646 at d198837034094aac10a54badd04bf23c02d8df1013436b40601c9cc304c48eb9. Verified end-to-end run 47288892076 at 8f0d838f8cab32937017a0aa94c47f857c888769bb235543e0591e5f076690f9 passed checkout, Godot import (17s), loopback Jetty startup (7s), and 15/15 live profile/collection/match/terminal-command checks with zero failures. The subsequent reconnect extension adds a controlled disconnect and resume check using the same match and player IDs; run 47289481393 at 0a87379fd0f8557d9751f8f8f630e9827294f1b780fb56a987257f4476338807 passed all three reconnect checks but failed concede_game_end (17/18 overall). The replacement socket lacked the terminal signal listener; reconnect fixture correction pending verification. Listener correction at f128ace146da0f46730bd81396e6be30d922610c3c6de691b25fba770b3fbfae still failed concede_game_end in run 47292714554 (17/18); both client modes passed run 47292714524. Client polling previously ignored queued frames in STATE_CLOSING; drain them during the close handshake and distinguish connection failure from terminal timeout. This is a confirmed coverage gap, not yet a verified root cause. Client run 47289481086 at the same revision passed both modes (256 headless, 257 graphical assertions, 45 tutorial steps each).
Run 47293733789 at 9c7ba67039c9414bda60d9ab19a067cc7f83b9ff593aec3115610add2c8a121e failed concede_game_end and concede_connection_alive (17/19); client run 47293733772 passed both renderers. Added allowlisted client failure categories and server exception markers to distinguish protocol decode, socket closure and server task failures; root cause remains unconfirmed. User-authorized sanitized server log excerpts added to integration reports, preserving stack frames and exception classes while suppressing arbitrary message bodies; verification pending. Sanitized log publication verified at 9d75d97f6d327fbc2942f580783a3e7eb72c8e2c2d5e30bc4df72d28f5bc898c (integration run 47295680225, client run 47295680088). Integration remains 17/19 with socket_closed and no server exception; both client modes passed. Added sanitizer regression tests and opt-in fixed AI endpoint lifecycle markers; verification pending. Redaction publication and sanitizer execution verified at d5ed337ab2c583938e4b0f4adf4aff4f87ece5f5dd3d3546ee33dedc3d35f990 (integration 47296811833, client 47296811727). Server traces confirm concede received and synchronous terminal send completed before close; client still fails both terminal checks. Added bounded one-second transport close grace after terminal send, preserving synchronous match cleanup; verified at fae36f26011db3e930a9b52d1931b5c355917ec515c86d4712cf9fa04deea6de: integration run 47298004448 passed 18/18, client run 47298004540 passed both modes, server run 47298004425 passed 140/140. Opening-hand priority, keep and phase progression verified at 51bfaaf289450480ba7c0d9c7b17686f3e5a57dc6d9c33d58ee0515a40fb6a68 (integration 47299005159, 22/22; client 47299005137 both modes passed). Main-phase priority and legal pass progression verified at 7e6822fb8ce6cbdf8a0027f10b3dc8175e2fb9ba85db748e8a5b71b4dd028756 (integration 47299822797, 25/25; client 47299822864 both modes passed). File URI sanitizer regression and observed shutdown redaction passed. Bounded turn driver verified at 365dacff1733e6d7b08678adb98c884c5cd298b1a5098e14d039acfb67afd7c7: integration 47300714574 passed 27/27; client 47300714513 passed both modes. Concession outcome, exactly-once terminal signal and bounded transport closure verified at ebd89504fd6e0d68deac180f4a73c9f8c59eb9f49a5e2596ff5604f67cb92d9d (integration run 47301775344, 30/30). Malformed protobuf injection, observed state preservation and subsequent legal keep verified at 7c92515fae38014fbb33fcae7778155c1ec68c4ef400347414f6f00671d24ea5 (integration run 47302424663, 32/32). Illegal nonexistent-card play during REDRAW and observed state preservation verified at 1be69d729874002b65b82d714677ec1c6b0eea4eb1dba8d934f0b77b42cc1c37 (integration run 47302820605, 34/34). Real-hand-card play during REDRAW with exact observed hand identity preservation verified at faf775c2aae6aaef8503b16d2ac35eb1a79d65d6789bd6d14f5d6a37a70b9965 (integration run 47303242379, 37/37). Post-rejection reconnect replay and serialized visible snapshot equality verified at 5eceacba1a8e15109151ad98d166f29fc24b8efbe49b6dbe682b5314b1b9c6b2 (integration run 47303715606, 40/40). Replay may be cached and does not establish internal invariants. Consecutive turn transitions verified at 706b7bd1a3cbf893ef5104f6c0223c7d55d31b0d73d8deb35b77ed9e76f0edca (integration run 47304150930, 42/42). Added independent second AI match with bounded passive legal command driver and natural terminal assertion, preserving original concession path. Run 47305016497 at fe7c8e9a7de48ea8621d904b5cf6361a2ae52429c78de659000d9f3cc9f31769 passed 44/46; rematch initialization and connection passed, natural commands and terminal failed after a server selection request. Added test-only minimum legal selection responses via existing SelectionState callback, synchronized GS.gameState, and fixed diagnostic messages for unsupported decisions and timeouts. Run 47305448585 at 27aa727c793329769895adac7e8a713938270696c57d500b4e24aae11e42fa2c failed the same two assertions (44/46), with unsupported phase END (9). Turns.endTurn may suspend for mandatory discard; test driver now recognizes server selection callbacks independently of optional group ID and waits through automatic BEGIN/END phases rather than sending ordinary commands. Added timeout context. Natural AI completion verified at bf2cd2d8e1b025906c671c4bd7dedbc9e54f672d00dad82c1baec31ea56d128a (integration run 47305945329, 46/46, three selection responses and natural terminal transmission). Natural terminal transport closure, exactly-once delivery and profile survival verified at 887cc307e6ac7fa4dde6ebf9aef6aa02c62ab8b16f04023c191e85fcd4192afd (integration run 47306831445, 49/49). Independent PVP profile peers, constructed queue submission and reciprocal match snapshot identities verified at ef17b6b1f38f7cbb4fcebd8f93e2cad307358641787fa22d18776e512379c4c6 (integration run 47307281713, 54/54). Independent match transports, live snapshot identity and synchronized opening-hand progression verified at f048cb834463840322fa1c13868f63f2c02eded37d6d69c99f9ebfe85f479533 (integration run 47307692556, 59/59). Synchronized PVP turn driver verified at 79f9fa545c51be99e4b34ab7f7c61935af219684ae962aa913b5ac3976f1e1af (integration run 47308097593, 61/61). Run 47308546014 at 5d380d35a4257b602f829161964fdb00acb7da8e14c3eb51f969a5e0631ff165 passed 62/65; PVP concede send passed, bilateral terminal delivery, outcomes and closure failed. GameEndpoint closes immediately after terminal send unlike verified AiEndpoint. Applied equivalent bounded transport grace and opt-in fixed lifecycle markers; verified at 48166141b71d69e7a4ab67124e8d32449a6ce223da0c85c7afc8205e5defe064 by integration run 47308929922 (65/65) and server run 47308929755 (140/140). Natural PVP fixture verified at a7fcb54e425d630c1293068ecf34e031547fde3561718f7e18e26009942c5207 (integration run 47309959773, 79/79), including bilateral terminal outcomes and closure. AI draft run 47310532870 at d1dc0186f4f778c2b702dc3c877c375bbdb79fae45b1a871155c8d5fba5374bb passed 86/87; draft_pick_progress failed. DraftEndpoint sends initial offer and immediately replays it; DraftSocket previously suppressed duplicates only while awaiting a pick. Suppress identical offers regardless of awaiting status and wait for actual pool growth, retaining assertion. Verified at c5014e9789f7bb6aae03d755a2e9b804c18dd6deb02cffe65bbd8126f3b0641d (integration run 47310933364, 87/87). Full 40-pick draft, exact pool quantities, completion and deck submission/match initialization verified at a58debdbfff6345ff339fb8282986b867fb87162750d5cb82954996a54e81d86 (integration run 47311477633, 92/92). Run 47311984763 at ca7e083d800457432ed6a0caeae001d6a7b7a1217d7d239a9db649fbfee469d6 passed 94/94 including non-offered draft rejection but reported server_match_task_failed and server_null_pointer. Stack trace absent from truncated tail. Added independent sanitized exception excerpts, regression tests and failure gate for unexpected server exceptions; underlying Java cause not established. Run 47312737027 at cca03d9ba43630fb002fd1e00886f85e4940183f0f4f38cec9532b26dc4a05b6 passed 94/94 with empty diagnostics and published exception field; intermittent Java cause remains unresolved. Fixed reporting gap: rescan complete server output after shutdown and invalidate otherwise successful reports on late exceptions. Shutdown failure gating and six sanitizer tests verified by run 47313219352 at 299950a028c9d8d81de4e0d2e64631f8a06bc4f520cd1f50e0eba966c0175432 (94/94, no diagnostics, empty exception evidence). Second consecutive clean run; intermittent Java cause remains unresolved. Undersized draft deck rejection and subsequent valid submission verified at c6e3fdc48a393b217820471a5ca9c306401687625145e4f893b12f16910da179 (integration run 47313744045, 96/96, no diagnostics). Third consecutive clean run; intermittent Java cause remains unresolved. Draft copy-limit rejection verified at 10d80485cebaee380eee9301a234c8cf2c16d98726083ee6c56d66683ae54d88 (run 47314405900, 98/98, no diagnostics). Command-legality scenarios verified for tested commands; broader internal invariants not independently proven. Run 47315341101 at 1cdeb3a6dd7d4b767c7acd2fa1b5c351f6d0c1bb761d1268fa75d3cc15238672 passed 104/104 functional assertions but failed exception gate: MatchRecorder.snapshot called by Stack.resolveStack after writer closure. Detach recorder on close, skip ordinary updates after terminal state and stop stack resolution after termination. Extend replay regression with in-flight close and late update/history checks. Verified at 12a087bce499e15c64d31709306ab8c947940b54d474ac533ba036ec3945c40b by integration run 47316006399 (104/104, no diagnostics) and server run 47316006369 (140/140). Added independent pending-decision concession regression requiring match registry removal, worker and both clock termination, exactly-once outcomes and rejection of subsequent mutation; verified at 702c7e435d03c14897989865775a265718676e94ada5f18050fc7d378a16bbed (integration 47316638684, 104/104, no diagnostics; server 47316638689, 141/141). Draft registry retention review found unguarded missing-draft callbacks; added null-safe routing and regression for stale connection/pick/replay/close callbacks. Verified at 6346f0bb37a9ef9f1a9377b261a2c2a5082f655f060c4f0dde1b229c7bf63339 (integration 47317767485, 104/104; server 47317767561, 142/142; no diagnostics). Added detached draft transport polling owned by GameState after node destruction, with existing five-second deadline and reconnect/destruction integration checks; Run 47318530366 at 3125a054e6ed8131fc19bc9038655625fec6c7815518bbec40a2b64cf5e0aa10 passed 106/106 but logged two freed lambda capture errors. Capture stable instance ID instead of destroyed node and gate client runtime errors in full output; add regression test. Clean verification completed at 7ca7941ab9f2f0035fe1d9cfebda473cf7dd859ddf2417e41e807be623c28bb4 (integration run 47319028509, 106/106, seven diagnostic regression tests, no client runtime errors or server exceptions, 85s end-to-end). Draft retention unchanged because approved guide does not specify expiration or reuse policy. Command-legality coverage verified for tested malformed, illegal phase, selection and draft deck commands; not a proof of all internal invariants. Intermittent Java cause remains unresolved. Minimum successful assertion count 42. Minimum successful assertion count 40. Minimum successful assertion count 37. Minimum successful assertion count now 34. Raised minimum successful assertion count to 32 to reject incomplete smoke paths. Client regression is temporarily manual-only per user direction. Fixed file URI redaction leak observed in prior report; historical published report may retain runner path fragments. The connection-alive diagnostic is now asserted on successful paths too. Preserve fixed numeric diagnostic summaries during redaction. The verified smoke test covers profile login, collection retrieval, AI constructed matchmaking, authoritative match connection/snapshot, player/opponent identity, concede handling and basic socket cleanup. The separate second AI match now reaches a natural terminal result. PVP, draft, malformed/illegal commands and scoped lifecycle/teardown coverage are verified as documented above. No production services or endpoints are used.

- [x] Verify automated local Jetty/Godot backend environment against a revision-matched report.
- [x] Test profile/session establishment, collection retrieval, matchmaking and game initialization.
- [x] Test player-versus-AI match progression and terminal result handling.
- [x] Test player-versus-player complete matches.
- [x] Test draft progression and deck submission.
- [x] Test malformed and illegal commands without state mutation.
- [x] Test disconnect, reconnect, termination and resource cleanup.
- [x] Publish revision-matched, sanitized integration results in CI.

Completion: all eight scoped acceptance criteria verified. Latest integration 106/106 at 7ca7941ab9f2f0035fe1d9cfebda473cf7dd859ddf2417e41e807be623c28bb4; latest server regression 142/142 at 6346f0bb37a9ef9f1a9377b261a2c2a5082f655f060c4f0dde1b229c7bf63339 (run 47317767561); subsequent changes are client/diagnostic-only. Seven diagnostic tests passed as workflow prerequisite. Draft record expiration/reuse policy is unspecified and unchanged; historical intermittent Java null pointer not conclusively diagnosed. No claim of exhaustive internal invariants or full graphical/client regression at final revision; client regression remains manual-only. No deployment or infrastructure changes.

## Goal OMEN-CLIENT-004 — Client simplification follow-up

Status: planned. Priority: unassigned; do not interrupt ENGINE-001.
Dependency order: CLIENT-003 and QA-001 (complete); independent of engine work except shared interfaces.
Scope: behavior-preserving Ponytail audit follow-up at 00822d48. Keep completed CLIENT-003 closed.
- [ ] Consolidate SelectionState list/discard popup initialization.
- [ ] Simplify GameState action availability checks and remove obsolete commented localhost configuration.
- [ ] Evaluate removal of SocketTransport.connect_peer pure delegation wrapper while preserving endpoint lifecycle.
- [ ] Simplify SoundEffects ID mapping and membership loops using native Array.map/any where supported.
- [ ] Verify call sites and preserve existing headless, graphical, audio shutdown and live integration acceptance.

## Universal engineering completion criteria

Preserve approved gameplay, card text, visuals and protocol semantics unless explicitly authorized otherwise. Review affected tests before implementation; never weaken assertions. Record commits, expected revisions, workflow IDs, exact results and remaining blockers. Resolve implementation-related failures before closing goals. No deployment or production infrastructure changes without explicit approval. Select the highest-priority authorized actionable milestone, verify it and update the goal record before proceeding.

## Goal OMEN-AGENT-001 — Autonomous development agent

Status: cancelled by user request. Agent source and template removed from main; no service deployment was performed. Do not resume this goal without explicit approval.

## Goal OMEN-AGENT-002 — SSO-based development orchestrator

Status: cancelled by user request. Agent source and configuration template removed from main. Do not resume agent development without explicit approval.

Result-aware incremental CI implemented for triggered client, server and integration workflows; three new selector tests. Ledger status and revision comparisons prevent reuse of missing, failed or invalidated baselines. Server full-baseline approach is conservative; workflow-level retry triggers and environment fingerprints remain open. Verification pending.

Result-aware CI: ac6be04 verified server 144/144, graphical all seven suites, integration 106/106, eleven selector prerequisites. Environment fingerprint column added to all three publishers; old or incompatible hashes invalidate reuse. Twelfth selector test added. Workflow-level gating remains pending; no runner or headless policy changes. Verification pending.

Verified 0e41bb8: server 47343091301 144/144, graphical 47343091119 all seven suites, integration 47343091113 106/106; twelve selector prerequisites and twelve fingerprinted ledger rows verified. All main pushes now evaluate a lightweight gate on the assigned runner; skip expensive verification only for compatible successful historical results and explicitly unrelated paths. Missing or failed evidence forces execution. Manual dispatch unchanged. Thirteenth selector test added. Gate execution and narrow reuse pending verification.

0e22a47 gate execution and thirteen selector prerequisites verified; integration failed with null playable property in ClientActions.playCard. Added early legality guard and rejection regression; verification pending. No-op and narrow reuse remain pending.

Client impact gate sequencing correction: graphical verification explicitly depends on impact_gate and skips only on reuse=true; failed gate falls back to verification, cancellation does not start tests. Manual headless remains independent; manual graphical bypasses skipped push-only gate. Verification pending.

Verified b97d895 gate sequencing from job timestamps: server 47346908027 gate ended 13:45:41, verify started 13:45:44; graphical 47346907994 gate ended 13:46:34, verify started 13:46:37; integration 47346907974 gate ended 13:45:41, verify started 13:45:44 UTC. All verification and publication jobs succeeded; headless skipped; three labels confirmed. Documentation-only evidence update exercises corrected no-op gate. Narrow reuse remains pending.

Verified c638afa documentation-only reuse: server 47347704046 10s, graphical 47347703973 10s, integration 47347704102 11s; all expensive jobs and publishers skipped, thirteen ledger rows unchanged. Correct historical dependency comparisons to ignore explicitly unrelated root documentation so intervening milestone updates do not invalidate narrow selection. Fourteenth selector regression added. New baseline and narrow execution pending.

Verified cc33369: server 145/145, graphical 259/259 plus 107 live, integration 106/106 with no diagnostics; fourteen selector prerequisites. Workflow timings [{"id":47347937623,"seconds":122,"conclusion":"success"},{"id":47347937713,"seconds":99,"conclusion":"success"},{"id":47347937578,"seconds":201,"conclusion":"success"}]. Isolated audio regression adds repeated turn snapshot silence assertion; expected narrow audio selection with historical rows retained. Production Java experiment deferred until publication.

Verified c2b5daa: server 47348784181 and integration 47348784009 reused historical cc33369 results in 10s each; graphical 47348784004 passed all seven suites in 180s, audio 34/34, live 107/107. Initial push-range selectors still included root documentation, causing full fallback before historical comparison. Filter root documentation in all three initial selectors and add regression coverage. Production Java narrow exercise deferred until corrected selector baseline.

Verified 9e3aa32: server 145/145, all seven graphical suites, integration 106/106 without diagnostics; fifteen selector prerequisites. Timings [{"id":47349489957,"seconds":100,"conclusion":"success"},{"id":47349489707,"seconds":133,"conclusion":"success"},{"id":47349489764,"seconds":201,"conclusion":"success"}]. Audio-only test change adds repeated study snapshot silence assertion; root documentation updates included. Expected audio-only selection, mandatory live integration, server/integration reuse. Production Java experiment follows after publication.

Verified e646352 narrow graphical run 47350633874: audio 35/35, live 107/107, 120s versus 201s full baseline; server 47350633958 and integration 47350633918 reused in 10s each. Nine ledger rows retained, four updated, headless skipped. Production-only DraftAi UUID import cleanup exercises mapped Java selection without changing behavior or selectors. Historical server baseline 9e3aa32 predates isolated audio test; server historical selector may conservatively fall back to full because it does not yet exclude unrelated client test paths. Verify actual selection before claiming narrow reuse.

Verified 04a0cf9: server 145/145 full coverage selected_tests=[], graphical all seven suites passed, integration 106/106 no diagnostics. Timings [{"id":47351207634,"seconds":200,"conclusion":"success"},{"id":47351207668,"seconds":124,"conclusion":"success"},{"id":47351207578,"seconds":101,"conclusion":"success"}]. Historical draft ledger row retained. Server historical comparison included unrelated client audio test, causing full fallback. Share existing server gate unrelated-path boundary with initial and historical server selectors; add sixteenth selector regression. Narrow Java execution still pending.

Verified b16a0a0: server 145/145, graphical all seven suites, integration 106/106 no diagnostics; sixteen selector prerequisites. Timings [{"id":47352502180,"seconds":133,"conclusion":"success"},{"id":47352502479,"seconds":99,"conclusion":"success"},{"id":47352502093,"seconds":212,"conclusion":"success"}]. Historical draft row retained. Isolated DraftAi production comment clarifies zero-based round sentinel and exercises narrow Java selection without changing behavior or selectors. Expected DraftAiTest and GameServerDraftQueueTest; verify report and retained full baseline before further implementation.

Verified 2cdbadb: selected server DraftAiTest and GameServerDraftQueueTest 6/6 (47353302880,44s); graphical 261/261 plus 107 live (47353302874,215s); integration 106/106 (47353302797,137s), no diagnostics. Fifteen ledger rows; full server b16a0a0 and historical draft retained. Narrow production and client selection verified. Resume live graphical evidence: retain production board on existing authoritative socket through first verified turn change and require live_board_turn PNG alongside live_board_hand. No new assertion count; existing turn assertion gates capture. Visual review and architecture extraction pending.

Verified b2066cc graphical 261/261 plus 107 live (47354157794,219s), integration 106/106 no diagnostics (47354157800,126s), server workflow 47354157815 success 100s. Twelve evidence files published. Retrieved both live PNGs via base64 and visually inspected 960x540: board and HUD visible, no loading overlay, hand grows from five to six cards, lower card portions clipped, phase/sidebar appear unchanged; full visual acceptance pending. Added live authoritative hand hover, forced native drag and cancellation checkpoints using production helpers, five additional graphical live assertions expected (112 total); required publication. Interaction is programmatically initiated, not physical pointer input or legal card play. Architecture extraction follows verification.

User requested larger implementation batches before testing again. Added authoritative first draft offer presentation using production Draft scene with transport lifecycle overridden; capture live_draft and assert candidate count. Added bounded live hover GIF using existing frame helper and required publisher acceptance. Extracted snapshot damage-event derivation into BoardDamageEvents.gd; board retains tween scheduling and rendering. Existing damage regression remains unchanged. Combined verification pending; expected 113 live graphical checks. Prior hover/drag revision not yet independently verified in this iteration. Legal play, nonempty combat, terminal presentation and further architecture work remain open.


Diagnostic and correction for expected revision 38e31605a2ecb33544f9d7b1ed8b3fc2034c38feb784d486676f3887b502057a: graphical run 47359207151 and full integration run 47359207071 both reached all gameplay scenarios but failed the single assertion `live_blitz_ready` (graphical 124 checks/1 failure; integration 117 checks/1 failure). The test read `get_canAttack()` immediately after resolving a paid Stormtrooper play while the match was still in MAIN_BEFORE/MAIN_AFTER. Server source confirms `Damagable.canAttack()` delegates to `Checkers.canAttack()`, which is true only when the active player has ATTACK phase priority; Stormtrooper is a Blitz Unit. Corrected the regression to assert the same authoritative readiness flag when the test driver reaches ATTACK phase, before submitting the existing nonempty attack. The original assertion ID and attack/submission/acknowledgement assertions remain. Correction committed in the next revision; revision-matched verification pending. Server workflow 47359206983 correctly selected no Java tests for this Client/tests-only change; its latest report remains the prior successful baseline, not a new run result.

Verified 6340075701e4fbfd20c56e7a832cbb578feb42e666a7993e6a745d33269c7300: backend 47367264855 117/117; graphical 47367264958 standard 261/261 and tutorial passed, live 113/117 failed study candidate and three dependent combat assertions. Actual live_board_hand PNG inspected: opponent has first turn, human has response priority and zero essence; hand faces clipped. Drive legal phase commands to human-owned MAIN_BEFORE before study, adding live_own_main assertion. Preserve prior assertions. Remaining visual evidence inspection incomplete (batch retrieval RPC error); clipping requires follow-up layout review. Verification pending.

At 85c6a070701b09b93213dd9cd504a7d6313b27593c7969096739457ea788dec8, graphical 47368426900 passed 261 standard and 125 live checks; integration 47368426939 passed 118 functional assertions but failed exception gate: lethal Trample damage to player enters card-controller overflow branch in Damagable.receiveDamage. Restrict overflow to card recipients and add lethal player damage regression. Actual live_board_hand PNG still shows half-height hand clipping; increase player hand container to full card height. Visual acceptance remains pending; other captures not yet inspected. Verify both changes.

User clarification: the player hand's half-height resting allocation is intentional and is not a UI bug. Supersedes earlier clipping diagnoses and the full-height change in c7d7fc4. Restore the half-height allocation and preserve it in future visual audits. The lethal Trample fix and regression remain unchanged; visual acceptance and revision-matched verification remain pending.

At 24985c7fadfb0798a8012e616bcfff9105ebecf926501899b9485bfc1072c78a, graphical 47370280382 passed 261 standard and 125 live checks, integration 47370280060 passed 118/118 with no diagnostics; server 47370280105 failed 1/146 in NewCardsIntegrationTest. Sanitized report lacks method-level failure details. Source review identifies asynchronous gameEnd when called outside match thread; run lethal damage on match control executor and await completion before unchanged health and terminal assertions. Diagnosis pending verification. Approved half-height hand unchanged. Visual audit pending.

Verified e82c1429cbcb13aa8033d92a7621630dd9d54114d7d70a15bb060c32ed55d30f: server 47371447493 146/146; graphical 47371447547 passed; integration workflow 47371447598 successful with historical 24985c7 baseline 118/118. All 17 PNGs visually inspected and both GIFs retrieved/rendered, but individual GIF frames not independently decoded. Resting half-height hand approved. Drag previews clipped at upper-left in synthetic captures; position synthetic pointer inside viewport before force_drag. Paid play capture overlaps phase bar during movement; wait for movement duration before capture to distinguish transient animation from settled layout. Turn capture also shows cards overlapping opponent HUD; investigate settled placement next. Tutorial step 14 panel slightly overlaps phase bar. No production layout change yet. Visual acceptance remains open.

At 121e8e38bd0e26201cf3b0b754134618a6d1fba0d313c89275b30f8a79cc9852: graphical 47372883277 passed 261 standard and 125 live; visually verified both drag previews fully visible and settled paid play no longer overlaps phase bar. Integration 47372882909 failed rejected_replay_equal (117/118), no server diagnostics. Added non-sensitive field equality diagnostics on mismatch, preserving strict byte equality; cause not yet established. Server historical 146/146. Remaining 14 PNGs and individual GIF frames not reviewed at this revision. Half-height hand remains approved.

Verified 284c7a5ef4e2dcf2c831d1a78a28145c6a7836063fb415a3d63b74ae53725fc4: graphical 47374066743 125 live and standard passed; integration 47374066850 118/118, strict replay passed, intermittent cause unresolved; server historical 146/146. Retain diagnostics. Add human terminal overlay using existing panel, extract result text helper, retain live board through concession and assert/capture defeat. Decode published GIFs on runner into individual PNGs and require eight frames per sequence. Visual inspection of prior revision incomplete; new evidence pending. Half-height hand unchanged.


Replay regression diagnosis at 55384f106117a2ebe2be12e14656e32b0a1101ef43995b52f7a330fc49f1b78f: server tests passed 146/146, but backend integration (118 checks) and graphical live integration (126 checks) each had one failure: `rejected_replay_equal`. Field diagnostics showed stable phase, active player, turn and opponent state; only the active player's serialized snapshot/time differed. The test compared reconnect replay with the snapshot from before an illegal phase command, although the server correctly refreshed that player's snapshot while rejecting the command and pausing/restarting its clock. Corrected the test to await the post-rejection snapshot and retain strict byte-for-byte equality against that exact last server update. Revision-matched verification pending.

At c254c6d90e08830080022fe9bf12f9e6426072752d2ca7b30557eed19f145127, graphical 47379976395 failed import and integration 47379976399 executed zero assertions due to phase_after being declared inside the conditional block but referenced outside it. Server report remains historical 146/146. Hoist the declaration, retain refresh and strict replay assertions, guard null state and correct assertion wording. Verification pending.

Verified cc57f8be42da9987232f132834f46c04ded14785567a7e0fede94987b177f0aa: graphical 47380992367 passed 261 standard and 126 live assertions; integration 47380992357 passed 118/118 with no diagnostics; server historical 146/146. Strict replay regression resolved. Published 36 evidence files, including 16 decoded frames. Visually inspected all 16 frames: live hover 00–07 shows no discernible lift; tutorial 00–01 shows card resizing, remaining frames settled. Inspected live_board_turn (opponent card temporarily in sidebar), live_card_hover (card still largely below viewport), live_terminal (readable defeat overlay). Remaining 15 standalone PNGs and original GIF timing not independently inspected due to connector RPC failures. Visual acceptance remains open. Preserve approved half-height resting hand. Next actionable milestone: investigate actual hover presentation and capture timing before modifying production layout; authentication contract remains unspecified.

Completed standalone PNG inspection for cc57f8b: all 18 reviewed across two turns. Synthetic and live hover show subtle lift consistent with existing 16-pixel regression (8 pixels at 960x540); preserve production behavior. Both drag previews fully visible; live restoration and paid play appear correct; combat shows tilted attacker; live draft includes Deployment Truck placeholder art; menu and draft layout readable; tutorial step 14 panel overlaps phase bar slightly. Live turn sidebar card placement remains to investigate. All 16 decoded frames reviewed previously; original GIF timing not independently verified. Capture live hover frame 00 before triggering hover, then frames 01–07 with existing helper; strengthen live assertion to require settled 16-pixel lift and unchanged neighboring slot. No production layout changes. Verification pending.

Verified a7406c86f74072f291eee8294d85653bac47fb8641032a59349f496e1dcb567d: graphical 47383811536 passed 261 standard and 126 live checks; integration 47383811529 passed 118/118, no diagnostics. All eight new decoded hover frames inspected: frame 00 resting fan, 01–07 raised/upright first card; subtle approved lift retained. Turn capture previously taken immediately after authoritative turn change, while CardMovement ghosts may still travel from stack; wait for empty motion map and assert settlement before capture. Reduce tutorial coach vertical spacing from 8 to 4 design pixels and add step-15 clearance regression relative to center seam (16 design pixels). No resting hand or gameplay changes. Actual settled opponent placement and tutorial clearance pending verification. Expected graphical live 127 checks; backend unchanged.

At 0b90e3e301602bcc52ea3d4e8daa89de8616ad60e3f7c605a9a986faafad4a22, integration 47386118497 passed 118/118; graphical 47386118425 passed 261 standard and 127 live checks but tutorial clearance failed at step 15. Source inspection reveals PlayAreaSeparator is hidden and not the rendered phase bar; measure actual GamePhaseIndicator instead, retaining 16-pixel clearance and capturing checkpoint before assertion for diagnosis. Step 11 screenshot shows improved spacing. Settled turn screenshot still shows two opponent cards near/in sidebar; prior wait captured movement reference once and could miss deferred creation. Yield one frame and resolve movement reference on every poll. Stack sidebar may legitimately contain a pending card; actual authoritative zone and settled placement still require review. No production changes in this correction; architecture extraction deferred until graphical verification. Expected 127 live and 118 backend checks.

User scope clarification: tutorial development, tutorial-specific defects and architecture separation are deferred until future tutorial reimplementation. Keep existing tutorial assertions and report failures separately; do not block unrelated work or claim overall graphical pass. At 1982505129c8c7ea7ee3eb84331af3df46db71653801f8c65cb9d3967ca7515d, graphical 47387252765 passed 261 non-tutorial and 127 live checks, tutorial clearance failed; integration 47387252802 passed 118/118 with no diagnostics. Live turn screenshot still shows card overlapping opponent HUD. CardMovement impact ghosts are not tracked in motions; require empty overlay as well as empty zone motion map before capture. Extract pure battlefield unit/asset partition into BoardZones.gd, preserving order and classification; existing zone regression retained. No tutorial files modified. Verification and authoritative placement review pending.

Verified becf2044bfa39650feab91fc877e65159a0af53e7813412c78a689181f3cc9ac: graphical 47388992939 passed 261 non-tutorial and 127 live checks; integration 47388992847 passed 118/118 with no diagnostics. Tutorial failure remains deferred. Settled turn screenshot no longer overlaps opponent HUD; full-size sidebar card appears consistent with stack but authoritative identity not yet verified. Add live stack identity/order assertion and extract pure zone serialization signature into BoardZones, preserving existing cache semantics. No tutorial changes. Expected 128 live checks; verification pending.

Verified 9ed5dd40775c7e540f4a7350f00627076c0699d1ba32775cc910851968e2c3c9: graphical 47393861804 passed 261 non-tutorial and 128 live assertions including authoritative stack identity/order; integration 47393861662 passed 118/118 with no diagnostics. Settled turn PNG inspected: sidebar stack card no longer overlaps opponent HUD. Accept scoped settled turn and hover checkpoints; broader graphical acceptance remains open (not all current revision images reviewed). Tutorial failure deferred. Extract unchanged-zone reference refresh into BoardZones, preserving duplicate/reverse ordering and cache preconditions; existing incremental and stack tests retained. No tutorial changes. Verification pending.

Verified ced039e7cceace30b778f04be3e7ea8d517b13801acb5c3e7e080cbaee7a1b67: graphical 47396920792 passed 220 reported standard non-tutorial assertions and 128 live checks; sound and draft suites absent, not current passes. Integration 47396920749 passed 118/118 without diagnostics. Tutorial failure deferred. Extract zone reconciliation into BoardZones (cache remains board-owned) and destination enumeration into BoardMotionPlan, preserving traversal and animation execution order. Existing regression coverage retained; verification pending. No tutorial changes.

Verified 8cccd9bbb0e3912b0eb64b2a0ff679443fdca1591aa5469d9e6a4e7b3b746232: graphical 47398900101 passed 220 reported standard non-tutorial and 128 live assertions; sound and draft suites absent. Integration 47398900207 passed 118/118 with no diagnostics. Tutorial failure deferred. Extract movement origin collection and lifecycle reconciliation into BoardMotionPlan, preserving traversal, cancellation, refresh, lazy layer creation, duration and animation order. Board retains layer ownership and fallback hover-aware geometry. Existing regression coverage retained; runtime verification pending. No tutorial changes.

Verified e650c90d238d423d3f25a79b1989da6f28172924491d6e211dbec55a4006d647: graphical 47401555552 passed 220 reported standard non-tutorial and 128 live assertions; sound and draft absent. Integration 47401555645 passed 118/118 without diagnostics. Tutorial failure deferred. Extract damage scheduling/dispatch and phase chip rendering into BoardDamagePresentation and BoardPhasePresentation, retaining board-owned tweens, callbacks, colors and timings. Damage cache assignment now follows synchronous scheduling rather than preceding it; callbacks remain deferred. Existing coverage retained; verification pending. No tutorial changes.

Verified 630470375cc66e109c0da51db94b33377460b0b7aed724ca1aff629c41e794f0: graphical 47403278001 passed 220 reported standard non-tutorial and 128 live assertions; sound and draft absent. Integration 47403278050 passed 118/118 without diagnostics. Tutorial failure deferred. Extract viewport HUD layout into BoardHudLayout and turn arrow updates into BoardPhasePresentation, retaining numerical geometry, half-height hand, overlay deferral, shortest-path rotation and board-owned tweens. Existing regression coverage retained; runtime verification pending. No tutorial changes.

Verified 11351d06d920391e0453b309290c17aa7bd4cc3e9a930681330c8fa8682dd01b: graphical 47406429982 passed 220 reported standard non-tutorial and 128 live assertions; sound and draft absent. Integration 47406429904 passed 118/118 without diagnostics. Inspected revision-matched board_hand and live_board_turn PNGs: approved hand, phase bar and HUD placement consistent; scoped HUD acceptance, not pixel equivalence. Tutorial failure deferred. Extract player information synchronization and clock formatting into BoardPlayerPresentation, retaining board-owned cache, update ordering and clock state. Existing coverage retained; runtime verification pending. No tutorial changes.

## Goal OMEN-CLIENT-CURSORS-001 — Custom cursor integration

Status: complete — automated graphical/integration acceptance verified and user confirmed all seven native cursor visual acceptance checks. User supplied six PNGs in Client/assets/ui/cursors. Register native cursor shapes and hotspots globally, use existing card targeting and drag eligibility for presentation, and preserve gameplay and protocol. Added nine regression assertions covering texture bounds, hotspots and cursor state selection. Verify graphical and integration reports; native OS cursor appearance requires visual/manual inspection. No artwork edits or deployment configuration changes. Tutorial fixes remain deferred.

Cursor verification at 9ccb4fa3: integration run 47419754949 passed 118/118 (64s); graphical run 47419755009 failed import (27s), six cursor PNG preload errors prevented autoload compilation. No cursor assertions executed. Replace compile-time PNG preloads with runtime texture loading; preserve all nine assertions and report missing textures. Verification pending.

Cursor import correction evidence: integration 47420800239 at 5afdff70 passed 118/118, 79s; graphical 47421151542 at subsequent documentation revision 142b795b passed import, 278 non-tutorial checks (57 card UI including nine cursor assertions), 128 live checks. Tutorial step-15 failure remains deferred; new texture shutdown diagnostics require cursor lifecycle correction. Batch: unregister native textures on autoload exit, track registered shapes and add three assertions for registration and native viewport drag/cancel transitions. Verify combined revision; actual OS cursor appearance remains manual acceptance.

Verified lifecycle batch at ab3a54c74ccd4b5c04deffeca4c75504c149292a3ccf1c96062c3237995b65e8: graphical run 47422263439 passed import, all 281 non-tutorial assertions (60 card UI including all 12 cursor assertions), 128 live checks; integration run 47422263220 passed 118/118 with no diagnostics, 74s reported duration. Native registration tracking and viewport drag/cancel assertions passed. Prior texture RID and RenderingServer shutdown diagnostics absent from the tutorial failure log. Deferred tutorial step-15 failure and two ObjectDB instances/one resource at exit remain. Native OS cursor appearance, exact displayed shape during drag and hotspot alignment have not been visually verified; manual acceptance remains open. Do not mark goal fully complete until that evidence is obtained. No additional runtime changes warranted by these reports.

Final acceptance: user confirmed all seven manual visual checks (default, pointing, grab, drag, eligible target, forbidden and hotspot alignment). OMEN-CLIENT-CURSORS-001 complete. Resume OMEN-CLIENT-003 under the increased implementation batch-size policy; tutorial fixes remain deferred.

Incremental CI audit (CLIENT-003): recent board helpers covered by existing board mapping; shared transport, cursor autoload and monolithic regression harness correctly retain full client fallback. Headless job is manual-only and full; graphical historical evidence is not used by its reachable dispatch path. Optimise known documentation-only client diffs to select only failed/missing/invalidated historical suites, retain full fallback for empty/unknown ranges; allow integration gate reuse for exact standalone regression scene/script changes (integration_smoke uses separate entry point and VisualEvidence remains shared). Added three selector test methods. Verification pending. Harness separation remains a future scoped optimisation.

Verification at 70f97b02: graphical 47428341312 failed import; integration 47428341297 failed with zero checks due to GameBoard parse dependency. BoardCardGeometry.card_center incorrectly typed board as Control although GameBoard extends Node2D. Correct parameter to common CanvasItem base, preserving geometry calculations. Isolate compilation correction before harness separation. Selector test execution not independently confirmed. Verification pending; tutorial fixes deferred.

Verified at 8d72f583: graphical 47429248308 passed import, 285 non-tutorial assertions and 128 live checks; integration 47429248472 passed 118/118. All seven suites selected after failed baseline; selector prerequisite passed by workflow progression (19 methods, no separate published count). Tutorial failure deferred. Harness separation batch: extract four isolated suite bodies into suite_*.gd scripts, retain shared fixtures, dispatch, completion and assertion reporting in regression.gd; exact selector mappings and integration gate reuse for isolated scripts, full fallback for shared or unknown paths. Preserve 285 runtime assertions and add twentieth selector method. Verify full migration revision, then demonstrate narrow selection on a subsequent isolated test change. No deployment.

Harness separation verified at c22f1489: graphical 47430278882 passed all 285 non-tutorial assertions (35 incremental, 39 movement, 60 card UI, 8 draft), 128 live checks; integration 47430278744 passed 118/118. Selector prerequisite passed by progression, 20 methods not separately reported. Narrow selection exercise: four additional assertions in suite_draft_builder.gd for repeated quantity changes, identity, ordering, unaffected quantities and restored limits. Only isolated test and GOALS.md changed. Expected draft 12 checks plus failed tutorial rerun, other five suites historically reusable subject to compatibility; live integration mandatory, standalone integration eligible for reuse. Verify actual selection and ledger before claiming savings. Tutorial fixes deferred.

Incremental selection verified at 12f68a69: graphical 47431340935 selected only tutorial_flow and draft_builder; draft 12/12, live 128/128, tutorial known failure. Ledger retains five successful suites at c22f1489 with identical environment fingerprint. Integration gate 47431340959 and server gate 47431340898 succeeded with verify/publish skipped. 289 non-tutorial assertions across current and compatible historical evidence, not a fresh full pass. Next board synchronization batch: extract player zone projection into BoardZones, retain callback order and hidden opponent hand semantics; three isolated incremental assertions. Board production mapping selects five board suites; shared fallback unchanged. Verification pending.

Verified at 0886cf38: graphical 47432220733 selected expected five suites, 245 current non-tutorial checks plus 47 compatible historical (292 total), incremental 38/38, live 128/128; integration 47432220703 passed 118/118; server 47432220697 verified and published. Inspected live_board_hand and live_card_play captures: hidden opponent backs, public hand and played square unit visible; no obvious zone projection defect. Tutorial failure deferred. Next presentation batch delegates clock label projection and cached text updates to BoardPlayerPresentation, preserves board snapshot ownership and callback order; three isolated incremental assertions. Expected five-suite selection, 41 incremental and 295 cumulative checks. Verification pending.

Verified at c0609910: graphical 47433115558 selected expected five suites, 41 incremental, 248 current non-tutorial assertions plus 47 compatible historical (295 total), live 128/128; integration 47433115559 passed 118/118; server 47433115678 verified/published. All impact gates succeeded. Inspected live_board_turn and live_terminal PNGs: board and player panels visible, defeat overlay legible; clocks not independently visually established. Socket lifecycle and draft reuse/reduced polling criteria complete. Remaining acceptance: manual full headless and graphical run on final revision, remaining board architecture scope review and tutorial deferrals. Manual workflow dispatch not exposed by current connector; do not change automatic headless policy or claim full acceptance. No deployment.

Final dual-renderer acceptance at ef6e4798b67751da287471e30b72a1086385b247ccfe3fe059de0226e21ce360, manual run 47434343980: all seven suites executed in each mode; graphical 295/295 non-tutorial assertions and 128/128 live checks; headless 294/294 non-tutorial assertions and 118/118 live checks. One-check difference confirmed in suite_card_ui_controls.gd: loading-overlay visibility assertion runs only with OMEN_EVIDENCE_DIR set. Both modes fail deferred tutorial step 15; headless exit reports five ObjectDB instances/two resources, graphical two instances/one resource, causes unverified. Non-tutorial architecture scope accepted; combined graphical evidence criterion remains open for deferred tutorial and any remaining capture review. No runtime changes in closure commit, no deployment.

ENGINE-001 zone batch: confirmed redraw returns hand cards via raw deck.addAll without updating zone, and possessTo inserts extracted card without setting destination zone. Correct redraw via Deck.putToBottom and set possession destination metadata, preserving ordering/shuffle and existing lifecycle semantics. Two regression methods exercise repeated redraw and possession with stable-zone UUID uniqueness, controller membership and lookup identity checks. Expected server 149 tests; shared production changes retain full verification. Resource audit: raw removeEnergy can underflow if callers fail to validate; do not impose global clamping until cost/debt callers audited. Separate owner and resolving-card invariants remain open. Verification pending. Security/tutorial deferred; no deployment.

ENGINE-001 zone batch verified at 788b65a6: server 47437746476 149/149, graphical 47437746562 295 non-tutorial and 128 live, integration 47437746598 118/118. Next resource ordering batch: Turns.newTurn drew before refreshing essence contrary to approved refresh-before-draw order. Move existing refresh ahead of draw, retain opening draw exception and terminal guard. Two EffectOrderingTest methods cover refresh ordering and nested additional-cost context exception unwinding. Expected 151 server tests. Debt is approved design but not implemented in inspected Player/Turns; do not claim repayment support. payAdditionalCosts is a depth marker with finally, not rollback; target groups validated independently, overlapping consumptive costs and callback failures require further audit. Card has controller but no live independent owner field (owner reference commented out); ownership design remains open. No global resource clamp or protocol changes. Verification pending; security/tutorial deferred.

Tutorial repair resumed by explicit user request. Latest available graphical report 47437746562 at 788b65a6 confirms step-15 clearance failure and two ObjectDB/one resource exit diagnostics. Coach content previously imposed unbounded minimum height; introduce vertically scrollable content and cap panel height at phase-bar clearance, refit on content/viewport changes, reset scroll on step change. Extend clearance check to every step while preserving original step-15 assertion and all lesson progression checks. Tutorial-only impact mapping retained; no simulation redesign, security changes or deployment. Engine batch 879a6fa3 remains separately pending verification. Acceptance: all 45 steps in both renderers, inspect actual captures and investigate remaining shutdown diagnostics. Verification pending.

Tutorial layout verified at cf484ade: graphical 47439077696 completed 45/45 steps across nine chapters, all clearance checks, zero assertion failures; only tutorial selected. Actual step-14 and step-17 PNGs and decoded transition endpoints 00/07 inspected: coach clears phase bar, instructions visible, unit transition settles into square battlefield card. GIF timing and intermediate frames not independently reviewed. Shutdown still reports seven ObjectDB instances/two resources despite exit 0. Next isolated test lifecycle batch explicitly closes global connections, frees tutorial scene, drains deferred frees and checks cleared match state on success and failure. This is a teardown correction attempt, not a confirmed diagnosis of all leaks. Preserve all assertions. Verify clean shutdown and then manual dual-renderer acceptance. Security deferred; no deployment.

Tutorial teardown verified at 2d506534: graphical 47440193801 passed 45 steps, clearance and global state cleanup; seven ObjectDB leaks/two retained resources unchanged. All eight decoded transition frames inspected, settled unit and guidance arrow visible; GIF timing not independently verified. Diagnostic batch enables verbose Godot only for tutorial in both renderer jobs, retains bounded leaked class names and repository script paths in existing sanitized log publication, and makes tutorial shutdown leaks fail acceptance instead of silently passing. Workflow change conservatively invalidates full client selection; no selector narrowing. No production lifecycle changes until actual leak identities are available. Security deferred; no deployment. Verification pending.

CLIENT-003 diagnostic verification at 4741e5f0: graphical run 47441281557 published a failed report (45 tutorial steps, zero assertion failures, exit 0; two AudioStreamWAV and five AudioStreamPlaybackWAV leaked). Publisher intentionally fails on failed acceptance. Audio lifecycle batch adds explicit idempotent shutdown release, guards released players, exercises all eight stream releases and post-release silence in audio regression, and drains mixer before tutorial exit. Existing reset behavior and leak detection retained. Expected nine additional audio assertions; existing shared SoundEffects selector selects six suites, mandatory live integration retained. Runtime and visual verification pending; no deployment.

CLIENT-003 verification at 4fb01b29: graphical 47446500832 failed import (32s) due to duplicate local player declaration in sound_effects.gd:118; no runtime assertions or evidence. Integration 47446500874 and server 47446500854 workflows succeeded, matching reports retrieved. Rename loop variable to audio_player without changing assertions or production code. Failed graphical baseline forces conservative selection. Audio shutdown acceptance still pending; no deployment.

CLIENT-003 audio shutdown verified at 25589a78: graphical 47447437032 passed import, six selected suites, 292 fresh non-tutorial assertions (44 audio including nine new), 45 tutorial steps with strict leak gate passed, 128 live checks. Draft not selected. Server and standalone integration gates succeeded in 9s each; latest published reports remain 4fb01b29 (151 server and 118 integration). 35 evidence entries published, including two GIFs and 16 decoded frames; actual visual review blocked by binary retrieval (contents HTTP 400 UTF-8 only; blob UnicodeDecodeError). Final manual full dual-renderer run and independent visual acceptance remain pending. No further speculative audio changes; no deployment.

CLIENT-003 final closure: manual run 47448077285 at 8894d45cb7d633cd2db402df9beec8aa58fc1b97936bc128f395a6794ea284df passed all seven suites in both renderers: headless 303/303 non-tutorial assertions and 118/118 live checks; graphical 304/304 and 128/128 live checks; 45/45 tutorial steps and strict shutdown acceptance in each mode. 36 evidence files published, including two GIFs and 16 decoded frames. Independent visual retrieval failed with HTTP 400 UTF-8-only connector limitation. User explicitly waived visual inspection for this instance and directed goal closure; no claim of visual inspection. General visual policy unchanged. Tutorial reimplementation remains deferred. No runtime changes or deployment in closure commit.

ENGINE-001 resource ordering batch verified by full server report 47446500854 at 4fb01b29 (151/151) and integration 47446500874 (118/118); subsequent full client manual run 47448077285 passed both modes. Next initiative batch: regular study did not reset consecutive passes, allowing an earlier opponent pass plus a later turn-player pass to advance phase despite an intervening study. Reset passCount after all regular study validation, before study effects; preserve initiative and trusted non-regular effect behavior. Two ClientActionLegalityTest methods cover invalid study atomicity, legal study interrupting passes, and trusted study not independently resetting passes. Expected 153 server tests; shared production path retains full server and live client/integration verification. No protocol or deployment changes. Verification pending.

ENGINE-001 initiative batch verified at 87379cb9: full server run 47450365300 passed 153/153, no errors/skips, 92s end-to-end. No automatic client/integration runs for this revision, as directed. Next stack invariant batch: addToStack resets passCount, but replacing a remaining stack item during resolution can leave stack size unchanged; resolver exits with synthetic non-player initiative. Restore turn-player initiative whenever pass count was reset, including same-size replacement. Regression fixture replaces a pending item during resolution, verifies fresh passes and eventual resolution; existing multi-item ordering preserved. Expected 154 server tests. Shared production path retains full server verification; client/integration deferred to closure. No deployment.

ENGINE-001 stack replacement verified at 60ee15c9: full server 47450709799 passed 154/154, 93s end-to-end. Next zone enumeration batch: global getAllFrom enumerated already-shared Stack, Both_Play, Both_Play_With_Players and Players twice. Enumerate shared zones once while preserving per-player zone union and predicate behavior. Add regression covering all four shared zones, filtering and ordinary Play/Hand unions. Expected 155 server tests. Broader getAllCards semantics and resolving-card identity remain separate audit targets; no ownership redesign. Full server selection retained; client/integration deferred to closure.

ENGINE-001 shared-zone enumeration verified at 36203da5: full server run 47451044444 passed 155/155, 95s end-to-end. Next resolving identity batch: getAllCards appended currentlyResolving even after placement into a player zone, duplicating identity and predicate evaluation during after-resolution callbacks. Exclude the extra reference when the UUID is already in either player's zones, retaining lookup of unplaced resolving cards and existing exclusion of pending stack items. Add regression for before/after placement, predicate invocation count, getAllIds and stable identity. Expected 156 tests; full server verification, client/integration deferred. No deployment.

ENGINE-001 resolving identity verified at a94476e2: full server 47451474469 passed 156/156, 92s end-to-end. Terminal batch: reject new event enqueue after ended, stop detached event dispatch between cards/events once terminal, prevent phase advancement after ended and end-turn cleanup after terminal triggers/Last Stand. Two EffectOrderingTest regressions exercise closed match phase/event immutability and terminal trigger stopping later cards. Expected 158 tests. This does not implement simultaneous victory draws or stop individual callbacks within a single card; those remain audit targets. Server-only intermediate verification retained. No deployment.

