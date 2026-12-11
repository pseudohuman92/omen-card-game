# Goal: OMEN-EMOTES-001 — In-Match Sticker Emotes

- **Goal ID:** `OMEN-EMOTES-001`
- **Status:** `Verified` (implemented and locally verified on `work/omen-emotes-001`, ready for merge; P3)
- **Priority:** `P3`
- **Branch:** `work/omen-emotes-001`
- **Dependencies:** `OMEN-CLIENT-UI-001` (done, `aed4f5b`), `OMEN-CLIENT-ANIM-001`, `OMEN-SEC-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/GameBoard/`
  - `Client/assets/ui/emotes/`
  - `Client/tests/`
  - `goals/OMEN-EMOTES-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/` or `Client/src/GameBoard/`.

## Scope & Standing Invariants

Add lightweight, rate-limited, Dark Low Fantasy sticker emotes to live matches:
1. **Additive Protocol & Server Relay (`Server/`):** Add additive `SendEmote` (`ClientGameMessage`) and `EmoteEvent` (`ServerGameMessage`) protobuf messages (never reuse tags; regenerate GDScript via `Scripts/protocol_schema.py --generate`), enforce per-player emote cooldown/rate limiting on the server, and validate emote IDs against a canonical registry.
2. **Sticker Assets & Client Emote Wheel (`Client/`):** Create a cohesive starter set of Dark Low Fantasy / faction-flavored sticker emotes (`Client/assets/ui/emotes/`, square `1:1` PNGs), add an unobtrusive Emote Picker trigger + radial/grid tray on `GameBoard`, animated sticker popup anchored near the sending player's info rail, and a one-click **Mute Opponent Emotes** toggle (persisted in `user://settings.cfg`).
3. **Verification:** Verify server rate limiting/routing, client mute & popup lifecycle, `xvfb-run -a` screenshots inspected locally, `Scripts/protocol_schema.py --check`, `Scripts/client_asset_audit.py`, and full impacted Server/Client/Integration suites.

## Acceptance Criteria

- [x] Additive emote protobuf messages added without tag reuse (`protocol_schema.py --check` passes) and server relays validated, rate-limited emotes cleanly.
- [x] Starter sticker emote PNGs, `GameBoard` emote wheel, animated popups, and Mute Opponent Emotes toggle implemented and visually verified via `xvfb-run -a`.
- [x] Pass full impacted Server, Client (`11/11` headless), Integration (`--port 0`), and Python test suites.

## Verification Log (2026-12-11)

- **Protocol & Bindings:** `python3 Scripts/protocol_schema.py --generate && python3 Scripts/protocol_schema.py --check` -> PASS (`schema_rc=0`, `4/4` protocol tests; additive tags `ClientGameMessage.sendEmote = 22`, `ServerGameMessage.emoteEvent = 15`).
- **Asset Import & Audit:** `godot --headless --editor --path Client --import --quit` + `python3 Scripts/client_asset_audit.py` -> PASS (`6/6` square `256x256` RGBA starter medallions under `Client/assets/ui/emotes/`, `6/6` `literal_reference=true`, `0` decode/alpha/duplicate defects).
- **Full Goal Verification:** `python3 .agents/scripts/goal_ctl.py verify OMEN-EMOTES-001 --cwd /tmp/omen-wt/omen-emotes-001` -> PASS (`VERIFY_COMPLETE | status=PASS`):
  - **Python:** `78/78` passed (`0` failures, `0` errors)
  - **Protocol:** `schema_rc=0`, `4/4` passed
  - **Server (`mvn -B -o test`):** `1556/1556` passed (`0` failures, `0` errors, `0` skipped; includes `19/19` in `EmoteRelayAndRateLimitTest`)
  - **Client Headless:** `11/11` suites passed (`regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls` [incl. `suite_emotes.gd`], `draft_builder`, `touch_controls`)
  - **Live Backend Integration (`--port 0`):** `138/138` checks passed (`0` failures; includes `emote_live_roundtrip` & `emote_live_invalid_and_cooldown`)
- **Graphical Visual Capture (`xvfb-run -a` @ 1920×1080):** `OMEN_EMOTES_SHOTS_DIR=/tmp/omen-emotes-screenshots timeout 45s xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --resolution 1920x1080 res://tests/emote_ui_visual_check.tscn` -> PASS (`emotes_board_tray_and_popups.png` and `emotes_board_opponent_muted.png` inspected locally; zero overlap with resting hands, info panels, deck areas, phase bar, or open Action Log drawer; full-opacity popups verified).
- **Deploy Trigger Touched:** `yes (Client/assets/ui/emotes/)`.
