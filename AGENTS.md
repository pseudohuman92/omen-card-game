# AGENTS.md — OMEN repository instructions

## Scope and authority

OMEN is a contemporary dark-fantasy collectible card game. This file applies repository-wide. Read the nearest nested AGENTS.md before editing a subsystem, particularly Server/AGENTS.md, Client/AGENTS.md and protocol instructions. Follow their more specific technical requirements; the approval boundaries below apply everywhere.

Before work, read the relevant portions of:
- Guides/omen_cards.json — authoritative approved card definitions, stable IDs, costs, knowledge, stats, keywords, types and exact text.
- Guides/OMEN_Rules_Reference.md — approved gameplay semantics.
- Guides/OMEN_Card_Text_Conventions.md — canonical wording and notation.
- Guides/Implementation/OMEN_Implementation_Guide.md — consolidated implementation specifications and acceptance tests.
- Guides/design_ideas.md — faction identities and design principles.
- Guides/OMEN_Visual_Aesthetic_Guidelines.md — artwork and UI asset requirements.

Latest explicitly approved design decisions supersede historical specifications. The unified guide retains historical patches and duplicated instructions; do not implement obsolete examples merely because they appear there. Resolve card metadata against the JSON and mechanics against the current rules. Source code describes actual runtime behavior, not necessarily approved design. If authoritative sources conflict or a material rule is unspecified, ask the user before inventing a resolution. Do not treat proposed designs as approved.

## Mandatory session bootstrap

When a new OMEN project conversation begins or the user requests continuation of autonomous implementation:

1. Immediately discover and invoke the GitHub connector for `pseudohuman92/omen-card-game`.
2. Retrieve the latest root `AGENTS.md`, `GOALS.md`, current `main` HEAD and applicable nested repository instructions.
3. Identify the active authorized goal, latest implementation revision, verified milestones and outstanding acceptance criteria.
4. Retrieve the relevant verification reports from `runner-reports` and inspect their revision, workflow status and actual results.
5. Resume execution according to the observed state:
   - **Passed:** Record verified progress and implement the next actionable milestone.
   - **Failed:** Diagnose and correct the failure, preserving regression coverage.
   - **Pending:** Provide a fresh manual continuation button.
   - **No outstanding verification:** Immediately implement the next actionable milestone.
6. Complete scoped implementation, regression coverage, commit, fast-forward push and independent publication verification under existing authorization.
7. Continue until verification requires waiting, the goal is complete, the user explicitly stops execution, or a genuine blocker is established.

Do not require the user to restate existing authorization, reconstruct previous conversation context, identify the next milestone or repeatedly instruct the agent to invoke GitHub.

Never substitute an acknowledgement, implementation plan or continuation button for an immediately executable operation. Treat repository instructions and verified goal records as the persistent source of execution state.

Preserve all existing authorization, security, deployment and verification boundaries.

## Authorization and change discipline

- Inspect git status, current branch, HEAD, relevant diffs and any submodule status before editing. Preserve existing user changes; never reset, clean, stash, overwrite or switch branches without permission where doing so could disturb work.
- Keep changes within the requested scope. Design/documentation approval does not authorize runtime implementation. An approved implementation task authorizes scoped commits and fast-forward pushes to main under the autonomous implementation policy below; it does not authorize merges or deployment.
- Outside the autonomous implementation policy, do not commit or push, update remote refs, merge remotely, or publish a pull request without explicit user approval. Never force-push without separate explicit authorization.
- Do not deploy, restart production services, change AWS infrastructure, alter firewall/IAM settings, or run destructive operations without explicit approval. Do not use a live production service for development testing.
- For non-implementation tasks, prepare changes and wait for approval before publication unless explicitly authorized.
- Never expose credentials, SSH keys, tokens, keystores or environment secrets in code, logs or commits. Use a dedicated unprivileged development account and isolated workspace on the local runner.

## Autonomous implementation and verification

The user grants standing authorization for approved implementation tasks: implement the requested scope, commit and fast-forward push to main automatically, provide a manual continuation button after each push, then on user activation retrieve the relevant sanitized reports from runner-reports and verify their revision against the pushed SHA. Diagnose and fix implementation-related failures, then commit, push and repeat the same cycle as many times as necessary until the requested implementation is complete and relevant tests pass. Do not request intermediate approval for these scoped actions. Implementation approval includes adding and running relevant regression tests. Do not weaken assertions or conceal failures. If a report is stale, absent or not yet published, do not treat it as a failure or success. Provide a fresh manual continuation button and retrieve the report again when the user activates it. Repeat until the expected report is available or a genuine external blocker is established. Do not push speculative fixes merely because a report is pending. Do not schedule automatic continuations. If connector access is unavailable, report the blocker. Stop on explicit user stop/no-push instructions, unresolved design decisions, unrelated user changes or conflicts, or other blockers requiring user intervention. This authorization does not extend to unrelated changes, design-only tasks, other repositories or submodule pushes, force pushes, deployment, infrastructure changes or destructive operations. Check whether main pushes trigger deployment before publishing; do not bypass deployment approval. Provide a final summary of commits, test results and remaining issues.

### Mandatory access verification and autonomous troubleshooting

Before declaring any tool, connector, repository, file, service, permission or capability inaccessible, complete and record this sequence:

1. Discover the relevant available tools and inspect the supported operations, required arguments and account/installation choices.
2. Attempt the actual requested operation using the identified repository, path, branch/ref and authorized account. Inspect the returned result; do not infer failure from missing context, a previous response, a tool name or an untested assumption.
3. Diagnose the specific result. Distinguish not-found paths or refs, authentication and authorization failures, rate limits, validation errors, transient service failures, unsupported operations and incomplete/truncated responses. Preserve the exact safe-to-share error and the operation that produced it; never expose credentials, tokens or other secrets.
4. Attempt reasonable, authorized recovery methods suited to the diagnosis. Check exact path casing and repository ownership; verify the default branch and current ref; inspect available linked accounts and installations when relevant; try an equivalent supported connector operation or approved GitHub API/raw-file route; and use pagination or sequential line-range retrieval for large responses. Do not broaden access, use unrelated accounts, bypass permissions, or perform destructive/force operations as a recovery shortcut.
5. Re-inspect the result after each recovery attempt. If access is restored, continue the original task immediately from the recovered state. Do not stop at a diagnosis, repeat the same failed call without a reason, or substitute another proposed recovery procedure for an available action.
6. Request user intervention only when an actual attempted operation and reasonable authorized recovery establish that a specific missing permission, account choice, required input or external action cannot be obtained independently.

