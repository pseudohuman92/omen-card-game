# AGENTS.md — OMEN repository instructions

**Archive:** [AGENTS_HISTORY.md](AGENTS_HISTORY.md) retains the preceding full root instructions and historical verification details. This file and latest approved rulings supersede conflicting archive text.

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

## Mandatory local test execution and result-driven action (latest user directive; all goals; 2026-12-10)

**Remote CI / `runner-reports` verification requirements are removed globally.** Do not require, dispatch, poll, wait for, or retrieve `runner-reports`, revision-matched CI report JSONs, or `AGENTS_TIMINGS.md` wait intervals before advancing work, closing acceptance criteria, or merging a completed goal branch.

For **every authorized OMEN goal and subsystem**, verify changes by **running the relevant tests locally and acting directly according to their results**:

1. **Run applicable local tests:** Execute the local build, audit, unit, regression, and integration suites relevant to the modified scope (`mvn test` in `Server/`, Godot headless and `xvfb-run` graphical regression scenes in `Client/`, `python3 Scripts/protocol_schema.py` for protocol changes, and Python unit/audit scripts in `Scripts/`, starting a local rules engine first when server-backed client or integration flows are exercised).
2. **Act on passing results:** When the relevant local tests pass, record the exact commands and local results in `GOALS.md` and immediately proceed to the next authorized action (advancing to the next task, committing and pushing to the goal branch, or merging the completed goal branch into `main` subject to deployment approval boundaries).
3. **Act on failing results:** When a local test fails, immediately diagnose the failure from local output, fix confirmed defects in production code (or update genuinely obsolete test assumptions identified during pre-test review without weakening valid assertions), and re-run the local tests iteratively until they pass. Distinguish unrelated pre-existing baseline failures or genuine environment blockers with exact evidence; never mask failures or claim unexecuted tests passed.

This rule applies repository-wide and supersedes all older `runner-reports`, revision-matched CI report, CI-wait continuation, manual-only CI dispatch, and no-local-test instructions across `AGENTS.md`, nested `AGENTS.md` files, `GOALS.md`, and historical archives.

## Mandatory escalation of unresolved design decisions (2026-12-09)

For **every OMEN goal and subsystem**, ask the user as soon as an unresolved material design decision arises. Do not silently decide gameplay semantics, replacement/prevention ordering, optional effects, trigger timing, simultaneous-event behavior, source lifetime, terminal checkpoint rules, protocol behavior, or architectural trade-offs that materially affect approved behavior.

For each decision, identify the exact ambiguity and authoritative sources, explain the affected mechanics and compatibility risks, present concrete alternatives with a reasoned recommended option, and explicitly request the user's ruling **before implementing the dependent behavior**. Distinguish existing approved decisions from proposals; do not reopen settled rulings without new material evidence. Record each approved ruling in the relevant authoritative specification and goal register before or with implementation, preserving provenance and supersession. Continue independently on unrelated authorized work while awaiting the ruling; do not treat the unresolved decision as permission to invent defaults or as a reason to stop all progress. Routine behavior-preserving implementation details that do not require a design choice remain autonomous.

This rule applies immediately to OMEN-EVENT-001's replacement ordering, optional decisions, trigger placement, source snapshots and simultaneous events. It does not override nonrespondable alternate-victory settlement, terminal checkpoints, guarded non-force publication, or no-deployment boundaries.

## General acceptance-first prioritization (user-directed; all OMEN goals and tasks)

For **every authorized OMEN goal and task**, choose the next action by its measurable contribution to closing the goal's outstanding **approved acceptance criteria**, rather than convenience, test-count growth, commit cadence, documentation-only progress, or ease of implementation. Before selecting a batch, reconcile the current `GOALS.md` criteria with applicable authoritative specifications, actual production behavior, dependencies, and local test verification evidence. Prioritize confirmed production defects, foundational correctness, unmet end-to-end behavior, and meaningful real-engine regressions that directly establish acceptance. Inventory independently actionable, mutually compatible work and implement the largest coherent safely reviewable authorized batch; do not pad tests, weaken assertions, invent design rulings, or cross scope/approval boundaries to increase apparent progress. Record exactly which acceptance criteria the work advances or closes, what local test evidence supports that claim, and what remains open. A successful commit, test count, or documentation update alone is not acceptance closure. This rule applies generally and supersedes any goal-specific guidance that would prioritize iteration count or convenience over approved acceptance, while preserving local test verification, guarded non-force publication, no-deployment, and continuous-execution constraints.

