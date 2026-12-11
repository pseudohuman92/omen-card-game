# Goal: OMEN-CARDS-002 — Card Text Polish & Token JSON Schema Completeness

- **Goal ID:** `OMEN-CARDS-002`
- **Status:** `Closed (Folded into OMEN-BALANCE-002)` (2026-12-10: card text grammar polish, `Bat`/`Zombie` token JSON entries, and Shield-absorption ruling folded into `OMEN-BALANCE-002` so `Guides/omen_cards.json` and `Server/sets/` are updated once cleanly)
- **Priority:** `P2`
- **Branch:** `work/omen-cards-002`
- **Dependencies:** `OMEN-BALANCE-001` (done, `4d04dbd`), `OMEN-LORE-001` (done, `bf4078b`)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/omen_cards.json`
  - `Guides/OMEN_Rules_Reference.md`
  - `Server/src/main/java/com/visitor/sets/`
  - `Server/src/test/java/com/visitor/`
  - `goals/OMEN-CARDS-002.md`
- **Conflicts With (Serialize):** Any goal editing `Guides/omen_cards.json` or `Server/src/main/java/com/visitor/sets/` (`OMEN-SET-001`, `OMEN-BALANCE-002`, `OMEN-LORE-004`).

## Scope & Standing Invariants

Quick, low-risk zero-mechanics card text polish and token JSON completeness from `CARD_POOL_ANALYSIS.md` P2 & `LORE_AND_FLAVOR_ANALYSIS.md` R1.5:
1. Fix card text grammar & templating polish: `"a allied"` → `"an allied"` (`Accelerated Mutation`, `Mutagenic Serum`), `"enemy destroyed unit"` → `"destroyed enemy unit"` (`Mass Extinction`), `"A Soul for A Soul"` → `"A Soul for a Soul"`, `"cost 4 or less"` → `"{4}"` (`Out of Commission`), and clarify `Protective Field` permanent Shield wording.
2. Add `generatedOnly` JSON entries in `Guides/omen_cards.json` for `Bat` and `Zombie` tokens (verifying `Scripts/artwork_audit.py` and server catalogue tests stay 100% green).
3. Escalate and record explicit ruling in `Guides/OMEN_Rules_Reference.md` §13.14 on whether Shield-absorbed damage triggers *"survives damage"* (`Armored Survivor`, `Bastion Evolution`).

## Acceptance Criteria

- [ ] Confirm Shield-absorbed damage vs. *"survives damage"* ruling with user and record in `Guides/OMEN_Rules_Reference.md`.
- [ ] Apply all card-text grammar/template fixes and add `Bat`/`Zombie` `generatedOnly` token metadata across `Guides/omen_cards.json` and matching `Server/` card descriptions.
- [ ] Pass `mvn -B -o test`, `python3 -B -W error Scripts/artwork_audit.py`, and `python3 -B -W error -m unittest discover -s Scripts -v`.
