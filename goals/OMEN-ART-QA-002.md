# Goal: OMEN-ART-QA-002 — Native Artwork & Visual Comparison Tooling

- **Goal ID:** `OMEN-ART-QA-002`
- **Status:** `Complete` (read-only QA; P2; verified & merged 2026-12-10 at `b282854`)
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

- **Latest verified audit baseline (2026-12-10, Pillow 12.3.0, zero warnings under `-W error`):**
  - `python3 -B -W error Scripts/artwork_audit.py`: `total=257`, `existing=257`, `missing=0`, `orphaned=2` (`base/Path of Enlightment.png`, `base/Sky Marcher.png`), `exact_duplicates=0`, border review candidates=`7` (`possible_black_border:bottom` x6, `possible_black_border:top` x1).
  - `python3 -B -W error Scripts/client_asset_audit.py`: `total=407`, `bytes=95608977`, `exact_file_duplicates=0`, `exact_pixel_duplicates=0`, `near_duplicate_candidates=368`, `missing_keyword_icons=[]`, `missing_type_icons=[]`, `missing_nameplate_types=['Action']`, `missing_combat_text_icons=[]`, `no_literal_reference_count=334`, issues: `non_square_icon=152`, `large_icon_review=7`, `transparent_padding=25`.
  - **Tooling fixes applied:** Replaced deprecated `Image.Image.getdata()` (Pillow 14 removal) with `get_flattened_data()` (with `getdata()` fallback) in `artwork_audit.py`, `client_asset_audit.py`, and `visual_compare.py`; hardened `visual_compare.py` with directory/threshold validation (`ValueError`, CLI exit 2) and corrupt/empty PNG handling (`decode_failed`, `empty_image`).
  - **Graphical `xvfb-run -a` captures & local inspection:** Produced real 960x540 PNG viewport captures (`board_hand.png`, `card_hover.png`, `card_drag.png`, `draft.png`, plus `menu.png` and `tutorial_start.png`) via `xvfb-run -a godot --audio-driver Dummy --path Client res://tests/regression.tscn -- card_ui_controls` (78/78 checks pass) and `-- draft_builder` (12/12 checks pass). Visually inspected all captures locally (non-blank, crisp OMEN board/hand/hover/drag/draft/menu/tutorial rendering). Isolated Jetty (`--port 0` / port `35449`, `JETTY_READY=True`) + `integration_smoke.tscn` hit pre-existing Client `wss://127.0.0.1` loopback TLS mismatch (`ERROR: TLS handshake error: -29184`, outside declared write prefixes).
  - **`Scripts/visual_compare.py` on real captures:** Matching independent runs (`pair_a` vs `pair_b`, 4 checkpoints) `passed=true`, `changed_fraction=0.0` across all 4; distinct state pairs (`board_hand.png` vs `card_drag.png` = `0.038505`, `card_drag.png` vs `card_hover.png` = `0.039134`, `board_hand.png` vs `card_hover.png` = `0.005301` failing at `--max-changed 0.0`); mismatched checkpoint set (`run_a` vs `run_b`) reported `13` missing checkpoints and `passed=false`.
  - **Python verification:** `python3 -B -W error -m unittest discover -s Scripts -p "test_*art*.py" -v` (5/5 OK), `python3 -B -W error -m unittest discover -s Scripts -p "test_client_asset_audit.py" -v` (2/2 OK), `python3 -B -m unittest discover -s Scripts -v` (60/60 OK).

## Open Acceptance Criteria

- [x] Run local `xvfb-run -a` graphical Godot regression capture against deterministic regression scenes (`card_ui_controls` 78/78, `draft_builder` 12/12) to produce real matching graphical captures (live `integration_smoke.tscn` against Jetty `--port 0` blocked on pre-existing Client `wss://127.0.0.1` TLS handshake error `-29184`, outside declared write prefixes).
- [x] Exercise `Scripts/visual_compare.py` against real matching graphical captures and inspect actual captured frames locally.
- [x] Pass `python3 -B -W error -m unittest discover -s Scripts -p "test_*art*.py" -v` (5/5), `python3 -B -W error -m unittest discover -s Scripts -p "test_client_asset_audit.py" -v` (2/2), and `python3 -B -m unittest discover -s Scripts -v` (60/60) locally and record exact results before closing.