## Acceptance-complete execution and throughput (user-directed; permanent repository-wide rule)

For **every current and future authorized OMEN goal**, optimize execution for **completed, integrated, approved acceptance behavior per work session**, not the number of commits, lines changed, tool calls, tests added, or progress reports. This rule strengthens the acceptance-first, large-batch, and continuous-execution policies; it does not relax any approval, safety, local verification, or publication requirement.

1. **Audit before implementation.** Reconcile the latest `GOALS.md` acceptance criteria and applicable authoritative specifications with the actual production call paths, dependencies, relevant existing tests, and local verification evidence. Identify the largest coherent, safely reviewable set of independently actionable approved criteria and their foundational dependencies. Do not treat the existence of a helper, API, guard, or adapter as proof of end-to-end behavior.
2. **Build acceptance-complete vertical slices.** Implement the necessary production integration across every affected subsystem in the same coherent batch: authoritative entry points, decision and priority routing, nested effects, transaction staging, rollback, lifecycle/terminal behavior, committed observations, recorder/outbound publication, and legacy compatibility wherever required by the criterion. Establish shared architecture before adding further special-case defensive patches. A narrow correction is justified when it fixes a confirmed defect or safely unblocks an acceptance-critical dependency; otherwise, do not substitute serial isolated guards for functional closure.
3. **Use substantial batches, not artificial quotas.** Prefer one meaningful multi-file implementation batch over repeated one-method commits and reports. Multiple related or independent approved tasks may share a batch when dependency ordering, reviewability, rollback, and failure attribution remain safe. Split only for a concrete dependency, material unresolved design decision, concurrent-change conflict, or demonstrated safety/access constraint; record the reason rather than shrinking batches for convenience.
4. **Continue execution across publication.** Intermediate commits and guarded non-force pushes are checkpoints, never stop conditions or requests for renewed approval. After publication verification, advance immediately to the next independently actionable approved task. Avoid repetitive administrative retrieval, progress narration, and redundant publication cycles; do not skip required current-state checks, pre-publication review, or concurrency protection.
5. **Keep implementation and acceptance evidence distinct.** Report criterion-by-criterion production behavior actually integrated, regression coverage authored, and local test acceptance verified as separate states. A commit, static inspection, or high line count without passing local test execution cannot close acceptance. Preserve the mandatory production-implementation → consolidated-test-authoring → local-verification order and the no-deployment boundary.
6. **Stop only under the existing completion discipline.** Finish all immediately actionable authorized work before reporting. Escalate genuinely unresolved material design decisions with concrete alternatives, continue independent work, and report demonstrated blockers precisely. When the execution environment imposes a real continuation boundary, provide a functional Continue control naming the verified HEAD and remaining acceptance work; never use that control in place of work executable now.

**Success metric:** approved gameplay acceptance criteria implemented end-to-end and verified by local tests, with preserved existing behavior and explicit remaining gaps. Apply this rule to EVENT-001 and every other OMEN goal without requiring the user to repeat it.

## General autonomous intermediate publication (latest user directive; all goals)

For **every authorized OMEN goal**, the agent **may create and push intermediate implementation or test commits** without requesting further permission, using guarded, non-force fast-forward publication to the active goal's dedicated branch (see the per-goal branch rule below). Intermediate commits are checkpoints, not acceptance closure; explicitly label incomplete production work. Preserve the substantive **production implementation before consolidated test authoring** order for each goal: publishing an intermediate implementation commit does not start the test-authoring phase or excuse remaining production work.

