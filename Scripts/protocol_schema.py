#!/usr/bin/env python3
"""Generate Godot protocol bindings from the single pinned server schema tree.

Run from any working directory. The server's src/main/proto is the authoritative
source; no Client/src/proto/*.proto files should be committed.
"""
import argparse
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "Server" / "src" / "main" / "proto"
CLIENT = ROOT / "Client"
OUTPUT = CLIENT / "src" / "proto"
NAMES = ("Types", "ClientMessages", "ServerMessages",
         "ClientGameMessages", "ServerGameMessages")


def validate():
    missing = [name for name in NAMES if not (SOURCE / (name + ".proto")).is_file()]
    copies = sorted(OUTPUT.glob("*.proto"))
    if missing or copies:
        if missing:
            print("Missing authoritative schemas: " + ", ".join(missing), file=sys.stderr)
        if copies:
            print("Duplicate client schema sources: " + ", ".join(str(p) for p in copies),
                  file=sys.stderr)
        return False
    return True


def normalize_generated_whitespace():
    """Remove generator-emitted trailing horizontal whitespace deterministically."""
    for name in NAMES:
        path = OUTPUT / (name + ".gd")
        source = path.read_bytes()
        lines = source.splitlines(keepends=True)
        normalized = b"".join(
            line.rstrip(b" \\t\\r\\n") + (b"\\r\\n" if line.endswith(b"\\r\\n") else b"\\n" if line.endswith(b"\\n") else b"")
            for line in lines
        )
        if normalized != source:
            path.write_bytes(normalized)


def generate(godot):
    for name in NAMES:
        subprocess.run([
            godot, "--headless", "--path", str(CLIENT), "--script",
            "res://addons/protobuf/protobuf_cmdln.gd",
            "--", "--input=" + str(SOURCE / (name + ".proto")),
            "--output=" + str(OUTPUT / (name + ".gd")),
        ], cwd=CLIENT, check=True)
    subprocess.run([sys.executable, str(CLIENT / "tools" /
                                        "sync_card_property_accessors.py")],
                   cwd=CLIENT, check=True)
    normalize_generated_whitespace()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true",
                        help="validate the single-source schema layout")
    parser.add_argument("--generate", action="store_true",
                        help="regenerate Godot bindings from the authoritative schemas")
    parser.add_argument("--godot", default="godot")
    args = parser.parse_args()
    if not args.check and not args.generate:
        parser.error("specify --check or --generate")
    if not validate():
        return 1
    if args.generate:
        generate(args.godot)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
