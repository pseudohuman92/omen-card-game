#!/usr/bin/env python3
"""Quiet local verification wrapper for OMEN (Server, Client, Protocol, Python, Integration).

Writes complete raw stdout/stderr to a log file and emits:
  - On PASS: a concise <10-line summary (~30 tokens) with exact counts and log path.
  - On FAIL: exact failing test names, error/assertion lines, relevant tracebacks,
    and log path so failures can be diagnosed immediately without drowning context.
"""
from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import time
from pathlib import Path

CLIENT_SCENES = {
    "regression": ("tests/regression.tscn", []),
    "menu_and_assets": ("tests/regression.tscn", ["--", "menu_and_assets"]),
    "deck_collection": ("tests/regression.tscn", ["--", "deck_collection"]),
    "socket_transport": ("tests/regression.tscn", ["--", "socket_transport"]),
    "sound_effects": ("tests/sound_effects.tscn", []),
    "tutorial_flow": ("tests/tutorial_flow.tscn", []),
    "incremental_updates": ("tests/regression.tscn", ["--", "incremental_updates"]),
    "zone_movement": ("tests/regression.tscn", ["--", "zone_movement"]),
    "card_ui_controls": ("tests/regression.tscn", ["--", "card_ui_controls"]),
    "draft_builder": ("tests/regression.tscn", ["--", "draft_builder"]),
    "touch_controls": ("tests/regression.tscn", ["--", "touch_controls"]),
}


def parse_maven_output(text: str) -> dict:
    # Prefer final [INFO] Results: summary if present; fallback to last Tests run line.
    totals = re.findall(
        r"Tests run:\s*(\d+),\s*Failures:\s*(\d+),\s*Errors:\s*(\d+),\s*Skipped:\s*(\d+)",
        text,
    )
    summary = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
    if totals:
        # Final Surefire aggregate line appears last under "Results:".
        t, f, e, s = (int(x) for x in totals[-1])
        summary = {"tests": t, "failures": f, "errors": e, "skipped": s}
    failure_lines: list[str] = []
    capture = False
    for line in text.splitlines():
        if re.search(r"\[(ERROR|WARNING)\]\s*(Failures:|Errors:|COMPILATION ERROR)", line) or "COMPILATION ERROR" in line:
            capture = True
        if capture:
            if line.startswith("[INFO] Tests run:") or line.startswith("[INFO] BUILD "):
                failure_lines.append(line)
                if line.startswith("[INFO] BUILD "):
                    capture = False
            else:
                failure_lines.append(line)
        elif line.startswith("[ERROR]") and not line.startswith("[ERROR] -> [Help"):
            failure_lines.append(line)
    return {"summary": summary, "diagnostics": failure_lines[:120]}


def parse_python_unittest_output(text: str) -> dict:
    m = re.search(r"Ran\s+(\d+)\s+tests?\s+in\s+([0-9.]+)s", text)
    tests = int(m.group(1)) if m else 0
    failed = 0
    errors = 0
    skipped = 0
    mf = re.search(r"failures=(\d+)", text)
    me = re.search(r"errors=(\d+)", text)
    ms = re.search(r"skipped=(\d+)", text)
    if mf:
        failed = int(mf.group(1))
    if me:
        errors = int(me.group(1))
    if ms:
        skipped = int(ms.group(1))

    diag: list[str] = []
    capturing = False
    for line in text.splitlines():
        if line.startswith(("ERROR:", "FAIL:")):
            capturing = True
        if capturing:
            diag.append(line)
    if not diag and (failed or errors or "FAILED" in text):
        diag = text.splitlines()[-60:]
    return {
        "summary": {"tests": tests, "failures": failed, "errors": errors, "skipped": skipped},
        "diagnostics": diag[:120],
    }


def parse_godot_output(text: str) -> dict:
    diag: list[str] = []
    passed_lines: list[str] = []
    for line in text.splitlines():
        low = line.lower()
        if any(tok in low for tok in ("fail", "error", "script error", "assertion", "exception")):
            diag.append(line)
        elif any(tok in low for tok in ("passed", "pass ", "summary", "omen_integration_checks")):
            passed_lines.append(line)
    return {
        "highlights": passed_lines[-5:],
        "diagnostics": diag[:120],
    }


