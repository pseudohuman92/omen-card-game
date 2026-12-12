#!/usr/bin/env python3
"""Read-only 272-card Set 1 + Set 2 balance, curve, efficiency, and outlier audit (OMEN-BALANCE-003).

Reads Guides/omen_cards.json (never mutates card definitions) and computes:
  1. Catalog breakdown (Set 1 vs Set 2, deck-buildable vs generatedOnly, card types, Fast).
  2. Cost curves across sets, mono-factions, Set 2 dual-faction hybrids, and card types.
  3. Unit stat-efficiency model (Attack + Health + Shield + structured keyword value vs cost),
     per-cost-tier mean/stddev, z-score outlier flagging (over-rate & under-rate).
  4. Hybrid knowledge spread (all 10 dual-color pairs, pip intensity, Tome coverage).
  5. Keyword density by set and faction, plus color-pie guardrail checks (no Red Trample,
     no Yellow Vigilance/Cancel).
  6. Functional role coverage (removal/damage, card draw/forecast, board wipes, lifegain/drain,
     shielding, sacrifice/recursion, tokens/transform) by faction and hybrid pair.
  7. Optional cross-referencing against deterministic AI simulation JSON telemetry.

Usage:
  python3 Scripts/card_balance_audit.py
  python3 Scripts/card_balance_audit.py --json
  python3 Scripts/card_balance_audit.py --sim-json /path/to/sim_telemetry.json --markdown
"""

from __future__ import annotations

import argparse
import json
import math
import re
import statistics
import sys
from collections import Counter, defaultdict
from pathlib import Path
from typing import Any

REPO_ROOT = Path(__file__).resolve().parents[1]
DEFAULT_CATALOG = REPO_ROOT / "Guides" / "omen_cards.json"

COLORS = ("BLUE", "GREEN", "PURPLE", "RED", "YELLOW")
COLOR_LABELS = {
    "BLUE": "Blue (Parallax)",
    "GREEN": "Green (Strain)",
    "PURPLE": "Purple (Covenant)",
    "RED": "Red (Ash)",
    "YELLOW": "Yellow (Aegis)",
}
SHORT_COLOR = {
    "BLUE": "Blue",
    "GREEN": "Green",
    "PURPLE": "Purple",
    "RED": "Red",
    "YELLOW": "Yellow",
}
SYMBOL_TO_COLOR = {
    "B": "BLUE",
    "G": "GREEN",
    "P": "PURPLE",
    "R": "RED",
    "Y": "YELLOW",
}
TOME_SYMBOL_RE = re.compile(r"\{([BGPRY])\}")

# Approximate stat-equivalent valuation of structured keywords for baseline efficiency scoring.
KEYWORD_STAT_WEIGHTS: dict[str, float] = {
    "Haste": 1.0,
    "Charge": 1.0,
    "Evasive": 1.25,
    "Flying": 1.25,
    "Deadly": 1.5,
    "Drain": 1.0,
    "Lifelink": 1.0,
    "Trample": 0.75,
    "Vigilance": 0.75,
    "Reach": 0.5,
    "Unblockable": 2.0,
    "Defender": -1.0,
    "Decay": -0.5,
    "Mobilize": 0.75,
    "Retaliate": 0.75,
    "Shrapnel": 0.75,
    "Displace": 0.75,
    "Lien": 0.75,
    "Lockdown": 1.0,
    "Impulse": 0.75,
    "Shield": 0.75,
    "Armor": 0.75,
    "Regenerate": 1.0,
}

ROLE_PATTERNS: dict[str, re.Pattern[str]] = {
    "removal_or_burn": re.compile(
        r"\b(destroy|purge|deal\s+\d+\s+damage|deals\s+\d+\s+damage|-\d+\{A\}/-\d+\{H\}|kill|sacrifice\s+a\s+unit|return\s+target)\b",
        re.IGNORECASE,
    ),
    "board_sweep": re.compile(
        r"\b(all\s+units|each\s+unit|every\s+unit|all\s+enemy\s+units|all\s+other\s+units)\b",
        re.IGNORECASE,
    ),
    "card_advantage": re.compile(
        r"\b(draw\s+(?:a|\d+|two|three)|forecast|search\s+your\s+deck|tutor|return\s+.+\s+from\s+your\s+discard)\b",
        re.IGNORECASE,
    ),
    "shield_or_defense": re.compile(
        r"\b(shield|barrier|prevent|damage\s+reduction|lockdown)\b",
        re.IGNORECASE,
    ),
    "sacrifice_or_graveyard": re.compile(
        r"\b(sacrifice|discard\s+pile|dies|when\s+.+\s+dies|reanimate|soul\s+counter)\b",
        re.IGNORECASE,
    ),
    "buff_or_growth": re.compile(
        r"(\+\d+\{A\}/\+\d+\{H\}|\+\d+\{A\}/\+0\{H\}|\+0\{A\}/\+\d+\{H\}|gains?\s+\+)",
        re.IGNORECASE,
    ),
}


