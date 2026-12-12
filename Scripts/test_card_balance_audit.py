"""Unit tests for Scripts/card_balance_audit.py (OMEN-BALANCE-003)."""

from __future__ import annotations

import io
import json
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path

import card_balance_audit as audit

REPO_ROOT = Path(__file__).resolve().parents[1]
LIVE_CATALOG = REPO_ROOT / "Guides" / "omen_cards.json"


class CardBalanceAuditTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.live_cards = audit.load_catalog(LIVE_CATALOG)
        cls.live_report = audit.audit_catalog(cls.live_cards)

    def test_live_catalog_counts_and_sets_match_272_card_pool(self) -> None:
        cat = self.live_report["catalog"]
        self.assertEqual(cat["total"], 272)
        self.assertEqual(cat["by_set"]["base"], 205)
        self.assertEqual(cat["by_set"]["set2"], 67)
        self.assertEqual(cat["deck_buildable"], 239)
        self.assertEqual(cat["generated_only"], 33)

    def test_live_catalog_covers_all_ten_hybrid_pairs_with_tomes(self) -> None:
        hybrids = self.live_report["hybrid_spread"]
        self.assertEqual(len(hybrids), 10)
        for pair, info in hybrids.items():
            self.assertTrue(info["has_tome"], f"Expected dual-color Tome for hybrid pair {pair}")
            self.assertGreaterEqual(info["count"], 6, f"Expected >=6 cards for hybrid pair {pair}")

    def test_live_catalog_has_zero_color_pie_guardrail_violations(self) -> None:
        self.assertEqual(self.live_report["color_pie_violations"], [])

    def test_unit_efficiency_flags_synthetic_over_and_under_rate_outliers(self) -> None:
        synthetic_cards = [
            {
                "id": "test.NormalA",
                "name": "Normal A",
                "set": "base",
                "types": ["Unit"],
                "essenceCost": 3,
                "knowledgeRequirements": {"RED": 1},
                "printedStats": {"attack": 3, "health": 3, "shield": 0},
                "keywords": {},
                "text": "",
                "generatedOnly": False,
            },
            {
                "id": "test.NormalB",
                "name": "Normal B",
                "set": "base",
                "types": ["Unit"],
                "essenceCost": 3,
                "knowledgeRequirements": {"GREEN": 1},
                "printedStats": {"attack": 3, "health": 4, "shield": 0},
                "keywords": {},
                "text": "",
                "generatedOnly": False,
            },
            {
                "id": "test.BustedUnit",
                "name": "Busted Unit",
                "set": "set2",
                "types": ["Unit"],
                "essenceCost": 3,
                "knowledgeRequirements": {"RED": 1, "GREEN": 1},
                "printedStats": {"attack": 6, "health": 6, "shield": 0},
                "keywords": {"Haste": 1},
                "text": "",
                "generatedOnly": False,
            },
            {
                "id": "test.WeakUnit",
                "name": "Weak Unit",
                "set": "base",
                "types": ["Unit"],
                "essenceCost": 3,
                "knowledgeRequirements": {"BLUE": 1},
                "printedStats": {"attack": 1, "health": 1, "shield": 0},
                "keywords": {},
                "text": "",
                "generatedOnly": False,
            },
        ]
        report = audit.audit_catalog(synthetic_cards)
        over_ids = [u["id"] for u in report["unit_efficiency"]["over_rate_outliers"]]
        under_ids = [u["id"] for u in report["unit_efficiency"]["under_rate_outliers"]]
        self.assertIn("test.BustedUnit", over_ids)
        self.assertIn("test.WeakUnit", under_ids)

    def test_color_pie_guardrail_rejects_red_trample_and_yellow_vigilance_or_cancel(self) -> None:
        bad_cards = [
            {
                "id": "bad.RedTrample",
                "name": "Bad Red",
                "types": ["Unit"],
                "knowledgeRequirements": {"RED": 1, "GREEN": 1},
                "keywords": {"Trample": 1},
                "text": "",
            },
            {
                "id": "bad.YellowVig",
                "name": "Bad Yellow Vig",
                "types": ["Unit"],
                "knowledgeRequirements": {"YELLOW": 1},
                "keywords": {"Vigilance": 1},
                "text": "",
            },
            {
                "id": "bad.YellowCancel",
                "name": "Bad Yellow Cancel",
                "types": ["Action"],
                "knowledgeRequirements": {"YELLOW": 1, "BLUE": 1},
                "keywords": {},
                "text": "Cancel target card.",
            },
        ]
        violations = audit.check_color_pie_guardrails(bad_cards)
        self.assertEqual(len(violations), 3)

    def test_simulation_cross_reference_flags_extreme_draft_winrates(self) -> None:
        sim_data = {
            "archetypeStats": [{"name": "Ash Aggro", "winRatePct": 55.0}],
            "draftCardStats": {
                "base.RecklessMercenary": {"games": 8, "wins": 7},
                "base.Sentry": {"games": 8, "wins": 1},
                "base.FieldObserver": {"games": 2, "wins": 2},  # below min sample size
            },
        }
        report = audit.audit_catalog(self.live_cards, sim_data)
        flagged = report["simulation_cross_reference"]["flagged_draft_cards"]
        flagged_ids = [f["id"] for f in flagged]
        self.assertIn("base.RecklessMercenary", flagged_ids)
        self.assertIn("base.Sentry", flagged_ids)
        self.assertNotIn("base.FieldObserver", flagged_ids)

    def test_cli_json_markdown_and_strict_modes(self) -> None:
        buf = io.StringIO()
        with redirect_stdout(buf):
            rc = audit.main(["--json", "--strict"])
        self.assertEqual(rc, 0)
        parsed = json.loads(buf.getvalue())
        self.assertEqual(parsed["catalog"]["total"], 272)

        buf_md = io.StringIO()
        with redirect_stdout(buf_md):
            rc_md = audit.main(["--markdown"])
        self.assertEqual(rc_md, 0)
        self.assertIn("# 272-Card Static Balance Audit Summary", buf_md.getvalue())
        self.assertIn("| Red/Yellow |", buf_md.getvalue())

    def test_cli_strict_fails_on_color_pie_violation(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            bad_path = Path(tmp) / "bad_cards.json"
            bad_path.write_text(
                json.dumps(
                    {
                        "cards": [
                            {
                                "id": "bad.RedTrample",
                                "name": "Bad Red",
                                "set": "base",
                                "types": ["Unit"],
                                "essenceCost": 2,
                                "knowledgeRequirements": {"RED": 1},
                                "printedStats": {"attack": 2, "health": 2, "shield": 0},
                                "keywords": {"Trample": 1},
                                "text": "",
                                "generatedOnly": False,
                            }
                        ]
                    }
                ),
                encoding="utf-8",
            )
            buf = io.StringIO()
            with redirect_stdout(buf):
                rc = audit.main(["--catalog", str(bad_path), "--strict"])
            self.assertEqual(rc, 1)


if __name__ == "__main__":
    unittest.main()