def stage_client_assets_zero_copy(root: Path) -> None:
    """Stage Guides/omen_cards.json and read-only Card Art symlinks into Client/assets."""
    root = root.resolve()
    client_dir = root / "Client"
    card_data_dst = client_dir / "assets" / "card-data" / "omen_cards.json"
    card_data_src = root / "Guides" / "omen_cards.json"
    if card_data_src.is_file() and not card_data_dst.exists():
        card_data_dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(card_data_src, card_data_dst)

    images_dst = client_dir / "assets" / "card-images"
    images_dst.mkdir(parents=True, exist_ok=True)
    for sub in ("base", "set2", "token", "variants", "placeholders"):
        src_dir = (root / "Card Art" / sub).resolve()
        dst_link = images_dst / sub
        if src_dir.is_dir():
            if dst_link.is_symlink() and not dst_link.exists():
                dst_link.unlink()
            if not dst_link.exists() and not dst_link.is_symlink():
                os.symlink(src_dir, dst_link, target_is_directory=True)


def run_and_capture(cmd: list[str], cwd: Path, log_path: Path, env: dict[str, str] | None = None) -> tuple[int, str, float]:
    log_path.parent.mkdir(parents=True, exist_ok=True)
    t0 = time.monotonic()
    proc = subprocess.run(
        cmd,
        cwd=str(cwd),
        env=env,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
        errors="replace",
    )
    elapsed = time.monotonic() - t0
    log_path.write_text(proc.stdout or "", encoding="utf-8")
    return proc.returncode, proc.stdout or "", elapsed


def default_log_path(suite: str) -> Path:
    base = Path(tempfile.gettempdir()) / "omen-verify-logs"
    base.mkdir(parents=True, exist_ok=True)
    return base / f"{suite}.log"


def cmd_server(args: argparse.Namespace) -> int:
    root = Path(args.root).resolve()
    mvn_cmd = ["mvn", "-B"]
    if not args.online:
        mvn_cmd.append("-o")
    if args.compile_only:
        mvn_cmd.extend(["-q", "test-compile"])
        suite = "server-compile"
    else:
        if args.test:
            mvn_cmd.append(f"-Dtest={args.test}")
        mvn_cmd.append("test")
        suite = f"server-{args.test}" if args.test else "server"

    log_path = Path(args.log_file) if args.log_file else default_log_path("server")
    rc, out, elapsed = run_and_capture(mvn_cmd, root / "Server", log_path)
    if rc != 0 and not args.online and ("in offline mode" in out or "PluginResolutionException" in out):
        online_cmd = [tok for tok in mvn_cmd if tok != "-o"]
        online_cmd.insert(2, "-Daether.syncContext.named.factory=rwlock-local")
        rc, out, elapsed2 = run_and_capture(online_cmd, root / "Server", log_path)
        elapsed += elapsed2
    parsed = parse_maven_output(out)
    s = parsed["summary"]
    status = "PASS" if rc == 0 else "FAIL"
    print(
        f"{status} | suite={suite} | tests={s['tests']} | failures={s['failures']} "
        f"| errors={s['errors']} | skipped={s['skipped']} | elapsed={elapsed:.1f}s | log={log_path}"
    )
    if rc != 0:
        diag = parsed["diagnostics"] or out.splitlines()[-60:]
        print("\n".join(diag))
    return rc


def cmd_python(args: argparse.Namespace) -> int:
    root = Path(args.root).resolve()
    cmd = [sys.executable, "-m", "unittest", "discover", "-s", "Scripts", "-p", args.pattern, "-v"]
    log_path = Path(args.log_file) if args.log_file else default_log_path("python")
    rc, out, elapsed = run_and_capture(cmd, root, log_path)
    parsed = parse_python_unittest_output(out)
    s = parsed["summary"]
    status = "PASS" if rc == 0 else "FAIL"
    print(
        f"{status} | suite=python({args.pattern}) | tests={s['tests']} | failures={s['failures']} "
        f"| errors={s['errors']} | skipped={s['skipped']} | elapsed={elapsed:.1f}s | log={log_path}"
    )
    if rc != 0:
        print("\n".join(parsed["diagnostics"]))
    return rc