def load_catalog(path: Path = DEFAULT_CATALOG) -> list[dict[str, Any]]:
    payload = json.loads(path.read_text(encoding="utf-8"))
    cards = payload.get("cards")
    if not isinstance(cards, list):
        raise ValueError(f"Expected 'cards' list in {path}")
    return cards


def card_colors(card: dict[str, Any]) -> tuple[str, ...]:
    req = card.get("knowledgeRequirements") or {}
    present = sorted(k for k, v in req.items() if k in COLORS and int(v) > 0)
    if present:
        return tuple(present)
    if "Tome" in (card.get("types") or []):
        found = sorted({SYMBOL_TO_COLOR[m] for m in TOME_SYMBOL_RE.findall(card.get("text") or "")})
        return tuple(found)
    return ()


def color_bucket(card: dict[str, Any]) -> str:
    cols = card_colors(card)
    if not cols:
        return "Colorless"
    if len(cols) == 1:
        return SHORT_COLOR[cols[0]]
    return "/".join(SHORT_COLOR[c] for c in cols)


def total_knowledge_pips(card: dict[str, Any]) -> int:
    req = card.get("knowledgeRequirements") or {}
    return sum(int(v) for k, v in req.items() if k in COLORS and int(v) > 0)


def keyword_stat_value(card: dict[str, Any]) -> float:
    kws = card.get("keywords") or {}
    total = 0.0
    for kw, val in kws.items():
        weight = KEYWORD_STAT_WEIGHTS.get(kw, 0.5)
        magnitude = val if isinstance(val, (int, float)) and val > 0 else 1
        # Parametric keywords (e.g., Shrapnel 2, Mobilize 2) scale sub-linearly past 1.
        if magnitude > 1 and kw in ("Mobilize", "Retaliate", "Shrapnel", "Displace", "Lien", "Lockdown", "Decay"):
            total += weight * (1.0 + 0.65 * (magnitude - 1))
        else:
            total += weight
    return round(total, 3)


def unit_efficiency_metrics(card: dict[str, Any]) -> dict[str, Any] | None:
    if "Unit" not in (card.get("types") or []):
        return None
    stats = card.get("printedStats") or {}
    atk = int(stats.get("attack") or 0)
    hp = int(stats.get("health") or 0)
    shield = int(stats.get("shield") or 0)
    cost = int(card.get("essenceCost") or 0)
    pips = total_knowledge_pips(card)
    kw_val = keyword_stat_value(card)
    has_rules_text = bool((card.get("text") or "").strip())
    raw_stats = atk + hp + 0.75 * shield
    effective_budget = raw_stats + kw_val
    # Expected baseline for OMEN units: ~2.0 * cost + 1.5 (slightly higher for multi-pip cards)
    expected_baseline = 2.0 * max(cost, 1) + 1.5 + max(0, pips - 1) * 0.35
    delta = effective_budget - expected_baseline
    ratio = effective_budget / max(expected_baseline, 1.0)
    return {
        "id": card["id"],
        "name": card["name"],
        "set": card.get("set", "base"),
        "bucket": color_bucket(card),
        "generatedOnly": bool(card.get("generatedOnly", False)),
        "cost": cost,
        "pips": pips,
        "attack": atk,
        "health": hp,
        "shield": shield,
        "raw_stats": round(raw_stats, 2),
        "keyword_value": kw_val,
        "effective_budget": round(effective_budget, 2),
        "expected_baseline": round(expected_baseline, 2),
        "delta": round(delta, 2),
        "efficiency_ratio": round(ratio, 3),
        "has_rules_text": has_rules_text,
        "keywords": sorted((card.get("keywords") or {}).keys()),
    }


