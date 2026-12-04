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


def sanitize_server_log(raw):
    """Fail closed: retain ordered Java frames, exception classes and fixed events.
    Arbitrary message bodies may contain credentials or private game data.
    """
    frames = re.compile(r"\s*at ((?:com\.visitor|java|javax|jdk|org\.eclipse\.jetty|com\.google\.protobuf)\.[A-Za-z0-9_.$<>]+)\(([A-Za-z0-9_$]+\.java:[0-9]{1,7}|Unknown Source|Native Method)\)\s*")
    exceptions = re.compile(r"\s*(?:(Caused by:|Suppressed:)\s*)?((?:java|javax|com\.visitor|org\.eclipse\.jetty|com\.google\.protobuf)\.[A-Za-z0-9_.$]*(?:Exception|Error))(?::.*)?")
    events = ("Match task failed", "AI game socket failed", "Could not resume connection",
              "Invalid game message", "Could not close AI socket", "Starting a new AI constructed game", "OMEN_AI_CONCEDE_RECEIVED", "OMEN_AI_TERMINAL_SEND_BEGIN", "OMEN_AI_TERMINAL_SEND_COMPLETE", "OMEN_AI_TERMINAL_SESSION_UNAVAILABLE", "OMEN_AI_CLOSE_REQUESTED", "OMEN_AI_CLOSE_CALLBACK")
    result = []
    for line in raw.splitlines()[-10000:]:
        frame = frames.fullmatch(line)
        exc = exceptions.fullmatch(line)
        if frame:
            result.append("at " + frame[1] + "(" + frame[2] + ")")
        elif exc:
            result.append(((exc[1] + " ") if exc[1] else "") + exc[2])
        else:
            for event in events:
                if event in line:
                    result.append(event)
                    break
    return result[-1000:]


def validate_client_log(lines):
    pattern = re.compile("(?:OMEN_PHASE: (?:socket_transport|incremental_updates|zone_movement|card_ui_controls|card_ui_icons|card_ui_hover|card_ui_drag|card_ui_collection|card_ui_badges|card_ui_text|draft_builder|teardown|shutdown_requested)|OMEN_ASSERT_LINE: [0-9]{1,7}|OMEN_INTEGRATION_CHECKS=[0-9]{1,7};FAILURES=[0-9]{1,7}|OMEN_TERMINAL_DIAGNOSTIC=(?:protocol_decode|socket_closed|unsupported_payload|other)|(?:Regression|Sound) checks: [0-9]{1,7}; failures: [0-9]{1,7}|Tutorial completed [0-9]{1,7} steps across [0-9]{1,7} chapters|(?:SCRIPT ERROR|ERROR|WARNING|FAIL): \\[message omitted\\]|(?:res://)?(?:src|tests)/(?:[A-Za-z0-9_-]+/)*[A-Za-z0-9_-]+\\.gd:[0-9]{1,7})")
    return [line for line in lines[-40:] if isinstance(line, str) and len(line) <= 160 and pattern.fullmatch(line)] if isinstance(lines, list) else []
def sanitize_client_log(output):
    result = []
    for line in output.splitlines()[-10000:]:
        line = line.strip()
        if validate_client_log([line]):
            result.append(line)
        else:
            prefix = re.match(r"^(SCRIPT ERROR|ERROR|WARNING|FAIL):", line)
            if prefix:
                result.append(prefix[1] + ": [message omitted]")
            result.extend(re.findall(r"(?:res://)?(?:src|tests)/(?:[A-Za-z0-9_-]+/)*[A-Za-z0-9_-]+\.gd:[0-9]{1,7}", line))
    return validate_client_log(result)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", required=True, type=pathlib.Path)
    parser.add_argument("--report", required=True, type=pathlib.Path)
    parser.add_argument("--port", type=int, default=0)
    args = parser.parse_args()

    root = args.root.resolve()
    client = root / "Client"
    server = root / "Server"
    guides = root / "Guides"
    art = root / "Card Art"
    report = {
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
        if not catalogue.is_file() or not (art / "base").is_dir() or not (art / "placeholders").is_dir():
            report["error_category"] = "asset_stage"
            raise RuntimeError("required_catalogue_or_art_missing")
        assets = client / "assets"
        (assets / "card-data").mkdir(parents=True, exist_ok=True)
        shutil.copy2(catalogue, assets / "card-data" / "omen_cards.json")
        for folder in ("base", "placeholders"):
            shutil.copytree(
                art / folder,
                assets / "card-images" / folder,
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
                "collection_timeout", "matchmaking_timeout", "matchmaking_snapshot", "matchmaking_identifiers",
                "matchmaking_game_type", "match_connect", "match_snapshot",
                "match_game_id", "match_player_id", "match_opponent_id",
                "match_reconnect_connect", "match_reconnect_snapshot", "match_reconnect_identity",
                "concede_send", "concede_game_end", "concede_connection_alive"
            }
            failed_match = re.search(r"OMEN_INTEGRATION_FAILED_CHECKS=([a-z_,]*)", output)
            failed_checks = [
                item for item in (failed_match.group(1).split(",") if failed_match else [])
                if item in known_checks
            ]
            server_log.seek(0)
            server_output = server_log.read().decode("utf-8", errors="replace")
            diagnostics = [name for name, marker in {
                "server_match_task_failed": "Match task failed",
                "server_ai_socket_failed": "AI game socket failed",
                "server_io_exception": "IOException",
                "server_null_pointer": "NullPointerException",
                "server_illegal_state": "IllegalStateException",
                "server_cancelled": "CancellationException",
            }.items() if marker in server_output]
            diagnostics.extend(name for name in ("protocol_decode", "socket_closed", "unsupported_payload", "other")
                               if "OMEN_TERMINAL_DIAGNOSTIC=" + name in output)
            passed = code == 0 and match is not None and failures == 0 and checks >= 10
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
                    if match is not None and failures > 0 else "integration_incomplete"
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
