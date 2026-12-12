# AGENTS.md — OMEN Repository Instructions

**Archives:** [AGENTS_HISTORY.md](AGENTS_HISTORY.md) and [GOALS_HISTORY.md](GOALS_HISTORY.md) hold full historical snapshots. This file, nested `AGENTS.md` files (`Server/`, `Server/src/main/proto/`, `Client/`), and latest approved rulings supersede conflicting archive text. Keep this root file **under 8 KB** (zero Antigravity 24 KB truncation).

## 1. Authority & Targeted Spec Lookup

Read the nearest nested `AGENTS.md` before editing a subsystem. Authoritative specs:
- `Guides/omen_cards.json` (card IDs, costs, knowledge, stats, keywords, types, exact text)
- `Guides/OMEN_Rules_Reference.md` (gameplay semantics) & `Guides/OMEN_Card_Text_Conventions.md` (wording/notation)
- `Guides/Implementation/OMEN_Implementation_Guide.md` (implementation specs; latest approved rulings and JSON supersede historical patches)
- `Guides/design_ideas.md` & `Guides/OMEN_Visual_Aesthetic_Guidelines.md` (faction & visual standards)

**Never dump monolithic `Guides/` files raw.** Extract only needed cards/sections via `.agents/skills/omen-spec-lookup/scripts/query_specs.py`. Never treat source code or proposed designs as approved rulings.

## 2. Mandatory Escalation of Unresolved Design Decisions (2026-12-09)

Ask the user immediately whenever a material unresolved design decision arises (gameplay semantics, replacement/prevention ordering, optional choices, trigger timing, simultaneous events, source lifetime, terminal checkpoints, protocol contracts, or architectural trade-offs). State the ambiguity, sources, risks, options, and recommendation, and wait before implementing dependent behavior. Record approved rulings in the authoritative spec and `goals/<GOAL-ID>.md`; continue unrelated authorized work meanwhile.

## 3. Execution, Branching & Local Verification (2026-12-10)

- **Per-goal branch & sharded state:** Work each goal on `work/<goal-id-lowercase>` from current `main`, tracking live status in `goals/<GOAL-ID>.md` (update `GOALS.md` only on status/merge changes). Never mix goals on one branch or push intermediate commits to `main`.
- **Acceptance-first, large-batch vertical slices:** Prioritize open criteria in `goals/<GOAL-ID>.md` in substantial coherent batches (conditional floors when feasible: **10+ related card classes** for `OMEN-CARDS-001`, **20+ meaningful regressions** per test phase; never pad tests or weaken assertions).
- **Mandatory phase ordering (final-goal testing only):**
  1. Audit criteria & code (offload >5-file scans to `.agents/agents/omen-scout.md`).
  2. Implement **all** independently actionable production edits first (at most a quiet compile check `run_quiet_tests.py server --compile-only`; no intermediate regression runs required).
  3. Run `/compact <focus>` before consolidated test authoring.
  4. Review affected tests, author/adapt consolidated regressions preserving assertions, and keep `Scripts/test_impact.py` + `Scripts/test_test_impact.py` accurate.
  5. **Local verification only:** Remote CI / `runner-reports` polling is **retired globally**. Run local suites via `goal_ctl.py verify` / `run_quiet_tests.py`: offline Maven (`mvn -B -o`) in `Server/`, Godot 4.7.2 headless (`--import --quit` + regression scenes) and `xvfb-run -a` graphical checks in `Client/`, `Scripts/protocol_schema.py`, and Python audits/unittests in `Scripts/` (`--port 0` for local backend integration).
  6. **Act on results:** Diagnose failures immediately, iterate fixes on narrow failing targets (`-Dtest=...` / isolated client suite), then run one full impacted confirmation pass. On pass, record exact commands/counts in `goals/<GOAL-ID>.md`, commit, and guarded push (`--force-with-lease`) to `work/<goal-id-lowercase>`.
  7. **Completion merge:** Once all criteria pass locally, re-check `origin/main` and deploy scripts (`Scripts/deploy-*.sh`; `pages.yml` auto-deploys on `push` to `main` via `ubuntu-latest` as of 2026-12-11). Merge via `goal_ctl.py merge <GOAL-ID>` and verify remote `main` HEAD; ask explicit approval before touching `Scripts/deploy-*.sh`.
