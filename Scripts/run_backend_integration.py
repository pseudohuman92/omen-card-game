#!/usr/bin/env python3
"""Run a bounded Godot-to-Jetty smoke test and emit only sanitized evidence."""

from __future__ import annotations

import argparse
import json
import os
import pathlib
import re
import shutil
import signal
import socket
import subprocess
import sys
import tempfile
import time


def run_command(args, cwd, env, timeout):
    try:
        result = subprocess.run(
            args,
            cwd=cwd,
            env=env,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            errors="replace",
            timeout=timeout,
            check=False,
        )
        return result.returncode, result.stdout
    except subprocess.TimeoutExpired as exc:
        output = exc.stdout or ""
        if isinstance(output, bytes):
            output = output.decode("utf-8", errors="replace")
        return 124, output


def version(command):
    try:
        code, output = run_command(command, pathlib.Path.cwd(), os.environ.copy(), 15)
    except OSError:
        return None
    if code not in (0,):
        return None
    for line in output.splitlines():
        match = re.search(r"\b[0-9]+(?:\.[0-9]+){1,3}(?:[-+][A-Za-z0-9.]+)?\b", line)
        if match:
            return match.group(0)
    return None


def reserve_loopback_port():
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as listener:
        listener.bind(("127.0.0.1", 0))
        return listener.getsockname()[1]


def port_ready(port, process, timeout_seconds):
    deadline = time.monotonic() + timeout_seconds
    while time.monotonic() < deadline:
        if process.poll() is not None:
            return False
        try:
            with socket.create_connection(("127.0.0.1", port), timeout=1):
                return True
        except OSError:
            time.sleep(0.5)
    return False


def terminate_group(process):
    if process is None:
        return
    # Signal the process group even if Maven has exited; a surviving child
    # must not leave a local listener behind after the test finishes.
    try:
        os.killpg(process.pid, signal.SIGTERM)
    except ProcessLookupError:
        return
    try:
        process.wait(timeout=20)
    except subprocess.TimeoutExpired:
        try:
            os.killpg(process.pid, signal.SIGKILL)
        except ProcessLookupError:
            pass
        try:
            process.wait(timeout=5)
        except subprocess.TimeoutExpired:
            pass


def redact_log(text, limit=1000):
    # Redact before truncating, including multiline private keys.
    text = re.sub(r"-----BEGIN [^-]*PRIVATE KEY-----[\s\S]*?(?:-----END [^-]*PRIVATE KEY-----|$)", "[REDACTED KEY]", text)
    text = re.sub(r"\x1b\[[0-?]*[ -/]*[@-~]", "", text)
    text = re.sub(r"(?im)(authorization\s*[:=]\s*).*", r"\1[REDACTED]", text)
    text = re.sub(r"(?im)((?:cookie|set-cookie)\s*[:=]\s*).*", r"\1[REDACTED]", text)
    text = re.sub(r"""(?i)(["']?(?:password|passwd|pwd|secret|token|api[_-]?key|access[_-]?key|session[_-]?id|credential|private[_-]?key)["']?\s*[:=]\s*)(?:"[^"]*"|'[^']*'|[^\s,;]+)""", r"\1[REDACTED]", text)
    text = re.sub(r"(?i)\b(?:bearer|basic)\s+[A-Za-z0-9+/=_\-.]+", "[REDACTED AUTH]", text)
    text = re.sub(r"\b(?:gh[pousr]_[A-Za-z0-9_]+|github_pat_[A-Za-z0-9_]+|AKIA[A-Z0-9]{16}|ASIA[A-Z0-9]{16}|eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+)\b", "[REDACTED TOKEN]", text)
    text = re.sub(r"(?i)\b(?:file|jar:file):[^\s\"'<>]+", "[REDACTED FILE URI]", text)
    text = re.sub(r"(?i)\b(?:https?|wss?|ssh|jdbc:[a-z]+)://[^\s\"'<>]+", "[REDACTED URL]", text)
    text = re.sub(r"\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b", "[REDACTED EMAIL]", text)
    text = re.sub(r"\b(?:[0-9]{1,3}\.){3}[0-9]{1,3}\b", "[REDACTED IP]", text)
    text = re.sub(r"(?i)(?<![\w:])(?:[0-9a-f]{0,4}:){2,}[0-9a-f:.%]+", "[REDACTED IP]", text)
    text = re.sub(r"(?i)\b[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\b", "[REDACTED ID]", text)
    text = re.sub(r"\bomen-integration-[0-9]+\b", "[REDACTED USER]", text)
    text = re.sub(r"(?i)(?<![\w:/])(?:[a-z]:[\\/]|/)(?:[^\s\"'<>:]+)", "[REDACTED PATH]", text)
    text = re.sub(r"(?im)((?:hostname|username|user\.name|user\.home|host)\s*[:=]\s*)[^\s,;]+", r"\1[REDACTED]", text)
    text = re.sub(r"(?m)^(?!(?:OMEN_INTEGRATION_CHECKS=[0-9]+;FAILURES=[0-9]+|OMEN_TERMINAL_DIAGNOSTIC=(?:protocol_decode|socket_closed|unsupported_payload|other)|OMEN_INTEGRATION_FAILED_CHECKS=[a-z_,]*)$)(?:export\s+)?[A-Z_][A-Z0-9_]*=.*$", "[REDACTED ENV]", text)
    text = re.sub(r"[\x00-\x08\x0b-\x1f\x7f]", "", text)
    return [line[:500] for line in text.splitlines()[-limit:]]

