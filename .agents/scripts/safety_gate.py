#!/usr/bin/env python3
"""Zero-token Antigravity PreToolUse safety & efficiency gate for OMEN.

Reads Antigravity PreToolUse protojson payload from stdin and writes strict
camelCase protojson output to stdout:
  - {"decision": "deny", "reason": "..."} for prohibited deployment, destructive
    git, or retired CI/runner-reports polling commands.
  - {"decision": "force_ask", "reason": "..."} for pushes to main touching
    deployment-triggering paths (pages.yml / deploy scripts).
  - {} for normal commands so Antigravity's own permission policy applies.
"""
from __future__ import annotations

import json
import os
import re
import subprocess
import sys
from pathlib import Path

DEPLOY_SCRIPTS = (
    "deploy-ec2.sh",
    "deploy-godot-web.sh",
    "deploy-itch.sh",
)

DEPLOY_TRIGGER_PREFIXES = (
    "Website/",
    "Client/assets/",
    "Scripts/deploy-",
)

DEPLOY_TRIGGER_EXACT = frozenset((
    "Guides/omen_cards.json",
))

RETIRED_CI_PATTERNS = (
    re.compile(r"(?:^|\s|/|:)runner-reports(?:\s|$|/|:)"),
    re.compile(r"\bgh\s+run\s+watch\b"),
    re.compile(r"\bgh\s+workflow\s+run\b"),
)

DESTRUCTIVE_GIT_PATTERNS = (
    # Block git push --force / -f, while allowing guarded --force-with-lease.
    re.compile(r"\bgit\b[^;&|\n]*\bpush\b[^;&|\n]*(?:--force(?![-\w])|(?<!\S)-[a-zA-Z]*f[a-zA-Z]*(?!\S))"),
    re.compile(r"\bgit\b[^;&|\n]*\breset\s+--hard\b"),
    re.compile(r"\bgit\b[^;&|\n]*\bclean\b[^;&|\n]*(?:--force|(?<!\S)-[a-zA-Z]*f[a-zA-Z]*(?!\S))"),
)

SHELL_SPLIT = re.compile(r"\s*(?:&&|\|\||;|\n)\s*")


def is_deploy_trigger_path(path: str) -> bool:
    norm = path.replace("\\", "/").lstrip("./")
    return norm in DEPLOY_TRIGGER_EXACT or norm.startswith(DEPLOY_TRIGGER_PREFIXES)


def _check_deploy_script(command: str) -> str | None:
    for segment in SHELL_SPLIT.split(command):
        seg = segment.strip()
        if not seg:
            continue
        for script in DEPLOY_SCRIPTS:
            if re.search(rf"(?:^|[\s/\"']){re.escape(script)}(?:$|[\s\"'])", seg):
                # Permit read-only inspection commands (cat/head/grep/rg/git/ls)
                # or explicit --help / -h invocations.
                if re.match(r"^(?:cat|head|tail|less|rg|grep|git|ls|stat|wc|file|sed\s+-n|python3?\s+.*test)\b", seg):
                    continue
                if re.search(rf"{re.escape(script)}['\"]?\s+(?:--help|-h)\s*$", seg):
                    continue
                return (
                    f"Blocked deployment script execution ({script}). "
                    "Deployments require explicit user approval outside automated hooks."
                )
    return None


def _check_destructive_git(command: str) -> str | None:
    for segment in SHELL_SPLIT.split(command):
        seg = segment.strip()
        if not seg:
            continue
        # Ignore harmless quoted grep/echo/python inspection strings if git is not invoked.
        if re.match(r"^(?:echo|printf|rg|grep|cat)\b", seg):
            continue
        for pattern in DESTRUCTIVE_GIT_PATTERNS:
            if pattern.search(seg):
                return (
                    "Blocked destructive git command (force push, reset --hard, or git clean -f). "
                    "Use guarded --force-with-lease fast-forward updates and preserve unrelated work."
                )
    return None


