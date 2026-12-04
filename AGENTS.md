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

## Authorization and change discipline

- Inspect git status, current branch, HEAD, relevant diffs and any submodule status before editing. Preserve existing user changes; never reset, clean, stash, overwrite or switch branches without permission where doing so could disturb work.
- Keep changes within the requested scope. Design/documentation approval does not authorize runtime implementation. An approved implementation task authorizes scoped commits and fast-forward pushes to main under the autonomous implementation policy below; it does not authorize merges or deployment.
- Outside the autonomous implementation policy, do not commit or push, update remote refs, merge remotely, or publish a pull request without explicit user approval. Never force-push without separate explicit authorization.
- Do not deploy, restart production services, change AWS infrastructure, alter firewall/IAM settings, or run destructive operations without explicit approval. Do not use a live production service for development testing.
- For non-implementation tasks, prepare changes and wait for approval before publication unless explicitly authorized.
- Never expose credentials, SSH keys, tokens, keystores or environment secrets in code, logs or commits. Use a dedicated unprivileged development account and isolated workspace on the local runner.

## Autonomous implementation and verification

The user grants standing authorization for approved implementation tasks: implement the requested scope, commit and fast-forward push to main automatically, wait 10 minutes after each push, retrieve the relevant sanitized reports from runner-reports and verify their revision against the pushed SHA. Diagnose and fix implementation-related failures, then commit, push and repeat the same cycle as many times as necessary until the requested implementation is complete and relevant tests pass. Do not request intermediate approval for these scoped actions. Implementation approval includes adding and running relevant regression tests. Do not weaken assertions or conceal failures. If a report is stale or absent, do not treat it as a failure or success; continue checking when supported. Use a one-time scheduled continuation after 10 minutes when the active environment cannot wait; do not claim a continuation is scheduled unless it actually is. If scheduling or connector access is unavailable, report the blocker. Stop on explicit user stop/no-push instructions, unresolved design decisions, unrelated user changes or conflicts, or other blockers requiring user intervention. This authorization does not extend to unrelated changes, design-only tasks, other repositories or submodule pushes, force pushes, deployment, infrastructure changes or destructive operations. Check whether main pushes trigger deployment before publishing; do not bypass deployment approval. Provide a final summary of commits, test results and remaining issues.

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

Server commands (from Server/): mvn test, mvn install, mvn jetty:run. Client commands (from Client/): godot --path ., godot --headless --editor --path . --import --quit. Follow nested instructions on when tests are authorized: run tests when requested or required for new server card implementation; client tests when requested or as part of approved implementation. Use headless mode for routine client tests and Xvfb for explicitly requested graphical verification, and capture screenshots only when explicitly requested. Start a local rules engine first for server-backed client inspection. Never deploy as part of verification.

Report exact commands, results, failures and tests not run. For design-only changes validate JSON and documentation consistency without claiming runtime correctness. For implementation, cover legality, event ordering, zone transitions, cancellation, copies, reconnect, AI and regression behavior as relevant. Balance claims require actual playtesting or simulations; label estimates accordingly.

## Local runner and automated verification

All four verification workflows target the local self-hosted Linux runner labeled `omen-local` (target: `[self-hosted, linux, omen-local]`). The former EC2 runner labeled `omen` is no longer targeted. Local environment verification and catalogue validation have passed; historical EC2 build/test results below are not local-machine results. ChatGPT can edit repository content and read reports through the GitHub connector, but cannot directly SSH into EC2 or access Actions run logs/dispatch endpoints through that connector. Relevant approved pushes to main automatically trigger verification; ask the user to manually dispatch workflows from main when necessary; do not claim execution before retrieving a matching report.

Verification workflows (all retain manual dispatch) and their report paths on the dedicated `runner-reports` branch:

| Workflow under .github/workflows/ | Report path | Scope |
| --- | --- | --- |
| verify-environment.yml | reports/environment/latest.json | Tools, resources, Java 21, swap, sparse checkout and sanitized Git failure categories |
| server-tests.yml | reports/server-tests/latest.json | Maven compilation and existing regression suite |
| client-tests.yml | reports/client-tests/latest.json | Godot import, regression.tscn, sound_effects.tscn and tutorial_flow.tscn |
| catalogue-validation.yml | reports/catalogue-validation/latest.json | Card integrity, faction restrictions, Java class and artwork filename coverage |

