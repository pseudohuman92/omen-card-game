"""Local dry-run release-packaging validator for OMEN client export presets and version alignment."""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

SEMVER_RE = re.compile(
    r"^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(?:-[0-9A-Za-z][0-9A-Za-z.-]*)?$"
)
PRESET_HEADER_RE = re.compile(r"^preset\.(\d+)$")
PRESET_OPTIONS_HEADER_RE = re.compile(r"^preset\.(\d+)\.options$")
LANDSCAPE_ORIENTATIONS = {"0", "2", "4", '"landscape"', '"reverse_landscape"', '"sensor_landscape"'}
REQUIRED_EXCLUDE_PATTERNS = ("addons/protobuf/test/*", "tests/*")


def _strip_quotes(raw: str) -> str:
    value = raw.strip()
    if len(value) >= 2 and value[0] == '"' and value[-1] == '"':
        return value[1:-1]
    return value


def _is_balanced_godot_value(raw: str) -> bool:
    """Return True once a Godot CFG value has closed all quotes, braces, and brackets."""
    in_string = False
    escaped = False
    depth = 0
    for ch in raw:
        if in_string:
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == '"':
                in_string = False
            continue
        if ch == '"':
            in_string = True
        elif ch in "([{":
            depth += 1
        elif ch in ")]}":
            depth = max(0, depth - 1)
    return not in_string and depth == 0


def parse_godot_cfg(text: str) -> tuple[dict[str, dict[str, str]], list[str]]:
    """Parse a Godot .godot/.cfg file, tracking duplicate sections and duplicate keys."""
    sections: dict[str, dict[str, str]] = {}
    errors: list[str] = []
    current_section: str | None = None
    lines = text.splitlines()
    idx = 0
    while idx < len(lines):
        line = lines[idx]
        stripped = line.strip()
        idx += 1
        if not stripped or stripped.startswith(";"):
            continue
        if stripped.startswith("[") and stripped.endswith("]"):
            section_name = stripped[1:-1].strip()
            if section_name in sections:
                errors.append(f"Duplicate section [{section_name}]")
            else:
                sections[section_name] = {}
            current_section = section_name
            continue
        if "=" not in line:
            if current_section is None:
                continue
            errors.append(f"Unparseable line in [{current_section}]: {stripped}")
            continue
        key, value = line.split("=", 1)
        key = key.strip()
        value_lines = [value.strip()]
        while not _is_balanced_godot_value("\n".join(value_lines)) and idx < len(lines):
            value_lines.append(lines[idx])
            idx += 1
        full_value = "\n".join(value_lines)
        if not _is_balanced_godot_value(full_value):
            errors.append(f"Unterminated value for key '{key}' in [{current_section}]")
        if current_section is None:
            sections.setdefault("__root__", {})[key] = full_value
        else:
            if key in sections[current_section]:
                errors.append(f"Duplicate key '{key}' in [{current_section}]")
            sections[current_section][key] = full_value
    return sections, errors


def _parse_filter_entries(raw: str) -> list[str]:
    cleaned = _strip_quotes(raw)
    if not cleaned:
        return []
    return [item.strip() for item in cleaned.split(",") if item.strip()]


def _extract_desktop_workflow_paths(workflow_path: Path) -> list[str]:
    if not workflow_path.is_file():
        return []
    text = workflow_path.read_text(encoding="utf-8")
    return re.findall(r"'(\.\./visitor-client[^']+)':\s*'\.\./dist/OMEN-[^']+'", text)


