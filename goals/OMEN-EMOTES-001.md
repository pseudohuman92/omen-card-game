# Goal: OMEN-EMOTES-001 — In-Match Sticker Emotes

- **Goal ID:** `OMEN-EMOTES-001`
- **Status:** `Planned` (registered by user 2026-12-11; P3)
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

- [ ] Additive emote protobuf messages added without tag reuse (`protocol_schema.py --check` passes) and server relays validated, rate-limited emotes cleanly.
- [ ] Starter sticker emote PNGs, `GameBoard` emote wheel, animated popups, and Mute Opponent Emotes toggle implemented and visually verified via `xvfb-run -a`.
- [ ] Pass full impacted Server, Client (`11/11` headless), Integration (`--port 0`), and Python test suites.
