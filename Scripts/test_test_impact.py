import tempfile
import unittest
from pathlib import Path
from test_impact import CLIENT, client_selection, server_selection, integration_selection

class ImpactTests(unittest.TestCase):
    def test_client_narrow_and_union(self):
        self.assertEqual(client_selection(["Client/src/Tutorial/Lesson.gd"]), ("tutorial_flow",))
        self.assertEqual(client_selection(["Client/assets/sound/hit.wav", "Client/src/Tutorial/Lesson.gd"]), ("sound_effects", "tutorial_flow"))
    def test_client_component_dependencies(self):
        cases = {
            "Client/src/GameBoard/GameBoard.gd": ("regression", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls"),
            "Client/src/Draft/DraftSocket.gd": ("regression", "draft_builder"),
            "Client/src/DeckBuilder/Collection.gd": ("regression", "draft_builder"),
            "Client/src/MainMenu/MainMenu.tscn": ("regression",),
            "Client/src/GlobalScripts/SoundEffects.gd": ("regression", "sound_effects", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls"),
            "Client/tests/tutorial_flow.gd": ("tutorial_flow",),
            "Client/tests/sound_effects.tscn": ("sound_effects",),
        }
        for path, expected in cases.items():
            with self.subTest(path=path):
                self.assertEqual(client_selection([path]), expected)
        self.assertEqual(client_selection(["Client/src/Draft/DraftSocket.gd", "Client/src/Tutorial/Tutorial.gd"]), ("regression", "tutorial_flow", "draft_builder"))
    def test_client_shared_dependencies(self):
        for path in ("Client/src/Cards/Card.gd", "Client/src/GlobalScripts/GameState.gd", "Client/src/GlobalScripts/CardScript.gd", "Client/src/Themes/theme.tres", "Client/tests/regression.gd", "Client/tests/VisualEvidence.gd", "Client/project.godot", "Server/pom.xml"):
            with self.subTest(path=path):
                self.assertEqual(client_selection([path]), CLIENT)
    def test_client_fallback(self):
        for paths in ([], ["Client/src/proto/game.gd"], ["Client/src/Tutorial/Lesson.gd", "Server/pom.xml"]):
            self.assertEqual(client_selection(paths), CLIENT)
    def test_server_existing_and_deleted(self):
        with tempfile.TemporaryDirectory() as root:
            path = "Server/src/test/java/com/visitor/game/DeckTest.java"
            target = Path(root) / path
            target.parent.mkdir(parents=True)
            target.touch()
            self.assertEqual(server_selection([path], root), ["com.visitor.game.DeckTest"])
            self.assertEqual(server_selection([path, "Server/pom.xml"], root), [])
            target.unlink()
            self.assertEqual(server_selection([path], root), [])
    def test_integration_selection(self):
        self.assertEqual(integration_selection(["Client/src/Draft/DraftSocket.gd"]), "draft")
        self.assertEqual(integration_selection(["Client/src/Draft/DraftSocket.gd", "Server/pom.xml"]), "full")
        self.assertEqual(integration_selection([]), "full")
    def test_server_production_dependencies(self):
        with tempfile.TemporaryDirectory() as root:
            paths = ["Server/src/main/java/com/visitor/game/DraftAi.java",
                     "Server/src/main/java/com/visitor/game/Draft.java",
                     "Server/src/main/java/com/visitor/server/DraftEndpoint.java",
                     "Server/src/test/java/com/visitor/game/DraftAiTest.java",
                     "Server/src/test/java/com/visitor/server/GameServerDraftQueueTest.java",
                     "Server/src/test/java/com/visitor/game/CardCatalogTest.java",
                     "Server/src/test/java/com/visitor/server/MatchSerializationTest.java"]
            for path in paths:
                target = Path(root) / path
                target.parent.mkdir(parents=True, exist_ok=True)
                target.touch()
            expected = ["com.visitor.game.CardCatalogTest", "com.visitor.game.DraftAiTest",
                        "com.visitor.server.GameServerDraftQueueTest", "com.visitor.server.MatchSerializationTest"]
            for path in paths[:3]:
                self.assertEqual(server_selection([path], root), expected)
            self.assertEqual(server_selection(paths, root), expected)
            self.assertEqual(server_selection(paths + ["Server/pom.xml"], root), [])
            (Path(root) / paths[-1]).unlink()
            self.assertEqual(server_selection(paths[:1], root), [])
    def test_draft_dependency_union_and_missing_indirect_consumer(self):
        with tempfile.TemporaryDirectory() as root:
            names = ("com.visitor.game.CardCatalogTest", "com.visitor.game.DraftAiTest",
                     "com.visitor.server.GameServerDraftQueueTest",
                     "com.visitor.server.MatchSerializationTest")
            for name in names:
                file = Path(root) / "Server/src/test/java" / (name.replace(".", "/") + ".java")
                file.parent.mkdir(parents=True, exist_ok=True)
                file.touch()
            draft = "Server/src/main/java/com/visitor/game/Draft.java"
            ai = "Server/src/main/java/com/visitor/game/DraftAi.java"
            endpoint = "Server/src/main/java/com/visitor/server/DraftEndpoint.java"
            for path in (draft, ai, endpoint):
                file = Path(root) / path
                file.parent.mkdir(parents=True, exist_ok=True)
                file.touch()
                self.assertEqual(server_selection([path], root), sorted(names))
            self.assertEqual(server_selection([draft, "Server/src/test/java/com/visitor/game/DraftAiTest.java"], root), sorted(names))
            self.assertEqual(server_selection([draft, "Server/pom.xml"], root), [])
            (Path(root) / "Server/src/test/java/com/visitor/game/CardCatalogTest.java").unlink()
            self.assertEqual(server_selection([draft], root), [])

    def test_java_dependency_closure_and_ambiguity(self):
        from test_impact import java_dependency_selection
        with tempfile.TemporaryDirectory() as root:
            def write(name, source, test=False):
                directory = "test" if test else "main"
                path = "Server/src/" + directory + "/java/com/visitor/example/" + name + ".java"
                file = Path(root) / path
                file.parent.mkdir(parents=True, exist_ok=True)
                file.write_text("package com.visitor.example;\n" + source)
                return path
            write("Production", "public class Production {}")
            base = write("BaseFixture", "public class BaseFixture {} ", True)
            child = write("ChildFixture", "public class ChildFixture extends BaseFixture {}", True)
            direct = write("DirectTest", "public class DirectTest extends ChildFixture {}", True)
            unrelated = write("OtherTest", "public class OtherTest {}", True)
            self.assertEqual(java_dependency_selection([base], root),
                             ["com.visitor.example.DirectTest"])
            self.assertEqual(java_dependency_selection([child], root),
                             ["com.visitor.example.DirectTest"])
            self.assertIsNone(java_dependency_selection([base, "Server/pom.xml"], root))
            self.assertIsNone(java_dependency_selection(["Server/src/test/java/com/visitor/example/Deleted.java"], root))
            Path(root, child).write_text("package com.visitor.example;\n"
                "import com.visitor.example.*;\npublic class ChildFixture extends BaseFixture {}")
            self.assertIsNone(java_dependency_selection([base], root))
            Path(root, child).write_text("package com.visitor.example;\n"
                "public class ChildFixture extends BaseFixture {}")
            Path(root, direct).write_text("package com.visitor.example;\n"
                "public class DirectTest extends ChildFixture { void run() { Class.forName(\"X\"); } }")
            self.assertIsNone(java_dependency_selection([base], root))
            Path(root, direct).unlink()
            self.assertIsNone(java_dependency_selection([base], root))
            self.assertEqual(java_dependency_selection([unrelated], root), ["com.visitor.example.OtherTest"])

    def test_java_dynamic_production_and_test_fallback(self):
        from test_impact import java_dependency_selection
        with tempfile.TemporaryDirectory() as root:
            production = Path(root, "Server/src/main/java/com/visitor/example/Ability.java")
            production.parent.mkdir(parents=True)
            production.write_text("package com.visitor.example; public class Ability {}")
            test = Path(root, "Server/src/test/java/com/visitor/example/AbilityTest.java")
            test.parent.mkdir(parents=True)
            test.write_text("package com.visitor.example; public class AbilityTest { Ability ability; }")
            self.assertIsNone(java_dependency_selection([production.relative_to(root).as_posix()], root))
            self.assertEqual(java_dependency_selection([test.relative_to(root).as_posix()], root),
                             ["com.visitor.example.AbilityTest"])
            production.unlink()
            self.assertIsNone(java_dependency_selection([production.relative_to(root).as_posix()], root))

    def test_server_shared_and_empty(self):
        self.assertEqual(server_selection([], "."), [])
        self.assertEqual(server_selection(["Server/src/test/java/com/visitor/game/ClockTestSupport.java"], "."), [])

    def test_result_aware_client(self):
        from test_impact import result_aware_client
        rows = {"graphical:"+s: ("passed","old") for s in CLIENT}
        changes = lambda rev: ["Client/tests/sound_effects.gd"]
        self.assertEqual(result_aware_client(("sound_effects",),rows,changes),("sound_effects",))
        rows["graphical:draft_builder"] = ("failed","old")
        del rows["graphical:regression"]
        self.assertEqual(result_aware_client(("sound_effects",),rows,changes),("regression","sound_effects","draft_builder"))
        self.assertEqual(result_aware_client(("sound_effects",),rows,lambda rev: None),CLIENT)
        self.assertEqual(result_aware_client(("sound_effects",),rows,lambda rev: ["Client/project.godot"]),CLIENT)

    def test_result_aware_integration(self):
        from test_impact import result_aware_integration
        rows = {"integration:full": ("passed","old")}
        self.assertEqual(result_aware_integration("draft",rows,lambda rev: ["Client/src/Draft/DraftSocket.gd"]),"draft")
        self.assertEqual(result_aware_integration("draft",{},lambda rev: []),"full")
        rows["integration:draft"] = ("failed","old")
        self.assertEqual(result_aware_integration("draft",rows,lambda rev: []),"full")

    def test_result_aware_server(self):
        from test_impact import result_aware_server
        rows = {"server:full": ("passed","old")}
        selected = ["com.visitor.game.DraftAiTest"]
        self.assertEqual(result_aware_server(selected,rows,lambda rev: [],"."),selected)
        self.assertEqual(result_aware_server(selected,{},lambda rev: [],"."),[])
        rows["server:other"] = ("failed","old")
        self.assertEqual(result_aware_server(selected,rows,lambda rev: [],"."),[])

    def test_environment_invalidation(self):
        from test_impact import compatible_rows
        rows = {"a": ("passed","old","same"), "b": ("passed","old","different"), "c": ("passed","old")}
        self.assertEqual(compatible_rows(rows,"same"), {"a": ("passed","old")})
        self.assertEqual(compatible_rows(rows,None), {})

    def test_website_server_gate(self):
        from test_impact import workflow_reusable, server_relevant_paths
        paths = ["Website/app.js", "Website/styles.css", ".github/workflows/pages.yml",
                 ".github/workflows/website-validation.yml"]
        rows = {"server:full": ("passed", "old")}
        self.assertEqual(server_relevant_paths(paths), [])
        self.assertTrue(workflow_reusable("server", rows, lambda rev: paths))
        for shared in ("Server/pom.xml", "Guides/omen_cards.json", "Scripts/test_impact.py",
                       ".github/workflows/server-tests.yml", "Unknown/file"):
            self.assertFalse(workflow_reusable("server", rows, lambda rev: paths+[shared]))
        self.assertFalse(workflow_reusable("server", {}, lambda rev: paths))
        self.assertFalse(workflow_reusable("server", rows, lambda rev: None))
        rows["server:other"] = ("failed", "old")
        self.assertFalse(workflow_reusable("server", rows, lambda rev: paths))

    def test_website_mixed_server_selection(self):
        from test_impact import result_aware_server
        with tempfile.TemporaryDirectory() as root:
            path = "Server/src/test/java/com/visitor/game/DeckTest.java"
            target = Path(root) / path
            target.parent.mkdir(parents=True)
            target.touch()
            paths = [path, "Website/app.js", ".github/workflows/pages.yml"]
            expected = ["com.visitor.game.DeckTest"]
            self.assertEqual(server_selection(paths, root), expected)
            self.assertEqual(result_aware_server(expected, {"server:full": ("passed","old")},
                lambda rev: paths, root), expected)
            self.assertEqual(server_selection(paths+["Server/pom.xml"], root), [])

    def test_workflow_gate(self):
        from test_impact import workflow_reusable
        rows = {"server:full": ("passed","old")}
        self.assertTrue(workflow_reusable("server",rows,lambda rev: ["Client/tests/sound_effects.gd"]))
        self.assertFalse(workflow_reusable("server",rows,lambda rev: ["Server/pom.xml"]))
        self.assertFalse(workflow_reusable("server",{},lambda rev: []))
        rows["server:other"] = ("failed","old")
        self.assertFalse(workflow_reusable("server",rows,lambda rev: []))

    def test_documentation_between_baseline_and_narrow_push(self):
        from test_impact import result_aware_client, result_aware_server, result_aware_integration
        rows = {"graphical:"+s: ("passed","old") for s in CLIENT}
        self.assertEqual(result_aware_client(("sound_effects",), rows,
            lambda rev: ["GOALS.md","Client/tests/sound_effects.gd"]), ("sound_effects",))
        self.assertEqual(result_aware_server(["example.Test"], {"server:full": ("passed","old")},
            lambda rev: ["AGENTS.md"], "."), ["example.Test"])
        self.assertEqual(result_aware_integration("draft", {"integration:full": ("passed","old")},
            lambda rev: ["GOALS.md","Client/src/Draft/DraftSocket.gd"]), "draft")

    def test_initial_selection_ignores_root_documentation(self):
        self.assertEqual(client_selection(["GOALS.md","Client/tests/sound_effects.gd"]), ("sound_effects",))
        self.assertEqual(integration_selection(["AGENTS.md","Client/src/Draft/DraftSocket.gd"]), "draft")
        with tempfile.TemporaryDirectory() as root:
            path = "Server/src/test/java/com/visitor/game/DraftAiTest.java"
            target = Path(root) / path
            target.parent.mkdir(parents=True)
            target.touch()
            self.assertEqual(server_selection([path,"GOALS.md"],root), ["com.visitor.game.DraftAiTest"])

    def test_server_ignores_unrelated_client_history(self):
        from test_impact import result_aware_server
        with tempfile.TemporaryDirectory() as root:
            production = "Server/src/main/java/com/visitor/game/DraftAi.java"
            expected = ["com.visitor.game.DraftAiTest", "com.visitor.server.GameServerDraftQueueTest"]
            for path in [production] + ["Server/src/test/java/"+name.replace(".", "/")+".java" for name in expected]:
                target = Path(root) / path
                target.parent.mkdir(parents=True, exist_ok=True)
                target.touch()
            paths = [production, "Client/tests/sound_effects.gd", "GOALS.md"]
            self.assertEqual(server_selection(paths, root), expected)
            rows = {"server:full": ("passed", "old")}
            self.assertEqual(result_aware_server(expected, rows, lambda rev: paths, root), expected)
            self.assertEqual(result_aware_server(expected, rows, lambda rev: paths+["Server/pom.xml"], root), [])

    def test_agent_timing_records_are_unrelated_to_server_execution(self):
        from test_impact import server_relevant_paths, workflow_reusable
        paths = ["AGENTS_TIMINGS.md", "AGENTS_TIMING_HISTORY.md"]
        self.assertEqual(server_relevant_paths(paths), [])
        rows = {"server:full": ("passed", "old")}
        self.assertTrue(workflow_reusable("server", rows, lambda rev: paths))
        self.assertFalse(workflow_reusable("server", rows, lambda rev: paths + ["Server/pom.xml"]))
        self.assertFalse(workflow_reusable("server", {}, lambda rev: paths))

    def test_documentation_only_client_selection(self):
        from test_impact import result_aware_client
        self.assertEqual(client_selection(["AGENTS.md", "GOALS.md"]), ())
        self.assertEqual(client_selection([]), CLIENT)
        rows = {"graphical:"+s: ("passed", "old") for s in CLIENT}
        rows["graphical:tutorial_flow"] = ("failed", "old")
        self.assertEqual(result_aware_client((), rows, lambda rev: ["GOALS.md"]), ("tutorial_flow",))
        self.assertEqual(result_aware_client((), {}, lambda rev: ["GOALS.md"]), CLIENT)

    def test_recent_client_dependencies(self):
        board = ("regression", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls")
        for name in ("BoardCardGeometry", "BoardArrowPresentation", "BoardDamagePresentation", "BoardPlayerPresentation"):
            self.assertEqual(client_selection(["Client/src/GameBoard/"+name+".gd"]), board)
        for name in ("SocketTransport", "CursorTheme", "GameState"):
            self.assertEqual(client_selection(["Client/src/GlobalScripts/"+name+".gd"]), CLIENT)
        self.assertEqual(client_selection(["Client/tests/regression.gd"]), CLIENT)

    def test_integration_regression_only_gate(self):
        from test_impact import workflow_reusable
        rows = {"integration:full": ("passed", "old")}
        self.assertTrue(workflow_reusable("integration", rows, lambda rev: ["Client/tests/regression.gd"]))
        for path in ("Client/tests/integration_smoke.gd", "Client/tests/VisualEvidence.gd",
                     "Client/tests/unknown.gd", "Client/src/GlobalScripts/SocketTransport.gd"):
            self.assertFalse(workflow_reusable("integration", rows, lambda rev: [path]))
        self.assertFalse(workflow_reusable("integration", {}, lambda rev: ["Client/tests/regression.gd"]))

    def test_isolated_client_suite_files(self):
        from test_impact import result_aware_client, workflow_reusable
        rows = {"graphical:"+s: ("passed", "old") for s in CLIENT}
        for suite in ("incremental_updates", "zone_movement", "card_ui_controls", "draft_builder"):
            path = "Client/tests/suite_"+suite+".gd"
            self.assertEqual(client_selection([path]), (suite,))
            self.assertEqual(result_aware_client((suite,), rows, lambda rev: [path]), (suite,))
            self.assertTrue(workflow_reusable("integration", {"integration:full": ("passed", "old")}, lambda rev: [path]))
        self.assertEqual(client_selection(["Client/tests/suite_unknown.gd"]), CLIENT)
        self.assertEqual(client_selection(["Client/tests/suite_draft_builder.gd", "Client/tests/regression.gd"]), CLIENT)
        self.assertEqual(client_selection(["Client/tests/suite_draft_builder.gd", "Client/tests/suite_zone_movement.gd"]), ("zone_movement", "draft_builder"))
        rows["graphical:tutorial_flow"] = ("failed", "old")
        self.assertEqual(result_aware_client(("draft_builder",), rows, lambda rev: ["Client/tests/suite_draft_builder.gd"]), ("tutorial_flow", "draft_builder"))

if __name__ == "__main__":
    unittest.main()
