"""Unit tests for Scripts/visual_compare.py perceptual diff, diff images, and --update-golden."""
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from PIL import Image

from visual_compare import compare, update_golden


class VisualCompareTest(unittest.TestCase):
    def test_diff_image_written_on_change(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            base, cand, diffs = root / "base", root / "cand", root / "diffs"
            base.mkdir()
            cand.mkdir()
            Image.new("RGB", (20, 20), (20, 20, 20)).save(base / "board.png")
            img_b = Image.new("RGB", (20, 20), (20, 20, 20))
            for x in range(10):
                for y in range(10):
                    img_b.putpixel((x, y), (200, 20, 20))
            img_b.save(cand / "board.png")

            rep = compare(base, cand, threshold=12, max_changed=0.05, diff_dir=diffs)
            self.assertFalse(rep["passed"])
            cp = rep["checkpoints"][0]
            self.assertEqual(cp["status"], "changed")
            self.assertAlmostEqual(cp["changed_fraction"], 0.25, places=4)
            self.assertEqual(cp["max_delta"], 180)
            self.assertGreater(cp["mean_delta"], 0.0)
            diff_file = diffs / "board.png"
            self.assertTrue(diff_file.is_file())
            self.assertEqual(rep["diff_images"], [str(diff_file)])
            with Image.open(diff_file) as viz:
                self.assertEqual(viz.size, (20, 20))
                self.assertEqual(viz.getpixel((0, 0)), (255, 48, 180))
                self.assertEqual(viz.getpixel((19, 19)), (10, 10, 10))

    def test_no_diff_image_written_when_passing(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            base, cand, diffs = root / "base", root / "cand", root / "diffs"
            base.mkdir()
            cand.mkdir()
            Image.new("RGB", (16, 16), (40, 50, 60)).save(base / "menu.png")
            Image.new("RGB", (16, 16), (45, 50, 60)).save(cand / "menu.png")

            rep = compare(base, cand, threshold=12, max_changed=0.0, diff_dir=diffs)
            self.assertTrue(rep["passed"])
            self.assertEqual(rep["diff_images"], [])
            self.assertFalse((diffs / "menu.png").exists())

    def test_update_golden_copies_and_prunes_stale(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            base, cand = root / "golden", root / "cand"
            base.mkdir()
            cand.mkdir()
            Image.new("RGB", (12, 12), (10, 10, 10)).save(base / "stale.png")
            Image.new("RGB", (12, 12), (90, 90, 90)).save(cand / "screen_a.png")
            Image.new("RGB", (12, 12), (120, 30, 30)).save(cand / "screen_b.png")

            res = update_golden(base, cand)
            self.assertTrue(res["passed"])
            self.assertEqual(res["updated"], ["screen_a.png", "screen_b.png"])
            self.assertEqual(res["removed"], ["stale.png"])
            self.assertFalse((base / "stale.png").exists())
            self.assertTrue(compare(base, cand)["passed"])

    def test_update_golden_errors_on_empty_or_missing_candidate(self):
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            with self.assertRaises(ValueError):
                update_golden(root / "golden", root / "missing")
            empty = root / "empty"
            empty.mkdir()
            with self.assertRaises(ValueError):
                update_golden(root / "golden", empty)

    def test_cli_update_golden_and_diff_dir(self):
        script = Path(__file__).resolve().with_name("visual_compare.py")
        with tempfile.TemporaryDirectory() as d:
            root = Path(d)
            golden, cand, diffs = root / "golden", root / "cand", root / "diffs"
            cand.mkdir()
            Image.new("RGB", (16, 16), (10, 20, 30)).save(cand / "shot.png")

            proc_upd = subprocess.run(
                [sys.executable, str(script), str(golden), str(cand), "--update-golden"],
                capture_output=True,
                text=True,
            )
            self.assertEqual(proc_upd.returncode, 0, proc_upd.stderr)
            self.assertEqual(json.loads(proc_upd.stdout)["count"], 1)

            # Mutate candidate and verify diff-dir CLI flag
            Image.new("RGB", (16, 16), (250, 20, 30)).save(cand / "shot.png")
            proc_diff = subprocess.run(
                [sys.executable, str(script), str(golden), str(cand), "--diff-dir", str(diffs)],
                capture_output=True,
                text=True,
            )
            self.assertEqual(proc_diff.returncode, 1)
            payload = json.loads(proc_diff.stdout)
            self.assertFalse(payload["passed"])
            self.assertTrue((diffs / "shot.png").is_file())


if __name__ == "__main__":
    unittest.main()