def check_color_pie_guardrails(cards: list[dict[str, Any]]) -> list[str]:
    violations: list[str] = []
    for card in cards:
        cols = set(card_colors(card))
        kws = set((card.get("keywords") or {}).keys())
        text = (card.get("text") or "").lower()
        if "RED" in cols and ("Trample" in kws or re.search(r"\btrample\b", text)):
            violations.append(f"Red Trample violation: {card['id']} ({card['name']})")
        if "YELLOW" in cols and ("Vigilance" in kws or re.search(r"\bvigilance\b", text)):
            violations.append(f"Yellow Vigilance violation: {card['id']} ({card['name']})")
        if "YELLOW" in cols and re.search(r"\bcancel\b", text):
            violations.append(f"Yellow Cancel violation: {card['id']} ({card['name']})")
    return violations


def audit_catalog(
    cards: list[dict[str, Any]],
    sim_telemetry: dict[str, Any] | None = None,
) -> dict[str, Any]:
    total = len(cards)
    by_set = Counter(c.get("set", "unknown") for c in cards)
    generated_only = [c for c in cards if c.get("generatedOnly") is True]
    deck_buildable = [c for c in cards if not c.get("generatedOnly")]

    type_counts = Counter()
    fast_count = 0
    transform_count = 0
    for c in cards:
        for t in c.get("types") or []:
            type_counts[t] += 1
        if "Fast" in (c.get("supertypes") or []):
            fast_count += 1
        if c.get("transformInto"):
            transform_count += 1

    # Cost curves (deck-buildable non-Tomes for Essence cost averages; Tomes tracked separately)
    cost_curve_overall: dict[int, int] = Counter()
    cost_curve_by_set: dict[str, dict[int, int]] = defaultdict(Counter)
    cost_curve_by_bucket: dict[str, dict[int, int]] = defaultdict(Counter)
    avg_cost_by_set: dict[str, float] = {}
    for c in deck_buildable:
        raw_cost = c.get("essenceCost")
        if raw_cost is None:
            continue
        cost = int(raw_cost)
        s = c.get("set", "unknown")
        b = color_bucket(c)
        cost_curve_overall[cost] += 1
        cost_curve_by_set[s][cost] += 1
        cost_curve_by_bucket[b][cost] += 1

    for s, counter in cost_curve_by_set.items():
        n = sum(counter.values())
        avg_cost_by_set[s] = round(sum(k * v for k, v in counter.items()) / n, 2) if n else 0.0

    # Unit efficiency & z-score outliers (deck-buildable units)
    all_unit_metrics = [m for c in deck_buildable if (m := unit_efficiency_metrics(c)) is not None]
    by_cost_tier: dict[int, list[dict[str, Any]]] = defaultdict(list)
    for m in all_unit_metrics:
        tier = min(m["cost"], 7)  # group 7+ together for stable stddev
        by_cost_tier[tier].append(m)

    tier_stats: dict[int, dict[str, Any]] = {}
    for tier, items in sorted(by_cost_tier.items()):
        budgets = [x["effective_budget"] for x in items]
        mean = statistics.mean(budgets)
        stdev = statistics.pstdev(budgets) if len(budgets) > 1 else 0.0
        tier_stats[tier] = {
            "count": len(items),
            "mean_budget": round(mean, 2),
            "stdev_budget": round(stdev, 2),
        }
        for x in items:
            x["tier_zscore"] = round((x["effective_budget"] - mean) / stdev, 2) if stdev > 0.01 else 0.0

    over_rate_outliers = sorted(
        [x for x in all_unit_metrics if x["tier_zscore"] >= 1.5 or x["efficiency_ratio"] >= 1.28],
        key=lambda x: (-x["efficiency_ratio"], -x["tier_zscore"], x["id"]),
    )
    # Flag under-rate units only when they lack compensating rules text or are severely below curve
    under_rate_outliers = sorted(
        [
            x
            for x in all_unit_metrics
            if (x["tier_zscore"] <= -1.5 and not x["has_rules_text"])
            or x["efficiency_ratio"] <= 0.65
        ],
        key=lambda x: (x["efficiency_ratio"], x["tier_zscore"], x["id"]),
    )

    # Hybrid knowledge spread (all dual-color hybrid cards, including dual-color Tomes)
    hybrid_spread: dict[str, dict[str, Any]] = {}
    for c in deck_buildable:
        cols = card_colors(c)
        if len(cols) == 2:
            pair = "/".join(SHORT_COLOR[x] for x in cols)
            entry = hybrid_spread.setdefault(
                pair,
                {
                    "count": 0,
                    "sets": Counter(),
                    "types": Counter(),
                    "costs": [],
                    "pips": [],
                    "has_tome": False,
                },
            )
            entry["count"] += 1
            entry["sets"][c.get("set", "unknown")] += 1
            for t in c.get("types") or []:
                entry["types"][t] += 1
                if t == "Tome":
                    entry["has_tome"] = True
            if c.get("essenceCost") is not None:
                entry["costs"].append(int(c["essenceCost"]))
                entry["pips"].append(total_knowledge_pips(c))

    hybrid_summary: dict[str, dict[str, Any]] = {}
    for pair in sorted(hybrid_spread):
        e = hybrid_spread[pair]
        hybrid_summary[pair] = {
            "count": e["count"],
            "sets": dict(e["sets"]),
            "types": dict(e["types"]),
            "avg_cost": round(statistics.mean(e["costs"]), 2) if e["costs"] else 0.0,
            "avg_pips": round(statistics.mean(e["pips"]), 2) if e["pips"] else 0.0,
            "has_tome": e["has_tome"],
        }

    # Keyword density by set and by mono/hybrid bucket
    kw_by_set: dict[str, Counter[str]] = defaultdict(Counter)
    kw_by_color: dict[str, Counter[str]] = defaultdict(Counter)
    for c in deck_buildable:
        s = c.get("set", "unknown")
        cols = card_colors(c)
        for kw in (c.get("keywords") or {}).keys():
            kw_by_set[s][kw] += 1
            if not cols:
                kw_by_color["Colorless"][kw] += 1
            else:
                for col in cols:
                    kw_by_color[SHORT_COLOR[col]][kw] += 1

    # Functional role coverage per bucket
    role_coverage: dict[str, dict[str, int]] = defaultdict(lambda: {r: 0 for r in ROLE_PATTERNS})
    for c in deck_buildable:
        bucket = color_bucket(c)
        text = c.get("text") or ""
        kws = " ".join((c.get("keywords") or {}).keys())
        combined = f"{text} {kws}"
        for role, pattern in ROLE_PATTERNS.items():
            if pattern.search(combined):
                role_coverage[bucket][role] += 1

    # Optional cross-reference with simulation telemetry
    sim_cross_ref: dict[str, Any] = {}
    if sim_telemetry:
        card_index = {c["id"]: c for c in cards}
        name_index = {c["name"]: c for c in cards}
        unit_index = {m["id"]: m for m in all_unit_metrics}
        flagged_perf: list[dict[str, Any]] = []
        draft_cards = sim_telemetry.get("draftCardStats") or {}
        for cid, stats in sorted(draft_cards.items()):
            games = int(stats.get("games", 0))
            wins = int(stats.get("wins", 0))
            if games >= 4:
                wr = wins / games
                if wr >= 0.70 or wr <= 0.30:
                    card_meta = card_index.get(cid) or name_index.get(cid) or {}
                    flagged_perf.append(
                        {
                            "id": cid,
                            "name": card_meta.get("name", cid),
                            "set": card_meta.get("set", "unknown"),
                            "games": games,
                            "wins": wins,
                            "win_rate": round(wr, 3),
                            "efficiency_ratio": unit_index.get(cid, {}).get("efficiency_ratio"),
                        }
                    )
        sim_cross_ref = {
            "archetype_count": len(sim_telemetry.get("archetypeStats") or []),
            "flagged_draft_cards": sorted(flagged_perf, key=lambda x: (-x["win_rate"], x["id"])),
        }

    return {
        "catalog": {
            "total": total,
            "by_set": dict(sorted(by_set.items())),
            "deck_buildable": len(deck_buildable),
            "generated_only": len(generated_only),
            "types": dict(sorted(type_counts.items())),
            "fast_cards": fast_count,
            "transform_cards": transform_count,
        },
        "cost_curves": {
            "overall": dict(sorted(cost_curve_overall.items())),
            "by_set": {k: dict(sorted(v.items())) for k, v in sorted(cost_curve_by_set.items())},
            "avg_cost_by_set": avg_cost_by_set,
            "by_bucket": {k: dict(sorted(v.items())) for k, v in sorted(cost_curve_by_bucket.items())},
        },
        "unit_efficiency": {
            "deck_buildable_units": len(all_unit_metrics),
            "tier_stats": tier_stats,
            "over_rate_outliers": over_rate_outliers,
            "under_rate_outliers": under_rate_outliers,
        },
        "hybrid_spread": hybrid_summary,
        "keyword_density": {
            "by_set": {k: dict(v.most_common()) for k, v in sorted(kw_by_set.items())},
            "by_color": {k: dict(v.most_common()) for k, v in sorted(kw_by_color.items())},
        },
        "role_coverage": {k: v for k, v in sorted(role_coverage.items())},
        "color_pie_violations": check_color_pie_guardrails(cards),
        "simulation_cross_reference": sim_cross_ref,
    }


