# Goal: OMEN-FACTION-006-ENGINE — Playable 6th Faction Implementation (The Pale Court `{T}` Engine, Proto, Client & Starter Set)

- **Goal ID:** `OMEN-FACTION-006-ENGINE`
- **Status:** `Approved / Queued (Wave 13B — After FACTION-006 Canon & HISTORY-001)` (authorized by user 2026-12-12: "Implement Faction 6. Make Vampires faction 6 and make Covenant operate with angelic/infernal/old gods instead.")
- **Priority:** `P1`
- **Branch:** `work/omen-faction-006-engine`
- **Dependencies:** `OMEN-FACTION-006` (Phase 2A canon), `OMEN-HISTORY-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` (parent `generate_image` for Faction 6 card art, `{T}` Knowledge icon, faction border, card back, and `Veil`/`Nocturne` keyword icons)
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json`
  - `Guides/OMEN_Rules_Reference.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/`
  - `Client/assets/card-components/`
  - `Client/decks/`
  - `Card Art/set2/` (or `Card Art/faction6/` — verify `artwork_audit.py` support)
  - `Scripts/artwork_audit.py`
  - `Scripts/client_asset_audit.py`
  - `Scripts/test_impact.py`
  - `goals/OMEN-FACTION-006-ENGINE.md`
- **Conflicts With (Serialize):** Full-stack proto/engine/Client/JSON goal; run solo in its wave.

## Scope & Standing Invariants

Make **The Pale Court** (`{T}` Moonstone Teal — Twilight Fae, Dusk-Vampires, Moonlit Gargoyles, Lycan Pack-Stalkers, Bog-Dryads & Spirit-Weavers) a **fully playable 6th faction** across Server, Protobuf, Client, DeckBuilder, AI, and Card Art:

1. **Engine & Protobuf Support for `{T}` Moonstone Teal (`Server/` + `proto`):**
   - Add `TEAL` / `PALE_COURT` (`{T}`) knowledge/color support additively across `Knowledge`, `Color`, `Card`, `Player`, `MatchExecutor`, `DeckValidator`, `Draft`/`Sealed`, and `AiStrategy`/`AiDeckCatalog` without breaking existing wire tags or 5-faction decks.
   - Implement **`Veil N`** (static targeting-cost surcharge: opponents must pay `N` additional Essence when casting/activating a spell or ability targeting this permanent) and **`Nocturne`** (end-of-turn trigger if you have unspent Essence, synergizing with `Fast` ambush play) in the Server engine with full JUnit coverage.
2. **Playable Starter Card Set for The Pale Court (14 Canonical Cards from `FACTION_006_DESIGN_PROPOSAL.md`):**
   - Implement all 14 Pale Court cards (incl. `{T}` Tome, Dusk-Vampires, Twilight Fae, Moonlit Gargoyles, Lycan Pack-Stalkers, Bog-Dryads & Spirit-Weavers, and *The Eternal Eclipse* alt-win) in `Guides/omen_cards.json` + Java card classes + 100% `CardCatalogMetadataParityTest` parity + `750×1050` Dark Low Fantasy card art.
   - Add a validated 45+15 Pale Court starter deck in `Client/decks/` and AI archetype deck in `AiDeckCatalog`.
3. **Client Visual & DeckBuilder Integration (`Client/`):**
   - Add `{T}` Moonstone Teal faction icon (`256×256` uniform inline + card pip), flush outer `PaleCourt.png` faction border, `Veil` & `Nocturne` `128×128` high-contrast keyword icons, Pale Court card back, DeckBuilder filter toggle, and `InformationPanel` Knowledge pip display.
   - Ensure `artwork_audit.py --strict`, `client_asset_audit.py`, `protocol_schema.py --check`, `server`, `client` `11/11`, `integration:full`, and `xvfb-run -a` visual checks all pass cleanly.

## Acceptance Criteria

- [ ] `{T}` Moonstone Teal knowledge, `Veil N`, and `Nocturne` work authoritatively in `MatchExecutor` and AI with comprehensive JUnit tests.
- [ ] All 14 Pale Court cards exist in `Guides/omen_cards.json`, Java card classes, and `750×1050` RGB PNG art with 100% `CardCatalogMetadataParityTest` & `artwork_audit.py --strict` pass.
- [ ] Client renders `{T}` icons, Pale Court borders, `Veil`/`Nocturne` badges, DeckBuilder filter, and starter deck cleanly in headless tests and `xvfb-run -a` screenshots.
- [ ] Full local verification passes (`server`, `protocol`, `client` `11/11`, `integration:full` `--port 0`, `artwork_audit.py --strict`, `client_asset_audit.py`, and `python`).
