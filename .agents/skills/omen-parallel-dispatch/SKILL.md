---
name: omen-parallel-dispatch
description: >-
  Runbook for running multiple independent OMEN goals in parallel using Mode B
  (Single-chat orchestration — user-selected default) across isolated SHA-256 git
  worktrees, quota-tiered subagents, and a serialized flock merge gate.
---

# OMEN Parallel Multi-Goal Dispatch Runbook (Mode B Default)

**Primary Mode:** **Mode B (Single-chat orchestration)** — one thin Coordinator conversation orchestrates 2–3 disjoint goals concurrently via parallel `invoke_subagent` workers in isolated SHA-256 worktrees.

## 1. Pre-Flight DAG, Conflict & Quota Plan
Run inside the Coordinator:
`python3 .agents/scripts/goal_ctl.py plan <GOAL-1> <GOAL-2> ...`

This validates:
- Only `Active` / `Resumed` goals are scheduled.
- DAG prerequisites are satisfied.
- Declared write prefixes are disjoint (overlapping core goals such as `OMEN-ENGINE-001` and `OMEN-EVENT-001` are automatically placed in sequential waves).
- Live quota pools (`agy usage --json` when available) cap wave concurrency when 5-hour headroom drops below 25%.

## 2. Spawn Isolated Worktrees (2–3 Heavy Builds Max per VM)
For every goal in Wave 1:
`python3 .agents/scripts/goal_ctl.py spawn <GOAL-ID>`

Each worker receives `/tmp/omen-wt/<goal-id-lowercase>` on `work/<goal-id-lowercase>`, offline Maven (`-B -o` with rwlock cache fallback), zero-copy Client art symlinks, `xvfb-run -a`, and ephemeral `--port 0`.

## 3. Execute Wave via Mode B (Single-Chat Subagent Fan-Out)
Keep the Coordinator ultra-thin (never read source files or raw logs in the Coordinator thread).

1. **Launch all Wave 1 workers in ONE parallel `invoke_subagent` call** (`Workspace: "inherit"`, each worker explicitly scoped to its spawned `/tmp/omen-wt/<goal-id-lowercase>` `Cwd`):
   - **TypeName:** `omen-goal-worker` (or `define_subagent` with `enable_write_tools: true` if custom `.agents/agents/` discovery is unavailable in the host runtime).
   - **Quota-tiered `Model` selection (user-authorized):**
     - Read-only audits/scans (`omen-scout`): `Model: "flash"`.
     - Routine card/UI/tooling tracks (`OMEN-ART-QA-002`, patterned `OMEN-CARDS-001` batches): `Model: "flash"` (or `"inherit"` when Coordinator runs on `Gemini 4 Hydrogen Medium` / `Claude Sonnet 5.5`).
     - Heavy engine/transaction tracks (`OMEN-ENGINE-001`, `OMEN-EVENT-001`): `Model: "pro"` (or `"inherit"` when Coordinator runs on `Orchestrator`).
   - **Worker brief must include:** Goal ID, exact `Cwd` (`/tmp/omen-wt/<goal-id-lowercase>`), branch `work/<goal-id-lowercase>`, allowed write prefixes, strict instruction NOT to edit `GOALS.md` or push to `main`, and requirement to return ONLY the `<=25-line` receipt.
2. **Wait reactively** (never poll `manage_subagents` in a loop).
3. **Cross-pool quota failover:** Keep **AI Credit Overages = Never**. If one provider pool's 5-hour quota depletes between waves (or before resuming an idle worker), switch the Coordinator chat's model selector to the other pool (**Gemini ↔ Claude**) before sending the next `invoke_subagent` / `send_message`.
4. **Compact between waves:** Run `/compact Keep merged goal SHAs and Wave 2 plan` after Wave 1 lands so Wave 2 starts on a lean Coordinator context.

*(Optional alternatives: **Mode A** runs separate Antigravity App/Web/CLI sessions per worktree across Gemini & Claude pools simultaneously; **Mode C** `/swarm` is used only when the user explicitly invokes `/swarm` for coupled cross-subsystem coordination.)*

## 4. Serialized Landing & Next Wave
As each worker returns its `<=25-line` verified receipt:
1. Run `python3 .agents/scripts/goal_ctl.py merge <GOAL-ID> --verified-base <base_sha> --retest-on-advance --cleanup`.
2. If `HALT_DEPLOY_TRIGGER` fires (`Website/**`, `Guides/omen_cards.json`, `Client/assets/**`, or `Scripts/deploy-*.sh`), stop and request explicit user approval before passing `--allow-deploy-trigger`.
3. Update the single summary row in `GOALS.md` on `main`, `/compact`, and dispatch Wave 2 (or schedule Wave 2 via `/schedule` after the 5-hour quota reset if both pools are <25%).
