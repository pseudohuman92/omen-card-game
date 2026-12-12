# Goal: OMEN-I18N-001 — Localization & Internationalization Foundation

- **Goal ID:** `OMEN-I18N-001`
- **Status:** `Approved / Queued (Wave 15B — Localization & Pseudo-Locale QA)` (approved by user 2026-12-11)
- **Priority:** `P3`
- **Branch:** `work/omen-i18n-001`
- **Dependencies:** `OMEN-DECK-UX-001` (done), `OMEN-BOARD-UX-001` (done), `OMEN-A11Y-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Client/assets/localization/`
  - `Client/src/`
  - `Client/tests/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/test/java/com/visitor/`
  - `Scripts/i18n_audit.py`
  - `Scripts/test_i18n_audit.py`
  - `goals/OMEN-I18N-001.md`
- **Conflicts With (Serialize):** Run after major Client UI screens stabilize.

## Scope & Standing Invariants

Establish Godot `TranslationServer` / `tr()` localization CSV/PO tables across all Client UI screens, externalize Server-sent system/error/tutorial strings into structured message keys with English fallback, add `Scripts/i18n_audit.py` untranslated-string lint checks, and ship a **Pseudo-Locale (`en-XA`, +35% expanded text)** `xvfb-run -a` layout overflow verification suite.

## Acceptance Criteria

- [ ] Core Client UI chrome & Server system/error messages resolve via `TranslationServer` / message keys with canonical English catalog and zero regressions.
- [ ] Pseudo-locale (`en-XA`) `xvfb-run -a` visual sweep passes across primary screens with zero broken clipping; `Scripts/i18n_audit.py` + Python/Server/Client suites pass.