**No intermediate permission gates:** Continue autonomously across commits, pushes, milestones, local test runs, and independently actionable tasks. Ask only for genuinely unresolved material design decisions, required external intervention, or approval outside existing scope (such as deployment-triggering changes). Preserve explicit user no-push instructions when task-specific, no deployment, security boundaries, pre-publication review, and required local test verification.

## Mandatory per-goal branch isolation and completion merge (latest user directive; all goals; 2026-12-10)

For **every authorized OMEN goal**, create a **different dedicated branch for each goal** when starting it (or when resuming an active goal that does not yet have its own active goal branch), and **merge that branch into `main` when the goal is completed**:

1. **Dedicated branch per goal:** Branch from current `main` using a distinct per-goal branch name (conventionally `work/<goal-id-lowercase>`, such as `work/omen-cards-001`, `work/omen-event-001`, or `work/omen-engine-001`). Do not push intermediate goal commits directly to `main`, and do not mix commits for different goals on the same branch.
2. **Guarded branch publication:** Publish all intermediate implementation, consolidated regression-test, diagnostic, and goal-register commits to that goal's dedicated branch using guarded, non-force fast-forward pushes without triggering deployment workflows.
3. **Merge to `main` on goal completion:** Once all approved acceptance criteria for the goal are complete and verified by local test execution, re-check `main` HEAD and deployment triggers, merge the completed goal branch into `main` without force-pushing or overwriting concurrent `main` work (requesting explicit approval first if merging would trigger a deployment workflow), and independently verify the resulting `main` commit.

This latest user-directed general rule supersedes older instructions that pushed intermediate goal work directly to `main` or prohibited merging a completed authorized goal branch into `main`. Unrelated merges, force pushes, and deployments remain prohibited without explicit user approval.

## Mandatory implementation → tests → local verification phase ordering (all goals)

1. Inventory the approved production scope and implement all independently actionable production changes before beginning the goal's consolidated test-authoring phase. Intermediate production commits and guarded pushes are permitted; keep advancing production work.
2. After production implementation is complete, author and adapt meaningful regressions in one consolidated test phase, without weakening assertions. Intermediate commits and guarded pushes are permitted.
3. Run the relevant local test suites for final acceptance and act directly according to their results: fix any failures iteratively while preserving assertions and re-run locally until verified. Never infer a pass without executing the tests.

This ordering governs **work content**, not publication cadence or permission to stop. Never deploy as part of verification.

**Final-goal testing only (user-directed, 2026-12-10; all current and future goals):** Do not require intermediate regression runs between production implementation batches. Complete all independently actionable approved production work for the entire goal first; then author or adapt its consolidated regressions, run the relevant test suites locally, and act directly according to their results. Preserve existing assertions, final acceptance criteria, guarded publication, and no deployment. This general rule supersedes conflicting intermediate-test, per-batch-verification, and milestone-testing requirements throughout this repository until the goal's final testing phase.

## General large-batch implementation (latest user directive; all OMEN goals)

**Significantly increase implementation and regression-test batch size across every authorized OMEN goal.** Inventory all independently actionable, approved acceptance criteria and production defects, then implement a substantial multi-task batch with meaningful tests. **Unrelated tasks may share one batch** when each is independently authorized, its dependencies and impact selectors are understood, and the combined change remains reviewable, reversible and safe. Do not restrict batches to a single mechanic or subsystem merely for organizational neatness. Prefer multiple substantive production corrections and corresponding real-engine regressions over serial one-fix/one-test commits; the existing conditional 10-card and 20-test floors are not targets or caps. For unrelated changes, track each task's local test evidence and failures separately, and isolate any failed component before correcting it. **Do not** combine changes across unauthorized goals, introduce unapproved rules, dilute assertions, obscure failure attribution, or expand deployment authorization. Preserve acceptance-first prioritization and continuous execution.

## Progress-driven implementation (latest user directive)

