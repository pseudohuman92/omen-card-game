import tempfile
import unittest
from pathlib import Path
from test_impact import CLIENT, client_selection, server_selection, integration_selection

class ImpactTests(unittest.TestCase):
    def test_client_narrow_and_union(self):
        self.assertEqual(client_selection(["Client/src/Tutorial/Lesson.gd"]), ("tutorial_flow",))
        self.assertEqual(client_selection(["Client/assets/sound/hit.wav", "Client/src/Tutorial/Lesson.gd"]), ("sound_effects", "tutorial_flow"))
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
    def test_server_shared_and_empty(self):
        self.assertEqual(server_selection([], "."), [])
        self.assertEqual(server_selection(["Server/src/test/java/com/visitor/game/ClockTestSupport.java"], "."), [])

if __name__ == "__main__":
    unittest.main()
