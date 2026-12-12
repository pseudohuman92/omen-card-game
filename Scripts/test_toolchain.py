"""Toolchain & Server/pom.xml hygiene verification tests (OMEN-INFRA-001)."""

from __future__ import annotations

import re
import struct
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[1]
POM_PATH = REPO_ROOT / "Server" / "pom.xml"
MAVEN_NS = {"m": "http://maven.apache.org/POM/4.0.0"}


def _parse_pom() -> ET.Element:
    return ET.parse(POM_PATH).getroot()


def _resolve_props(root: ET.Element) -> dict[str, str]:
    props: dict[str, str] = {}
    props_el = root.find("m:properties", MAVEN_NS)
    if props_el is not None:
        for child in props_el:
            tag = child.tag.split("}", 1)[-1]
            props[tag] = (child.text or "").strip()
    return props


def _expand(value: str | None, props: dict[str, str]) -> str:
    if not value:
        return ""
    return re.sub(r"\$\{([^}]+)\}", lambda m: props.get(m.group(1), m.group(0)), value.strip())


class ToolchainPomHygieneTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.root = _parse_pom()
        cls.props = _resolve_props(cls.root)

    def test_coordinates_packaging_and_utf8_reproducible_properties(self) -> None:
        self.assertEqual(self.root.findtext("m:groupId", "", MAVEN_NS), "com.ccg")
        self.assertEqual(self.root.findtext("m:artifactId", "", MAVEN_NS), "Visitor")
        self.assertEqual(self.root.findtext("m:packaging", "", MAVEN_NS), "war")

        self.assertEqual(self.props.get("project.build.sourceEncoding"), "UTF-8")
        self.assertEqual(self.props.get("project.reporting.outputEncoding"), "UTF-8")
        timestamp = self.props.get("project.build.outputTimestamp", "")
        self.assertRegex(
            timestamp,
            r"^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z$",
            "project.build.outputTimestamp must be an ISO-8601 UTC timestamp for reproducible WAR builds",
        )

    def test_compiler_plugin_uses_java_11_release_without_legacy_endorsed_hack(self) -> None:
        plugins = self.root.findall("m:build/m:plugins/m:plugin", MAVEN_NS)
        compiler = next(
            (p for p in plugins if p.findtext("m:artifactId", "", MAVEN_NS) == "maven-compiler-plugin"),
            None,
        )
        self.assertIsNotNone(compiler, "Server/pom.xml must configure maven-compiler-plugin")
        cfg = compiler.find("m:configuration", MAVEN_NS)
        self.assertIsNotNone(cfg)

        release = _expand(cfg.findtext("m:release", "", MAVEN_NS), self.props)
        self.assertEqual(
            release,
            "11",
            "maven-compiler-plugin must target --release 11 (max LTS compatible with Jetty 9.4.36 / ASM 9.0)",
        )
        self.assertIsNone(cfg.find("m:source", MAVEN_NS), "Use <release> instead of legacy <source>")
        self.assertIsNone(cfg.find("m:target", MAVEN_NS), "Use <release> instead of legacy <target>")
        self.assertIsNone(cfg.find("m:compilerArguments", MAVEN_NS), "Deprecated <compilerArguments> must be removed")
        self.assertEqual(cfg.findtext("m:proc", "", MAVEN_NS), "none")
        self.assertEqual(cfg.findtext("m:showDeprecation", "", MAVEN_NS), "true")

        pom_text = POM_PATH.read_text(encoding="utf-8")
        self.assertNotIn("javaee-endorsed-api", pom_text)
        self.assertNotIn("endorseddirs", pom_text)
        self.assertNotIn("os-maven-plugin", pom_text)

    def test_zero_duplicate_dependencies_and_clean_protobuf_gson_guava_layout(self) -> None:
        deps = self.root.findall("m:dependencies/m:dependency", MAVEN_NS)
        seen: set[tuple[str, str]] = set()
        by_ga: dict[tuple[str, str], ET.Element] = {}
        for dep in deps:
            ga = (
                dep.findtext("m:groupId", "", MAVEN_NS).strip(),
                dep.findtext("m:artifactId", "", MAVEN_NS).strip(),
            )
            self.assertNotIn(ga, seen, f"Duplicate dependency declaration in Server/pom.xml: {ga}")
            seen.add(ga)
            by_ga[ga] = dep

        pb_java = by_ga.get(("com.google.protobuf", "protobuf-java"))
        pb_util = by_ga.get(("com.google.protobuf", "protobuf-java-util"))
        self.assertIsNotNone(pb_java, "protobuf-java must be declared directly")
        self.assertIsNotNone(pb_util, "protobuf-java-util must be declared directly")
        self.assertNotEqual(
            pb_java.findtext("m:type", "jar", MAVEN_NS).strip(),
            "pom",
            "protobuf-java must be a JAR dependency, not <type>pom</type>",
        )

        pb_ver = _expand(pb_java.findtext("m:version", "", MAVEN_NS), self.props)
        self.assertEqual(pb_ver, _expand(pb_util.findtext("m:version", "", MAVEN_NS), self.props))

        # protocArtifact must match protobuf-java / protobuf-java-util version
        protoc_artifact = _expand(
            self.root.findtext(
                "m:build/m:plugins/m:plugin[m:artifactId='protoc-jar-maven-plugin']"
                "/m:executions/m:execution/m:configuration/m:protocArtifact",
                "",
                MAVEN_NS,
            ),
            self.props,
        )
        self.assertEqual(protoc_artifact, f"com.google.protobuf:protoc:{pb_ver}")

        # Explicit Gson, Commons Lang3 >= 3.20.0, provided Java EE Web API, test JUnit, AWS DynamoDB
        self.assertIn(("com.google.code.gson", "gson"), by_ga)
        self.assertIn(("org.apache.commons", "commons-lang3"), by_ga)
        self.assertNotIn(("org.jetbrains", "annotations"), by_ga, "Unused org.jetbrains:annotations should stay removed")
        self.assertEqual(
            by_ga[("javax", "javaee-web-api")].findtext("m:scope", "", MAVEN_NS).strip(),
            "provided",
        )
        self.assertEqual(
            by_ga[("junit", "junit")].findtext("m:scope", "", MAVEN_NS).strip(),
            "test",
        )
        self.assertIn(("software.amazon.awssdk", "dynamodb"), by_ga)
        self.assertIn(("software.amazon.awssdk", "url-connection-client"), by_ga)

        # Guava pinned cleanly in <dependencyManagement>
        managed = {
            (
                d.findtext("m:groupId", "", MAVEN_NS).strip(),
                d.findtext("m:artifactId", "", MAVEN_NS).strip(),
            ): _expand(d.findtext("m:version", "", MAVEN_NS), self.props)
            for d in self.root.findall("m:dependencyManagement/m:dependencies/m:dependency", MAVEN_NS)
        }
        self.assertIn(("software.amazon.awssdk", "bom"), managed)
        self.assertIn(("com.google.guava", "guava"), managed)

    def test_core_plugins_pinned_and_jetty_wss_profile_intact(self) -> None:
        managed_plugins = {
            p.findtext("m:artifactId", "", MAVEN_NS).strip(): _expand(
                p.findtext("m:version", "", MAVEN_NS), self.props
            )
            for p in self.root.findall("m:build/m:pluginManagement/m:plugins/m:plugin", MAVEN_NS)
        }
        for required in (
            "maven-clean-plugin",
            "maven-resources-plugin",
            "maven-compiler-plugin",
            "maven-surefire-plugin",
            "maven-war-plugin",
            "protoc-jar-maven-plugin",
            "jetty-maven-plugin",
        ):
            self.assertIn(required, managed_plugins, f"{required} must be pinned in <pluginManagement>")
            self.assertTrue(managed_plugins[required], f"{required} must resolve to a non-empty version")
            self.assertNotIn("${", managed_plugins[required], f"{required} version must resolve cleanly")

        # jetty-wss profile must exist, inherit version cleanly, and point to existing jetty-wss.xml
        wss_profile = self.root.find("m:profiles/m:profile[m:id='jetty-wss']", MAVEN_NS)
        self.assertIsNotNone(wss_profile, "jetty-wss profile must remain intact")
        wss_jetty = wss_profile.find("m:build/m:plugins/m:plugin[m:artifactId='jetty-maven-plugin']", MAVEN_NS)
        self.assertIsNotNone(wss_jetty)
        self.assertIsNone(
            wss_jetty.find("m:version", MAVEN_NS),
            "jetty-wss profile should inherit jetty-maven-plugin version from <pluginManagement>",
        )
        self.assertTrue((REPO_ROOT / "Server/src/main/jetty/jetty-wss.xml").is_file())

    def test_deploy_and_integration_jetty_contracts_remain_compatible(self) -> None:
        deploy_sh = (REPO_ROOT / "Scripts/deploy-ec2.sh").read_text(encoding="utf-8")
        self.assertIn("mvn -B -ntp -DskipTests clean package", deploy_sh)
        self.assertIn("-Djetty.http.port=$remote_http_port jetty:run", deploy_sh)

        integration_py = (REPO_ROOT / "Scripts/run_backend_integration.py").read_text(encoding="utf-8")
        self.assertIn('"jetty:run"', integration_py)
        self.assertIn("-Djetty.http.port=%d", integration_py)

    def test_toolchain_modernization_doc_is_present_and_indexed(self) -> None:
        doc = REPO_ROOT / "Guides/docs/TOOLCHAIN_MODERNIZATION.md"
        self.assertTrue(doc.is_file(), "Missing Guides/docs/TOOLCHAIN_MODERNIZATION.md")
        text = doc.read_text(encoding="utf-8")
        for token in (
            "OMEN-INFRA-001",
            "<release>11</release>",
            "9.4.36.v20210114",
            "4.27.5",
            "2.29.52",
            "jakarta.websocket",
            "Jetty 12",
            "Java 21",
        ):
            self.assertIn(token, text, f"TOOLCHAIN_MODERNIZATION.md missing expected section/token: {token}")
        guides_readme = (REPO_ROOT / "Guides/README.md").read_text(encoding="utf-8")
        self.assertIn("(docs/TOOLCHAIN_MODERNIZATION.md)", guides_readme)

    def test_compiled_server_bytecode_targets_java_11_compatible_with_jetty_asm(self) -> None:
        class_file = REPO_ROOT / "Server/target/classes/com/visitor/server/GameServer.class"
        if not class_file.is_file():
            self.skipTest("Server/target/classes not compiled yet")
        header = class_file.read_bytes()[:8]
        magic, _minor, major = struct.unpack(">IHH", header)
        self.assertEqual(magic, 0xCAFEBABE)
        self.assertEqual(major, 55, f"Expected Java 11 bytecode (major 55), got {major}")


if __name__ == "__main__":
    unittest.main()
