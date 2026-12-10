import json
import subprocess
import sys
import tempfile
import unittest
import warnings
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

    def test_no_pillow_deprecation_warnings(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            (root/"Guides").mkdir()
            art = root/"Card Art/base"
            art.mkdir(parents=True)
            (root/"Guides/omen_cards.json").write_text(json.dumps({"cards":[{"id":"base.A","name":"A"}]}))
            Image.new("RGB",(10,14),(80,90,100)).save(art/"A.png")
            a, b = root/"cap_a", root/"cap_b"
            a.mkdir(); b.mkdir()
            Image.new("RGB",(20,20),(10,20,30)).save(a/"view.png")
            Image.new("RGB",(20,20),(10,20,30)).save(b/"view.png")
            with warnings.catch_warnings(record=True) as caught:
                warnings.simplefilter("always", DeprecationWarning)
                audit(root)
                compare(a, b)
            dep_warnings = [w for w in caught if issubclass(w.category, DeprecationWarning)]
            self.assertEqual(dep_warnings, [])

    def test_compare_edge_cases_and_cli(self):
        script = Path(__file__).resolve().with_name("visual_compare.py")
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            a, b = root/"a", root/"b"
            a.mkdir(); b.mkdir()
            with self.assertRaises(ValueError):
                compare(root/"missing", b)
            with self.assertRaises(ValueError):
                compare(a, b, threshold=256)
            with self.assertRaises(ValueError):
                compare(a, b, max_changed=1.5)

            # Corrupt PNG should produce decode_failed rather than crashing
            Image.new("RGB",(10,10),"black").save(a/"corrupt.png")
            (b/"corrupt.png").write_bytes(b"not-a-png")
            rep = compare(a, b)
            self.assertFalse(rep["passed"])
            self.assertEqual(rep["checkpoints"][0]["status"], "decode_failed")

            # Threshold tolerance check
            (a/"corrupt.png").unlink()
            (b/"corrupt.png").unlink()
            Image.new("RGB",(10,10),(100,100,100)).save(a/"shot.png")
            Image.new("RGB",(10,10),(108,100,100)).save(b/"shot.png")
            within_thresh = compare(a, b, threshold=12, max_changed=0.0)
            self.assertTrue(within_thresh["passed"])
            self.assertEqual(within_thresh["checkpoints"][0]["changed_fraction"], 0.0)

            strict_thresh = compare(a, b, threshold=4, max_changed=0.01)
            self.assertFalse(strict_thresh["passed"])
            self.assertEqual(strict_thresh["checkpoints"][0]["changed_fraction"], 1.0)
            self.assertEqual(strict_thresh["checkpoints"][0]["status"], "changed")

            # CLI exit codes: 0 pass, 1 fail, 2 missing dir
            proc_fail = subprocess.run([sys.executable, str(script), str(a), str(b), "--threshold", "4"], capture_output=True, text=True)
            self.assertEqual(proc_fail.returncode, 1)
            self.assertFalse(json.loads(proc_fail.stdout)["passed"])

            proc_pass = subprocess.run([sys.executable, str(script), str(a), str(b)], capture_output=True, text=True)
            self.assertEqual(proc_pass.returncode, 0)
            self.assertTrue(json.loads(proc_pass.stdout)["passed"])

            proc_err = subprocess.run([sys.executable, str(script), str(root/"nope"), str(b)], capture_output=True, text=True)
            self.assertEqual(proc_err.returncode, 2)

    def test_audit_validation_and_strict_cli(self):
        script = Path(__file__).resolve().with_name("artwork_audit.py")
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            (root/"Guides").mkdir()
            (root/"Guides/omen_cards.json").write_text(json.dumps({"cards":[{"id":"base.A","name":"A"}]}))
            with self.assertRaises(ValueError):
                audit(root)
            art = root/"Card Art/base"
            art.mkdir(parents=True)
            Image.new("RGB",(10,14),(80,90,100)).save(art/"A.png")
            clean = subprocess.run([sys.executable, str(script), "--root", str(root), "--strict"], capture_output=True, text=True)
            self.assertEqual(clean.returncode, 0)

            (root/"Guides/omen_cards.json").write_text(json.dumps({"cards":[{"id":"../bad.A","name":"A"}]}))
            with self.assertRaises(ValueError):
                audit(root)

if __name__ == "__main__":
    unittest.main()
