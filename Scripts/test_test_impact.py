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
            "Client/src/GameBoard/GameBoard.gd": ("regression", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls", "touch_controls"),
            "Client/src/Draft/DraftSocket.gd": ("socket_transport",),
            "Client/src/Draft/Draft.gd": ("socket_transport", "draft_builder", "touch_controls"),
            "Client/src/DeckBuilder/Collection.gd": ("deck_collection", "draft_builder", "touch_controls"),
            "Client/src/MainMenu/MainMenu.tscn": ("menu_and_assets", "touch_controls"),
            "Client/src/GameSocket.gd": ("regression", "socket_transport", "touch_controls"),
            "Client/src/ServerSocket.gd": ("socket_transport",),
            "Client/src/GlobalScripts/SoundEffects.gd": ("regression", "sound_effects", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls"),
            "Client/tests/tutorial_flow.gd": ("tutorial_flow",),
            "Client/tests/sound_effects.tscn": ("sound_effects",),
        }
        for path, expected in cases.items():
            with self.subTest(path=path):
                self.assertEqual(client_selection([path]), expected)
        self.assertEqual(client_selection(["Client/src/Draft/Draft.gd", "Client/src/Tutorial/Tutorial.gd"]), ("socket_transport", "tutorial_flow", "draft_builder", "touch_controls"))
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
                     "Server/src/test/java/com/visitor/server/GameServerDraftQueueTest.java"]
            for path in paths:
                target = Path(root) / path
                target.parent.mkdir(parents=True, exist_ok=True)
                target.touch()
            expected = ["com.visitor.game.DraftAiTest", "com.visitor.server.GameServerDraftQueueTest"]
            for path in paths[:3]:
                self.assertEqual(server_selection([path], root), expected)
            self.assertEqual(server_selection(paths, root), expected)
            self.assertEqual(server_selection(paths + ["Server/pom.xml"], root), [])
            (Path(root) / paths[-1]).unlink()
            self.assertEqual(server_selection(paths[:1], root), [])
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

    def test_lore_does_not_impact_server(self):
        from test_impact import workflow_reusable, server_relevant_paths
        lore = ["Lore/README.md", "Lore/factions/aegis-directorate.md"]
        rows = {"server:full": ("passed", "old")}
        self.assertEqual(server_relevant_paths(lore), [])
        self.assertTrue(workflow_reusable("server", rows, lambda rev: lore))
        self.assertFalse(workflow_reusable("server", {}, lambda rev: lore))
        self.assertFalse(workflow_reusable("server", rows, lambda rev: lore + ["Server/pom.xml"]))
        with tempfile.TemporaryDirectory() as root:
            self.assertEqual(server_selection(lore, root), [])
            path = "Server/src/test/java/com/visitor/game/DeckTest.java"
            target = Path(root) / path
            target.parent.mkdir(parents=True)
            target.touch()
            self.assertEqual(server_selection(lore + [path], root), ["com.visitor.game.DeckTest"])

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

    def test_documentation_only_client_selection(self):
        from test_impact import result_aware_client
        self.assertEqual(client_selection(["AGENTS.md", "GOALS.md"]), ())
        self.assertEqual(client_selection([]), CLIENT)
        rows = {"graphical:"+s: ("passed", "old") for s in CLIENT}
        rows["graphical:tutorial_flow"] = ("failed", "old")
        self.assertEqual(result_aware_client((), rows, lambda rev: ["GOALS.md"]), ("tutorial_flow",))
        self.assertEqual(result_aware_client((), {}, lambda rev: ["GOALS.md"]), CLIENT)

    def test_recent_client_dependencies(self):
        board = ("regression", "tutorial_flow", "incremental_updates", "zone_movement", "card_ui_controls", "touch_controls")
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
        for suite in ("menu_and_assets", "deck_collection", "socket_transport", "incremental_updates", "zone_movement", "card_ui_controls", "draft_builder", "touch_controls"):
            path = "Client/tests/suite_"+suite+".gd"
            self.assertEqual(client_selection([path]), (suite,))
            self.assertEqual(result_aware_client((suite,), rows, lambda rev: [path]), (suite,))
            self.assertTrue(workflow_reusable("integration", {"integration:full": ("passed", "old")}, lambda rev: [path]))
        self.assertEqual(client_selection(["Client/tests/suite_unknown.gd"]), CLIENT)
        self.assertEqual(client_selection(["Client/tests/suite_draft_builder.gd", "Client/tests/regression.gd"]), CLIENT)
        self.assertEqual(client_selection(["Client/tests/suite_draft_builder.gd", "Client/tests/suite_zone_movement.gd"]), ("zone_movement", "draft_builder"))
        rows["graphical:tutorial_flow"] = ("failed", "old")
        self.assertEqual(result_aware_client(("draft_builder",), rows, lambda rev: ["Client/tests/suite_draft_builder.gd"]), ("tutorial_flow", "draft_builder"))

    def test_sharded_goals_and_agent_infra_meta_paths(self):
        from test_impact import workflow_reusable, server_relevant_paths
        meta_paths = [
            "AGENTS_HISTORY.md",
            "GOALS_HISTORY.md",
            "goals/OMEN-ENGINE-001.md",
            "goals/OMEN-CARDS-001.md",
            ".agents/hooks.json",
            ".agents/scripts/goal_ctl.py",
            ".agents/skills/omen-verify/SKILL.md",
        ]
        self.assertEqual(client_selection(meta_paths), ())
        self.assertEqual(server_relevant_paths(meta_paths), [])
        self.assertTrue(workflow_reusable("server", {"server:full": ("passed", "old")}, lambda rev: meta_paths))
        self.assertTrue(workflow_reusable("integration", {"integration:full": ("passed", "old")}, lambda rev: meta_paths))
        self.assertEqual(client_selection(meta_paths + ["Client/tests/sound_effects.gd"]), ("sound_effects",))
        self.assertEqual(integration_selection(meta_paths + ["Client/src/Draft/DraftSocket.gd"]), "draft")

    def test_engine_invariants_selection_and_shared_fallback(self):
        from test_impact import result_aware_server, workflow_reusable
        with tempfile.TemporaryDirectory() as root:
            test_path = "Server/src/test/java/com/visitor/game/parts/EngineGlobalInvariantsTest.java"
            prod_path = "Server/src/main/java/com/visitor/game/parts/MatchStateInvariants.java"
            for p in (test_path, prod_path):
                target = Path(root) / p
                target.parent.mkdir(parents=True, exist_ok=True)
                target.touch()
            expected = ["com.visitor.game.parts.EngineGlobalInvariantsTest"]
            self.assertEqual(server_selection([test_path], root), expected)
            self.assertEqual(server_selection([prod_path], root), [])
            self.assertEqual(server_selection([test_path, prod_path], root), [])
            rows = {"server:full": ("passed", "old")}
            self.assertEqual(result_aware_server(expected, rows, lambda rev: [test_path], root), expected)
            self.assertEqual(result_aware_server(expected, rows, lambda rev: [prod_path], root), [])
            self.assertFalse(workflow_reusable("server", rows, lambda rev: [prod_path]))

    def test_server_deck_and_transform_subsystem_mappings(self):
        from test_impact import DECK_TESTS, TRANSFORM_TESTS
        with tempfile.TemporaryDirectory() as root:
            root_path = Path(root)
            for rel in (
                "Server/src/main/java/com/visitor/game/Deck.java",
                "Server/src/main/java/com/visitor/game/TransformProgress.java",
                "Server/src/main/java/com/visitor/game/parts/Game.java",
            ):
                p = root_path / rel
                p.parent.mkdir(parents=True, exist_ok=True)
                p.touch()
            for cls in set(DECK_TESTS) | set(TRANSFORM_TESTS):
                tp = root_path / "Server/src/test/java" / (cls.replace(".", "/") + ".java")
                tp.parent.mkdir(parents=True, exist_ok=True)
                tp.touch()
            self.assertEqual(server_selection(["Server/src/main/java/com/visitor/game/Deck.java"], root), sorted(DECK_TESTS))
            self.assertEqual(server_selection(["Server/src/main/java/com/visitor/game/TransformProgress.java"], root), sorted(TRANSFORM_TESTS))
            self.assertEqual(
                server_selection([
                    "Server/src/main/java/com/visitor/game/Deck.java",
                    "Server/src/main/java/com/visitor/game/parts/Game.java",
                ], root),
                [],
            )

    def test_server_per_card_class_selection_and_conservative_fallback(self):
        from test_impact import CARD_BASELINE_TESTS, AI_TESTS
        with tempfile.TemporaryDirectory() as root:
            root_path = Path(root)
            def write_file(rel, content):
                p = root_path / rel
                p.parent.mkdir(parents=True, exist_ok=True)
                p.write_text(content, encoding="utf-8")

            for cls in set(CARD_BASELINE_TESTS) | set(AI_TESTS):
                write_file("Server/src/test/java/" + cls.replace(".", "/") + ".java", "class T {}")

            write_file("Server/src/main/java/com/visitor/sets/base/AlphaCard.java", "class AlphaCard {}")
            write_file("Server/src/main/java/com/visitor/sets/token/MiniBot.java", "class MiniBot {}")
            write_file("Server/src/main/java/com/visitor/sets/base/BotFactory.java", "class BotFactory { MiniBot make() { return new MiniBot(); } }")
            write_file("Server/src/main/java/com/visitor/sets/base/AiStaple.java", "class AiStaple {}")
            write_file("Server/src/main/java/com/visitor/game/AiPlayer.java", "class AiPlayer { String x = \"AiStaple\"; }")
            write_file("Server/src/main/java/com/visitor/sets/base/CoreLinkedCard.java", "class CoreLinkedCard {}")
            write_file("Server/src/main/java/com/visitor/card/Card.java", "class Card { /* CoreLinkedCard */ }")

            write_file("Server/src/test/java/com/visitor/sets/AlphaCardTest.java", "class AlphaCardTest { AlphaCard c; }")
            write_file("Server/src/test/java/com/visitor/sets/BotFactoryTest.java", "class BotFactoryTest { BotFactory f; }")

            # Isolated card selects baseline + direct test references
            self.assertEqual(
                server_selection(["Server/src/main/java/com/visitor/sets/base/AlphaCard.java"], root),
                sorted(set(CARD_BASELINE_TESTS) | {"com.visitor.sets.AlphaCardTest"}),
            )
            # Token expands 1-hop to referencing set card tests
            self.assertEqual(
                server_selection(["Server/src/main/java/com/visitor/sets/token/MiniBot.java"], root),
                sorted(set(CARD_BASELINE_TESTS) | {"com.visitor.sets.BotFactoryTest"}),
            )
            # Card referenced in AiPlayer includes AI tests
            self.assertEqual(
                server_selection(["Server/src/main/java/com/visitor/sets/base/AiStaple.java"], root),
                sorted(set(CARD_BASELINE_TESTS) | set(AI_TESTS)),
            )
            # Card referenced in core engine Card.java conservatively falls back to full suite
            self.assertEqual(
                server_selection(["Server/src/main/java/com/visitor/sets/base/CoreLinkedCard.java"], root),
                [],
            )

    def test_live_repo_server_selective_and_fallback_boundaries(self):
        repo_root = Path(__file__).resolve().parent.parent
        # Single isolated card class selects narrow subset instead of full suite
        qr = server_selection(["Server/src/main/java/com/visitor/sets/base/QuantumReactor.java"], str(repo_root))
        self.assertIn("com.visitor.game.CardCatalogTest", qr)
        self.assertIn("com.visitor.sets.OmenCards001CatalogueRegressionTest", qr)
        self.assertIn("com.visitor.sets.OmenCards001BlueMechanicsRegressionTest", qr)
        self.assertLess(len(qr), 15)
        # Shared core engine file conservatively falls back to full suite ([])
        self.assertEqual(server_selection(["Server/src/main/java/com/visitor/game/parts/Game.java"], str(repo_root)), [])
        self.assertEqual(server_selection(["Server/src/main/proto/Types.proto"], str(repo_root)), [])

    def test_expanded_integration_scenario_selection(self):
        from test_impact import result_aware_integration
        self.assertEqual(integration_selection(["Server/src/main/java/com/visitor/server/DraftEndpoint.java"]), "draft")
        self.assertEqual(integration_selection(["Server/src/main/java/com/visitor/game/AiPlayer.java"]), "ai")
        self.assertEqual(integration_selection(["Server/src/main/java/com/visitor/server/AiEndpoint.java"]), "ai")
        self.assertEqual(
            integration_selection([
                "Server/src/main/java/com/visitor/server/DraftEndpoint.java",
                "Server/src/main/java/com/visitor/server/AiEndpoint.java",
            ]),
            "full",
        )
        rows = {"integration:full": ("passed", "old")}
        self.assertEqual(result_aware_integration("ai", rows, lambda rev: ["Server/src/main/java/com/visitor/game/AiStrategy.java"]), "ai")
        self.assertEqual(result_aware_integration("ai", rows, lambda rev: ["Server/src/main/java/com/visitor/server/GameEndpoint.java"]), "full")

    def test_goal_ctl_verification_plan_selective_and_fallback(self):
        import sys
        repo_root = Path(__file__).resolve().parent.parent
        scripts_dir = str(repo_root / ".agents" / "scripts")
        if scripts_dir not in sys.path:
            sys.path.insert(0, scripts_dir)
        import goal_ctl

        # Isolated single card edit -> selective Server, no Client/Integration
        plan_card = goal_ctl.compute_verification_plan(repo_root, ["Server/src/main/java/com/visitor/sets/base/QuantumReactor.java"])
        self.assertTrue(plan_card["server"])
        self.assertEqual(plan_card["server_scope"], "selective")
        self.assertIn("com.visitor.sets.OmenCards001BlueMechanicsRegressionTest", plan_card["server_tests"])
        self.assertEqual(plan_card["client_suites"], [])
        self.assertIsNone(plan_card["integration"])

        # Core engine edit -> full Server fallback
        plan_core = goal_ctl.compute_verification_plan(repo_root, ["Server/src/main/java/com/visitor/game/parts/Game.java"])
        self.assertTrue(plan_core["server"])
        self.assertEqual(plan_core["server_scope"], "full")
        self.assertEqual(plan_core["server_tests"], [])

        # Isolated MainMenu edit -> selective Client (menu_and_assets + touch_controls), no Server
        plan_menu = goal_ctl.compute_verification_plan(repo_root, ["Client/src/MainMenu/MainMenu.gd"])
        self.assertFalse(plan_menu["server"])
        self.assertEqual(plan_menu["client_scope"], "selective")
        self.assertEqual(plan_menu["client_suites"], ["menu_and_assets", "touch_controls"])

        # DraftSocket edit -> selective socket_transport + draft integration
        plan_draft = goal_ctl.compute_verification_plan(repo_root, ["Client/src/Draft/DraftSocket.gd"])
        self.assertEqual(plan_draft["client_suites"], ["socket_transport"])
        self.assertEqual(plan_draft["integration"], "draft")

        # Protocol edit -> full Server + full Client + full Integration + Protocol
        plan_proto = goal_ctl.compute_verification_plan(repo_root, ["Server/src/main/proto/Types.proto"])
        self.assertTrue(plan_proto["protocol"])
        self.assertEqual(plan_proto["server_scope"], "full")
        self.assertEqual(plan_proto["integration"], "full")

if __name__ == "__main__":
    unittest.main()