**OMEN-CARDS-001 implementation is progress-driven, not iteration-driven.** Select and prioritize work by its measurable contribution to closing approved gameplay acceptance criteria and correcting confirmed production defects, never by convenience, commit cadence, or increasing test totals. Audit the outstanding criteria, authoritative specifications, runtime behavior and coverage first; inventory all independently actionable, mutually compatible changes, then implement the largest coherent safely reviewable production batch with meaningful real-engine regressions. Do not stop after one or two tests or a single small fix when additional related substantive work remains actionable. Prioritize generated-card lifecycle, Transform state preservation, combat/lethal ordering, event ownership and terminal checkpoint correctness over repetitive generic test permutations. Report concrete criteria closed, behavioral defects corrected, remaining gaps, and local test verification evidence; test count is supporting evidence, not the measure of progress. Identifying the next task is intermediate work, not completion. Continue autonomously within approved scope until acceptance, a material design decision, or a demonstrated external blocker. Preserve the nonrespondable alternate-victory ruling, terminal checkpoints, concurrent changes, guarded non-force publication, and no deployment.

## Current alternate-victory ruling

**Latest approved alternate-victory ruling (2026-12-09):** Alternate-win triggers are **not respondable**. Resolve provisional claims at their existing event checkpoint without opening a Fast-card or other player-priority response window. Preserve condition revalidation at settlement, same battlefield source/controller, nested-event checkpoint semantics, simultaneous qualifying claims awarded to the turn player, and ordinary defeat ordering. This supersedes older guidance requiring alternate-victory response windows; it does not change ordinary Fast/stack timing for other effects.

## Mandatory session bootstrap

When a new OMEN project conversation begins or the user requests continuation of autonomous implementation:

1. Inspect the local workspace and GitHub remote state for `pseudohuman92/omen-card-game`.
2. Read the latest root `AGENTS.md`, current-state `GOALS.md`, current `main` HEAD, any active per-goal branch HEAD, and applicable nested repository instructions. Read `GOALS_HISTORY.md` selectively for the active goal's prior milestones, unresolved decisions, verification provenance and dependencies; do not treat archived status as newer than the current-state register.
3. Identify the active authorized goal from the current `GOALS.md` register; create or switch to its dedicated goal branch (`work/<goal-id-lowercase>`) from `main` if not already active, and reconcile its open acceptance criteria and latest implementation revision against `GOALS_HISTORY.md` and actual local runtime behavior. If a non-active goal is resumed, restore its actionable criteria to `GOALS.md` without silently changing scope or approval.
4. Implement all independently actionable approved production work for the goal, author or adapt its consolidated regressions, and run the relevant test suites locally.
5. Act directly according to the local test results:
   - **Passed:** Record verified local results in `GOALS.md`, commit and fast-forward push to the active goal branch, and merge the goal branch to `main` once every approved criterion for the goal is verified (checking deployment triggers before merging).
   - **Failed:** Diagnose and correct the failure iteratively while preserving regression coverage, and re-run local tests until passing.
6. Continue until the goal is complete, the user explicitly stops execution, an unresolved material design decision requires user input, or a genuine external blocker is established.

Do not require the user to restate existing authorization, reconstruct previous conversation context, or identify the next milestone.

Never substitute an acknowledgement, implementation plan or continuation button for an immediately executable operation. Treat repository instructions and verified goal records as the persistent source of execution state.

Preserve all existing authorization, security, deployment and local verification boundaries.

## Deployment configuration preservation

Preserve the existing hardcoded EC2 deployment host and SSH private-key path in `Scripts/deploy-ec2.sh`. Never remove, blank, replace, or externalize these defaults automatically during unrelated refactoring or deployment-scope changes. Change them only when the user explicitly requests that specific change. Never commit the private key material itself.

## Authorization and change discipline

