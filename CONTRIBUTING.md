# Contributing to OMEN

Thank you for contributing to **OMEN**. Read this guide together with [`AGENTS.md`](AGENTS.md) and the nearest subsystem guide ([`Server/README.md`](Server/README.md), [`Client/README.md`](Client/README.md), [`Website/README.md`](Website/README.md), [`Scripts/README.md`](Scripts/README.md), [`Guides/README.md`](Guides/README.md)) before making changes.

## Prerequisites & Local Setup

- **Java & Maven:** JDK 11+ or 21 (`Server/pom.xml` targets Java 9 bytecode) and Apache Maven (`mvn`; bundles `protoc` automatically for Java builds).
- **Godot:** Godot **4.7.2** on `PATH` (for client import, headless regression scenes, GDScript protobuf regeneration, and `xvfb-run -a` graphical verification).
- **Python 3:** Python 3.10+ for protocol codegen, audits, impact selection, and backend integration smoke. Install Pillow in an isolated venv via [`Scripts/NATIVE_ART_TOOLS.md`](Scripts/NATIVE_ART_TOOLS.md) when running artwork or visual-comparison tools.
- **Node.js & Playwright (Website only):** Node.js for `Website/*.js` syntax checks and Playwright for `Website/smoke-test.cjs` (see [`Website/README.md`](Website/README.md)).
- **Virtual X Display (Client visual checks):** `xvfb-run` for deterministic `1920×1080` local screenshot captures.

## Authority Hierarchy & Targeted Spec Lookup

Never treat existing source code quirks or exploratory proposals as approved gameplay rulings. Authoritative precedence:

1. [`Guides/omen_cards.json`](Guides/omen_cards.json) — Authoritative **272-card** database (`205` Set 1 `base.*` + `67` Set 2 `set2.*`; `239` deck-buildable, `33` `generatedOnly`).
2. [`Guides/OMEN_Comprehensive_Rulebook.md`](Guides/OMEN_Comprehensive_Rulebook.md) & [`Guides/OMEN_Rules_Reference.md`](Guides/OMEN_Rules_Reference.md) — Numbered gameplay semantics and approved rulings.
3. [`Guides/OMEN_Card_Text_Conventions.md`](Guides/OMEN_Card_Text_Conventions.md) & [`Guides/OMEN_Color_Pie.md`](Guides/OMEN_Color_Pie.md) — Templating, symbol notation, and faction mechanical boundaries.
4. [`Guides/Implementation/OMEN_Implementation_Guide.md`](Guides/Implementation/OMEN_Implementation_Guide.md) — Engineering architecture and invariants.
5. [`Guides/OMEN_Visual_Aesthetic_Guidelines.md`](Guides/OMEN_Visual_Aesthetic_Guidelines.md) & [`Lore/README.md`](Lore/README.md) — Visual aesthetic standards and narrative canon.

Use the targeted lookup helper instead of loading large spec files raw:

```sh
python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py card base.AlphaPredator --json
python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py filter --color RED --keyword Shrapnel
python3 .agents/skills/omen-spec-lookup/scripts/query_specs.py section rules "Turn Start|Transform" --max-bytes 5000
```

**Design Decision Escalation:** If a change introduces an unresolved gameplay ruling, lore canon change, protocol trade-off, or mechanical pie exception, stop and escalate the ambiguity with concrete options and a recommendation before implementing dependent behavior.

## Branching & Goal Discipline

- Develop each scoped goal on its own branch (`work/<goal-id-lowercase>`) cut from current `origin/main` (or inside an isolated worktree spawned via `python3 .agents/scripts/goal_ctl.py spawn <GOAL-ID>`).
- Never mix unrelated goals on one branch and never push intermediate commits directly to `main`.
- Keep changes within the goal's declared write scope and update its tracker under `goals/<GOAL-ID>.md`.

## Core Code, Protocol & Art Invariants

- **Server (`Server/`):** Preserve `com.visitor.*` Java packages and stable set-qualified card IDs (`base.*`, `set2.*`). Keep all legality server-authoritative inside `MatchExecutor` (AI obeys identical rules). Prefer `com.visitor.card.dsl` primitives (`Guides/docs/RULES_ENGINE_GUIDE.md` §7) and resolve `controller` dynamically inside lambdas.
- **Color Pie & Keywords:** `Action` + independent `Fast` supertype (`Research` and `Graft` are retired). Ash (`{R}`) has no `Trample` on Red cards (including hybrids and transformed forms); Aegis (`{Y}`) has no `Vigilance` or `Cancel` on Yellow cards (including hybrids). Knowledge is persistent (repeat 1–5 same-color icons, compact `>5` as `6{B}`); signed stat modifiers are always paired (`+1{A}/+0{H}`).
- **Wire Protocol (`Server/src/main/proto/`):** Single authoritative schema source. Never reuse or renumber field tags; use `reserved` when retiring fields. Always regenerate GDScript via `python3 Scripts/protocol_schema.py --generate` and verify with `--check`.
- **Client & Visual Assets (`Client/`, `Card Art/`):** Preserve exact PNG canvas dimensions and transparent padding (`5:7` full-bleed `750×1050` card art, `1:1` icons/emotes). Preserve the approved half-height resting hand layout. Verify visual edits with local `xvfb-run -a` `1920×1080` captures inspected locally.
- **Safety Boundaries:** Never run or modify `Scripts/deploy-*.sh`, alter AWS/IAM/firewall settings, force-push `main`, or commit secrets/keystores.

## Local Verification Checklist

All verification runs locally (remote CI polling is retired). Run the suites covering your changes — or use `goal_ctl.py verify` for conservative impact selection:

```sh
# 1. Server rules engine & card catalog parity (offline Maven)
mvn -B -o -f Server/pom.xml test

# 2. Wire protocol schema & GDScript binding drift check
python3 Scripts/protocol_schema.py --check

# 3. Python tooling, asset audits & doc-coherence unit tests
python3 -B -W error -m unittest discover -s Scripts -v

# 4. Artwork parity audit (272/272)
python3 Scripts/artwork_audit.py --strict

# 5. Godot Client headless import & regression suites
godot --headless --editor --path Client --import --quit
godot --headless --path Client res://tests/regression.tscn

# 6. Graphical client verification (when UI/layout/visuals change)
xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --resolution 1920x1080 res://tests/regression.tscn

# 7. Live server-backed integration smoke (ephemeral port)
python3 Scripts/run_backend_integration.py --port 0

# 8. Impact-selected quiet goal verification
python3 .agents/scripts/goal_ctl.py verify <GOAL-ID> --cwd <worktree>
```

Keep [`Scripts/test_impact.py`](Scripts/test_impact.py) and [`Scripts/test_test_impact.py`](Scripts/test_test_impact.py) accurate whenever adding or renaming Server or Client test suites, and never weaken existing assertions.
