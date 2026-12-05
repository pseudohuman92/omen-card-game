import json
import tempfile
import unittest
from pathlib import Path
from PIL import Image
from artwork_audit import audit
from visual_compare import compare

class NativeToolsTest(unittest.TestCase):
    def test_audit(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            (root/"Guides").mkdir()
            art = root/"Card Art/base"
            art.mkdir(parents=True)
            (root/"Guides/omen_cards.json").write_text(json.dumps({"cards":[{"id":"base.A","name":"A"},{"id":"base.B","name":"B"},{"id":"base.C","name":"C"}]}))
            Image.new("RGB",(10,14),(80,90,100)).save(art/"A.png")
            Image.new("RGB",(10,14),(80,90,100)).save(art/"B.png")
            Image.new("RGB",(10,10),"white").save(art/"Orphan.png")
            r = audit(root)
            self.assertEqual(r["existing"],2)
            self.assertEqual(r["missing"][0]["id"],"base.C")
            self.assertEqual(r["orphaned"],["base/Orphan.png"])
            self.assertEqual(len(r["exact_duplicates"]),1)
            Image.new("RGBA",(10,10),(255,255,255,0)).save(art/"C.png")
            issues = next(x["issues"] for x in audit(root)["images"] if x["id"]=="base.C")
            self.assertIn("aspect_ratio",issues)
            self.assertIn("transparency",issues)
            self.assertIn("possible_white_border:top",issues)

    def test_compare(self):
        with tempfile.TemporaryDirectory() as d:
            a,b = Path(d)/"a",Path(d)/"b"
            a.mkdir(); b.mkdir()
            self.assertFalse(compare(a,b)["passed"])
            Image.new("RGB",(10,10),"black").save(a/"menu.png")
            self.assertFalse(compare(a,b)["passed"])
            Image.new("RGB",(10,10),"black").save(b/"menu.png")
            self.assertTrue(compare(a,b)["passed"])
            Image.new("RGB",(10,10),"white").save(b/"menu.png")
            self.assertFalse(compare(a,b)["passed"])
            Image.new("RGB",(11,10),"black").save(b/"menu.png")
            self.assertEqual(compare(a,b)["checkpoints"][0]["status"],"size_mismatch")

if __name__ == "__main__":
    unittest.main()
