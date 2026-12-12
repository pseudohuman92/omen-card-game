# Goal: OMEN-PALE-COURT-SHIFT-001 — Execute Aegis → The Pale Court (`{Y}` Sunset Gold) & Covenant Angelic/Infernal/Old-God Shift

- **Goal ID:** `OMEN-PALE-COURT-SHIFT-001`
- **Status:** `Gated on User Approval of Concept PDF (OMEN-FACTION-006)` (replaces retired `OMEN-FACTION-006-ENGINE` per user directive 2026-12-12: *"Instead of creating a 6th faction, turn Aegis into The Pale Court. Keep the mechanics same but reword/rename to make them fitting for the Pale Court. You can shift Court's colors to sunset yellow or something like that. Create a concept pdf before implementing the shift."*)
- **Priority:** `P1` (once Concept PDF is approved)
- **Branch:** `work/omen-pale-court-shift-001`
- **Dependencies:** `OMEN-FACTION-006` (Concept PDF + explicit user sign-off), `OMEN-NET-TERMINOLOGY-001`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Lore/`
  - `Guides/`
  - `Server/src/main/java/com/visitor/`
  - `Server/src/test/java/com/visitor/`
  - `Client/`
  - `Card Art/`
  - `goals/OMEN-PALE-COURT-SHIFT-001.md`
- **Conflicts With (Serialize):** Full-repo faction retheme; run solo once user approves `Guides/docs/OMEN_Pale_Court_Shift_Concept.pdf`.

## Scope & Standing Invariants

Execute the approved **Aegis → The Pale Court (`{Y}` Sunset Gold)** transformation and **Covenant (`{P}`) Angelic/Infernal/Old-God** patron re-anchoring while preserving 100% of Yellow `{Y}` gameplay mechanics (and keeping stable card IDs / backward-compatible aliases):

1. **Preserve Yellow `{Y}` Mechanics 100%:** Keep all Yellow card costs, stats, `Shield`, Asset-to-Unit `Transform`, `Lockdown`, and color-pie invariants intact; reword/rename faction name, card display names, subtypes, flavor text, and rules flavor terms per the approved Concept PDF.
2. **Shift `{Y}` Visual Identity to Sunset Gold / Burnished Amber:** Update faction crest/icon, card borders, card back, DeckBuilder labels, and regenerated Pale Court card art where approved in the Concept PDF.
3. **Re-Anchor Covenant (`{P}`) Lore & Cards to Angelic / Infernal / Old Gods:** Remove vampire lineage overlap from Covenant (moving Vampires firmly into `{Y}` The Pale Court) and update Covenant lore/flavor text to Angelic, Infernal, and Old-God patrons.
4. **Full Verification:** `server`, `client` `11/11`, `integration:full`, `artwork_audit.py --strict`, `client_asset_audit.py`, `protocol_schema.py --check`, `python`, and `xvfb-run -a` visual sweep.

## Acceptance Criteria

- [ ] User has explicitly approved `Guides/docs/OMEN_Pale_Court_Shift_Concept.pdf` (`PALE-COURT-PDF-GATE`).
- [ ] All Aegis → The Pale Court renames, Sunset Gold visual assets, and Covenant Angelic/Infernal/Old-God updates are implemented with 100% mechanical parity and zero test regressions.