def cmd_protocol(args: argparse.Namespace) -> int:
    root = Path(args.root).resolve()
    log_path = Path(args.log_file) if args.log_file else default_log_path("protocol")
    rc1, out1, t1 = run_and_capture([sys.executable, "Scripts/protocol_schema.py", "--check"], root, log_path)
    rc2, out2, t2 = run_and_capture(
        [sys.executable, "-m", "unittest", "discover", "-s", "Scripts", "-p", "test_protocol_schema.py", "-v"],
        root,
        log_path.with_suffix(".tests.log"),
    )
    rc = 0 if (rc1 == 0 and rc2 == 0) else 1
    parsed = parse_python_unittest_output(out2)
    s = parsed["summary"]
    status = "PASS" if rc == 0 else "FAIL"
    print(
        f"{status} | suite=protocol | schema_rc={rc1} | tests={s['tests']} | failures={s['failures']} "
        f"| errors={s['errors']} | elapsed={t1 + t2:.1f}s | log={log_path}"
    )
    if rc1 != 0:
        print(out1.strip()[-2000:])
    if rc2 != 0:
        print("\n".join(parsed["diagnostics"]))
    return rc


def cmd_client(args: argparse.Namespace) -> int:
    root = Path(args.root).resolve()
    client_dir = root / "Client"
    stage_client_assets_zero_copy(root)
    log_path = Path(args.log_file) if args.log_file else default_log_path(f"client-{args.suite}")

    if args.import_first or not (client_dir / ".godot").exists():
        imp_rc, imp_out, _ = run_and_capture(
            ["godot", "--headless", "--editor", "--path", ".", "--import", "--quit"],
            client_dir,
            log_path.with_suffix(".import.log"),
        )
        if imp_rc != 0:
            print(f"FAIL | suite=client-import | rc={imp_rc} | log={log_path.with_suffix('.import.log')}")
            print("\n".join(imp_out.splitlines()[-40:]))
            return imp_rc

    suites = list(CLIENT_SCENES.keys()) if args.suite == "all" else [args.suite]
    overall_rc = 0
    for name in suites:
        scene, extra = CLIENT_SCENES[name]
        cmd = ["xvfb-run", "-a", "godot", "--path", ".", scene, *extra] if args.graphical else ["godot", "--headless", "--path", ".", scene, *extra]
        suite_log = log_path if len(suites) == 1 else log_path.with_name(f"{log_path.stem}-{name}.log")
        rc, out, elapsed = run_and_capture(cmd, client_dir, suite_log)
        parsed = parse_godot_output(out)
        status = "PASS" if rc == 0 else "FAIL"
        tail_hint = f" | {parsed['highlights'][-1].strip()}" if parsed["highlights"] else ""
        print(f"{status} | suite=client:{name} | mode={'graphical' if args.graphical else 'headless'} | elapsed={elapsed:.1f}s | log={suite_log}{tail_hint}")
        if rc != 0:
            overall_rc = rc
            diag = parsed["diagnostics"] or out.splitlines()[-50:]
            print("\n".join(diag))
    return overall_rc


def cmd_integration(args: argparse.Namespace) -> int:
    root = Path(args.root).resolve()
    log_path = Path(args.log_file) if args.log_file else default_log_path(f"integration-{args.scenario}")
    report_path = log_path.with_suffix(".report.json")
    cmd = [
        sys.executable,
        "Scripts/run_backend_integration.py",
        "--root",
        str(root),
        "--report",
        str(report_path),
        "--port",
        "0",
        "--scenario",
        args.scenario,
    ]
    rc, out, elapsed = run_and_capture(cmd, root, log_path)
    status = "PASS" if rc == 0 else "FAIL"
    summary_extra = ""
    if report_path.is_file():
        try:
            rep = json.loads(report_path.read_text(encoding="utf-8"))
            integ = rep.get("integration") or {}
            summary_extra = f" | checks={integ.get('checks', '?')} | failures={integ.get('failures', '?')}"
        except (OSError, json.JSONDecodeError):
            pass
    print(f"{status} | suite=integration:{args.scenario}{summary_extra} | elapsed={elapsed:.1f}s | log={log_path}")
    if rc != 0:
        print("\n".join(out.splitlines()[-80:]))
    return rc