def _check_retired_ci_polling(command: str) -> str | None:
    for segment in SHELL_SPLIT.split(command):
        seg = segment.strip()
        if not seg:
            continue
        if re.match(r"^(?:rg|grep|git\s+log|git\s+show|cat|head|tail|python3?\s+-m\s+unittest)\b", seg):
            continue
        for pattern in RETIRED_CI_PATTERNS:
            if pattern.search(seg):
                return (
                    "Remote CI / runner-reports verification and polling are retired globally. "
                    "Run local verification via .agents/scripts/goal_ctl.py verify or "
                    ".agents/skills/omen-verify/scripts/run_quiet_tests.py."
                )
    return None


def _pushes_to_main(command: str, cwd: str | None) -> bool:
    for segment in SHELL_SPLIT.split(command):
        seg = segment.strip()
        if not re.search(r"\bgit\b[^;&|\n]*\bpush\b", seg):
            continue
        if re.search(r"(?:^|\s)(?:refs/heads/)?main(?:\s|$)|:refs/heads/main(?:\s|$)|:main(?:\s|$)", seg):
            return True
        # Bare `git push` or `git push origin` while currently on `main`
        tokens = seg.split()
        try:
            push_idx = tokens.index("push")
        except ValueError:
            continue
        positional = [t for t in tokens[push_idx + 1:] if not t.startswith("-")]
        if len(positional) <= 1 and cwd:
            branch = _git_current_branch(cwd)
            if branch == "main":
                return True
    return False


def _git_current_branch(cwd: str) -> str | None:
    try:
        out = subprocess.check_output(
            ["git", "rev-parse", "--abbrev-ref", "HEAD"],
            cwd=cwd,
            stderr=subprocess.DEVNULL,
            timeout=2,
            text=True,
        ).strip()
        return out or None
    except (OSError, subprocess.SubprocessError):
        return None


def _git_changed_files_vs_origin_main(cwd: str) -> list[str]:
    try:
        out = subprocess.check_output(
            ["git", "diff", "--name-only", "origin/main...HEAD"],
            cwd=cwd,
            stderr=subprocess.DEVNULL,
            timeout=2,
            text=True,
        )
        return [line.strip() for line in out.splitlines() if line.strip()]
    except (OSError, subprocess.SubprocessError):
        return []


def evaluate_command(command: str, cwd: str | None = None) -> dict[str, str]:
    if not command or not command.strip():
        return {}

    deploy_err = _check_deploy_script(command)
    if deploy_err:
        return {"decision": "deny", "reason": deploy_err}

    destructive_err = _check_destructive_git(command)
    if destructive_err:
        return {"decision": "deny", "reason": destructive_err}

    ci_err = _check_retired_ci_polling(command)
    if ci_err:
        return {"decision": "deny", "reason": ci_err}

    if cwd and Path(cwd).is_dir() and _pushes_to_main(command, cwd):
        changed = _git_changed_files_vs_origin_main(cwd)
        triggers = [p for p in changed if is_deploy_trigger_path(p)]
        if triggers:
            preview = ", ".join(triggers[:5])
            suffix = f" (+{len(triggers) - 5} more)" if len(triggers) > 5 else ""
            return {
                "decision": "force_ask",
                "reason": (
                    f"Push to main touches deployment-triggering paths ({preview}{suffix}). "
                    "Explicit user approval is required before merging/pushing to main."
                ),
            }

    return {}


def main() -> int:
    raw = sys.stdin.read()
    if not raw.strip():
        print("{}")
        return 0
    try:
        payload = json.loads(raw)
    except json.JSONDecodeError:
        print("{}")
        return 0

    tool_call = payload.get("toolCall") or {}
    args = tool_call.get("args") or {}
    command = args.get("CommandLine") or args.get("command") or ""
    cwd = args.get("Cwd") or payload.get("cwd") or os.getcwd()
    result = evaluate_command(str(command), str(cwd) if cwd else None)
    print(json.dumps(result))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