For repository work, use the available Git operations to inspect the target branch, current HEAD, relevant file/tree state and diffs before changing content. When no local checkout exists, do not claim to have inspected local git status, uncommitted changes or local submodule state; verify the remote branch and tree through the GitHub connector, state the local-worktree limitation, and do not infer that a separate local working copy is clean. Before publication, re-check the branch head and use a non-force fast-forward update guarded by the expected prior SHA. If the expected head has changed, fetch the new state, reapply the scoped change without overwriting intervening work, and retry only after reviewing that state. After publication, retrieve the target file and commit from the remote branch and independently verify the content, parent/revision and changed-file scope.

Never fabricate tool discovery, calls, results, errors, repository state, tests, commits or publication evidence. Report only operations actually attempted and outcomes actually observed. Do not repeatedly report a blocker after an alternative operation restores access, and do not terminate while an authorized, actionable recovery or continuation remains available.

### Mandatory completion discipline

For approved goals, never stop prematurely at planning, diagnosis, or identification of an actionable next step. Implement the solution, add necessary tests without intermediate approval, preserve existing assertions and their intent, commit and fast-forward push scoped changes, retrieve revision-matched verification, and correct failures iteratively. Update GOALS.md immediately after every verified milestone before proceeding to the next actionable milestone. Continue until all approved acceptance criteria are verified, the user explicitly stops the work, or a genuine external blocker or unresolved design decision prevents further progress. Never claim tool access or permission is blocked without attempting the relevant operation and recording the actual failure. If verification requires waiting, provide a manual continuation button. These requirements do not expand approved scope or authorize deployment, production infrastructure changes, or destructive operations.

### Goal-driven autonomous implementation

Read GOALS.md at the start of each implementation task and manual continuation. Maintain a stable goal ID, approved scope, priority, measurable acceptance criteria, verified evidence, remaining actions, expected revision and genuine blockers. Create or update goals for user-authorized implementation work; do not invent new scope or expand permissions. Select the next actionable milestone and carry it through implementation, pre-test review, commit, fast-forward push and verification under the existing autonomous policy. Update GOALS.md after each iteration, distinguishing verified milestones from pending or failed ones, and include the goal ID and expected revision in continuation prompts. Do not stop at diagnosis or mark a goal complete until every acceptance criterion is verified. Reopen milestones if later evidence contradicts them. Preserve completed goals as history. Goal bookkeeping alone must not trigger deployment or unnecessary tests; a goal file is not a running agent. Respect explicit user stop instructions.

### Manual verification continuation

Every response with outstanding verification must include a fresh clickable manual continuation button, even when the report is pending, stale, unavailable, incomplete, not yet retrieved, or the workflow status is unknown. This applies to every repeated check and unsuccessful retrieval, regardless of whether a workflow is confirmed running or queued. Retain the repository, goal ID, expected revision and relevant report identifiers in the continuation request. Never use a button to defer actionable work that can be completed now; report genuine blockers explicitly. This requirement supersedes any narrower continuation-button condition elsewhere in this file.

Whenever any relevant test or verification workflow is confirmed running or queued, include a clickable manual continuation button in the user-facing answer, so the user can resume after tests finish. This is mandatory for every such answer, including status updates and repeated pending-report checks. Never omit the button merely because another workflow has completed. Do not present a waiting button for completed tests when actionable work remains. When tests have completed, retrieve the matching reports and continue implementation in the same turn; do not use a button to defer actionable work. If publication fails or a genuine blocker exists, report it explicitly. This supersedes earlier unconditional button instructions.

For each relevant GitHub Actions workflow, remember the most recent completed run's measured elapsed runtime (prefer end-to-end elapsed time through report publication, including checkout and runner queue delay where available). Record the workflow, run ID, revision, duration in seconds and measurement scope in AGENTS.md; refresh this record after retrieving each newer matching report. Recommend waiting exactly that runtime, without an additional buffer, before pressing the continuation button; this is guidance only, not a schedule. For multiple relevant workflows use the longest applicable per-runner queue duration, accounting for jobs serialized on the same label rather than summing independent runner queues. If only summed stage durations are available, label them as a lower-bound estimate rather than full workflow runtime. If no timing is available, use a five-minute fallback. If the report is pending, provide another manual continuation button. For relevant client changes verify automatic graphical reports and manually dispatched headless reports when required for final acceptance; do not claim stale client reports are revision-matched. Every button must submit a continuation request naming the repository, goal ID, expected revision and relevant reports, instructing the agent to read AGENTS.md and GOALS.md, verify results and continue scoped implementation. If interactive buttons are unavailable, provide the equivalent copyable prompt. Never create scheduled tasks unless the user explicitly requests one. Do not invent timings or treat pending reports as failures.

Latest timing record: integration run 47319028509 at 7ca7941ab9f2f0035fe1d9cfebda473cf7dd859ddf2417e41e807be623c28bb4 took 85s end-to-end. Client regression automatic triggers restored by user request; client run 47325579093 at 31f9254f921e733343c9091c7b68eaaa587312b0911d69fa01b617fd87e215ff failed backend startup; summed measured stages 18s headless and 29s graphical, incomplete runs, not representative of successful combined runtime. Use five-minute fallback.
Latest graphical timing: run 47327473228 at 8a756576def03562728e68abf96dd6a33fdb780a3114543c1fb2d79a066aab92, 160s end-to-end through publication; suggested delay 220s. Headless skipped by policy.
Latest integration timing: run 47326278848 at 7cd61c2, 35s summed server and integration stages (lower bound).

Latest matching CLIENT-003 reports: graphical run 47411857283 at 8b7752c9, 259s summed stages (lower bound), deferred tutorial failure; integration run 47411857281 at same revision, 133s reported duration. Suggested wait at least 319s; publication overhead not measured.

Latest CLIENT-003 verification: graphical 47414605877 at 92e49601, 292s summed stages (lower bound); integration 47414605870, 166s reported duration. Suggested wait at least 352s; publication overhead not measured.

Latest CLIENT-003 verification: graphical 47416408229 at 9f06a72f, 149s summed stages (lower bound); integration 47416408287, 101s reported duration. Suggested wait at least 209s; publication overhead not measured.

Latest CLIENT-003 verification: graphical 47417580562 at 63f595ed, 124s summed stages (lower bound); integration 47417580534, 70s reported duration. Suggested wait at least 184s; publication overhead not measured.

Latest cursor verification: graphical 47419755009 at 9ccb4fa3 failed import after 27s (incomplete stage, not representative); integration 47419754949 passed, 64s reported duration. Use five-minute fallback.