def validate_release_exports(root: Path) -> dict[str, object]:
    """Validate Client/project.godot and Client/export_presets.cfg for release packaging."""
    errors: list[str] = []
    project_path = root / "Client" / "project.godot"
    presets_path = root / "Client" / "export_presets.cfg"

    if not project_path.is_file():
        return {"ok": False, "errors": [f"Missing {project_path}"], "version": None, "presets": []}
    if not presets_path.is_file():
        return {"ok": False, "errors": [f"Missing {presets_path}"], "version": None, "presets": []}

    project_text = project_path.read_text(encoding="utf-8")
    project_sections, project_parse_errors = parse_godot_cfg(project_text)
    errors.extend(f"project.godot: {err}" for err in project_parse_errors)

    app_sec = project_sections.get("application", {})
    app_name = _strip_quotes(app_sec.get("config/name", ""))
    if app_name != "OMEN":
        errors.append(f"project.godot: expected [application] config/name=\"OMEN\", got {app_name!r}")

    raw_version = _strip_quotes(app_sec.get("config/version", ""))
    if not raw_version:
        errors.append("project.godot: missing [application] config/version")
    elif not SEMVER_RE.fullmatch(raw_version):
        errors.append(
            f"project.godot: config/version={raw_version!r} must match SemVer MAJOR.MINOR.PATCH[-prerelease]"
        )

    display_sec = project_sections.get("display", {})
    handheld_orientation = display_sec.get("window/handheld/orientation", "").strip()
    if handheld_orientation not in LANDSCAPE_ORIENTATIONS:
        errors.append(
            "project.godot: [display] window/handheld/orientation must be landscape-compatible "
            f"(0, 2, or 4), got {handheld_orientation!r}"
        )

    presets_text = presets_path.read_text(encoding="utf-8")
    if "macosx13.1" in presets_text:
        errors.append("export_presets.cfg: found stale/redundant 'macosx13.1' reference")

    preset_sections, preset_parse_errors = parse_godot_cfg(presets_text)
    errors.extend(f"export_presets.cfg: {err}" for err in preset_parse_errors)

    preset_indices: list[int] = []
    option_indices: list[int] = []
    for sec_name in preset_sections:
        m = PRESET_HEADER_RE.fullmatch(sec_name)
        if m:
            preset_indices.append(int(m.group(1)))
            continue
        m_opt = PRESET_OPTIONS_HEADER_RE.fullmatch(sec_name)
        if m_opt:
            option_indices.append(int(m_opt.group(1)))

    sorted_indices = sorted(preset_indices)
    expected_indices = list(range(len(sorted_indices)))
    if sorted_indices != expected_indices:
        errors.append(
            f"export_presets.cfg: preset indices must be contiguous 0..{len(sorted_indices) - 1}, "
            f"got {sorted_indices}"
        )
    if sorted(option_indices) != sorted_indices:
        errors.append(
            f"export_presets.cfg: [preset.N.options] sections {sorted(option_indices)} "
            f"do not match [preset.N] sections {sorted_indices}"
        )

    seen_names: set[str] = set()
    preset_summaries: list[dict[str, object]] = []
    android_apk_presets: list[str] = []
    android_aab_presets: list[str] = []
    ios_presets: list[str] = []
    platforms_present: set[str] = set()

    for idx in sorted_indices:
        preset = preset_sections[f"preset.{idx}"]
        opts = preset_sections.get(f"preset.{idx}.options", {})
        name = _strip_quotes(preset.get("name", ""))
        platform = _strip_quotes(preset.get("platform", ""))
        export_path = _strip_quotes(preset.get("export_path", ""))
        exclude_entries = _parse_filter_entries(preset.get("exclude_filter", ""))

        if not name:
            errors.append(f"preset.{idx}: missing name")
        elif name in seen_names:
            errors.append(f"preset.{idx}: duplicate preset name {name!r}")
        else:
            seen_names.add(name)

        if not platform:
            errors.append(f"preset.{idx} ({name}): missing platform")
        else:
            platforms_present.add(platform)

        if not export_path:
            errors.append(f"preset.{idx} ({name}): missing export_path")

        for req_pattern in REQUIRED_EXCLUDE_PATTERNS:
            if req_pattern not in exclude_entries:
                errors.append(
                    f"preset.{idx} ({name}): exclude_filter must include {req_pattern!r}"
                )

        if platform == "Windows Desktop" and raw_version:
            allowed_win = {raw_version, f"{raw_version}.0"}
            for field in ("application/file_version", "application/product_version"):
                val = _strip_quotes(opts.get(field, ""))
                if val not in allowed_win:
                    errors.append(
                        f"preset.{idx} ({name}): {field}={val!r} does not match project version {raw_version!r}"
                    )

        elif platform == "macOS":
            for field in ("application/short_version", "application/version"):
                val = _strip_quotes(opts.get(field, ""))
                if raw_version and val != raw_version:
                    errors.append(
                        f"preset.{idx} ({name}): {field}={val!r} does not match project version {raw_version!r}"
                    )

        elif platform == "Android":
            pkg = _strip_quotes(opts.get("package/unique_name", ""))
            if not pkg.startswith("com.visitor."):
                errors.append(
                    f"preset.{idx} ({name}): package/unique_name={pkg!r} must start with 'com.visitor.'"
                )
            vname = _strip_quotes(opts.get("version/name", ""))
            if raw_version and vname != raw_version:
                errors.append(
                    f"preset.{idx} ({name}): version/name={vname!r} does not match project version {raw_version!r}"
                )
            vcode_raw = opts.get("version/code", "").strip()
            if not vcode_raw.isdigit() or int(vcode_raw) < 1:
                errors.append(f"preset.{idx} ({name}): version/code must be a positive integer, got {vcode_raw!r}")
            if opts.get("permissions/internet", "").strip() != "true":
                errors.append(f"preset.{idx} ({name}): permissions/internet must be true")
            if opts.get("architectures/arm64-v8a", "").strip() != "true":
                errors.append(f"preset.{idx} ({name}): architectures/arm64-v8a must be true")

            export_format = opts.get("gradle_build/export_format", "").strip()
            use_gradle = opts.get("gradle_build/use_gradle_build", "").strip()
            if export_format == "0":
                if not export_path.endswith(".apk"):
                    errors.append(f"preset.{idx} ({name}): APK preset export_path must end with .apk")
                android_apk_presets.append(name)
            elif export_format == "1":
                if use_gradle != "true":
                    errors.append(f"preset.{idx} ({name}): AAB preset must enable gradle_build/use_gradle_build=true")
                if not export_path.endswith(".aab"):
                    errors.append(f"preset.{idx} ({name}): AAB preset export_path must end with .aab")
                android_aab_presets.append(name)
            else:
                errors.append(
                    f"preset.{idx} ({name}): gradle_build/export_format must be 0 (APK) or 1 (AAB), got {export_format!r}"
                )

        elif platform == "iOS":
            bundle_id = _strip_quotes(opts.get("application/bundle_identifier", ""))
            if not bundle_id.startswith("com.visitor."):
                errors.append(
                    f"preset.{idx} ({name}): application/bundle_identifier={bundle_id!r} must start with 'com.visitor.'"
                )
            if opts.get("architectures/arm64", "").strip() != "true":
                errors.append(f"preset.{idx} ({name}): architectures/arm64 must be true")
            if not export_path.endswith(".ipa"):
                errors.append(f"preset.{idx} ({name}): iOS export_path must end with .ipa")
            for field in ("application/short_version", "application/version"):
                val = _strip_quotes(opts.get(field, ""))
                if raw_version and val != raw_version:
                    errors.append(
                        f"preset.{idx} ({name}): {field}={val!r} does not match project version {raw_version!r}"
                    )
            ios_presets.append(name)

        preset_summaries.append(
            {
                "index": idx,
                "name": name,
                "platform": platform,
                "export_path": export_path,
            }
        )

    for required_platform in ("Web", "Windows Desktop", "macOS", "Linux", "Android", "iOS"):
        if required_platform not in platforms_present:
            errors.append(f"export_presets.cfg: missing required platform preset {required_platform!r}")

    if not android_apk_presets:
        errors.append("export_presets.cfg: missing Android APK preset (gradle_build/export_format=0)")
    if not android_aab_presets:
        errors.append("export_presets.cfg: missing Android AAB preset (gradle_build/export_format=1)")
    if not ios_presets:
        errors.append("export_presets.cfg: missing iOS preset")

    runnable = preset_sections.get("runnable_presets", {})
    for key, val in runnable.items():
        target_name = _strip_quotes(val)
        if target_name not in seen_names:
            errors.append(
                f"export_presets.cfg: [runnable_presets] {key}={target_name!r} references unknown preset"
            )

    desktop_workflow = root / ".github" / "workflows" / "desktop-exports.yml"
    for expected_path in _extract_desktop_workflow_paths(desktop_workflow):
        count = presets_text.count(expected_path)
        if count != 1:
            errors.append(
                f"export_presets.cfg: desktop-exports.yml expects {expected_path!r} once, found {count}"
            )

    return {
        "ok": not errors,
        "version": raw_version or None,
        "handheld_orientation": handheld_orientation,
        "preset_count": len(preset_summaries),
        "presets": preset_summaries,
        "android_apk_presets": android_apk_presets,
        "android_aab_presets": android_aab_presets,
        "ios_presets": ios_presets,
        "errors": errors,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Dry-run validator for OMEN client export presets and version alignment."
    )
    parser.add_argument(
        "--root",
        type=Path,
        default=Path(__file__).resolve().parent.parent,
        help="Repository root directory (defaults to parent of Scripts/)",
    )
    parser.add_argument("--json", action="store_true", help="Emit JSON report")
    args = parser.parse_args(argv)
    report = validate_release_exports(args.root)
    if args.json:
        print(json.dumps(report, indent=2))
    else:
        if report["ok"]:
            print(
                f"OK: version={report['version']} presets={report['preset_count']} "
                f"android_apk={report['android_apk_presets']} "
                f"android_aab={report['android_aab_presets']} ios={report['ios_presets']}"
            )
        else:
            for err in report["errors"]:
                print(f"ERROR: {err}", file=sys.stderr)
    return 0 if report["ok"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
