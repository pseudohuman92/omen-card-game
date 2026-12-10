---
name: omen-spec-lookup
description: >-
  Use whenever you need to look up OMEN card metadata from Guides/omen_cards.json
  or rules/implementation sections from Guides/ without dumping 566 KB of raw spec
  files into the context window.
---

# OMEN Targeted Spec & Card Lookup

Never call `view_file` on raw `Guides/omen_cards.json` (131 KB) or `Guides/Implementation/OMEN_Implementation_Guide.md` (283 KB). Always extract the exact slice you need with [query_specs.py](./scripts/query_specs.py).

## Common Commands

- **Lookup specific cards (compact):**
  `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py card base.AlphaPredator "Total War"`
- **Lookup raw JSON for exact fields:**
  `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py card base.TheFinalEvolution --json`
- **Filter cards by faction / keyword / type:**
  `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py filter --color GREEN --keyword Transform`
- **Inspect heading table of contents before reading:**
  `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py toc rules`
  *(Aliases: `rules`, `conventions`, `impl`, `design`, `multicolor`, `visual`, `event`, `event-baseline`, `event-callsites`, `engine`, `match`, `replay`, `strain`.)*
- **Extract bounded Markdown section(s):**
  `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py section rules "Transform|Turn Start" --max-bytes 5000`
- **Search across all guides:**
  `python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py grep "alternate victory" --max-matches 20`

## Verification

Confirm card IDs/stats against `card --json` and latest approved rulings in `goals/<GOAL-ID>.md` (the unified implementation guide contains older historical patches; latest approved rulings and `omen_cards.json` always take precedence).