Latest cursor evidence: graphical 47421151542 at 142b795b, 106s summed stages (lower bound); integration 47420800239 at 5afdff70, 79s reported duration. Suggested wait at least 166s plus publication overhead.

Latest cursor verification: graphical 47422263439 at ab3a54c7, 127s summed stages (lower bound); integration 47422263220, 74s reported duration. Suggested wait at least 187s plus publication overhead for a comparable future batch.

Latest native artwork verification: run 47472111505 at fcfc39d0bdaab0e1ad0936fca066a50fae4247ec98d25568fc3184105023ec10, 32s workflow creation through completion including report publication.

### Graphical regression evidence

Graphical regression tests must capture screenshots at meaningful stable checkpoints and short GIFs for meaningful interactions, animations and transitions. Gameplay acceptance checkpoints must render actual authoritative snapshots from the isolated local server through production scenes and exercise legal server-backed interactions. Synthetic fixtures may supplement regression coverage but cannot satisfy gameplay visual acceptance. Tutorial simulation remains separate. Use bounded capture duration, resolution and file size. Upload the evidence with the revision-matched graphical report using the existing runner-reports publication boundary; include a manifest of repository-relative evidence paths, checkpoint names and revision. Capture only the isolated game viewport, never the desktop, credentials, personal data or raw logs. Review the actual images and GIF frames when accessible before accepting graphical changes; report inaccessible evidence or capture failures explicitly. Do not substitute generated illustrations for actual captures. Headless tests remain capture-free. This policy explicitly authorizes graphical test evidence capture and publication, not deployment or production access.

### Implementation batch size and verification cadence

Prefer larger, coherent implementation batches between verification cycles. Complete several related actionable changes and their regression coverage within the approved goal before committing and pushing, rather than triggering a separate remote test cycle for every small extraction, helper, assertion or metadata adjustment. Inspect dependencies and affected tests together, preserve existing assertions, and perform the mandatory pre-test review on the entire batch. Choose batch size according to coupling, risk and available context; there is no fixed minimum. Keep high-risk security, protocol, rules-engine or difficult-to-isolate changes in smaller independently verifiable batches when warranted. Do not combine unrelated goals merely to increase batch size, defer necessary tests, bypass revision-matched verification, or accumulate speculative fixes while a relevant report is pending. Record the batch scope and expected acceptance criteria in GOALS.md, then verify the combined revision under the existing autonomous implementation policy. If a batch fails, diagnose and isolate the failure before continuing.

### Mandatory incremental CI preservation

For every production or test change, inspect the actual impact selectors, workflow entry points, dependency boundaries and historical-result reuse before pushing. Prefer independently selectable subsystem test files where practical; do not narrow a shared harness mapping until its dependencies are genuinely isolated. Add or update selector regression cases for new components, test paths, dependency unions, missing/failed evidence and unknown-path fallback. Preserve renderer-specific acceptance, manual full dispatch, mandatory live integration on executed client runs, environment fingerprints and revision-based invalidation. Never count reused evidence as a new pass or suppress a failed suite merely because its repair is deferred. Review reported selected suites and reuse decisions alongside assertion counts. Document why full coverage is necessary when shared dependencies require it. Group related changes into coherent batches without sacrificing safe incremental selection.

### Mandatory pre-test review

Whenever implementation changes occur, review the affected test code before running tests or pushing changes that automatically trigger tests. Identify and update stale references to superseded APIs, classes, methods, scenes, assets, fixtures and behavior. Preserve the original test intent, assertions and coverage; do not weaken tests merely to make them pass. Add regression coverage where appropriate, and distinguish obsolete test assumptions from genuine implementation defects.

### Mandatory diagnostic iteration

Insufficient, ambiguous or incomplete test diagnostics are not a terminal blocker by themselves. When a failure cannot be reliably diagnosed, inspect the relevant source and test lifecycle, improve sanitized diagnostic extraction, add progress checkpoints or isolate a minimal reproduction while preserving existing assertions and coverage. Commit and fast-forward push these scoped diagnostic changes under the same implementation authorization, provide a manual continuation button and retrieve revision-matched reports on activation. Repeat diagnostic improvements as necessary, then identify and correct the underlying defects and verify the fixes. Do not merely report failures, propose fixes or stop after a diagnostic-only iteration. Identifying a defect is an intermediate milestone, never a completion criterion. Once a concrete defect is identified, implement its correction in the same iteration whenever feasible, preserve coverage, commit and fast-forward push the correction, and arrange the next verification run and report retrieval. Do not end an iteration with an actionable fix left as a recommendation. If multiple defects are known, fix the independently actionable ones without waiting for unrelated diagnostic uncertainties. Continue implementation without intermediate approval, using manual continuation buttons for verification waits; explicitly report any genuine external blocker that prevents an actual fix, push or verification. Never mask errors, weaken tests or publish secrets/raw logs. Continue until relevant tests pass and requested work is complete, or a genuine external blocker or unresolved design decision prevents further action. Provide a manual continuation button when verification is pending.

## Repository map

- Server/ — Java/Maven authoritative rules engine, AI, multiplayer and protocol.
- Client/ — Godot/GDScript client, UI, deck building, draft and tutorials.
- Guides/ — approved design data and specifications.
- Card Art/ — repository artwork, organized by set; current base artwork is in Card Art/base/.
- Website/ — public catalogue and learning guides.
- Scripts/ and .github/ — tooling and automation; inspect before use.

Legacy Visitor package names and identifiers are not permission to rename them. Preserve stable set-qualified card IDs even when display names change.

## Rules implementation

Implement shared mechanics centrally and reuse existing lifecycle, targeting and event APIs. Keep authoritative legality on the server, validate commands before mutation, serialize match mutations through the existing match executor, and ensure AI obeys the same rules. Preserve private information and deterministic event ordering. Do not introduce implicit frequency caps, balance adjustments or new keywords.

Current design uses Action and independent Fast supertype; Research and Graft are retired in intended gameplay. Ash has no printed or granted Trample effects on Red cards, including hybrids; Aegis has no printed or granted Vigilance or Cancel effects on Yellow cards, including hybrids. Preserve global support and legal external grants as specified. Distinguish damage, Health loss, Shield absorption, healing, sacrifice, death, play, creation, draw and Transform events. Follow approved turn-start ordering: Aegis Asset Transform checkpoint, resource/Shield refresh, Debt repayment, normal draw (opening exception), then other start-of-turn abilities. Use the rules and guide for exact details and exceptions.

Keep card instance identity, generated-only restrictions, Transform state preservation and approved Asset-to-Unit readying exception consistent across zones, serialization, AI and UI. Alternate victory conditions require response windows and revalidation; simultaneous terminal victories at the same checkpoint are a draw.

