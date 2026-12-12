# OMEN — Scripts, Audits & Verification Tooling

This directory contains OMEN's Python 3 repository utilities, protocol code generator, read-only artwork/asset/export audits, conservative test-impact selector, backend integration smoke harness, unit tests, and manual deployment helpers.

## Running All Python Unit Tests

From the repository root:

```sh
python3 -B -W error -m unittest discover -s Scripts -v
```

Or via the quiet verification wrapper:

```sh
python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python
```

## Tooling Inventory

### Protocol & Release Packaging
| Script | Purpose & Usage |
| --- | --- |
| [`protocol_schema.py`](protocol_schema.py) | Validates single-source schema layout (`--check`) and regenerates Godot GDScript bindings + `CardP` accessors (`--generate`) from [`Server/src/main/proto/`](../Server/src/main/proto/README.md) |
| [`validate_release_exports.py`](validate_release_exports.py) | Local dry-run release-packaging validator verifying Godot export presets (`Client/export_presets.cfg`) and SemVer alignment across project metadata |

### Artwork, Assets & Visual Comparison
| File | Purpose & Usage |
| --- | --- |
| [`artwork_audit.py`](artwork_audit.py) | Read-only 272-card parity audit comparing `Guides/omen_cards.json` against `Card Art/base/` and `Card Art/set2/` (`python3 Scripts/artwork_audit.py --strict`); reports missing/orphaned/duplicate art without fabricating files |
| [`client_asset_audit.py`](client_asset_audit.py) | Read-only inventory and health audit of images under `Client/assets/` (decode, dimensions, alpha, literal scene/script references) |
| [`visual_compare.py`](visual_compare.py) | Compares existing Godot `VisualEvidence` PNG checkpoints against baseline renders without launching Godot |
| [`NATIVE_ART_TOOLS.md`](NATIVE_ART_TOOLS.md) | Virtualenv setup guide for Pillow-based art and visual regression tools |
| [`native-art-tools-requirements.txt`](native-art-tools-requirements.txt) | Pinned Pillow version requirement for `artwork_audit.py`, `client_asset_audit.py`, and `visual_compare.py` |
| [`build_alt_art_styles_pdf.py`](build_alt_art_styles_pdf.py) | Reproducible 150-DPI Dark Low Fantasy PDF lookbook builder generating `Guides/docs/OMEN_Alternate_Card_Art_Styles.pdf` from `Card Art/concepts/alt_art_styles/` (`OMEN-ALT-ART-STYLES-001`) |
| [`build_cosmetics_catalog_pdf.py`](build_cosmetics_catalog_pdf.py) | Reproducible 150-DPI Dark Low Fantasy PDF catalog builder generating `Guides/docs/OMEN_Purchasable_Cosmetics_Catalog.pdf` from `Card Art/concepts/cosmetics_catalog/` (`OMEN-ALT-ART-STYLES-001`) |
| [`build_pale_court_concept_pdf.py`](build_pale_court_concept_pdf.py) | Reproducible 150-DPI Dark Low Fantasy Concept PDF builder generating `Guides/docs/OMEN_Pale_Court_Shift_Concept.pdf` from `Card Art/concepts/pale_court_shift/` (`OMEN-FACTION-006`, `PALE-COURT-PDF-GATE`) |
| [`compose_soundtrack.py`](compose_soundtrack.py) | Reproducible Dark Low Fantasy DSP synthesizer and loudness-normalizing mastering pipeline rendering all 8 looping themes + 2 outcome stingers to `Client/assets/music/*.ogg` (`OMEN-AUDIO-003`) |

### Test Selection & Live Backend Integration
| Script | Purpose & Usage |
| --- | --- |
| [`test_impact.py`](test_impact.py) | Conservative changed-path-to-test selector mapping diffs to narrow Server JUnit classes, Godot Client suites, and integration scenarios (`None`/empty = conservative full fallback) |
| [`card_balance_audit.py`](card_balance_audit.py) | Read-only 272-card Set 1 + Set 2 balance, cost curve, unit efficiency, hybrid knowledge spread, keyword density, role coverage, and simulation cross-reference audit (`OMEN-BALANCE-003`) |
| [`run_backend_integration.py`](run_backend_integration.py) | Spins up an ephemeral local Jetty server (`--port 0`) and executes end-to-end Godot-to-Server integration smoke checks (PvP, Draft, AI, Bo3 sideboarding, Tournament Runs, Emotes, reconnect/health) with sanitized output |