- Inspect git status, current branch, HEAD, relevant diffs and any submodule status before editing. Preserve existing user changes; never reset, clean, stash, overwrite or switch branches without permission where doing so could disturb work.
- Keep changes within the requested scope. Design/documentation approval does not authorize runtime implementation. An approved implementation task authorizes creating/updating its dedicated per-goal branch, scoped commits and guarded fast-forward pushes to that goal branch, and merging that goal branch to `main` when the goal is complete under the autonomous implementation policy below; it does not authorize unrelated merges or deployment.
- Outside the autonomous implementation policy, do not commit or push, update remote refs, merge remotely, or publish a pull request without explicit user approval. Never force-push without separate explicit authorization.
- Do not deploy, restart production services, change AWS infrastructure, alter firewall/IAM settings, or run destructive operations without explicit approval. Do not use a live production service for development testing.
- For non-implementation tasks, prepare changes and wait for approval before publication unless explicitly authorized.
- Never expose credentials, SSH keys, tokens, keystores or environment secrets in code, logs or commits. Use a dedicated unprivileged development account and isolated workspace on the local runner.

## Workflow artifact storage rule (when editing GitHub Actions workflows)

When authoring or modifying `.github/workflows/` YAML files, do not use `actions/upload-artifact`, `actions/download-artifact`, or equivalent run-artifact storage actions (except `actions/upload-pages-artifact@v3` in `.github/workflows/pages.yml` as the required transport into `actions/deploy-pages@v4`). Keep any workflow-produced outputs bounded, sanitized, and out of `main`; preserve existing release assets without creating releases or triggering deployments. **This workflow hygiene rule does not require agents to trigger, wait for, retrieve, or verify `runner-reports` or CI run reports during implementation tasks; verification is performed locally.**

### Coherent implementation batch size (user-approved)

For active OMEN-CARDS-001 implementation, implement **at least 10 related card classes per batch whenever 10 independently actionable, approved classes are available**. This is a conditional minimum, not a cap: implement a larger coherent authorized batch when feasible. Do not invent card implementations merely to meet the count. Include all necessary shared mechanics, regression tests, goal updates and relevant implementation-guide consistency work in the same batch. Do not intentionally split independently actionable related work into small commits. If fewer cards can safely be included, record the concrete dependency, missing approval, or blocker. Preserve authoritative card data, regression assertions, prerequisite gates, guarded non-force fast-forward publication, local test verification and the no-deployment boundary.

## Autonomous implementation and local verification

Approved implementation authorizes a dedicated per-goal branch, scoped implementation, regression tests, local test execution, commits, guarded fast-forward pushes to that goal branch without intermediate approval, and merging the goal branch to `main` once all goal acceptance criteria pass local verification (subject to deployment approval boundaries). Check deployment triggers before pushing or merging. Run the relevant local tests, inspect their output, and act immediately on their results: fix confirmed failures iteratively while preserving assertions, and re-run locally until passing. Do not push speculative fixes without diagnosing the local failure. Stop only for completion, explicit stop/no-push, unresolved material design decisions, unrelated changes/conflicts, or demonstrated external blockers. Authorization excludes unrelated work, design-only implementation, other repositories, submodule pushes, force pushes, unrelated merges, deployment, infrastructure and destructive operations. Report actual local test outcomes and remaining issues.

### Mandatory access verification and autonomous troubleshooting

Before declaring any tool, connector, repository, file, service, permission or capability inaccessible, complete and record this sequence:

1. Discover the relevant available tools and inspect the supported operations, required arguments and account/installation choices.
2. Attempt the actual requested operation using the identified repository, path, branch/ref and authorized account. Inspect the returned result; do not infer failure from missing context, a previous response, a tool name or an untested assumption.
3. Diagnose the specific result. Distinguish not-found paths or refs, authentication and authorization failures, rate limits, validation errors, transient service failures, unsupported operations and incomplete/truncated responses. Preserve the exact safe-to-share error and the operation that produced it; never expose credentials, tokens or other secrets.
4. Attempt reasonable, authorized recovery methods suited to the diagnosis. Check exact path casing and repository ownership; verify the default branch and current ref; inspect available linked accounts and installations when relevant; try an equivalent supported connector operation or approved GitHub API/raw-file route; and use pagination or sequential line-range retrieval for large responses. Do not broaden access, use unrelated accounts, bypass permissions, or perform destructive/force operations as a recovery shortcut.
5. Re-inspect the result after each recovery attempt. If access is restored, continue the original task immediately from the recovered state. Do not stop at a diagnosis, repeat the same failed call without a reason, or substitute another proposed recovery procedure for an available action.
6. Request user intervention only when an actual attempted operation and reasonable authorized recovery establish that a specific missing permission, account choice, required input or external action cannot be obtained independently.