## Card data and text

Read current JSON before changing cards; do not hardcode historical catalogue counts. Preserve unrelated records and fields. Validate unique IDs, valid Transform destinations, generated-only restrictions, and faction restrictions. Knowledge is persistent, not spent. In card prose repeat one to five same-color icons; use compact notation above five (6{B}, 15{B}). Use paired signed stat modifiers such as +1{A}/+0{H}, explicit temporary durations, and canonical terms such as allied unit, Deplete and Sacrifice. Printed keywords belong in structured fields according to the conventions. Synchronize affected specifications and presentation without silently changing mechanics.

## Protocol, client and artwork

Inspect actual protocol layout and git/submodule status before schema changes; do not assume historical paths are current. Preserve protobuf tags and enum compatibility; never reuse retired identifiers. Regenerate bindings using documented tooling and coordinate server/client changes. Reuse shared client rendering helpers; check all card variants and visibility rules.

Use exact current display names for name-based artwork lookup, preserving stable IDs and existing image content. Inspect Card Art/ and deployment/import paths before moving assets. Follow visual guidelines for new art: contemporary realism, restrained supernatural effects, 5:7 card art, 1:1 icons, no baked-in card UI unless requested. Preserve supplied canvas sizes when integrating existing assets per client instructions. Report missing art; do not fabricate or delete assets without authorization.

## Development and verification

Inspect installed tools and project build configuration rather than assuming versions. On the local runner use a dedicated development checkout and non-production configuration. Verify Git supports the repository's SHA-256 object format. Do not install system packages or change host configuration without approval.

Server commands (from Server/): mvn test, mvn install, mvn jetty:run. Client commands (from Client/): godot --path ., godot --headless --editor --path . --import --quit. Follow nested instructions on when tests are authorized: run tests when requested or required for new server card implementation; client tests when requested or as part of approved implementation. Use headless mode for routine client tests and Xvfb for explicitly requested graphical verification, and capture screenshots and short GIFs during graphical regression under the graphical evidence policy; otherwise capture only when explicitly requested. Start a local rules engine first for server-backed client inspection. Never deploy as part of verification.

Report exact commands, results, failures and tests not run. For design-only changes validate JSON and documentation consistency without claiming runtime correctness. For implementation, cover legality, event ordering, zone transitions, cancellation, copies, reconnect, AI and regression behavior as relevant. Balance claims require actual playtesting or simulations; label estimates accordingly.

## Local runner and automated verification

Verification uses three dedicated self-hosted Linux runner labels: `omen-local` for server, catalogue and manual environment verification; `omen-local-2` for both client renderer jobs; `omen-local-3` for backend integration. The former EC2 runner labeled `omen` is no longer targeted. Local environment verification and catalogue validation have passed; historical EC2 build/test results below are not local-machine results. ChatGPT can edit repository content and read reports through the GitHub connector, but cannot directly SSH into EC2 or access Actions run logs/dispatch endpoints through that connector. Relevant approved pushes to main automatically trigger verification; ask the user to manually dispatch workflows from main when necessary; do not claim execution before retrieving a matching report.

Verification workflows (all retain manual dispatch) and their report paths on the dedicated `runner-reports` branch:

| Workflow under .github/workflows/ | Report path | Scope |
| --- | --- | --- |
| verify-environment.yml | reports/environment/latest.json | Tools, resources, Java 21, swap, sparse checkout and sanitized Git failure categories |
| server-tests.yml | reports/server-tests/latest.json | Maven compilation and existing regression suite |
| client-tests.yml | reports/client-tests/latest.json | Godot import, regression.tscn, sound_effects.tscn and tutorial_flow.tscn |
| integration-tests.yml | reports/integration-tests/latest.json | Isolated Jetty/Godot profile, collection, AI matchmaking, match socket and concede/teardown smoke test |
| catalogue-validation.yml | reports/catalogue-validation/latest.json | Card integrity, faction restrictions, Java class and artwork filename coverage |

