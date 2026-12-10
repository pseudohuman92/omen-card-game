---
name: omen-parallel-dispatch
description: >-
  Runbook for running multiple independent OMEN goals in parallel using Mode B
  (Single-chat orchestration — user-selected default) on Google AI Ultra,
  optimized to maximize total completed work per quota unit (speed secondary,
  correctness non-negotiable).
---

# OMEN Parallel Multi-Goal Dispatch Runbook (Ultra + Mode B + Max-Work Default)

**Primary Objective:** Maximize total merged, verified work per 5-hour and weekly **Google AI Ultra** quota across both **Gemini** and **Claude** pools using **Mode B (Single-chat orchestration)** — trading aggressive burst speed for maximum net completed work per token.

## 1. Pre-Flight DAG, Conflict & Weekly-Balanced Quota Plan
Run inside the thin Coordinator:
`python3 .agents/scripts/goal_ctl.py plan <GOAL-1> <GOAL-2> ...` *(defaults: `--tier ultra --strategy max-work`)*

This validates:
- Only `Active` / `Resumed` goals are scheduled; DAG prerequisites are satisfied.
- Declared write prefixes are disjoint (overlapping core goals such as `OMEN-ENGINE-001` and `OMEN-EVENT-001` are serialized so zero quota is burned resolving semantic merge conflicts).
- Live quota pools (`agy usage --json`) route tracks to whichever pool (`Gemini` vs. `Claude`) has higher `min(5h, weekly)` remaining headroom so **both** weekly Ultra caps are harvested evenly across the week.
- Caps waves at **2–3 cleanly disjoint goals** (stepping down to 1–2 if 5-hour headroom <25%) to avoid rework and redundant post-advance re-tests.

## 2. Spawn Isolated Worktrees
For every goal in Wave 1:
`python3 .agents/scripts/goal_ctl.py spawn <GOAL-ID>`

Each worker receives `/tmp/omen-wt/<goal-id-lowercase>` on `work/<goal-id-lowercase>`, offline Maven (`-B -o` with rwlock cache fallback), zero-copy Client art symlinks, `xvfb-run -a`, and ephemeral `--port 0`.

## 3. Execute Wave via Mode B (Economy-First Subagent Escalation)
Keep the Coordinator ultra-thin (never read source files or raw logs in the Coordinator; run the Coordinator itself on **`Orchestrator (Neon Medium -> Hydrogen Medium)`** or **`Claude Sonnet 5.5`**, switching pools between waves to keep Gemini & Claude weekly balances even).

1. **Launch Wave 1 workers in ONE parallel `invoke_subagent` call** (`Workspace: "inherit"`, pinned to each goal's `/tmp/omen-wt/<goal-id-lowercase>` `Cwd`):
   - **Economy-first `Model` ladder (user-authorized):**
     - **Read-only audits & codebase scans (`omen-scout`):** `Model: "flash"` (or `flash_lite` for pure mechanical extraction).
     - **Card batches, UI cleanup, QA, and test suites (`OMEN-CARDS-001`, `OMEN-ART-QA-002`, `OMEN-CLIENT-*`):** `Model: "flash"` (or `"inherit"` when Coordinator runs on `Gemini 4 Hydrogen Medium` / `Claude Sonnet 5.5`).
     - **Heavy core engine / transaction goals (`OMEN-ENGINE-001`, `OMEN-EVENT-001`):** `Model: "inherit"` on `Orchestrator (Neon Medium -> Hydrogen Medium)` or `Claude Opus 5.5 -> Sonnet 5.5`. Escalate to `pro` / `High` effort or `/boost` **only after 2 failed attempts** on an isolated defect.
     - **Verification:** Rely on deterministic local suites (`goal_ctl.py verify`, 0 LLM quota) rather than spawning an extra LLM verifier agent. Avoid `/teamwork`.
   - **Worker brief must specify:** Goal ID, exact `Cwd`, branch `work/<goal-id-lowercase>`, allowed write prefixes, strict prohibition on editing `GOALS.md` or pushing to `main`, and requirement to return ONLY the `<=25-line` receipt.
2. **Reuse idle workers (`send_message`)** for close follow-ups on the same goal instead of spawning new conversations; wait reactively without polling.
3. **5-hour pacing & lossless failover:** Keep **AI Credit Overages = Never**. If one pool's 5-hour bucket depletes, switch the Coordinator's model selector to the other pool (**Gemini ↔ Claude**) before dispatching the next wave; if both 5-hour buckets drop below 15%, schedule the next wave via `/schedule` after the 5-hour reset rather than wasting retries.
4. **Compact between waves:** Run `/compact Keep merged goal SHAs and Wave 2 plan` after landing Wave 1.

## 4. Serialized Landing & Next Wave
As each worker returns its `<=25-line` verified receipt:
1. Run `python3 .agents/scripts/goal_ctl.py merge <GOAL-ID> --verified-base <base_sha> --retest-on-advance --cleanup`.
2. If `HALT_DEPLOY_TRIGGER` fires (`Website/**`, `Guides/omen_cards.json`, `Client/assets/**`, or `Scripts/deploy-*.sh`), stop and request explicit user approval before passing `--allow-deploy-trigger`.
3. Update the single summary row in `GOALS.md` on `main`, `/compact`, and start (or `/schedule`) Wave 2.
