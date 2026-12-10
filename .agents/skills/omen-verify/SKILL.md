---
name: omen-verify
description: >-
  Use for final-goal local verification and narrow diagnostic re-runs across
  OMEN Server (Maven), Client (Godot headless / xvfb-run -a), Protocol, Python
  audits/unittests, and local backend integration without flooding context with
  raw passing logs.
---

# OMEN Quiet Local Verification

Remote CI / `runner-reports` verification is retired. Always verify locally using [run_quiet_tests.py](./scripts/run_quiet_tests.py) (or `python3 .agents/scripts/goal_ctl.py verify <GOAL-ID> --cwd <worktree>`).

## Commands

- **Impact-selected full goal verification:**
  `python3 .agents/scripts/goal_ctl.py verify <GOAL-ID> --cwd <worktree>`
- **Fast production compile check (optional during production phase):**
  `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --compile-only`
- **Narrow failing Java test iteration:**
  `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --test FailingTestClass`
- **Full Server suite (offline Maven `-B -o`):**
  `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server`
- **Python tooling/infra unit tests:**
  `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python`
- **Protocol schema & drift check:**
  `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py protocol`
- **Godot client headless / graphical (`xvfb-run -a`):**
  `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite card_ui_controls`
  `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite regression --graphical`
- **Server-backed local integration (ephemeral `--port 0`):**
  `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --scenario full`

## Diagnostic Discipline

1. On PASS, record the exact command and pass counts in `goals/<GOAL-ID>.md`.
2. On FAIL, inspect the surfaced failure trace (or full log path printed in the summary), iterate fixes on the narrow failing target (`--test` or isolated client suite), then run one final full impacted pass before pushing. Never weaken assertions or mask failures.