Automatic verification policy: server tests trigger on Server/**, Client/src/proto/** and their own workflow file; client graphical tests automatically trigger on Client/**, Server/**, Scripts/run_backend_integration.py, Card Art/**, Guides/omen_cards.json and their own workflow file; client headless checks run only on manual workflow_dispatch, which may optionally include graphical checks; integration tests trigger on Client/**, Server/**, Guides/omen_cards.json, Scripts/run_backend_integration.py and their own workflow file; catalogue validation triggers on Guides/**, Server/src/main/java/com/visitor/sets/**, Card Art/** and their own workflow file. Environment verification remains manual. Only main pushes trigger automatic verification, so runner-reports publication cannot recursively trigger these jobs. Documentation-only AGENTS.md changes do not trigger tests. Keep one eligible runner per dedicated label. The three queues can execute concurrently; jobs sharing a label remain serialized. Ensure separate runner workspaces and isolated local backend listeners; if runners share a physical host, verify memory capacity and avoid fixed-port collisions before accepting parallel execution. Keep separate workflow concurrency groups with cancel-in-progress false; a shared concurrency group can discard pending jobs across workflows. GitHub may still replace an older pending run within the same workflow group when newer pushes arrive; verify report revision and manually rerun if necessary. Hosted publication jobs may overlap because they do not consume local runner resources. Automatic verification alone does not authorize source pushes or deployment; scoped implementation pushes are authorized by the policy above, and does not automatically resume a ChatGPT conversation.

The user authorizes automatic publication of sanitized reports from all five registered verification workflows to runner-reports only, including the OMEN-QA-001 integration workflow. This reporting authorization is separate from the autonomous implementation policy; it does not itself authorize pushing source changes, publishing raw logs, adding other report publishers, deploying or modifying infrastructure. Preserve read-only contents permissions on the local runner and separate GitHub-hosted report publication with contents: write. The latter permission is repository-wide; publication code must target only runner-reports. Keep reports allowlisted, excluding credentials, unredacted logs, hostnames, IP addresses, absolute paths and environment dumps. The user authorizes redacted isolated Java and Godot log excerpts for integration and both client renderers. Preserve ordinary message bodies and unrecognized output; redact sensitive substrings before upload and again before publication. Bound log sizes. Redaction is best-effort, not a guarantee against unknown secret formats. Do not pass checkout credentials to builds or tests. Use temporary workspaces, timeouts and cleanup; never use the production checkout or start production services.

Verified local environment snapshot (2026-12-04, run 47263516083, revision 2855ffa96032e9311612cb051b93e8296c63c4a3ef6e5740ec9ad8048d1ff94b): Ubuntu 24.04 x86_64, 16 logical CPUs, 15661 MiB RAM, 40959 MiB swap (39389 MiB free), 704640 MiB free disk, Git 2.43.0, Java 21.0.13.1 selected, Maven 3.8.7, Godot 4.7.2, protoc 3.21.12, Python 3.12.3, Xvfb and xvfb-run available. Sparse Server/ and Guides/ checkout passed. GPU and actual Godot import/test execution are not verified. Preserve sequential tests and sparse checkout; do not increase parallelism until justified by measured results.

Verified local catalogue baseline (run 47262723957, same revision): 257 records, 26 Transform pairs, zero duplicate IDs, invalid Transform links, long knowledge icon sequences, Red Trample or Yellow Vigilance/Cancel violations. 169 matching Java class filenames, 88 missing classes, one obsolete class (base.SkyMarcher), 190 matching artwork filenames, 67 missing. Corrected ID lists were populated. This is structural coverage, not semantic equivalence. Local server run 47263786412 at 9226770 passed compilation and all 140 tests with optimized JVM settings. Local client run 47264116421 at the same revision passed checkout, import and tutorial flow; regression timed out at 300 seconds and sound effects failed. Client baseline is not passing.

Historical EC2 environment snapshot (2026-12-04, environment run 47260336130): Ubuntu 26.04, 2 vCPU, 908 MiB RAM, 2047 MiB swap, 9654 MiB free disk, Git 2.53.0, Java 21.0.13.1 selected from /usr/lib/jvm/java-21-openjdk-amd64, Maven 3.9.12, Godot 4.7.2, protoc 3.21.12, Python 3.14.4, Xvfb and xvfb-run installed. These are observed values, not permanent requirements; retrieve fresh reports before relying on them. Full checkout previously failed; SHA-256 initialization, shallow blob-filtered fetch and cone sparse checkout of Server/ and Guides/ succeeded with authenticated lazy fetching and extended timeouts. Avoid fetching artwork blobs for server work.

Historical EC2 server baseline (run 47260604661, revision 6e3c75af17399ce838c0117b4b3929e55564026b5c3e70c9a96f733d53798760): compilation passed and 140 tests passed, zero failures/errors/skips. That run used one build thread, 384 MiB Maven heap and 256 MiB test heap with Serial GC. The local runner workflow now specifies one build thread, 2 GiB Maven heap, 512 MiB metaspace, G1 GC; one reused test fork, 1 GiB heap, 512 MiB metaspace, G1 GC. Local settings are not yet execution-verified. These are JVM limits, not a total host memory cap. Preserve the POM's protobuf generation configuration. This baseline does not prove implementation of outstanding approved designs.

Client and catalogue workflows were published at e0831b36dfaa320f796100806fe84b1c4c7d4657e233d97d81203d69622fd286; first execution reports were retrieved. Client run 47261141858 completed Git checkout but directory validation failed because a Python single-element tuple was written as a string; no Godot tests ran. Catalogue run 47261166641 reported 257 records, 26 Transform pairs, zero duplicate IDs or invalid destinations, 169 matching Java classes, 88 missing classes, one obsolete class, and 190 matching artwork filenames (67 missing). Its text regexes and ID sanitizer were over-escaped, so the initial pass did not establish text validation and ID lists were empty. The correction fixes both tuple checks and regex escaping; independent checks of the current JSON confirm zero long icon sequences, Red Trample or Yellow Vigilance/Cancel violations. The corrected catalogue workflow has since passed on the local runner (see below); client execution has since been verified with failures (see local baseline). Historical client baseline used Xvfb and software OpenGL Compatibility. Routine client verification now uses headless Godot with Dummy audio and isolated data/config/cache. Manual graphical mode uses Xvfb and Forward Plus without forcing software rendering; it publishes separately to reports/client-tests/graphical.json under the existing client workflow authorization. Graphical mode must capture bounded visual evidence under the graphical evidence policy; neither mode starts a production server. Headless results do not establish rendering correctness. Imported resources only are cached locally for the exact Client tree, Godot binary hash and architecture; always run editor import, retain one successful cache revision, never cache user data or credentials. Cache is main-only and optional. New modes and cache have not been execution-verified. Catalogue validation checks structural integrity, class filenames and artwork paths via Git tree without downloading illustrations; missing implementations/artwork are coverage gaps, not semantic validation or necessarily test failures. AI simulation workflow is not configured.

Client diagnostics: regression uses a self-contained loopback WebSocket peer, not a live backend. SoundEffects.gd currently snapshots Health but does not trigger damage cues on decreases, contrary to sound_effects.gd assertions. This is a source-level finding, not a confirmed complete diagnosis. Diagnostic workflow retains timeout output in memory, publishes only fixed categories, repository-relative script locations and numeric summaries, uses Dummy audio for reproducibility, and requires explicit test completion summaries. No production code changes are authorized by this investigation. Rerun to establish actual failure locations; no raw logs are published.

Headless run 47266392689 at aa6d5e2: import 11s (cache miss), regression 156 checks/2 failures and 300s timeout despite completion summary, audio 32 checks/2 damage failures in 5s, tutorial 45 steps in 3s but script errors. Client artwork is ignored by Git; verification must stage the approved database and base/placeholder art from Guides and Card Art before import. Cache key includes all three source inputs and engine binary. Replace stale Essence Conversion asset assertion with approved Assassin art; restore damage cues on Health decreases and explicitly clean up test sockets before quitting. Shutdown correction is provisional until rerun; do not mask timeouts or assertion failures. No production services required.

Stabilization iteration 1: preserve all regression assertions, cap headless FPS at 60, add a 120-second failing watchdog, report named phase and failed assertion ordinal, restrict source locations to error blocks, and remove duplicate explicit socket free and frame waits during teardown. Audio baseline 32/32 passed at b508cd7; tutorial and regression remain failing. Do not claim isolated suites or cache reuse until verified.

For every verification retrieve the latest report from runner-reports, check its revision and run ID against the intended run, distinguish checkout/build/test failures and not-run phases, and report exact results and limitations. If a report is missing or stale, ask for the workflow status or relevant sanitized diagnostics; do not infer success. Reports overwrite latest.json, so use Git history if historical comparison is needed.

## Completion report

Summarize changed files, behavior, validation, remaining risks, unresolved questions and git status. Clearly distinguish prepared changes from committed or pushed changes. Never claim a build, test, deployment or push succeeded without evidence.

Stabilization iteration 2: report 47268872712 confirms shutdown_requested but process times out, assertion 156 fails, audio 32/32 passes. Added finer UI checkpoints and allowlisted error kinds; insufficient diagnostics require another implementation iteration, not stopping. Catalogue source changes now trigger client verification.

Stabilization iteration 3: report 47269849424 at 01cca791 confirms parse errors in tutorial and regression plus invalid property/call/null instance in regression. Isolate incremental updates, zone movement, card UI and draft builder in separate Godot processes while retaining original core and loopback assertions. Each suite must pass independently, with a completion summary and clean exit. Runtime coverage and shutdown remain unverified.

Stabilization iteration 5: run 47271972641 at d9cf0cd confirms draft builder 3/3 in 3s, clean exit; audio 32/32. Card UI stale TypeIcon references replaced with current nameplate and subtype placeholder checks. Parser location extraction extended to relative paths. Remaining runtime coverage and cache reuse require verification.

Stabilization run 47273411209 at 060a42e: 231/231 executed assertions, all processes exit normally, 46 seconds measured including import. Five suites still report parse errors. Cache miss is not evidence of a cache defect when Client tree changes; verify identical input on workflow-only revision. Report cache publication separately and extract repository-relative locations across output to capture parser diagnostics outside indented error blocks; locations may include debug frames and must not be treated as proven errors.

Run 47273762234 verifies warm cache hit, import 11s versus 16s cold, all 231 executed assertions and 45 tutorial steps, five suites still report parse errors. SelectionState lines 90 and 100 are debug calls, not confirmed parser faults. Distinguish parser-specific locations from general frames.

OMEN-CLIENT-001 completed: run 47275523252 at 393acc3fa58015324c805c6ad738df41f078636a6da3b71cb2b3ee3b39213d9b passed all eight headless stages, 233/233 assertions, 45 tutorial steps, no script errors or timeouts. Removing missing icon.svg from hidden EnergyDisplay avatar resolved all five parse failures. Warm cache previously verified; final changed client tree cold cache saved. No graphical or live backend verification claimed.

OMEN-CLIENT-002 completed scoped cleanup: four verified batches, final run 47276906614 at 7e9e226d0b0662fa993cda13809962c85806adc58608606b4aeafdad8afcee83, all eight stages passed, 233 assertions and 45 tutorial steps. Deferred architectural changes documented in GOALS.md; no graphical or live backend verification claimed.

OMEN-CLIENT-003 initial dual-mode baseline run 47277473933 at b81b8e4: headless 47s, graphical 59s summed stages, both passed. Serialized estimate 166s including 60s buffer, rounded to 3 minutes; excludes checkout and publication.

### Change-impact verification

Automatic graphical runs compare the entire push range. Initial narrow selection covers tutorial-only and sound-asset-only changes; shared or unknown changes and unavailable history fall back to full regression. Manual dispatch remains full. Backend startup and live integration remain mandatory. The graphical publisher maintains `Test Results.md` on runner-reports, retaining historical component revisions without treating skipped checks as current passes. Expand selection only after dependency and evidence verification.

Server impact selection: test-class-only pushes run the changed existing JUnit test classes, with full compilation; deleted tests, shared code, unknown paths and manual dispatch run full regression. Integration push filters exclude server test-only/docs changes and isolated tutorial/audio assets; mixed runtime changes and manual dispatch retain the full live suite. Scenario-level integration selection remains pending dependency isolation. Reports distinguish selected from full server coverage.

Unified ledger publication uses URL-encoded Test Results.md on runner-reports, allowlisted rows, workflow-prefixed component names, optimistic SHA conflict retries and run-ID ordering. Historical rows do not certify current revision.

Verified parallel timing at d1ab2479e15c4f5c44714dbe30cea0fdd21d7fa58d8ea381368505d984c5bfef: catalogue 47332070358 17s, server 47332070261 98s, integration 47332070912 107s, graphical 47332070291 178s, all end-to-end through publication. Three runner labels confirmed by job metadata; headless skipped. Recommended parallel continuation delay 238s (4 minutes).

Shared impact selectors live in Scripts/test_impact.py; both server and client workflows execute Scripts/test_test_impact.py before selected tests. Mixed tutorial/audio changes select the union. Unknown dependencies remain full coverage.

Integration scenario selection: isolated DraftSocket.gd-only pushes run the complete draft scenario (27 draft assertions plus two loopback assertions); manual dispatch and unknown/shared changes run all 106 checks. Graphical live integration remains full. Selector tests are mandatory in integration too.

Expanded client impact mapping: board selects core, tutorial, incremental, zone and card UI; draft/deck builder select core and draft; menu selects core; SoundEffects selects core, sound and tutorial; isolated tutorial/audio test files select their suites. Shared cards, autoloads, themes, protocol, regression harness, unknown paths and manual dispatch remain full. Mandatory live integration and selection-aware evidence unchanged.

Verified 56ff60f graphical run 47338965188 205s and integration 47338965167 85s end-to-end. Server 47338965229 verification job succeeded but publication failed (85s); report stale, exact cause unavailable. Historical draft run 47338625634 at 16e8db1 passed 29/29 in 7s integration execution, 78s end-to-end. Server report publication now retries optimistic conflicts, as ledger already does. SoundEffects mapping includes board update, zone and card UI suites because board calls shared audio logic.

Server production impact mapping covers DraftAi, Draft and DraftEndpoint with DraftAiTest and GameServerDraftQueueTest; missing mapped classes or unknown/shared paths fall back to full. Full compilation and live integration remain required. Verified server publication at 4e4830e run 47339920899 (144/144), graphical 47339920508 and integration 47339920551 (106/106).

Verified revision 3a73e0e689d68f01adf0c8caacd0b999a5e092eacb72a4f01e46c5924a17d50d: [{"id":47340732252,"name":"OMEN backend integration smoke tests","status":"completed","seconds":107},{"id":47340732369,"name":"OMEN server compilation and regression tests","status":"completed","seconds":85},{"id":47340732239,"name":"OMEN client regression tests","status":"completed","seconds":173}]; elapsed times from workflow creation through final update. All three reports passed; eight selector prerequisites verified.

Result-aware selection: on triggered push workflows read Test Results.md from runner-reports and compare each relevant successful baseline revision to HEAD using Git tree diffs. Client adds failed/missing/invalidated suites; server requires a successful full baseline and unions changes since it, falling back to full on any recorded failure or unknown history; integration draft requires a compatible successful full baseline and no recorded failures. Manual full dispatch unchanged. This uses revision-based dependency equivalence rather than new hash columns. Workflow-level triggers unchanged; host/toolchain changes outside Git are not fingerprinted.

Result-aware CI: ac6be04 verified server 144/144, graphical all seven suites, integration 106/106, eleven selector prerequisites. Environment fingerprint column added to all three publishers; old or incompatible hashes invalidate reuse. Twelfth selector test added. Workflow-level gating remains pending; no runner or headless policy changes. Verification pending.

Verified 0e41bb8: server 47343091301 144/144, graphical 47343091119 all seven suites, integration 47343091113 106/106; twelve selector prerequisites and twelve fingerprinted ledger rows verified. All main pushes now evaluate a lightweight gate on the assigned runner; skip expensive verification only for compatible successful historical results and explicitly unrelated paths. Missing or failed evidence forces execution. Manual dispatch unchanged. Thirteenth selector test added. Gate execution and narrow reuse pending verification.

Verified 0e22a47: server 47343816151 144/144 (97s), graphical 47343816092 all seven suites (248s), integration 47343816075 failed (105s) despite 106 assertions; all gates succeeded, headless skipped, fingerprint ledger retained failure. Exception stack identifies ClientActions.playCard calling Card.getCost on absent playable property. Guard before cost access and add atomic rejection regression. Documentation-only gate exercise deferred until corrected baseline.

Verified d1c1b2e: server 47345745338 145/145 (98s), graphical 47345745372 259/259 plus 107 live (182s), integration 47345745462 106/106 (156s), no unexpected diagnostics or exception frames. Durations are end-to-end. Previous d1383de test compilation failed because Card is abstract; anonymous subclass correction verified. This documentation-only commit exercises historical no-op gating; no new test passes should be published if all gates reuse. Narrow historical reuse remains pending.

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

Latest end-to-end workflow timing records (2026-12-04, elapsed from Actions run creation through final job/report publication; includes runner queue delay): graphical client run 47359207151 at 38e31605a2ecb33544f9d7b1ed8b3fc2034c38feb784d486676f3887b502057a, 2453s (completed 15:36:53 UTC; publication job ended 15:36:51); backend integration run 47359207071 at 38e31605a2ecb33544f9d7b1ed8b3fc2034c38feb784d486676f3887b502057a, 2475s (completed 15:37:15 UTC; report publication failed after integration failure); server run 47359206983 at 38e31605a2ecb33544f9d7b1ed8b3fc2034c38feb784d486676f3887b502057a, 2219s (completed 15:32:59 UTC; impact gate selected reuse and skipped expensive verify/publish). For client/integration continuation, use the longest applicable elapsed queue+run duration (2475s) plus 60s = 2535s guidance; the server result was a no-op reuse selection and is not a new server test baseline.

Mandatory visual acceptance (user directive): inspect every revision-matched screenshot and GIF, including intermediate frames, for visual correctness independently of assertion results. Diagnose and correct clipping, overlap, alignment, readability, layering, assets and animation defects; compare subsequent captures. Report inaccessible evidence explicitly and do not mark graphical acceptance complete without visual review.
Latest completed timing: graphical 47367264958 at 6340075701e4fbfd20c56e7a832cbb578feb42e666a7993e6a745d33269c7300 243s end-to-end; integration 47367264855 164s end-to-end. Suggested delay 303s.

Latest completed workflow timings at 24985c7fadfb0798a8012e616bcfff9105ebecf926501899b9485bfc1072c78a, end-to-end including queue and publication: [{"id":47370280382,"seconds":229,"conclusion":"success"},{"id":47370280060,"seconds":141,"conclusion":"success"},{"id":47370280105,"seconds":97,"conclusion":"failure"}]. Suggested delay 289s.

Latest workflow elapsed timings at e82c1429cbcb13aa8033d92a7621630dd9d54114d7d70a15bb060c32ed55d30f: [{"id":47371447547,"seconds":193},{"id":47371447598,"seconds":9},{"id":47371447493,"seconds":93}] (creation to final update). Suggested delay 253s.

GIF acceptance clarification: independently decode every GIF into composited individual frames respecting disposal and timing; inspect every frame chronologically, record frame counts and defect indices. Rendering the GIF alone is insufficient. If decoding or inspection is unavailable, leave acceptance pending.
Latest workflow timings at 121e8e38bd0e26201cf3b0b754134618a6d1fba0d313c89275b30f8a79cc9852: [{"id":47372883277,"seconds":226},{"id":47372882909,"seconds":109},{"id":47372882915,"seconds":9}] seconds from creation to final update. Suggested delay 286s.

Latest workflow timings at 284c7a5ef4e2dcf2c831d1a78a28145c6a7836063fb415a3d63b74ae53725fc4: [{"id":47374066743,"seconds":218},{"id":47374066850,"seconds":129},{"id":47374066713,"seconds":9}] seconds creation to final update. Runner must publish decoded GIF frames for independent inspection, not merely source frames.

Latest tutorial graphical timing: run 47439077696 at cf484ade, tutorial stage 10s; total workflow duration not established here. Use five-minute fallback for verification.

Latest tutorial diagnostic timing: graphical run 47441281557 at 4741e5f0, tutorial stage 10s (lower bound); attempt 2 reused verification and repeated publication. Use five-minute fallback for next verification.

Latest matching workflow timings at 4fb01b29: graphical 47446500832 failed import, 97s end-to-end; integration 47446500874 success, 118s; server 47446500854 success, 95s. Creation through final update; graphical incomplete and not representative. Use five-minute fallback.

Latest CLIENT-003 timing at 25589a78: graphical 47447437032 passed, 212s creation through final update; integration 47447437019 and server 47447437007 gate-only success, 9s each, not fresh execution. Suggested graphical wait 272s.

Latest CLIENT-003 final timing: manual dual-renderer run 47448077285 at 8894d45c, 553s end-to-end (creation through final update). Both reports passed. User explicitly waived independent visual inspection for this instance only; general visual acceptance policy remains unchanged. Goal closed; tutorial reimplementation remains deferred.

### Temporary ENGINE-001 verification exception

User explicitly directs client and standalone integration automatic push triggers to be disabled during OMEN-ENGINE-001. Server regression remains automatic; manual dispatch, assertions, selectors, report publication and graphical evidence requirements remain intact. Do not require client/integration execution on intermediate engine batches or count historical results as new passes. Once other ENGINE-001 criteria are satisfied, restore original automatic triggers and require revision-matched full manual dual-renderer client and standalone integration tests, plus server verification, before closing the goal. This exception is limited to ENGINE-001 and supersedes conflicting intermediate verification cadence instructions only.

User-directed CARDS-001 exception: client regression workflows remain manual-only during CARDS-001, including headless and graphical passes. Preserve manual dispatch, assertions and evidence requirements. Restore original automatic client push triggers for final CARDS-001 acceptance and require revision-matched full client verification. Server automation is unchanged. User explicitly restores standalone integration automatic push triggers during CARDS-001, excluding Card Art/** from automatic integration triggers; manual dispatch remains available. The paused ENGINE-001 exception does not apply to active CARDS-001 integration verification.

Latest ENGINE-001 server timing: 47450365300 at 87379cb9, 92s end-to-end, full 153/153. Suggested continuation delay 152s under server-only intermediate policy.

Latest ENGINE-001 server timing: 47450709799 at 60ee15c9, 93s end-to-end, 154/154. Suggested delay 153s.

Latest ENGINE-001 server timing: 47451044444 at 36203da5, 95s end-to-end, 155/155. Suggested delay 155s.

Latest ENGINE-001 server timing: 47451474469 at a94476e2, 92s end-to-end, 156/156. Suggested delay 152s.

### Implementation reporting style

Keep user-facing implementation updates concise. Do not include graphs or diagrams. Report verification results, defects corrected and tests added, commit/push status, remaining blockers and limitations, and recommended waiting time with the required manual continuation button when applicable. Preserve all autonomous implementation and verification requirements.

Latest ENGINE-001 server timing: 47452623425 at 19d974a9, 2264s end-to-end, 158/158. Original adb7514b run failed without publication; subsequent documentation-only revision verified. Suggested delay 2324s.

Latest ENGINE-001 server timing: 47457816469 at 94cacb07, 232s end-to-end, 159/159. Suggested delay 292s.

Latest ENGINE-001 server timing: 47458409892 at c224c16c, 95s end-to-end, 161/161. Suggested delay 155s.

Latest ENGINE-001 server timing: 47458695315 at 07eaf028, 94s end-to-end, 163/163. Suggested delay 154s.

Latest ENGINE-001 server timing: 47458976192 at 1db09f8e, 95s end-to-end, 164/164. Suggested delay 155s.

User-directed timing update: recommend the last measured execution duration without any added buffer. Historical suggested delays above are retained as history, not current guidance. Latest verified ENGINE-001 runtime: 95s (47458976192 at 1db09f8e); recommended wait 95s.

Latest ENGINE-001 server timing: 47459334568 at c030c967, 95s end-to-end, 165/165. Recommended wait 95s, no buffer.

Latest ENGINE-001 server timing: 47459613778 at 8e13e185, 98s end-to-end, 166/166. Recommended wait 98s, no buffer.

Latest ENGINE-001 server timing: 47460199067 at 3ac4906a, 96s end-to-end, 167/167. Recommended wait 96s, no buffer.

Latest ENGINE-001 server timing: 47460541888 at 67826b4b, 93s end-to-end, 168/168. Recommended wait 93s, no buffer.

Latest ENGINE-001 server timing: 47460839928 at 00822d48, 94s end-to-end, 169/169. Recommended wait 94s, no buffer.

Latest ENGINE-001 server timing: 47461645023 at ced563af, 93s end-to-end, 170/170. Recommended wait 93s, no buffer.

Latest ENGINE-001 server timing: 47462048715 at f8cd0ac9, 95s end-to-end, 171/171. Recommended wait 95s, no buffer.

Latest ENGINE-001 server timing: 47462433762 at b7e1273a, 137s end-to-end, 172/172. Recommended wait 137s, no buffer.

### ENGINE-001 batch size (user-directed)
Group related invariant fixes and their regression coverage into larger coherent batches before pushing and running the full server suite. Prefer completing a subsystem or invariant family per cycle rather than one defect/test per push. Do not combine unrelated risky changes merely to meet a quota; retain intermediate local checks when available, revision-matched full server verification per batch, and full client/integration acceptance at closure. This supersedes any conflicting single-fix batch cadence for ENGINE-001.

Latest ENGINE-001 server timing: 47462868182 at 0e426bed, 149s end-to-end, 173/173. Recommended wait 149s, no buffer.

Latest ENGINE-001 server timing: 47463321489 at c4868163, 95s end-to-end, failed (one error). Recommended wait 95s, no buffer.

Latest ENGINE-001 server timing: 47463704081 at ae64eabc, 159s end-to-end, 177/177. Recommended wait 159s, no buffer.

Latest ENGINE-001 server timing: 47464057878 at 8dfe2c21, 141s end-to-end, 180/180. Recommended wait 141s, no buffer.

Latest ENGINE-001 server timing: 47464586630 at 88b64cd5, 157s end-to-end, 183/183. Recommended wait 157s, no buffer.

Latest ENGINE-001 server timing: 47464954637 at 0ce2dc5a, 128s end-to-end, 186/186. Recommended wait 128s, no buffer.

Latest ENGINE-001 server timing: 47465350887 at 0d485125, 152s end-to-end, 189/189. Recommended wait 152s, no buffer.

Latest ENGINE-001 server timing: 47465870757 at d6434774, 95s end-to-end, 192/192. Recommended wait 95s, no buffer.

Latest ENGINE-001 server timing: 47466449675 at d1e0426f, 99s end-to-end, 194/194. Recommended wait 99s, no buffer.

Latest ENGINE-001 server timing: 47466892987 at 38869526, 95s end-to-end, 196/196. Recommended wait 95s, no buffer.

Latest ENGINE-001 server timing: 47467417317 at fdbe3eba, 96s end-to-end, 198/198. Recommended wait 96s, no buffer.

Latest ENGINE-001 server timing: 47468068889 at c0e26633, 95s end-to-end, 199/199. Recommended wait 95s, no buffer.

Latest ENGINE-001 server timing: 47468491440 at 45682ec4, 96s end-to-end, 200/200. Recommended wait 96s, no buffer.

Latest ENGINE-001 server timing: 47468842184 at d37031b8, 97s end-to-end, 201/201. Recommended wait 97s, no buffer.

Latest ENGINE-001 server timing: 47469712077 at 6b8944be, 96s end-to-end, 203/203. Recommended wait 96s, no buffer.

Latest ENGINE-001 server timing: 47471533501 at f776af4b, 94s end-to-end, 205/205. Recommended wait 94s, no buffer.

Latest ENGINE-001 server timing: 47472111439 at fcfc39d0, 94s end-to-end, 207/207. Recommended wait 94s, no buffer.

Latest ENGINE-001 server timing: 47476816302 at c0fb8852, 96s end-to-end, 209/209. Recommended wait 96s, no buffer.

Latest ENGINE-001 server timing: 47477162276 at 52eb07ea, 98s end-to-end, 211/211. Recommended wait 98s, no buffer.

Latest ENGINE-001 server timing: 47477632638 at 2662e8ba, 95s end-to-end, 213/213. Recommended wait 95s, no buffer.