def cmd_visual(args: argparse.Namespace) -> int:
    root = Path(args.root).resolve()
    client_dir = root / "Client"
    stage_client_assets_zero_copy(root)
    log_path = Path(args.log_file) if args.log_file else default_log_path("visual")

    if args.import_first or not (client_dir / ".godot").exists():
        imp_rc, imp_out, _ = run_and_capture(
            ["timeout", "120s", "godot", "--headless", "--editor", "--path", ".", "--import", "--quit"],
            client_dir,
            log_path.with_suffix(".import.log"),
        )
        if imp_rc != 0:
            print(f"FAIL | suite=visual-import | rc={imp_rc} | log={log_path.with_suffix('.import.log')}")
            print("\n".join(imp_out.splitlines()[-40:]))
            return imp_rc

    out_dir = Path(args.out_dir).resolve() if args.out_dir else (Path(tempfile.gettempdir()) / "omen-visual-audit")
    out_dir.mkdir(parents=True, exist_ok=True)
    for old_png in out_dir.glob("*.png"):
        old_png.unlink()

    env = os.environ.copy()
    env["OMEN_VISUAL_AUDIT_DIR"] = str(out_dir)
    cmd = [
        "timeout",
        "120s",
        "xvfb-run",
        "-a",
        "godot",
        "--rendering-driver",
        "opengl3",
        "--path",
        ".",
        "res://tests/comprehensive_visual_audit.tscn",
    ]
    rc, out, elapsed = run_and_capture(cmd, client_dir, log_path, env=env)
    parsed = parse_godot_output(out)
    script_errors = [
        ln for ln in out.splitlines()
        if any(tok in ln for tok in ("SCRIPT ERROR", "Parse Error", "FAIL:"))
    ]
    captured_pngs = sorted(p for p in out_dir.glob("*.png") if p.is_file())

    if rc != 0 or script_errors or "COMPREHENSIVE_VISUAL_AUDIT_OK" not in out or not captured_pngs:
        print(
            f"FAIL | suite=visual | rc={rc} | shots={len(captured_pngs)} | errors={len(script_errors)} "
            f"| elapsed={elapsed:.1f}s | log={log_path}"
        )
        diag = script_errors[:30] or parsed["diagnostics"][:30] or out.splitlines()[-40:]
        print("\n".join(diag))
        return rc if rc != 0 else 1

    scripts_dir = str(root / "Scripts")
    if scripts_dir not in sys.path:
        sys.path.insert(0, scripts_dir)
    import visual_compare

    golden_dir = Path(args.golden_dir).resolve() if args.golden_dir else (root / "Client" / "tests" / "golden")
    if args.update_golden:
        res = visual_compare.update_golden(golden_dir, out_dir)
        print(
            f"PASS | suite=visual | mode=update-golden | shots={res['count']} | removed={len(res['removed'])} "
            f"| golden={golden_dir} | elapsed={elapsed:.1f}s | log={log_path}"
        )
        return 0

    if golden_dir.is_dir() and any(golden_dir.glob("*.png")):
        diff_dir = Path(args.diff_dir).resolve() if args.diff_dir else (Path(tempfile.gettempdir()) / "omen-visual-diffs")
        rep = visual_compare.compare(
            golden_dir,
            out_dir,
            threshold=args.threshold,
            max_changed=args.max_changed,
            diff_dir=diff_dir,
        )
        failed_cps = [c for c in rep["checkpoints"] if c["status"] != "passed"]
        status = "PASS" if rep["passed"] else "FAIL"
        print(
            f"{status} | suite=visual | mode=golden-diff | shots={len(captured_pngs)} "
            f"| failed={len(failed_cps)} | missing={len(rep['missing'])} | extra={len(rep['extra'])} "
            f"| elapsed={elapsed:.1f}s | log={log_path}"
        )
        if not rep["passed"]:
            for cp in failed_cps[:15]:
                print(
                    f"  DIFF {cp['checkpoint']}: status={cp['status']} "
                    f"changed={cp.get('changed_fraction', 0.0):.4f} diff={cp.get('diff_image', '-')}"
                )
            if rep["missing"]:
                print(f"  MISSING: {', '.join(rep['missing'][:10])}")
            if rep["extra"]:
                print(f"  EXTRA: {', '.join(rep['extra'][:10])}")
            return 1
        return 0

    # No golden baseline directory present: validate PNG integrity via self-compare (0 diff).
    rep = visual_compare.compare(out_dir, out_dir, threshold=0, max_changed=0.0)
    status = "PASS" if rep["passed"] else "FAIL"
    print(
        f"{status} | suite=visual | mode=capture-verify | shots={len(captured_pngs)} "
        f"| out={out_dir} | elapsed={elapsed:.1f}s | log={log_path}"
    )
    return 0 if rep["passed"] else 1


