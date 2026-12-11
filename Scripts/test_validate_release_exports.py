import io
import json
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path

from validate_release_exports import main, parse_godot_cfg, validate_release_exports

REPO_ROOT = Path(__file__).resolve().parent.parent

VALID_PROJECT_GODOT = """\
config_version=5

[application]

config/name="OMEN"
config/version="0.1.0"
run/main_scene="res://src/MainMenu/MainMenu.tscn"

[display]

window/size/viewport_width=1920
window/size/viewport_height=1080
window/handheld/orientation=4
"""

VALID_EXPORT_PRESETS = """\
[runnable_presets]

Web="Web"
"Windows Desktop"="Windows Desktop"
macOS="macOS"
Linux="Linux Desktop"
Android="Android (APK)"
iOS="iOS"

[preset.0]

name="Web"
platform="Web"
exclude_filter="addons/godot-git-plugin/*,addons/protobuf/test/*,tests/*,tools/*,web/*"
export_path="exports/index.html"

[preset.0.options]

progressive_web_app/orientation=1

[preset.1]

name="Windows Desktop"
platform="Windows Desktop"
exclude_filter="addons/godot-git-plugin/*,addons/protobuf/test/*,tests/*,tools/*,web/*"
export_path="../visitor-client-export/visitor-windows-client.exe"

[preset.1.options]

application/file_version="0.1.0"
application/product_version="0.1.0"
ssh_remote_deploy/run_script="line1
line2"

[preset.2]

name="macOS"
platform="macOS"
exclude_filter="addons/godot-git-plugin/*,addons/protobuf/test/*,tests/*,tools/*,web/*"
export_path="../visitor-client-export/macOs/visitor-macos-client.zip"

[preset.2.options]

application/bundle_identifier="com.visitor.game"
application/short_version="0.1.0"
application/version="0.1.0"

[preset.3]

name="Linux Desktop"
platform="Linux"
exclude_filter="addons/godot-git-plugin/*,addons/protobuf/test/*,tests/*,tools/*,web/*"
export_path="../visitor-client-desktop/visitor-client.x86_64"

[preset.3.options]

binary_format/architecture="x86_64"

[preset.4]

name="Android (APK)"
platform="Android"
exclude_filter="addons/godot-git-plugin/*,addons/protobuf/test/*,tests/*,tools/*,web/*"
export_path="exports/android/OMEN-Android.apk"

[preset.4.options]

gradle_build/use_gradle_build=false
gradle_build/export_format=0
architectures/arm64-v8a=true
version/code=1
version/name="0.1.0"
package/unique_name="com.visitor.omen"
permissions/internet=true

[preset.5]

name="Android (AAB)"
platform="Android"
exclude_filter="addons/godot-git-plugin/*,addons/protobuf/test/*,tests/*,tools/*,web/*"
export_path="exports/android/OMEN-Android.aab"

[preset.5.options]

gradle_build/use_gradle_build=true
gradle_build/export_format=1
architectures/arm64-v8a=true
version/code=1
version/name="0.1.0"
package/unique_name="com.visitor.omen"
permissions/internet=true

[preset.6]

name="iOS"
platform="iOS"
exclude_filter="addons/godot-git-plugin/*,addons/protobuf/test/*,tests/*,tools/*,web/*"
export_path="exports/ios/OMEN-iOS.ipa"

[preset.6.options]

architectures/arm64=true
application/bundle_identifier="com.visitor.omen"
application/short_version="0.1.0"
application/version="0.1.0"
"""


def _write_fixture(
    root: Path,
    project_text: str = VALID_PROJECT_GODOT,
    presets_text: str = VALID_EXPORT_PRESETS,
    workflow_text: str | None = None,
) -> Path:
    client = root / "Client"
    client.mkdir(parents=True, exist_ok=True)
    (client / "project.godot").write_text(project_text, encoding="utf-8")
    (client / "export_presets.cfg").write_text(presets_text, encoding="utf-8")
    if workflow_text is not None:
        wf_dir = root / ".github" / "workflows"
        wf_dir.mkdir(parents=True, exist_ok=True)
        (wf_dir / "desktop-exports.yml").write_text(workflow_text, encoding="utf-8")
    return root