def render_markdown_summary(report: dict[str, Any]) -> str:
    cat = report["catalog"]
    lines = [
        "# 272-Card Static Balance Audit Summary",
        "",
        f"- **Total Cards:** {cat['total']} (Set 1 `base`: {cat['by_set'].get('base', 0)}, "
        f"Set 2 `set2`: {cat['by_set'].get('set2', 0)})",
        f"- **Deck-Buildable:** {cat['deck_buildable']} | **Generated-Only:** {cat['generated_only']}",
        f"- **Color Pie Guardrail Violations:** {len(report['color_pie_violations'])}",
        "",
        "## Cost Curve (Deck-Buildable)",
        "",
        "| Set | Avg Cost | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7+ |",
        "| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |",
    ]
    for s, curve in report["cost_curves"]["by_set"].items():
        c7p = sum(v for k, v in curve.items() if int(k) >= 7)
        avg = report["cost_curves"]["avg_cost_by_set"].get(s, 0.0)
        row = [str(curve.get(i, 0)) for i in range(7)] + [str(c7p)]
        lines.append(f"| `{s}` | {avg:.2f} | " + " | ".join(row) + " |")

    lines.extend(
        [
            "",
            "## Top Over-Rate Unit Efficiency Outliers",
            "",
            "| Card | Set | Colors | Cost | Stats (A/H/S) | Eff. Budget | Ratio | Tier Z |",
            "| --- | --- | --- | ---: | --- | ---: | ---: | ---: |",
        ]
    )
    for u in report["unit_efficiency"]["over_rate_outliers"][:15]:
        lines.append(
            f"| `{u['id']}` ({u['name']}) | `{u['set']}` | {u['bucket']} | {u['cost']} | "
            f"{u['attack']}/{u['health']}/{u['shield']} | {u['effective_budget']:.2f} | "
            f"{u['efficiency_ratio']:.2f}x | {u['tier_zscore']:+.2f} |"
        )

    lines.extend(
        [
            "",
            "## Hybrid Pair Coverage",
            "",
            "| Hybrid Pair | Cards | Avg Cost | Avg Pips | Has Tome |",
            "| --- | ---: | ---: | ---: | --- |",
        ]
    )
    for pair, info in report["hybrid_spread"].items():
        lines.append(
            f"| {pair} | {info['count']} | {info['avg_cost']:.2f} | {info['avg_pips']:.2f} | "
            f"{'Yes' if info['has_tome'] else 'No'} |"
        )
    return "\n".join(lines) + "\n"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="OMEN 272-card static balance & outlier audit")
    parser.add_argument("--catalog", type=Path, default=DEFAULT_CATALOG, help="Path to omen_cards.json")
    parser.add_argument("--sim-json", type=Path, default=None, help="Optional simulation telemetry JSON")
    parser.add_argument("--json", action="store_true", help="Output full JSON report")
    parser.add_argument("--markdown", action="store_true", help="Output Markdown summary tables")
    parser.add_argument("--strict", action="store_true", help="Exit non-zero on color-pie guardrail violations")
    args = parser.parse_args(argv)

    cards = load_catalog(args.catalog)
    sim_data = json.loads(args.sim_json.read_text(encoding="utf-8")) if args.sim_json else None
    report = audit_catalog(cards, sim_data)

    if args.json:
        print(json.dumps(report, indent=2, sort_keys=False))
    elif args.markdown:
        print(render_markdown_summary(report))
    else:
        cat = report["catalog"]
        print(
            f"OMEN Card Balance Audit: {cat['total']} cards "
            f"(base={cat['by_set'].get('base', 0)}, set2={cat['by_set'].get('set2', 0)}, "
            f"buildable={cat['deck_buildable']}, generatedOnly={cat['generated_only']})"
        )
        print(
            f"Units audited: {report['unit_efficiency']['deck_buildable_units']} | "
            f"Over-rate outliers: {len(report['unit_efficiency']['over_rate_outliers'])} | "
            f"Under-rate outliers: {len(report['unit_efficiency']['under_rate_outliers'])} | "
            f"Hybrid pairs: {len(report['hybrid_spread'])} | "
            f"Color-pie violations: {len(report['color_pie_violations'])}"
        )
    if args.strict and report["color_pie_violations"]:
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