def cmd_generic(args: argparse.Namespace) -> int:
    command = args.command
    if command and command[0] == "--":
        command = command[1:]
    if not command:
        print("FAIL | no command provided", file=sys.stderr)
        return 2
    cwd = Path(args.cwd).resolve()
    log_path = Path(args.log_file) if args.log_file else default_log_path("cmd")
    rc, out, elapsed = run_and_capture(command, cwd, log_path)
    status = "PASS" if rc == 0 else "FAIL"
    print(f"{status} | cmd={' '.join(command[:4])} | rc={rc} | elapsed={elapsed:.1f}s | log={log_path}")
    if rc != 0:
        print("\n".join(out.splitlines()[-60:]))
    return rc


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(description="Quiet local test runner for OMEN (token-minimal pass output).")
    sub = p.add_subparsers(dest="mode", required=True)

    ps = sub.add_parser("server", help="Run Maven server compile or tests quietly.")
    ps.add_argument("--root", default=".")
    ps.add_argument("--test", default=None, help="Specific JUnit test class/method selector (-Dtest=...).")
    ps.add_argument("--compile-only", action="store_true")
    ps.add_argument("--online", action="store_true", help="Disable Maven -o offline flag.")
    ps.add_argument("--log-file", default=None)

    pp = sub.add_parser("python", help="Run Scripts/ Python unit tests quietly.")
    pp.add_argument("--root", default=".")
    pp.add_argument("--pattern", default="test_*.py")
    pp.add_argument("--log-file", default=None)

    ppr = sub.add_parser("protocol", help="Run protocol schema drift check and unit tests quietly.")
    ppr.add_argument("--root", default=".")
    ppr.add_argument("--log-file", default=None)

    pc = sub.add_parser("client", help="Run Godot client regression suite quietly.")
    pc.add_argument("--root", default=".")
    pc.add_argument("--suite", choices=(*CLIENT_SCENES.keys(), "all"), default="regression")
    pc.add_argument("--graphical", action="store_true", help="Run under xvfb-run -a.")
    pc.add_argument("--import-first", action="store_true")
    pc.add_argument("--log-file", default=None)

    pi = sub.add_parser("integration", help="Run local backend integration smoke test on ephemeral port 0.")
    pi.add_argument("--root", default=".")
    pi.add_argument("--scenario", choices=("full", "draft", "ai", "pvp"), default="full")
    pi.add_argument("--log-file", default=None)

    pv = sub.add_parser("visual", help="Run xvfb-run -a comprehensive visual audit and perceptual diff gate.")
    pv.add_argument("--root", default=".")
    pv.add_argument("--out-dir", default=None, help="Output directory for captured PNGs.")
    pv.add_argument("--golden-dir", default=None, help="Golden baseline PNG directory (optional).")
    pv.add_argument("--diff-dir", default=None, help="Output directory for diff PNGs on failure.")
    pv.add_argument("--threshold", type=int, default=12)
    pv.add_argument("--max-changed", type=float, default=0.01)
    pv.add_argument("--update-golden", action="store_true")
    pv.add_argument("--import-first", action="store_true")
    pv.add_argument("--log-file", default=None)

    pg = sub.add_parser("cmd", help="Run any command quietly, printing full tail only on failure.")
    pg.add_argument("--cwd", default=".")
    pg.add_argument("--log-file", default=None)
    pg.add_argument("command", nargs=argparse.REMAINDER)
    return p


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    dispatch = {
        "server": cmd_server,
        "python": cmd_python,
        "protocol": cmd_protocol,
        "client": cmd_client,
        "integration": cmd_integration,
        "visual": cmd_visual,
        "cmd": cmd_generic,
    }
    return dispatch[args.mode](args)


if __name__ == "__main__":
    raise SystemExit(main())
