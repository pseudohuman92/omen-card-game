# Goal: OMEN-PALE-COURT-SHIFT-001 — Execute Aegis → Sunset-Gold Pale Court (`{Y}`) & Covenant Angelic/Infernal/Old-God Shift

- **Goal ID:** `OMEN-PALE-COURT-SHIFT-001`
- **Status:** `Approved / Queued (Wave 12E — Next after Wave 12D)` — **Explicitly Approved by User 2026-12-12 (`GATE-1`–`GATE-6` locked below)**
- **Priority:** `P1`
- **Branch:** `work/omen-pale-court-shift-001`
- **Dependencies:** `OMEN-FACTION-006` (Concept PDF done `80ca3a0`), `OMEN-BALANCE-004` (Wave 12D active), `OMEN-AUTH-UI-001` (Wave 12D active)
- **Recommended Quota Track:** `Orchestrator (Pro)` (parent `generate_image` for Sunset-Gold Pale Court crest/icon, `Ward`/`Rouse`/`Conclave`/`Seal` keyword icons, Pale Court card back/border, and regenerated art for rethemed cards)
- **Declared Write Prefixes:**
  - `Lore/`
  - `Guides/`
  - `Server/src/main/java/com/visitor/`
  - `Server/src/test/java/com/visitor/`
  - `Client/`
  - `Card Art/`
  - `Scripts/artwork_audit.py`
  - `Scripts/client_asset_audit.py`
  - `Scripts/test_impact.py`
  - `goals/OMEN-PALE-COURT-SHIFT-001.md`
- **Conflicts With (Serialize):** Full-repo faction retheme; run solo in Wave 12E right after Wave 12D so `OMEN-HISTORY-001` and all Wave 13 goals inherit the finalized Pale Court & Covenant canon.

## Approved `PALE-COURT-PDF-GATE` Rulings (2026-12-12 — Authoritative)

1. **`GATE-1` (Approved):** Sunset-Gold (`#E8A638` / `#C27D24` / `#7A4E1D` / `#181412` / `#E5DCCB`), antler-and-eclipse crest (`pale_court_gold_crest.png`), and the 5 Dark Low Fantasy supernatural lineages (*Twilight Fae, Dusk-Vampires, Moonlit Gargoyles, Lycan Pack-Wardens, Bog-Dryads & Spirit-Weavers*) for `{Y}` **The Pale Court** replacing Aegis.
2. **`GATE-2` (`2a-B` + `2b-B` Approved):**
   - Rename `Shield` → **`Ward`** across rules, card text, UI tooltips/labels, and logs (preserving wire/proto tag compatibility cleanly).
   - Rename `Mobilize N` → **`Rouse N`** (awakening dormant gargoyles, vampires, and packs).
3. **`GATE-3` (`3B` Approved):**
   - Rename `Command N` → **`Conclave N`**.
4. **`GATE-4` (Custom Approved — Merge `Suppress` + `Lockdown N` into Non-Numeric `Seal`):**
   - Merge `Suppress` and `Lockdown N` into a single, **non-numeric** keyword **`Seal`**: sealing a target unit/permanent disables its abilities (silencing/suppressing text/triggers) AND locks it down (preventing it from attacking, blocking, activating abilities, or readying on its controller's next turn / for the duration specified by the card, without a numeric `N` parameter). Update `Guides/OMEN_Rules_Reference.md`, `Guides/OMEN_Card_Text_Conventions.md`, `Guides/omen_cards.json`, `Server/` engine/cards/tests, and `Client/` keyword display/icons cleanly.
5. **`GATE-5` (Approved):**
   - Apply the complete 65-card `{Y}` 1:1 rename matrix from `Guides/docs/PALE_COURT_SHIFT_CONCEPT.md` (34 mono-Yellow, 20 Yellow hybrids, 11 Yellow Tomes), preserving all stable `base.*`/`set2.*` card IDs and Yellow mechanics (except the approved `Seal` unification and `Ward`/`Rouse`/`Conclave` renames).
6. **`GATE-6` (Approved — `6A`):**
   - Re-anchor **Covenant (`{P}`)** patrons strictly to **Fallen Seraphs, Infernal Brokers, and Abyssal Old Gods** across `Lore/` and `Guides/`, renaming `base.RavenousVampire` → *Seraph of the Hollow Tithe*, `base.Vampireling` → *Penitent Acolyte*, and `base.Bat` → **`Censer Wisp`** (moving Vampires 100% into `{Y}` The Pale Court).

## Acceptance Criteria

- [ ] All 6 approved gate rulings (`Ward`, `Rouse N`, `Conclave N`, unified non-numeric `Seal`, 65-card `{Y}` Pale Court rename matrix, Sunset-Gold `{Y}` crest/borders/UI, and Covenant Angelic/Infernal/Old-God re-anchoring + `Censer Wisp` token) are implemented across `Lore/`, `Guides/`, `Server/`, and `Client/` with 100% `CardCatalogMetadataParityTest` parity.
- [ ] Zero leftover `"Aegis"` faction references in user-facing UI/lore/cards (internal enum/wire compatibility preserved cleanly) and zero `"Suppress"` / `"Lockdown"` / `"Mobilize"` / `"Command"` / `"Shield"` terminology mismatches in updated rules/cards.
- [ ] Full local verification passes (`server`, `client` `11/11`, `protocol_schema.py --check`, `integration:full` `--port 0`, `artwork_audit.py --strict`, `client_asset_audit.py`, `python`, and `xvfb-run -a` visual inspection).
