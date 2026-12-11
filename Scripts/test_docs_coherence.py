"""Documentation coherence & link-integrity guard for OMEN (OMEN-DOCS-003).

Verifies:
1. Zero broken relative Markdown links across top-level, subsystem, and active guide docs.
2. Completeness of Guides/README.md (every Guides/docs/*.md indexed) and Scripts/README.md.
3. Live catalog count parity against Guides/omen_cards.json across README.md and active Guides/ specs,
   with zero stale active 257-card claims.
4. OMEN_Comprehensive_Rulebook.md and OMEN_Implementation_Guide.md freshness for Set 2,
   Shrapnel/Displace/Lien/Lockdown/Impulse, §13.14 Shield rulings, Bo3 (BO3-1A/2/3A/4A),
   Tournament Runs (RUN-1B), Ranked, Themes, Emotes, Website/, and current alt-win thresholds
   (with zero pre-BALANCE-002 20-soul / 25-assault / 7A-7H contradictions).
5. Self-tests confirming link, stale-count, and stale-threshold detectors reject synthetic regressions.
"""

from __future__ import annotations

import json
import re
import tempfile
import unittest
from pathlib import Path
from urllib.parse import unquote

REPO_ROOT = Path(__file__).resolve().parents[1]

INDEX_DOCS = (
    "README.md",
    "Guides/README.md",
    "Client/README.md",
    "Scripts/README.md",
    "CONTRIBUTING.md",
    "CHANGELOG.md",
    "Server/README.md",
    "Lore/README.md",
    "Website/README.md",
)

ACTIVE_GUIDE_SPECS = (
    "Guides/OMEN_Comprehensive_Rulebook.md",
    "Guides/Implementation/OMEN_Implementation_Guide.md",
    "Guides/OMEN_Card_Text_Conventions.md",
    "Guides/OMEN_Color_Pie.md",
    "Guides/OMEN_Rules_Reference.md",
)

FENCED_CODE_RE = re.compile(r"(?m)^```.*?^```[ \t]*$", re.DOTALL)
INLINE_CODE_RE = re.compile(r"`[^`\n]+`")
MD_LINK_RE = re.compile(r"!?\[[^\]]*\]\(([^)\n]+)\)")
STALE_257_RE = re.compile(r"\b257\b")
STALE_ALT_WIN_PATTERNS = (
    re.compile(r"\b20\s+soul\s+counters?\b", re.IGNORECASE),
    re.compile(r"\b25\s+assault\s+counters?\b", re.IGNORECASE),
    re.compile(r"at\s+least\s+7\s*(?:Attack|\{A\})\s+and\s+7\s*(?:Health|\{H\})", re.IGNORECASE),
    re.compile(r"current\s+Attack\s*>=\s*`?7\{A\}`?\s*and\s*(?:current\s+)?(?:remaining\s+)?Health\s*>=\s*`?7\{H\}`?", re.IGNORECASE),
)


def strip_code_blocks(markdown_text: str) -> str:
    """Remove fenced and inline code spans before scanning Markdown syntax."""
    without_fences = FENCED_CODE_RE.sub("", markdown_text)
    return INLINE_CODE_RE.sub("", without_fences)


def find_broken_relative_links(md_path: Path, repo_root: Path = REPO_ROOT) -> list[str]:
    """Return any relative Markdown link targets in md_path that do not exist on disk."""
    text = strip_code_blocks(md_path.read_text(encoding="utf-8"))
    broken: list[str] = []
    for match in MD_LINK_RE.finditer(text):
        raw_target = match.group(1).strip()
        if not raw_target:
            continue
        if raw_target.startswith("<") and ">" in raw_target:
            raw_target = raw_target[1 : raw_target.index(">")].strip()
        else:
            raw_target = raw_target.split()[0]
        if raw_target.startswith(("http://", "https://", "mailto:", "tel:", "#")):
            continue
        path_part = unquote(raw_target.split("#", 1)[0].split("?", 1)[0])
        if not path_part:
            continue
        resolved = (md_path.parent / path_part).resolve()
        if not resolved.exists():
            rel_doc = md_path.relative_to(repo_root).as_posix() if md_path.is_relative_to(repo_root) else str(md_path)
            broken.append(f"{rel_doc}: broken link -> {raw_target}")
    return broken