def sanitize_server_log(raw):
    return redact_log(raw, 1000)
def sanitize_client_log(output):
    return redact_log(output, 80)
def validate_client_log(lines):
    return redact_log("\n".join(x for x in lines if isinstance(x, str)), 80) if isinstance(lines, list) else []
def safe_log(lines):
    return redact_log("\n".join(x for x in lines if isinstance(x, str)), 1000) if isinstance(lines, list) else []

def exception_evidence(raw):
    # Scan the entire log, independently of the ordinary tail. Keep bounded
    # context and sanitize before selecting excerpts (including multiline keys).
    lines = redact_log(raw, limit=len(raw.splitlines()) + 1)
    indices = set()
    for i, line in enumerate(lines):
        if re.search(r"Match task failed|AI game socket failed|NullPointerException|IllegalStateException|IOException|CancellationException", line):
            indices.update(range(max(0, i - 2), min(len(lines), i + 25)))
    return [lines[i] for i in sorted(indices)[:400]]

def unexpected_server_failure(diagnostics):
    return any(name in diagnostics for name in (
        "server_match_task_failed", "server_null_pointer", "server_ai_socket_failed",
        "server_illegal_state", "server_io_exception"))

def server_diagnostics(raw):
    return [name for name, marker in {
        "server_match_task_failed": "Match task failed",
        "server_ai_socket_failed": "AI game socket failed",
        "server_io_exception": "IOException",
        "server_null_pointer": "NullPointerException",
        "server_illegal_state": "IllegalStateException",
        "server_cancelled": "CancellationException",
    }.items() if marker in raw]

def finalize_server_diagnostics(report, raw):
    integration = report['integration']
    diagnostics = list(dict.fromkeys(integration.get('diagnostics', []) + server_diagnostics(raw)))
    integration['diagnostics'] = diagnostics
    if unexpected_server_failure(diagnostics) and report['status'] == 'passed':
        report['status'] = 'failed'
        integration['status'] = 'failed'
        report['error_category'] = 'server_exception'


