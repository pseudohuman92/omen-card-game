# Goal: OMEN-ART-QA-002 — Native Artwork & Visual Comparison Tooling

- **Goal ID:** `OMEN-ART-QA-002`
- **Status:** `Active` (read-only QA; P2)
- **Priority:** `P2`
- **Branch:** `work/omen-art-qa-002`
- **Dependencies:** None
- **Recommended Quota Track:** `Gemini 4 Hydrogen (Low/Medium)` or `Claude Sonnet 5.5` (with `omen-scout` `model: flash` for audit inspection)
- **Declared Write Prefixes:**
  - `Scripts/artwork_audit.py`
  - `Scripts/client_asset_audit.py`
  - `Scripts/visual_compare.py`
  - `Scripts/test_native_art_tools.py`
  - `Scripts/test_client_asset_audit.py`
  - `goals/OMEN-ART-QA-002.md`
- **Parallelism:** Fully disjoint from Server and Client gameplay source; safe to run in parallel with any other active goal.

## Scope & Latest Verified State

Read-only artwork/client asset auditing and visual comparison tooling. Keep artwork acceptance separate from Java card implementation and do not mutate art assets under this goal.

- **Latest verified audit baseline:** `Scripts/client_asset_audit.py` and `Scripts/artwork_audit.py` pass local Python unit tests (`test_client_asset_audit.py`, `test_native_art_tools.py`), and `OMEN-KEYWORD-ICONS-001` / `002` resolved all 26 keyword/status icons (`missing_keyword_icons=[]`). Earlier native run `47599994287` (`52e78c63`) findings are archived in [GOALS_HISTORY.md](../GOALS_HISTORY.md).

## Open Acceptance Criteria

- [ ] Run local `xvfb-run -a` graphical Godot regression capture against an isolated local rules engine (`--port 0`) to produce real matching graphical captures.
- [ ] Exercise `Scripts/visual_compare.py` against real matching graphical captures and inspect actual captured frames locally.
- [ ] Pass `python3 -m unittest discover -s Scripts -p "test_*art*.py"` and `test_client_asset_audit.py` locally and record exact results before closing.