def load_catalog_metrics(catalog_path: Path) -> dict[str, int]:
    """Compute live authoritative card metrics from Guides/omen_cards.json."""
    payload = json.loads(catalog_path.read_text(encoding="utf-8"))
    cards = payload["cards"]
    total = len(cards)
    base_count = sum(1 for c in cards if c.get("set") == "base")
    set2_count = sum(1 for c in cards if c.get("set") == "set2")
    generated_only = sum(1 for c in cards if c.get("generatedOnly") is True)
    deck_buildable = total - generated_only
    units = sum(1 for c in cards if "Unit" in (c.get("types") or []))
    actions = sum(1 for c in cards if "Action" in (c.get("types") or []))
    assets = sum(1 for c in cards if "Asset" in (c.get("types") or []))
    tomes = sum(1 for c in cards if "Tome" in (c.get("types") or []))
    fast = sum(1 for c in cards if "Fast" in (c.get("supertypes") or []))
    transforms = sum(1 for c in cards if c.get("transformInto"))
    return {
        "total": total,
        "base": base_count,
        "set2": set2_count,
        "deck_buildable": deck_buildable,
        "generated_only": generated_only,
        "units": units,
        "actions": actions,
        "assets": assets,
        "tomes": tomes,
        "fast": fast,
        "transforms": transforms,
    }


def find_stale_257_mentions(text: str) -> list[str]:
    """Return lines mentioning the retired 257-card count."""
    hits: list[str] = []
    for idx, line in enumerate(text.splitlines(), 1):
        if STALE_257_RE.search(line):
            hits.append(f"L{idx}: {line.strip()}")
    return hits


def find_stale_alt_win_thresholds(text: str) -> list[str]:
    """Return lines mentioning pre-BALANCE-002 alt-win thresholds (20 soul, 25 assault, 7A/7H)."""
    hits: list[str] = []
    for idx, line in enumerate(text.splitlines(), 1):
        for pattern in STALE_ALT_WIN_PATTERNS:
            if pattern.search(line):
                hits.append(f"L{idx}: {line.strip()}")
                break
    return hits


class DocsCoherenceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.metrics = load_catalog_metrics(REPO_ROOT / "Guides/omen_cards.json")

    def test_required_index_and_guide_files_exist(self) -> None:
        for rel in INDEX_DOCS + ACTIVE_GUIDE_SPECS:
            self.assertTrue((REPO_ROOT / rel).is_file(), f"Missing expected doc: {rel}")

    def test_zero_broken_relative_markdown_links_across_indexes(self) -> None:
        all_broken: list[str] = []
        for rel in INDEX_DOCS:
            all_broken.extend(find_broken_relative_links(REPO_ROOT / rel))
        self.assertEqual(all_broken, [], "Broken relative Markdown links in index docs:\n" + "\n".join(all_broken))

    def test_zero_broken_relative_markdown_links_across_active_guides(self) -> None:
        all_broken: list[str] = []
        for rel in ACTIVE_GUIDE_SPECS:
            all_broken.extend(find_broken_relative_links(REPO_ROOT / rel))
        self.assertEqual(all_broken, [], "Broken relative Markdown links in active guides:\n" + "\n".join(all_broken))

    def test_guides_readme_indexes_all_guides_docs(self) -> None:
        guides_readme = (REPO_ROOT / "Guides/README.md").read_text(encoding="utf-8")
        docs_dir = REPO_ROOT / "Guides/docs"
        missing = [
            doc.name
            for doc in sorted(docs_dir.glob("*.md"))
            if f"(docs/{doc.name})" not in guides_readme
        ]
        self.assertEqual(missing, [], f"Guides/README.md is missing links to Guides/docs/ files: {missing}")

    def test_scripts_readme_indexes_all_scripts_and_tests(self) -> None:
        scripts_readme = (REPO_ROOT / "Scripts/README.md").read_text(encoding="utf-8")
        scripts_dir = REPO_ROOT / "Scripts"
        expected = [
            f.name
            for f in sorted(scripts_dir.iterdir())
            if f.is_file() and f.name != "README.md" and not f.name.startswith(".")
        ]
        missing = [name for name in expected if f"({name})" not in scripts_readme]
        self.assertEqual(missing, [], f"Scripts/README.md is missing entries for Scripts/ files: {missing}")

    def test_readme_and_active_guides_match_live_catalog_count_with_zero_stale_257(self) -> None:
        live_total = str(self.metrics["total"])
        checked_docs = ("README.md",) + ACTIVE_GUIDE_SPECS
        for rel in checked_docs:
            text = (REPO_ROOT / rel).read_text(encoding="utf-8")
            self.assertRegex(
                text,
                rf"\b{re.escape(live_total)}\b",
                f"{rel} does not reference live catalog card count ({live_total})",
            )
            stale = find_stale_257_mentions(text)
            self.assertEqual(stale, [], f"{rel} still contains stale 257-card claims:\n" + "\n".join(stale))

    def test_readme_lists_website_and_wave9_modes(self) -> None:
        readme = (REPO_ROOT / "README.md").read_text(encoding="utf-8")
        for token in (
            "Website/README.md",
            "Client/README.md",
            "Scripts/README.md",
            "Guides/README.md",
            "CONTRIBUTING.md",
            "CHANGELOG.md",
            "Ranked",
            "Tournament Runs",
            "Best-of-3",
            "Sideboard",
            "Draft",
            "Emotes",
            "Themes",
        ):
            self.assertIn(token, readme, f"README.md missing expected Wave 9 / architecture entry: {token}")

    def test_rulebook_has_live_metrics_keywords_bo3_runs_and_current_alt_win_thresholds(self) -> None:
        rulebook = (REPO_ROOT / "Guides/OMEN_Comprehensive_Rulebook.md").read_text(encoding="utf-8")
        m = self.metrics
        for expected_number in (
            str(m["total"]),
            str(m["base"]),
            str(m["set2"]),
            str(m["deck_buildable"]),
            str(m["generated_only"]),
            str(m["units"]),
            str(m["actions"]),
            str(m["assets"]),
            str(m["tomes"]),
            str(m["fast"]),
            str(m["transforms"]),
        ):
            self.assertRegex(
                rulebook,
                rf"\b{re.escape(expected_number)}\b",
                f"OMEN_Comprehensive_Rulebook.md missing live metric: {expected_number}",
            )

        required_mechanics = (
            "Shrapnel N",
            "Displace N",
            "Lien N",
            "Lockdown N",
            "Impulse",
            "§13.14",
            "survives damage",
            "BO3-1A",
            "BO3-2",
            "BO3-3A",
            "BO3-4A",
            "RUN-1B",
            "14",
            "15",
            "5{A}",
            "5{H}",
        )
        for token in required_mechanics:
            self.assertIn(token, rulebook, f"OMEN_Comprehensive_Rulebook.md missing required ruling/mechanic: {token}")

        stale_thresholds = find_stale_alt_win_thresholds(rulebook)
        self.assertEqual(
            stale_thresholds,
            [],
            "OMEN_Comprehensive_Rulebook.md contains pre-BALANCE-002 alt-win thresholds:\n" + "\n".join(stale_thresholds),
        )

    def test_implementation_guide_has_live_metrics_and_wave7_to_9b_systems(self) -> None:
        impl = (REPO_ROOT / "Guides/Implementation/OMEN_Implementation_Guide.md").read_text(encoding="utf-8")
        m = self.metrics
        for expected_number in (
            str(m["total"]),
            str(m["base"]),
            str(m["set2"]),
            str(m["deck_buildable"]),
            str(m["generated_only"]),
            str(m["units"]),
            str(m["actions"]),
            str(m["assets"]),
            str(m["tomes"]),
            str(m["fast"]),
        ):
            self.assertRegex(
                impl,
                rf"\b{re.escape(expected_number)}\b",
                f"OMEN_Implementation_Guide.md missing live metric: {expected_number}",
            )

        for token in (
            "sets/set2",
            "Website/",
            "Shrapnel",
            "Displace",
            "Lien",
            "Lockdown",
            "OMEN-RANK-001",
            "OMEN-RUNS-001",
            "OMEN-BO3-001",
            "OMEN-THEMES-001",
            "OMEN-EMOTES-001",
            "OMEN-DB-001",
            "TurnManager",
            "CombatEngine",
            "EventStagingEngine",
        ):
            self.assertIn(token, impl, f"OMEN_Implementation_Guide.md missing expected subsystem/mechanic: {token}")

        stale_thresholds = find_stale_alt_win_thresholds(impl)
        self.assertEqual(
            stale_thresholds,
            [],
            "OMEN_Implementation_Guide.md contains stale pre-BALANCE-002 alt-win thresholds:\n" + "\n".join(stale_thresholds),
        )

    def test_rules_reference_and_conventions_have_zero_stale_alt_win_thresholds(self) -> None:
        for rel in ("Guides/OMEN_Rules_Reference.md", "Guides/OMEN_Card_Text_Conventions.md"):
            text = (REPO_ROOT / rel).read_text(encoding="utf-8")
            stale = find_stale_alt_win_thresholds(text)
            self.assertEqual(stale, [], f"{rel} contains stale pre-BALANCE-002 alt-win thresholds:\n" + "\n".join(stale))
            for token in ("Shrapnel", "Displace", "Lien", "Lockdown", "Impulse"):
                self.assertIn(token, text, f"{rel} missing required mechanic documentation: {token}")

    def test_synthetic_broken_link_detector_catches_missing_targets_and_ignores_code(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "valid.md").write_text("# Valid\n", encoding="utf-8")
            doc = root / "sample.md"
            doc.write_text(
                "\n".join(
                    [
                        "[Good](valid.md#section)",
                        "[External](https://example.com/missing)",
                        "[Anchor](#local)",
                        "`[InlineCode](nope_inline.md)`",
                        "```md",
                        "[FencedCode](nope_fenced.md)",
                        "```",
                        "[Broken](does_not_exist.md)",
                    ]
                ),
                encoding="utf-8",
            )
            broken = find_broken_relative_links(doc, repo_root=root)
            self.assertEqual(len(broken), 1)
            self.assertIn("does_not_exist.md", broken[0])

    def test_synthetic_stale_count_and_threshold_detectors_catch_regressions(self) -> None:
        self.assertEqual(len(find_stale_257_mentions("Catalogue baseline: 257 cards.")), 1)
        self.assertEqual(find_stale_257_mentions("Catalogue baseline: 272 cards."), [])

        stale_samples = (
            "At the end of your turn, if it has at least 20 soul counters, you win.",
            "At the end of your turn, if it has at least 25 assault counters, you win.",
            "each with at least 7 Attack and 7 Health",
            "current Attack >= `7{A}` and current remaining Health >= `7{H}`",
        )
        for sample in stale_samples:
            self.assertEqual(len(find_stale_alt_win_thresholds(sample)), 1, f"Failed to detect stale sample: {sample}")

        valid_samples = (
            "At the end of your turn, if it has at least 14 soul counters, you win.",
            "At the end of your turn, if it has at least 15 assault counters, you win.",
            "current Attack >= `5{A}` and current remaining Health >= `5{H}`",
        )
        for sample in valid_samples:
            self.assertEqual(find_stale_alt_win_thresholds(sample), [], f"False positive on valid sample: {sample}")


if __name__ == "__main__":
    unittest.main()