Automatic verification policy: server tests trigger on Server/**, Client/src/proto/** and their own workflow file; client tests trigger on Client/**, Server/src/main/proto/**, Card Art/** and their own workflow file; catalogue validation triggers on Guides/**, Server/src/main/java/com/visitor/sets/**, Card Art/** and its own workflow file. Environment verification remains manual. Only main pushes trigger automatic verification, so runner-reports publication cannot recursively trigger these jobs. Documentation-only AGENTS.md changes do not trigger tests. Keep exactly one online runner eligible for the self-hosted, linux, omen-local labels: GitHub assigns only one job at a time to that runner, serializing all local runner workloads including manual environment checks. Do not add a second eligible runner without revisiting scheduling. Keep separate workflow concurrency groups with cancel-in-progress false; a shared concurrency group can discard pending jobs across workflows. GitHub may still replace an older pending run within the same workflow group when newer pushes arrive; verify report revision and manually rerun if necessary. Hosted publication jobs may overlap because they do not consume local runner resources. Automatic verification alone does not authorize source pushes or deployment; scoped implementation pushes are authorized by the policy above, and does not automatically resume a ChatGPT conversation.

The user has explicitly authorized automatic publication of sanitized reports for these four workflows to runner-reports only. This reporting authorization is separate from the autonomous implementation policy; it does not itself authorize pushing source changes, publishing raw logs, adding other report publishers, deploying or modifying infrastructure. Preserve read-only contents permissions on the local runner and separate GitHub-hosted report publication with contents: write. The latter permission is repository-wide; publication code must target only runner-reports. Keep reports allowlisted, excluding credentials, raw logs, hostnames, IP addresses, absolute paths and environment dumps. Do not pass checkout credentials to builds or tests. Use temporary workspaces, timeouts and cleanup; never use the production checkout or start production services.

Verified local environment snapshot (2026-12-04, run 47263516083, revision 2855ffa96032e9311612cb051b93e8296c63c4a3ef6e5740ec9ad8048d1ff94b): Ubuntu 24.04 x86_64, 16 logical CPUs, 15661 MiB RAM, 40959 MiB swap (39389 MiB free), 704640 MiB free disk, Git 2.43.0, Java 21.0.13.1 selected, Maven 3.8.7, Godot 4.7.2, protoc 3.21.12, Python 3.12.3, Xvfb and xvfb-run available. Sparse Server/ and Guides/ checkout passed. GPU and actual Godot import/test execution are not verified. Preserve sequential tests and sparse checkout; do not increase parallelism until justified by measured results.

Verified local catalogue baseline (run 47262723957, same revision): 257 records, 26 Transform pairs, zero duplicate IDs, invalid Transform links, long knowledge icon sequences, Red Trample or Yellow Vigilance/Cancel violations. 169 matching Java class filenames, 88 missing classes, one obsolete class (base.SkyMarcher), 190 matching artwork filenames, 67 missing. Corrected ID lists were populated. This is structural coverage, not semantic equivalence. Local server run 47263786412 at 9226770 passed compilation and all 140 tests with optimized JVM settings. Local client run 47264116421 at the same revision passed checkout, import and tutorial flow; regression timed out at 300 seconds and sound effects failed. Client baseline is not passing.

Historical EC2 environment snapshot (2026-12-04, environment run 47260336130): Ubuntu 26.04, 2 vCPU, 908 MiB RAM, 2047 MiB swap, 9654 MiB free disk, Git 2.53.0, Java 21.0.13.1 selected from /usr/lib/jvm/java-21-openjdk-amd64, Maven 3.9.12, Godot 4.7.2, protoc 3.21.12, Python 3.14.4, Xvfb and xvfb-run installed. These are observed values, not permanent requirements; retrieve fresh reports before relying on them. Full checkout previously failed; SHA-256 initialization, shallow blob-filtered fetch and cone sparse checkout of Server/ and Guides/ succeeded with authenticated lazy fetching and extended timeouts. Avoid fetching artwork blobs for server work.

Historical EC2 server baseline (run 47260604661, revision 6e3c75af17399ce838c0117b4b3929e55564026b5c3e70c9a96f733d53798760): compilation passed and 140 tests passed, zero failures/errors/skips. That run used one build thread, 384 MiB Maven heap and 256 MiB test heap with Serial GC. The local runner workflow now specifies one build thread, 2 GiB Maven heap, 512 MiB metaspace, G1 GC; one reused test fork, 1 GiB heap, 512 MiB metaspace, G1 GC. Local settings are not yet execution-verified. These are JVM limits, not a total host memory cap. Preserve the POM's protobuf generation configuration. This baseline does not prove implementation of outstanding approved designs.

Client and catalogue workflows were published at e0831b36dfaa320f796100806fe84b1c4c7d4657e233d97d81203d69622fd286; first execution reports were retrieved. Client run 47261141858 completed Git checkout but directory validation failed because a Python single-element tuple was written as a string; no Godot tests ran. Catalogue run 47261166641 reported 257 records, 26 Transform pairs, zero duplicate IDs or invalid destinations, 169 matching Java classes, 88 missing classes, one obsolete class, and 190 matching artwork filenames (67 missing). Its text regexes and ID sanitizer were over-escaped, so the initial pass did not establish text validation and ID lists were empty. The correction fixes both tuple checks and regex escaping; independent checks of the current JSON confirm zero long icon sequences, Red Trample or Yellow Vigilance/Cancel violations. The corrected catalogue workflow has since passed on the local runner (see below); client execution has since been verified with failures (see local baseline). Historical client baseline used Xvfb and software OpenGL Compatibility. Routine client verification now uses headless Godot with Dummy audio and isolated data/config/cache. Manual graphical mode uses Xvfb and Forward Plus without forcing software rendering; it publishes separately to reports/client-tests/graphical.json under the existing client workflow authorization. Neither mode captures screenshots or starts a live server. Headless results do not establish rendering correctness. Imported resources only are cached locally for the exact Client tree, Godot binary hash and architecture; always run editor import, retain one successful cache revision, never cache user data or credentials. Cache is main-only and optional. New modes and cache have not been execution-verified. Catalogue validation checks structural integrity, class filenames and artwork paths via Git tree without downloading illustrations; missing implementations/artwork are coverage gaps, not semantic validation or necessarily test failures. AI simulation workflow is not configured.

Client diagnostics: regression uses a self-contained loopback WebSocket peer, not a live backend. SoundEffects.gd currently snapshots Health but does not trigger damage cues on decreases, contrary to sound_effects.gd assertions. This is a source-level finding, not a confirmed complete diagnosis. Diagnostic workflow retains timeout output in memory, publishes only fixed categories, repository-relative script locations and numeric summaries, uses Dummy audio for reproducibility, and requires explicit test completion summaries. No production code changes are authorized by this investigation. Rerun to establish actual failure locations; no raw logs are published.

Headless run 47266392689 at aa6d5e2: import 11s (cache miss), regression 156 checks/2 failures and 300s timeout despite completion summary, audio 32 checks/2 damage failures in 5s, tutorial 45 steps in 3s but script errors. Client artwork is ignored by Git; verification must stage the approved database and base/placeholder art from Guides and Card Art before import. Cache key includes all three source inputs and engine binary. Replace stale Essence Conversion asset assertion with approved Assassin art; restore damage cues on Health decreases and explicitly clean up test sockets before quitting. Shutdown correction is provisional until rerun; do not mask timeouts or assertion failures. No production services required.

Stabilization iteration 1: preserve all regression assertions, cap headless FPS at 60, add a 120-second failing watchdog, report named phase and failed assertion ordinal, restrict source locations to error blocks, and remove duplicate explicit socket free and frame waits during teardown. Audio baseline 32/32 passed at b508cd7; tutorial and regression remain failing. Do not claim isolated suites or cache reuse until verified.

For every verification retrieve the latest report from runner-reports, check its revision and run ID against the intended run, distinguish checkout/build/test failures and not-run phases, and report exact results and limitations. If a report is missing or stale, ask for the workflow status or relevant sanitized diagnostics; do not infer success. Reports overwrite latest.json, so use Git history if historical comparison is needed.

## Completion report

Summarize changed files, behavior, validation, remaining risks, unresolved questions and git status. Clearly distinguish prepared changes from committed or pushed changes. Never claim a build, test, deployment or push succeeded without evidence.

Stabilization iteration 2: report 47268872712 confirms shutdown_requested but process times out, assertion 156 fails, audio 32/32 passes. Added finer UI checkpoints and allowlisted error kinds; insufficient diagnostics require another implementation iteration, not stopping. Catalogue source changes now trigger client verification.