def client_runtime_failure(output):
    return bool(re.search(r"(?m)^\s*(?:SCRIPT ERROR:|ERROR:)", output))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", required=True, type=pathlib.Path)
    parser.add_argument("--report", required=True, type=pathlib.Path)
    parser.add_argument("--port", type=int, default=0)
    parser.add_argument("--scenario", choices=("full", "draft", "ai", "pvp"), default="full")
    args = parser.parse_args()

    root = args.root.resolve()
    client = root / "Client"
    server = root / "Server"
    guides = root / "Guides"
    art = root / "Card Art"
    from test_impact import environment_fingerprint
    report = {
        "environment_fingerprint": environment_fingerprint(),
        "run_id": os.environ.get("GITHUB_RUN_ID", "local"),
        "revision": os.environ.get("GITHUB_SHA", "local"),
        "status": "failed",
        "error_category": "not_run",
        "duration_seconds": 0,
        "tools": {"java": None, "maven": None, "godot": None},
        "checkout": {"status": "passed"},
        "client_import": {"status": "not_run", "duration_seconds": 0},
        "server": {"status": "not_run", "duration_seconds": 0},
        "integration": {
            "status": "not_run",
            "duration_seconds": 0,
            "checks": 0,
            "failures": 0,
            "failed_checks": [],
        },
    }
    started = time.monotonic()
    server_process = None
    server_log = None

    try:
        for tool in ("java", "mvn", "godot"):
            if shutil.which(tool) is None:
                report["error_category"] = "tool_unavailable"
                raise RuntimeError("required_tool_unavailable")
        java_home = pathlib.Path("/usr/lib/jvm/java-21-openjdk-amd64")
        test_env = os.environ.copy()
        if (java_home / "bin" / "java").is_file():
            test_env["JAVA_HOME"] = str(java_home)
            test_env["PATH"] = str(java_home / "bin") + os.pathsep + test_env.get("PATH", "")
        report["tools"]["java"] = version(["java", "-version"])
        report["tools"]["maven"] = version(["mvn", "--version"])
        report["tools"]["godot"] = version(["godot", "--version"])

        catalogue = guides / "omen_cards.json"
        if not catalogue.is_file() or not (art / "base").is_dir() or not (art / "set2").is_dir() or not (art / "placeholders").is_dir():
            report["error_category"] = "asset_stage"
            raise RuntimeError("required_catalogue_or_art_missing")
        assets = client / "assets"
        (assets / "card-data").mkdir(parents=True, exist_ok=True)
        shutil.copy2(catalogue, assets / "card-data" / "omen_cards.json")
        for folder in ("base", "set2", "variants", "placeholders"):
            src_folder = art / folder
            if not src_folder.is_dir():
                continue
            dst_folder = assets / "card-images" / folder
            if dst_folder.exists() and dst_folder.resolve() == src_folder.resolve():
                continue
            shutil.copytree(
                src_folder,
                dst_folder,
                dirs_exist_ok=True,
            )

        with tempfile.TemporaryDirectory(prefix="omen-integration-") as temp:
            temp_path = pathlib.Path(temp)
            test_env.update(
                XDG_DATA_HOME=str(temp_path / "data"),
                XDG_CONFIG_HOME=str(temp_path / "config"),
                XDG_CACHE_HOME=str(temp_path / "cache"),
            )
            import_started = time.monotonic()
            code, _output = run_command(
                ["godot", "--headless", "--editor", "--path", str(client), "--import", "--quit"],
                client,
                test_env,
                900,
            )
            report["client_import"] = {
                "status": "passed" if code == 0 else "failed",
                "duration_seconds": round(time.monotonic() - import_started),
            }
            if code != 0:
                report["error_category"] = "client_import" if code != 124 else "timeout"
                raise RuntimeError("client_import_failed")

            port = args.port if args.port else reserve_loopback_port()
            server_started = time.monotonic()
            server_log = tempfile.TemporaryFile(mode="w+b")
            server_process = subprocess.Popen(
                [
                    "mvn",
                    "jetty:run",
                    "-Djetty.http.host=127.0.0.1",
                    "-Djetty.http.port=%d" % port,
                    "-Dvisitor.ai.actionDelayMillis=0",
                    "-Dvisitor.integration.trace=true",
                ],
                cwd=server,
                env=test_env,
                stdout=server_log,
                stderr=subprocess.STDOUT,
                start_new_session=True,
            )
            ready = port_ready(port, server_process, 120)
            report["server"] = {
                "status": "passed" if ready else "failed",
                "duration_seconds": round(time.monotonic() - server_started),
            }
            if not ready:
                report["error_category"] = "server_startup"
                raise RuntimeError("server_startup_failed")

            integration_started = time.monotonic()
            integration_env = dict(test_env)
            integration_env["OMEN_TEST_PORT"] = str(port)
            integration_env["OMEN_INTEGRATION_SCENARIO"] = args.scenario
            report["scenario"] = args.scenario
            code, output = run_command(
                [
                    "godot",
                    "--headless",
                    "--audio-driver",
                    "Dummy",
                    "--path",
                    str(client),
                    "res://tests/integration_smoke.tscn",
                ],
                client,
                integration_env,
                150,
            )
            report["client_log"] = sanitize_client_log(output)
            match = re.search(
                r"OMEN_INTEGRATION_CHECKS=([0-9]+);FAILURES=([0-9]+)", output
            )
            checks = int(match.group(1)) if match else 0
            failures = int(match.group(2)) if match else 0
            known_checks = {
                "integration_port_valid", "integration_endpoint_loopback",
                "profile_connect", "profile_login", "collection_nonempty",
                "collection_timeout", "collection_decode", "matchmaking_timeout", "matchmaking_snapshot", "matchmaking_identifiers",
                "matchmaking_game_type", "match_connect", "match_snapshot",
                "match_game_id", "match_player_id", "match_opponent_id",
                "match_reconnect_connect", "match_reconnect_snapshot", "match_reconnect_identity",
                "concede_send", "concede_game_end", "concede_connection_alive", "ai_opening_priority", "ai_keep_send", "ai_opening_progress", "ai_main_priority", "ai_pass_send", "ai_pass_progress", "ai_turn_commands", "ai_turn_change", "concede_loss", "terminal_transport_closed", "terminal_once", "malformed_send", "malformed_state", "illegal_play_send", "illegal_play_state", "illegal_phase_fixture", "illegal_phase_send", "illegal_phase_state", "rejected_reconnect", "rejected_replay", "rejected_replay_equal", "ai_second_turn_commands", "ai_second_turn_change", "ai_rematch", "ai_rematch_connect", "ai_natural_commands", "ai_natural_terminal", "ai_natural_closed", "ai_natural_once", "ai_natural_profile_alive", "pvp_profiles_connect", "pvp_profiles_login", "pvp_queue_send", "pvp_pair", "pvp_identity", "pvp_match_connect", "pvp_live_snapshots", "pvp_live_identity", "pvp_keep", "pvp_opening_sync", "pvp_turn_commands", "pvp_turn_sync", "pvp_concede", "pvp_terminal", "pvp_outcomes", "pvp_terminal_close", "pvp_natural_profiles_connect", "pvp_natural_profiles_login", "pvp_natural_queue_send", "pvp_natural_pair", "pvp_natural_identity", "pvp_natural_match_connect", "pvp_natural_live_snapshots", "pvp_natural_live_identity", "pvp_natural_keep", "pvp_natural_opening_sync", "pvp_natural_commands", "pvp_natural_terminal", "pvp_natural_outcomes", "pvp_natural_close", "draft_profile_connect", "draft_profile_login", "draft_queue", "draft_started", "draft_transport", "draft_offer", "draft_pick", "draft_pick_progress", "draft_all_picks", "draft_completed", "draft_pool_40", "draft_deck_submit", "draft_deck_accepted", "draft_illegal_send", "draft_illegal_state", "draft_invalid_deck_send", "draft_invalid_deck_rejected", "draft_excess_send", "draft_excess_rejected", "draft_transport_closed", "draft_match_connect", "draft_match_snapshot", "draft_match_concede", "draft_match_terminal", "draft_profile_closed", "draft_scene_reconnect", "draft_scene_close"
            }
            failed_match = re.search(r"OMEN_INTEGRATION_FAILED_CHECKS=([a-z_,]*)", output)
            failed_checks = [
                item for item in (failed_match.group(1).split(",") if failed_match else [])
                if item in known_checks
            ]
            server_log.seek(0)
            server_output = server_log.read().decode("utf-8", errors="replace")
            diagnostics = server_diagnostics(server_output)
            diagnostics.extend(name for name in ("protocol_decode", "socket_closed", "unsupported_payload", "other")
                               if "OMEN_TERMINAL_DIAGNOSTIC=" + name in output)
            if client_runtime_failure(output):
                diagnostics.append("client_runtime_error")
            scenario_min_checks = {"full": 106, "draft": 29, "ai": 50, "pvp": 28}
            passed = code == 0 and match is not None and failures == 0 and checks >= scenario_min_checks[args.scenario] and not client_runtime_failure(output) and not unexpected_server_failure(diagnostics)
            report["integration"] = {
                "status": "passed" if passed else "failed",
                "duration_seconds": round(time.monotonic() - integration_started),
                "checks": checks,
                "failures": failures,
                "failed_checks": failed_checks,
                "diagnostics": diagnostics,
            }
            if not passed:
                report["error_category"] = (
                    "timeout" if code == 124 else "integration_assertion"
                    if match is not None and failures > 0 else "server_exception"
                    if unexpected_server_failure(diagnostics) else "integration_incomplete"
                )
                raise RuntimeError("integration_failed")

        report["status"] = "passed"
        report["error_category"] = "none"
    except RuntimeError:
        if report["error_category"] == "not_run":
            report["error_category"] = "unexpected"
    except OSError:
        report["error_category"] = "execution_error"
    finally:
        terminate_group(server_process)
        if server_log is not None:
            server_log.seek(0)
            final_output = server_log.read().decode('utf-8', errors='replace')
            finalize_server_diagnostics(report, final_output)
            report['server_exception_log'] = exception_evidence(final_output)
            server_log.seek(0, os.SEEK_END)
            size = server_log.tell()
            server_log.seek(max(0, size - 2_000_000))
            report['server_log'] = sanitize_server_log(server_log.read().decode('utf-8', errors='replace'))
            server_log.close()
        report["duration_seconds"] = round(time.monotonic() - started)
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")

    print(
        "OMEN backend integration: %s (import=%s, server=%s, checks=%d, failures=%d)"
        % (
            report["status"],
            report["client_import"]["status"],
            report["server"]["status"],
            report["integration"]["checks"],
            report["integration"]["failures"],
        )
    )
    return 0 if report["status"] == "passed" else 1


if __name__ == "__main__":
    sys.exit(main())