- **Continuous autonomous execution (2026-12-12):** Commits, pushes, and tests are checkpoints, never stop gates. Keep working until all goals are done or all remaining are blocked, even if the user disconnects; append progress/blockers/escalations to `AGENT_LOG.md` and push to `origin/main`. Stop only on verified completion, user stop, or full blockage.

## 4. Parallel Multi-Goal & Quota Directives (2026-12-10; Ultra + Mode B + High-Power Subagents)

- **High-power subagents by default (user-authorized 2026-12-10):**
  - **Default subagent tiers:** Spawn `omen-goal-worker` implementation/design subagents on **`Model: "pro"`** (full capability across engine, card, UI, QA, and design tracks) and `omen-scout` read-only scans on **`Model: "inherit"`** (step down to `flash` only if 5h/weekly headroom drops below 25%). Verification remains deterministic local scripts (0 LLM quota). Avoid `/teamwork`.
  - **Weekly-balanced dual pools:** Keep **AI Credit Overages = Never**; route waves to whichever **Gemini**/**Claude** pool has higher `min(5h, weekly)` headroom; use lossless pool failover and `/schedule` across 5h resets.
  - **Context hygiene:** Parallelize reads/edits, `/compact <focus>` at phase boundaries, `/btw` side lookups, `/rewind`, reuse idle subagents (`send_message`), and quiet `<10`-line test summaries (`run_quiet_tests.py`).
- **Mode B (Single-chat orchestration — default; see `.agents/skills/omen-parallel-dispatch`):** `goal_ctl.py plan --max-parallel 8` (pack **all** cleanly disjoint ready goals per wave; serialize overlapping write scopes) → `goal_ctl.py spawn` (SHA-256 worktrees, offline Maven `-B -o`, `--port 0`, `xvfb-run -a`) → one parallel `invoke_subagent` fan-out (`omen-goal-worker`, `Model: "pro"`, `<=25-line` receipts) → thin Coordinator lands via `goal_ctl.py merge`.

## 5. Core OMEN Invariants & Safety Boundaries

- **Gameplay & cards:** Preserve `com.visitor` packages and stable card IDs (`base.*`). Keep legality server-authoritative via `MatchExecutor`; AI obeys identical rules. Use **Action** + independent **Fast** supertype (**Research**/**Graft** retired). Ash has no Trample on Red cards (incl. hybrids); Aegis has no Vigilance/Cancel on Yellow cards (incl. hybrids). Turn-start: Aegis Asset Transform → resource/Shield refresh → Debt → normal draw (opening exception) → other start-of-turn abilities. Preserve Transform state & Asset-to-Unit readying, generated-only rules, and **nonrespondable alternate-victory settlement with turn-player simultaneous tiebreaker** (2026-12-09). Knowledge is persistent; repeat 1–5 same-color icons, compact >5 (`6{B}`); paired signed modifiers (`+1{A}/+0{H}`).
- **Protocol, client & visual checks:** Authoritative schemas live in `Server/src/main/proto/`; never reuse tags; regenerate GDScript via `Scripts/protocol_schema.py`. Preserve PNG canvas sizes/padding (`5:7` art, `1:1` icons). Visual changes require local `xvfb-run -a` viewport captures from authoritative server snapshots, inspected locally.
- **Hard boundaries (enforced by `.agents/hooks.json`):** Never deploy, alter AWS/IAM/firewall, force-push, `reset --hard`, disturb unrelated work, or expose secrets. Preserve hardcoded EC2 host and SSH key defaults in `Scripts/deploy-ec2.sh`. In `.github/workflows/`, omit `upload-artifact`/`download-artifact` (except `upload-pages-artifact@v3` in `pages.yml`).

## 6. Bootstrap & Reporting

1. Check `git status`, `git fetch origin`, `GOALS.md`, and active `goals/<GOAL-ID>.md`.
2. Switch to or spawn `work/<goal-id-lowercase>` from `origin/main` and act immediately.
3. Keep reports concise (exact local commands/counts, commits, defects fixed, remaining criteria/blockers; no diagrams in implementation reports) and end every response with a functional **Continue** prompt naming verified HEAD and next step.
