#!/usr/bin/env python3
"""Expose stable, convenient CardP getters over the typed property messages.

Run after regenerating src/proto/*.gd with addons/protobuf/protobuf_cmdln.gd.
"""

from pathlib import Path


ROOT = Path(__file__).resolve().parents[1] / "src" / "proto"
PROPERTY_GETTERS = {
    "cost": ("playable", "get_cost", '""'),
    "knowledgeCost": ("playable", "get_knowledgeCost", "[]"),
    "canPlay": ("playable", "get_canPlay", "false"),
    "playTargets": ("playable", "get_playTargets", "[]"),
    "canStudy": ("studiable", "get_canStudy", "false"),
    "canActivate": ("activatable", "get_canActivate", "false"),
    "activateTargets": ("activatable", "get_activateTargets", "[]"),
    "canAttack": ("damagable", "get_canAttack", "false"),
    "canBlock": ("damagable", "get_canBlock", "false"),
    "combat": ("damagable", "get_combat", "Combat.new()"),
}

for path in ROOT.glob("*.gd"):
    source = path.read_text()
    start = source.index("class CardP:")
    end = source.index("\nclass Player:", start)
    card_class = source[start:end]
    for field, (prop, getter, fallback) in PROPERTY_GETTERS.items():
        if f"func get_{field}(" in card_class:
            continue
        card_class += (
            f"\n\tfunc get_{field}():\n"
            f"\t\treturn __{prop}.value.{getter}() "
            f"if __{prop}.value != null else {fallback}\n"
        )
    path.write_text(source[:start] + card_class + source[end:])
    print(path.name)