For repository work, use the available Git operations to inspect the target branch, current HEAD, relevant file/tree state and diffs before changing content. Before publication, re-check the branch head and use a non-force fast-forward update guarded by the expected prior SHA. If the expected head has changed, fetch the new state, reapply the scoped change without overwriting intervening work, and retry only after reviewing that state. After publication, verify the published remote commit, parent/revision and changed-file scope.

Never fabricate tool discovery, calls, results, errors, repository state, tests, commits or publication evidence. Report only operations actually attempted and outcomes actually observed. Do not repeatedly report a blocker after an alternative operation restores access, and do not terminate while an authorized, actionable recovery or continuation remains available.

### Goal and completion discipline

**General continuous-execution and reporting rule (user-directed, all OMEN goals and tasks):** Once an authorized task begins, continue performing every immediately actionable, approved step across milestones, fixes, regression coverage, local test verification, documentation, and guarded publication. Do not stop merely because a commit was published, a milestone was recorded, or the next step was identified. Stop only when all requested acceptance criteria are completed and locally verified, the user explicitly stops, a material unresolved design decision requires user approval, or a demonstrated external blocker prevents further authorized progress. If one subtask is blocked, continue other independent authorized work first. Preserve existing approval, security, no-deployment, and other scope boundaries. Keep progress reports concise and evidence-based, and **always include a fresh functional Continue button** (or copyable continuation prompt when interactive buttons are unavailable) that resumes the latest authorized goal from the verified state without misrepresenting blockers or triggering unapproved work. A button never substitutes for work executable in the current turn.

Read the streamlined `GOALS.md` at every implementation start and continuation as the authoritative current-state register. Consult the relevant sections of `GOALS_HISTORY.md` for historical evidence, detailed requirements, dependencies and approved decisions, without re-importing superseded progress as current status. Maintain stable goal ID, approved scope, priority, measurable criteria, verified local test evidence, remaining actions, current revision and genuine blockers. Update immediately after each verified milestone, before the next actionable batch; distinguish unrun/failed tests from passes, reopen contradicted milestones and preserve completed history. Never expand authorization through bookkeeping or trigger deployment. Carry each actionable milestone through implementation, pre-test review, regression coverage, local test execution, commit, and guarded push. Do not stop at planning or diagnosis; close only when every approved criterion passes local verification.

### Graphical regression evidence

When visual or graphical gameplay verification is performed locally (using a virtual X display such as `xvfb-run` with Godot), capture screenshots at meaningful stable checkpoints and short GIFs for meaningful interactions, animations and transitions. Gameplay acceptance checkpoints must render actual authoritative snapshots from the isolated local server through production scenes and exercise legal server-backed interactions. Synthetic fixtures may supplement regression coverage but cannot satisfy gameplay visual acceptance. Tutorial simulation remains separate. Use bounded capture duration, resolution and file size. Capture only the isolated game viewport, never the desktop, credentials, personal data or raw logs. Inspect the actual captured images and GIF frames locally before accepting graphical changes; report any capture failures explicitly. Do not substitute generated illustrations for actual captures. Headless tests remain capture-free. This policy authorizes local graphical test evidence capture, not deployment or production access.

### Implementation batch size and verification cadence

**Acceptance-first implementation is mandatory (user-directed):** Every OMEN-CARDS-001 implementation batch must be selected by the outstanding approved acceptance criteria, not by convenience or increasing the test count. First audit the latest goal checklist, authoritative card definitions and rules, actual production behavior and existing coverage; identify a concrete unverified or failing gameplay invariant. Implement any needed production correction and meaningful end-to-end or card-specific regression coverage together, maximizing a coherent batch. Prefer closing real card conditions, intrinsic/external event and trigger ownership, combat/attachment/lethal state, generated-only and alternate-victory behavior, catalogue parity and required client/integration acceptance over repeating generic Transform queue, priority or serialization permutations. A parameterized case count alone never proves acceptance; do not add redundant tests or claim a criterion closed without passing local test evidence. Record which acceptance criteria each batch advances and what remains, and preserve guarded non-force publication and no deployment.

