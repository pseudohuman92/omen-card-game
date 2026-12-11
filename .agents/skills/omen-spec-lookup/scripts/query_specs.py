#!/usr/bin/env python3
"""Targeted spec & card lookup utility for OMEN.

Replaces raw reads of monolithic Guides/ files (566+ KB) with exact card JSON
records or bounded Markdown sections (<2-6 KB), drastically reducing agent
context and quota burn while avoiding stale patches in historical guides.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

GUIDE_ALIASES = {
    "rulebook": "Guides/OMEN_Comprehensive_Rulebook.md",
    "rules": "Guides/OMEN_Rules_Reference.md",
    "conventions": "Guides/OMEN_Card_Text_Conventions.md",
    "impl": "Guides/Implementation/OMEN_Implementation_Guide.md",
    "design": "Guides/design_ideas.md",
    "multicolor": "Guides/multicolor_design_ideas.md",
    "visual": "Guides/OMEN_Visual_Aesthetic_Guidelines.md",
    "event": "Guides/docs/UNIFIED_EVENT_ABILITIES_IMPLEMENTATION_GUIDE.md",
    "event-baseline": "Guides/archive/UNIFIED_EVENT_ABILITIES_BASELINE.md",
    "event-callsites": "Guides/archive/UNIFIED_EVENT_ABILITIES_CALLSITE_INVENTORY.md",
    "engine": "Guides/docs/RULES_ENGINE_GUIDE.md",
    "match": "Guides/docs/MATCH_EXECUTION.md",
    "replay": "Guides/docs/MATCH_REPLAY_LOG.md",
    "strain": "Guides/archive/STRAIN_IMPLEMENTATION.md",
}


def resolve_root(root: str | None) -> Path:
    if root:
        return Path(root).resolve()
    here = Path.cwd().resolve()
    for candidate in (here, *here.parents):
        if (candidate / "Guides" / "omen_cards.json").is_file():
            return candidate
    return here


def load_cards(root: Path) -> list[dict]:
    data = json.loads((root / "Guides" / "omen_cards.json").read_text(encoding="utf-8"))
    if isinstance(data, dict) and isinstance(data.get("cards"), list):
        return data["cards"]
    if isinstance(data, list):
        return data
    raise ValueError("Unexpected Guides/omen_cards.json schema")


def format_card_compact(card: dict) -> str:
    cid = card.get("id", "?")
    name = card.get("name", "?")
    types = "/".join(card.get("types") or [])
    supertypes = "/".join(card.get("supertypes") or [])
    subtypes = " ".join(card.get("subtypes") or [])
    type_line = " ".join(part for part in (supertypes, types, f"- {subtypes}" if subtypes else "") if part)
    cost = card.get("essenceCost")
    knowledge = card.get("knowledgeRequirements") or {}
    k_str = ",".join(f"{k}:{v}" for k, v in knowledge.items()) if knowledge else "none"
    stats = card.get("printedStats")
    stat_str = ""
    if isinstance(stats, dict):
        atk = stats.get("attack", "-")
        hp = stats.get("health", "-")
        sh = stats.get("shield")
        stat_str = f" | stats={atk}/{hp}" + (f" (shield {sh})" if sh else "")
    kw = card.get("keywords") or {}
    kw_str = ", ".join(f"{k}={v}" if v not in (True, None, 0) else str(k) for k, v in kw.items())
    extra = []
    if card.get("generatedOnly"):
        extra.append("generatedOnly=true")
    if card.get("transformsTo"):
        extra.append(f"transformsTo={card['transformsTo']}")
    if card.get("transformTarget"):
        extra.append(f"transformTarget={card['transformTarget']}")
    text = (card.get("text") or "").replace("\n", " / ")
    lines = [
        f"[{cid}] {name} | {type_line} | cost={cost} | knowledge={k_str}{stat_str}",
    ]
    if kw_str:
        lines.append(f"  keywords: {kw_str}")
    if extra:
        lines.append(f"  meta: {', '.join(extra)}")
    if text:
        lines.append(f"  text: {text}")
    return "\n".join(lines)


def lookup_cards(cards: list[dict], queries: list[str]) -> tuple[list[dict], list[str]]:
    by_id = {str(c.get("id", "")).lower(): c for c in cards}
    by_name = {str(c.get("name", "")).lower(): c for c in cards}
    found: list[dict] = []
    seen_ids: set[str] = set()
    missing: list[str] = []

    for q in queries:
        ql = q.strip().lower()
        if not ql:
            continue
        exact = by_id.get(ql) or by_id.get(f"base.{ql}") or by_name.get(ql)
        if exact is not None:
            cid = str(exact.get("id"))
            if cid not in seen_ids:
                seen_ids.add(cid)
                found.append(exact)
            continue
        matches = [
            c for c in cards
            if ql in str(c.get("id", "")).lower() or ql in str(c.get("name", "")).lower()
        ]
        if not matches:
            missing.append(q)
        else:
            for c in matches:
                cid = str(c.get("id"))
                if cid not in seen_ids:
                    seen_ids.add(cid)
                    found.append(c)
    return found, missing


def filter_cards(
    cards: list[dict],
    color: str | None = None,
    card_type: str | None = None,
    keyword: str | None = None,
    supertype: str | None = None,
    generated_only: bool = False,
    text_pattern: str | None = None,
) -> list[dict]:
    rx = re.compile(text_pattern, re.IGNORECASE) if text_pattern else None
    out: list[dict] = []
    for c in cards:
        if color:
            kr = {k.upper(): v for k, v in (c.get("knowledgeRequirements") or {}).items()}
            if color.upper() not in kr:
                continue
        if card_type:
            types = [t.lower() for t in (c.get("types") or [])]
            if card_type.lower() not in types:
                continue
        if supertype:
            supers = [s.lower() for s in (c.get("supertypes") or [])]
            if supertype.lower() not in supers:
                continue
        if keyword:
            kws = [k.lower() for k in (c.get("keywords") or {}).keys()]
            if keyword.lower() not in kws:
                continue
        if generated_only and not c.get("generatedOnly"):
            continue
        if rx and not rx.search(str(c.get("text") or "")):
            continue
        out.append(c)
    return out


def resolve_guide(root: Path, guide: str) -> Path:
    rel = GUIDE_ALIASES.get(guide.lower(), guide)
    path = (root / rel).resolve()
    if not path.is_file():
        known = ", ".join(sorted(GUIDE_ALIASES.keys()))
        raise FileNotFoundError(f"Guide not found: {guide} (aliases: {known})")
    return path


def extract_toc(path: Path, max_depth: int = 4) -> list[tuple[int, int, str]]:
    headings: list[tuple[int, int, str]] = []
    in_fence = False
    for idx, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        if line.strip().startswith("```"):
            in_fence = not in_fence
            continue
        if in_fence:
            continue
        m = re.match(r"^(#{1,6})\s+(.*)$", line)
        if m and len(m.group(1)) <= max_depth:
            headings.append((idx, len(m.group(1)), m.group(2).strip()))
    return headings


def extract_sections(path: Path, query: str, max_bytes: int = 6000) -> str:
    lines = path.read_text(encoding="utf-8").splitlines()
    headings = extract_toc(path, max_depth=6)
    rx = re.compile(query, re.IGNORECASE)
    chunks: list[str] = []
    total_bytes = 0
    truncated = False

    for i, (start_line, level, title) in enumerate(headings):
        if not rx.search(title):
            continue
        end_line = len(lines)
        for next_line, next_level, _ in headings[i + 1:]:
            if next_level <= level:
                end_line = next_line - 1
                break
        body_lines = [f"{ln}: {lines[ln - 1]}" for ln in range(start_line, end_line + 1)]
        section_text = f"--- {path.name} L{start_line}-L{end_line}: {title} ---\n" + "\n".join(body_lines)
        encoded = section_text.encode("utf-8")
        if total_bytes + len(encoded) > max_bytes:
            remaining = max(0, max_bytes - total_bytes)
            if remaining > 120:
                chunks.append(encoded[:remaining].decode("utf-8", errors="ignore") + "\n...[truncated at max-bytes]")
            truncated = True
            break
        chunks.append(section_text)
        total_bytes += len(encoded)

    if not chunks:
        return f"No heading matching '{query}' in {path.name}. Run `toc` first."
    result = "\n\n".join(chunks)
    if truncated:
        result += f"\n\n[Output capped at {max_bytes} bytes; refine query or raise --max-bytes]"
    return result


def grep_guides(root: Path, pattern: str, guide: str | None = None, max_matches: int = 30) -> list[str]:
    rx = re.compile(pattern, re.IGNORECASE)
    targets = [resolve_guide(root, guide)] if guide else sorted((root / "Guides").rglob("*.md"))
    hits: list[str] = []
    for path in targets:
        rel = path.relative_to(root).as_posix()
        for lineno, line in enumerate(path.read_text(encoding="utf-8", errors="replace").splitlines(), 1):
            if rx.search(line):
                hits.append(f"{rel}:{lineno}: {line.strip()[:160]}")
                if len(hits) >= max_matches:
                    return hits
    return hits


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(description="Targeted OMEN card & guide lookup (low-token extractor).")
    p.add_argument("--root", default=None, help="Repository root (auto-detected if omitted).")
    sub = p.add_subparsers(dest="cmd", required=True)

    p_card = sub.add_parser("card", help="Lookup card(s) by ID, name, or substring.")
    p_card.add_argument("queries", nargs="+", help="Card IDs or names (e.g. base.AlphaPredator 'Total War').")
    p_card.add_argument("--json", action="store_true", help="Output raw JSON records instead of compact text.")

    p_filter = sub.add_parser("filter", help="Filter cards by color/type/keyword/supertype/text.")
    p_filter.add_argument("--color", default=None)
    p_filter.add_argument("--type", dest="card_type", default=None)
    p_filter.add_argument("--keyword", default=None)
    p_filter.add_argument("--supertype", default=None)
    p_filter.add_argument("--generated-only", action="store_true")
    p_filter.add_argument("--text", default=None, help="Regex over card rules text.")
    p_filter.add_argument("--limit", type=int, default=30)
    p_filter.add_argument("--json", action="store_true")

    p_toc = sub.add_parser("toc", help="List Markdown headings with line numbers for a guide.")
    p_toc.add_argument("guide", help=f"Guide alias ({', '.join(sorted(GUIDE_ALIASES))}) or repo-relative path.")
    p_toc.add_argument("--max-depth", type=int, default=3)

    p_sec = sub.add_parser("section", help="Extract bounded Markdown section(s) matching a heading regex.")
    p_sec.add_argument("guide", help="Guide alias or repo-relative path.")
    p_sec.add_argument("query", help="Case-insensitive regex matched against heading text.")
    p_sec.add_argument("--max-bytes", type=int, default=6000)

    p_grep = sub.add_parser("grep", help="Regex search across Guides/*.md.")
    p_grep.add_argument("pattern", help="Case-insensitive regex.")
    p_grep.add_argument("--guide", default=None, help="Optional single guide alias/path.")
    p_grep.add_argument("--max-matches", type=int, default=30)
    return p


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    root = resolve_root(args.root)

    if args.cmd == "card":
        cards = load_cards(root)
        found, missing = lookup_cards(cards, args.queries)
        if args.json:
            print(json.dumps({"found": found, "missing": missing}, indent=2))
        else:
            for c in found:
                print(format_card_compact(c))
            if missing:
                print(f"MISSING: {', '.join(missing)}", file=sys.stderr)
                return 1
        return 0

    if args.cmd == "filter":
        cards = load_cards(root)
        matched = filter_cards(
            cards,
            color=args.color,
            card_type=args.card_type,
            keyword=args.keyword,
            supertype=args.supertype,
            generated_only=args.generated_only,
            text_pattern=args.text,
        )
        shown = matched[: args.limit]
        if args.json:
            print(json.dumps({"total": len(matched), "cards": shown}, indent=2))
        else:
            print(f"Matched {len(matched)} card(s) (showing {len(shown)}):")
            for c in shown:
                print(format_card_compact(c))
        return 0

    if args.cmd == "toc":
        path = resolve_guide(root, args.guide)
        for lineno, level, title in extract_toc(path, max_depth=args.max_depth):
            print(f"L{lineno}: {'  ' * (level - 1)}{'#' * level} {title}")
        return 0

    if args.cmd == "section":
        path = resolve_guide(root, args.guide)
        print(extract_sections(path, args.query, max_bytes=args.max_bytes))
        return 0

    if args.cmd == "grep":
        hits = grep_guides(root, args.pattern, guide=args.guide, max_matches=args.max_matches)
        if not hits:
            print("No matches.")
            return 1
        print("\n".join(hits))
        return 0

    return 2


if __name__ == "__main__":
    raise SystemExit(main())