### Python Unit Test Suites (`test_*.py`)
All suites are discovered automatically by `unittest discover -s Scripts`:

| Test File | Coverage |
| --- | --- |
| [`test_card_balance_audit.py`](test_card_balance_audit.py) | Unit tests for `card_balance_audit.py` 272-card metrics, outlier detection, color-pie guardrails, and simulation cross-referencing (`OMEN-BALANCE-003`) |
| [`test_docs_coherence.py`](test_docs_coherence.py) | Verifies zero broken relative Markdown links across top-level and subsystem READMEs, live 272-card `Guides/omen_cards.json` count parity in `README.md` & active `Guides/` specs, and Rulebook freshness (`Shrapnel`, Bo3 rulings, `BALANCE-002` alt-win thresholds) |
| [`test_protocol_schema.py`](test_protocol_schema.py) | Verifies single-source protobuf layout and GDScript drift checks |
| [`test_test_impact.py`](test_test_impact.py) | Verifies narrow/fallback impact selection across Server, Client, Protocol, and doc-only paths |
| [`test_client_asset_audit.py`](test_client_asset_audit.py) | Unit tests for `client_asset_audit.py` inventory and reference detection |
| [`test_native_art_tools.py`](test_native_art_tools.py) | Unit tests for `artwork_audit.py` and `visual_compare.py` |
| [`test_log_sanitizers.py`](test_log_sanitizers.py) | Verifies stack-trace and log sanitization in integration/verification runners |
| [`test_parallel_agent_infra.py`](test_parallel_agent_infra.py) | Verifies compact `AGENTS.md`, sharded `GOALS.md`/`goals/*.md`, `goal_ctl.py` worktree/verification orchestration, and safety hooks |
| [`test_soundtrack_audit.py`](test_soundtrack_audit.py) | Verifies all 10 `Client/assets/music/*.ogg` soundtrack tracks, Ogg Vorbis headers, Godot `.import` loop flags, duration bounds, stereo balance, peak ceilings, and `SOUNDTRACK_GUIDE.md` coverage (`OMEN-AUDIO-003`) |
| [`test_toolchain.py`](test_toolchain.py) | Verifies `Server/pom.xml` `--release 11` compiler config, UTF-8/reproducible-build properties, pinned plugins, zero duplicate dependencies, Jetty/EC2 contract parity, and compiled bytecode major version (`OMEN-INFRA-001`) |
| [`test_validate_release_exports.py`](test_validate_release_exports.py) | Unit tests for `validate_release_exports.py` preset and SemVer validation |
| [`test_visual_compare.py`](test_visual_compare.py) | Unit tests for `visual_compare.py` perceptual diff metrics, diff-image output, and `--update-golden` baseline management (`OMEN-VISUAL-QA-001`) |

### Manual Deployment Helpers (Explicit Approval Required)
> **Safety Boundary:** Never invoke or modify deployment scripts without explicit user approval. Preserve the hardcoded EC2 host and SSH key defaults in `deploy-ec2.sh`.

- [`deploy-ec2.sh`](deploy-ec2.sh) — Manual SSH deployment of the Server WAR to EC2 with `mvn verify`, systemd restart, health verification, and rollback.
- [`deploy-godot-web.sh`](deploy-godot-web.sh) — Manual deployment of extracted Godot HTML5 web export to EC2.
- [`deploy-itch.sh`](deploy-itch.sh) — Manual upload of client release exports to itch.io via Butler.

## Companion Local Agent Runners (`.agents/`)

- `.agents/scripts/goal_ctl.py` — Goal planner, SHA-256 worktree spawner, impact-selected local verifier (`goal_ctl.py verify <GOAL-ID> --cwd <worktree>`), and serialized merge gate.
- `.agents/skills/omen-verify/scripts/run_quiet_tests.py` — Quiet `<10`-line local test runner for `server`, `python`, `protocol`, `client`, and `integration` suites.
- `.agents/skills/omen-spec-lookup/scripts/query_specs.py` — Targeted lookup for `Guides/omen_cards.json` and `Guides/` sections.