class ValidateReleaseExportsTest(unittest.TestCase):
    def test_live_repository_passes_validation(self):
        report = validate_release_exports(REPO_ROOT)
        self.assertTrue(report["ok"], msg=f"Unexpected errors: {report['errors']}")
        self.assertEqual(report["version"], "0.1.0")
        self.assertEqual(report["preset_count"], 7)
        self.assertEqual(report["android_apk_presets"], ["Android (APK)"])
        self.assertEqual(report["android_aab_presets"], ["Android (AAB)"])
        self.assertEqual(report["ios_presets"], ["iOS"])
        self.assertEqual(report["errors"], [])

    def test_synthetic_valid_fixture_and_multiline_parsing(self):
        with tempfile.TemporaryDirectory() as d:
            root = _write_fixture(Path(d))
            sections, parse_errors = parse_godot_cfg(VALID_EXPORT_PRESETS)
            self.assertEqual(parse_errors, [])
            self.assertIn("line1\nline2", sections["preset.1.options"]["ssh_remote_deploy/run_script"])
            report = validate_release_exports(root)
            self.assertTrue(report["ok"], msg=report["errors"])
            self.assertEqual(report["preset_count"], 7)

    def test_missing_files_fail_cleanly(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            report = validate_release_exports(root)
            self.assertFalse(report["ok"])
            self.assertTrue(any("project.godot" in e for e in report["errors"]))
            (root / "Client").mkdir()
            (root / "Client/project.godot").write_text(VALID_PROJECT_GODOT, encoding="utf-8")
            report = validate_release_exports(root)
            self.assertFalse(report["ok"])
            self.assertTrue(any("export_presets.cfg" in e for e in report["errors"]))

    def test_rejects_missing_or_non_semver_version(self):
        for bad_version in ('config/version=""', 'config/version="0.1"', 'config/version="latest"'):
            with tempfile.TemporaryDirectory() as d:
                proj = VALID_PROJECT_GODOT.replace('config/version="0.1.0"', bad_version)
                report = validate_release_exports(_write_fixture(Path(d), project_text=proj))
                self.assertFalse(report["ok"], msg=f"Expected failure for {bad_version}")
                self.assertTrue(any("config/version" in e for e in report["errors"]))

    def test_rejects_non_omen_app_name(self):
        with tempfile.TemporaryDirectory() as d:
            proj = VALID_PROJECT_GODOT.replace('config/name="OMEN"', 'config/name="visitor-godot-client"')
            report = validate_release_exports(_write_fixture(Path(d), project_text=proj))
            self.assertFalse(report["ok"])
            self.assertTrue(any("config/name" in e for e in report["errors"]))

    def test_rejects_portrait_handheld_orientation(self):
        with tempfile.TemporaryDirectory() as d:
            proj = VALID_PROJECT_GODOT.replace("window/handheld/orientation=4", "window/handheld/orientation=1")
            report = validate_release_exports(_write_fixture(Path(d), project_text=proj))
            self.assertFalse(report["ok"])
            self.assertTrue(any("handheld/orientation" in e for e in report["errors"]))

    def test_rejects_stale_macosx13_1_reference(self):
        with tempfile.TemporaryDirectory() as d:
            presets = VALID_EXPORT_PRESETS.replace(
                'application/version="0.1.0"',
                'application/version="0.1.0"\nxcode/sdk_name="macosx13.1"',
                1,
            )
            report = validate_release_exports(_write_fixture(Path(d), presets_text=presets))
            self.assertFalse(report["ok"])
            self.assertTrue(any("macosx13.1" in e for e in report["errors"]))

    def test_rejects_duplicate_preset_index_and_non_contiguous_indices(self):
        with tempfile.TemporaryDirectory() as d:
            dup = VALID_EXPORT_PRESETS + '\n[preset.6]\nname="Extra"\nplatform="iOS"\n[preset.6.options]\n'
            report = validate_release_exports(_write_fixture(Path(d), presets_text=dup))
            self.assertFalse(report["ok"])
            self.assertTrue(any("Duplicate section [preset.6]" in e for e in report["errors"]))

        with tempfile.TemporaryDirectory() as d:
            gap = VALID_EXPORT_PRESETS.replace("[preset.6]", "[preset.8]").replace(
                "[preset.6.options]", "[preset.8.options]"
            )
            report = validate_release_exports(_write_fixture(Path(d), presets_text=gap))
            self.assertFalse(report["ok"])
            self.assertTrue(any("contiguous" in e for e in report["errors"]))

    def test_rejects_duplicate_preset_name(self):
        with tempfile.TemporaryDirectory() as d:
            dup_name = VALID_EXPORT_PRESETS.replace('name="Android (AAB)"', 'name="Android (APK)"')
            report = validate_release_exports(_write_fixture(Path(d), presets_text=dup_name))
            self.assertFalse(report["ok"])
            self.assertTrue(any("duplicate preset name" in e for e in report["errors"]))

    def test_rejects_missing_protobuf_test_exclude_filter(self):
        with tempfile.TemporaryDirectory() as d:
            bad = VALID_EXPORT_PRESETS.replace(
                'exclude_filter="addons/godot-git-plugin/*,addons/protobuf/test/*,tests/*,tools/*,web/*"',
                'exclude_filter="tests/*"',
                1,
            )
            report = validate_release_exports(_write_fixture(Path(d), presets_text=bad))
            self.assertFalse(report["ok"])
            self.assertTrue(any("addons/protobuf/test/*" in e for e in report["errors"]))

    def test_rejects_windows_version_drift(self):
        with tempfile.TemporaryDirectory() as d:
            bad = VALID_EXPORT_PRESETS.replace('application/file_version="0.1.0"', 'application/file_version="0.2.0"')
            report = validate_release_exports(_write_fixture(Path(d), presets_text=bad))
            self.assertFalse(report["ok"])
            self.assertTrue(any("application/file_version" in e for e in report["errors"]))

    def test_rejects_macos_version_drift(self):
        with tempfile.TemporaryDirectory() as d:
            bad = VALID_EXPORT_PRESETS.replace('application/short_version="0.1.0"', 'application/short_version=""', 1)
            report = validate_release_exports(_write_fixture(Path(d), presets_text=bad))
            self.assertFalse(report["ok"])
            self.assertTrue(any("application/short_version" in e for e in report["errors"]))

    def test_rejects_android_version_and_metadata_defects(self):
        mutations = (
            ('version/name="0.1.0"', 'version/name="9.9.9"', "version/name"),
            ("version/code=1", "version/code=0", "version/code"),
            ('package/unique_name="com.visitor.omen"', 'package/unique_name="org.example.app"', "package/unique_name"),
            ("permissions/internet=true", "permissions/internet=false", "permissions/internet"),
            ("architectures/arm64-v8a=true", "architectures/arm64-v8a=false", "architectures/arm64-v8a"),
            ("gradle_build/use_gradle_build=true", "gradle_build/use_gradle_build=false", "use_gradle_build"),
        )
        for old, new, expected in mutations:
            with tempfile.TemporaryDirectory() as d:
                bad = VALID_EXPORT_PRESETS.replace(old, new, 1)
                report = validate_release_exports(_write_fixture(Path(d), presets_text=bad))
                self.assertFalse(report["ok"], msg=f"Expected failure for {new}")
                self.assertTrue(any(expected in e for e in report["errors"]), msg=report["errors"])

    def test_rejects_ios_version_and_metadata_defects(self):
        mutations = (
            ('application/bundle_identifier="com.visitor.omen"', 'application/bundle_identifier="org.other.app"', "bundle_identifier"),
            ("architectures/arm64=true", "architectures/arm64=false", "architectures/arm64"),
            ('export_path="exports/ios/OMEN-iOS.ipa"', 'export_path="exports/ios/OMEN-iOS.zip"', ".ipa"),
        )
        for old, new, expected in mutations:
            with tempfile.TemporaryDirectory() as d:
                bad = VALID_EXPORT_PRESETS.replace(old, new, 1)
                report = validate_release_exports(_write_fixture(Path(d), presets_text=bad))
                self.assertFalse(report["ok"], msg=f"Expected failure for {new}")
                self.assertTrue(any(expected in e for e in report["errors"]), msg=report["errors"])

    def test_rejects_missing_mobile_presets(self):
        with tempfile.TemporaryDirectory() as d:
            no_ios = VALID_EXPORT_PRESETS.split("[preset.6]")[0].replace('iOS="iOS"\n', "")
            report = validate_release_exports(_write_fixture(Path(d), presets_text=no_ios))
            self.assertFalse(report["ok"])
            self.assertTrue(any("missing iOS preset" in e for e in report["errors"]))

    def test_rejects_unknown_runnable_preset(self):
        with tempfile.TemporaryDirectory() as d:
            bad = VALID_EXPORT_PRESETS.replace('iOS="iOS"', 'iOS="Nonexistent"')
            report = validate_release_exports(_write_fixture(Path(d), presets_text=bad))
            self.assertFalse(report["ok"])
            self.assertTrue(any("unknown preset" in e for e in report["errors"]))

    def test_checks_desktop_workflow_export_path_compatibility(self):
        wf = "replacements={'../visitor-client-export/missing.exe':'../dist/OMEN-Windows.exe'}\n"
        with tempfile.TemporaryDirectory() as d:
            report = validate_release_exports(_write_fixture(Path(d), workflow_text=wf))
            self.assertFalse(report["ok"])
            self.assertTrue(any("desktop-exports.yml" in e for e in report["errors"]))

    def test_cli_exit_codes_and_json_output(self):
        out = io.StringIO()
        err = io.StringIO()
        with redirect_stdout(out), redirect_stderr(err):
            rc = main(["--root", str(REPO_ROOT), "--json"])
        self.assertEqual(rc, 0)
        self.assertEqual(err.getvalue(), "")
        payload = json.loads(out.getvalue())
        self.assertTrue(payload["ok"])
        self.assertEqual(payload["version"], "0.1.0")

        with tempfile.TemporaryDirectory() as d:
            out2 = io.StringIO()
            err2 = io.StringIO()
            with redirect_stdout(out2), redirect_stderr(err2):
                rc2 = main(["--root", d])
            self.assertEqual(rc2, 1)
            self.assertIn("ERROR:", err2.getvalue())


if __name__ == "__main__":
    unittest.main()