**Maximize batch scope (user-directed):** Inventory all currently actionable, mutually compatible approved card implementations, shared mechanics, lifecycle fixes and meaningful regression scenarios. Implement the largest coherent, safely reviewable batch available, including all necessary production changes and tests together. The 10-card and 20-test conditional minimums are floors, never preferred stopping points or caps. Do not artificially delay a necessary safety fix, combine unrelated changes whose risk or failure attribution cannot be safely isolated, pad tests, weaken assertions, or skip required local test verification. Record concrete reasons when dependencies, design decisions or safety require splitting a batch. Preserve the no-deployment boundary.

**General regression-test batch rule (user-approved):** For every active implementation goal, target a **minimum of 20 related regression tests per iteration whenever 20 independently meaningful, authorized scenarios are feasible**. Larger coherent batches are encouraged when justified. Group tests by coherent mechanic, subsystem, or invariant family, and include associated production corrections, shared mechanics, and necessary selector changes before final local verification and guarded publication. This is a conditional minimum, not an unconditional quota, maximum, or permission to invent redundant tests: use fewer than 20 only when the available independent scenarios, a demonstrated dependency, material design decision, genuine blocker, or high-risk change makes 20 inappropriate; record the concrete reason in `GOALS.md`. Do not split independently actionable tests into one-test commits merely for cadence. Unrelated authorized tests and fixes may be bundled under the general large-batch rule when safely reviewable and independently attributable. Preserve all existing assertions, pre-test review, approval boundaries, and no-deployment restrictions. This rule applies repository-wide and complements, rather than replaces, the separate CARDS-001 card-class batch target.

Always maximize the coherent authorized implementation batch. Complete all currently actionable related changes, shared mechanics, fixes and regression coverage together; never choose smaller batches merely for convenience or cadence. Review dependencies and affected tests across the entire batch, preserving assertions and mandatory pre-test review. Do not cross goal authorization boundaries, invent rules, or bypass required local testing; unrelated tasks within authorized scope may be bundled under the general large-batch rule. Real design, dependency, access and safety blockers must be recorded explicitly; they are not permission to weaken acceptance. Document batch scope and local test outcomes in `GOALS.md`, and isolate actual failures before continuing.

### Impact selector maintenance

When adding new production modules or test suites, keep `Scripts/test_impact.py` and `Scripts/test_test_impact.py` dependency mappings accurate and run `python3 -m unittest discover -s Scripts -p "test_test_impact.py"` locally. Prefer independently selectable subsystem test files where practical; do not narrow a shared harness mapping until its dependencies are genuinely isolated.

### Mandatory pre-test review

Whenever implementation changes occur, review the affected test code before running local tests. Identify and update stale references to superseded APIs, classes, methods, scenes, assets, fixtures and behavior. Preserve the original test intent, assertions and coverage; do not weaken tests merely to make them pass. Add regression coverage where appropriate, and distinguish obsolete test assumptions from genuine implementation defects.

### Mandatory diagnostic iteration

Insufficient, ambiguous or incomplete test diagnostics are not a terminal blocker by themselves. When a local test failure cannot be reliably diagnosed, inspect the relevant source and test lifecycle, improve diagnostic output, add progress checkpoints or isolate a minimal reproduction while preserving existing assertions and coverage, then re-run locally. Repeat diagnostic improvements as necessary, identify and correct the underlying defects, and re-run the affected local tests to verify the fixes in the same session. Do not merely report failures, propose fixes or stop after a diagnostic-only step. Identifying a defect is an intermediate milestone, never a completion criterion. Once a concrete defect is identified, implement its correction immediately, preserve coverage, and verify it locally. If multiple defects are known, fix the independently actionable ones without waiting on unrelated uncertainties. Explicitly report any genuine external blocker that prevents a fix or local test execution. Never mask errors, weaken tests or expose secrets/raw credentials. Continue until relevant local tests pass and requested work is complete, or a genuine external blocker or unresolved design decision prevents further action.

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

Keep card instance identity, generated-only restrictions, Transform state preservation and approved Asset-to-Unit readying exception consistent across zones, serialization, AI and UI. Alternate-win claims are nonrespondable, revalidated at settlement, and simultaneous qualifying claims go to the turn player (latest approved ruling).

## Card data and text

Read current JSON before changing cards; do not hardcode historical catalogue counts. Preserve unrelated records and fields. Validate unique IDs, valid Transform destinations, generated-only restrictions, and faction restrictions. Knowledge is persistent, not spent. In card prose repeat one to five same-color icons; use compact notation above five (6{B}, 15{B}). Use paired signed stat modifiers such as +1{A}/+0{H}, explicit temporary durations, and canonical terms such as allied unit, Deplete and Sacrifice. Printed keywords belong in structured fields according to the conventions. Synchronize affected specifications and presentation without silently changing mechanics.

## Protocol, client and artwork

Inspect actual protocol layout and git/submodule status before schema changes; do not assume historical paths are current. Preserve protobuf tags and enum compatibility; never reuse retired identifiers. Regenerate bindings using documented tooling and coordinate server/client changes. Reuse shared client rendering helpers; check all card variants and visibility rules.

Use exact current display names for name-based artwork lookup, preserving stable IDs and existing image content. Inspect Card Art/ and deployment/import paths before moving assets. Follow visual guidelines for new art: contemporary realism, restrained supernatural effects, 5:7 card art, 1:1 icons, no baked-in card UI unless requested. Preserve supplied canvas sizes when integrating existing assets per client instructions. Report missing art; do not fabricate or delete assets without authorization.

## Development and local verification

Inspect installed tools and project build configuration rather than assuming versions. Use the isolated local development checkout and non-production configuration. Verify Git supports the repository's SHA-256 object format.

Run the relevant tests locally and act directly according to their outcomes:
- **Server** (from `Server/`): `mvn test`, `mvn install`, `mvn jetty:run`.
- **Client** (from `Client/`, after staging clean temporary copies of `Guides/omen_cards.json` and `Card Art/` per `Client/AGENTS.md` when needed): `godot --headless --editor --path . --import --quit`, headless regression scenes via `godot --headless --path . tests/regression.tscn` (and isolated suites/scenes), and graphical verification via `xvfb-run` under the graphical evidence policy when visual behavior is modified. Start a local rules engine (`mvn jetty:run`) first when exercising server-backed client or integration flows.
- **Tooling / protocol / audits** (from repository root): `python3 Scripts/protocol_schema.py`, `python3 Scripts/client_asset_audit.py`, `python3 Scripts/artwork_audit.py`, and `python3 -m unittest discover -s Scripts`.
- Never deploy or touch production services as part of verification.

Report exact local commands executed, pass/fail counts, any defects fixed as a result of test failures, and any tests not run. For design-only changes validate JSON and documentation consistency without claiming runtime correctness. For implementation, cover legality, event ordering, zone transitions, cancellation, copies, reconnect, AI and regression behavior as relevant. Balance claims require actual playtesting or simulations; label estimates accordingly.

### Implementation reporting style

User-directed response rules:
- Always provide a continue button (or copyable continuation prompt when interactive buttons are unavailable) at the end of every response. The button must perform a meaningful continuation of the current task or conversation; preserve all authorization and safety boundaries.
- Keep implementation reports concise. Prioritize verified local test outcomes, commits, defects corrected, tests added, outstanding work and blockers over narration. Do not include graphs or diagrams.

### ENGINE-001 batch size (user-directed)

Group related invariant fixes and their regression coverage into larger coherent batches. Prefer completing a subsystem or invariant family per batch rather than one defect/test per commit. Unrelated authorized tasks may be bundled when risks and local test verification remain independently attributable; do not combine incompatible or unreviewable risks merely to meet a quota. Verify with local server tests (and local client/integration suites at goal closure).

