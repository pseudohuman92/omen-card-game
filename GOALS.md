# OMEN Implementation Goals (Current-State Index)

> **Sharded Register:** Active/planned goal specs, rulings, write scopes, checklists, and local verification logs live in `goals/<GOAL-ID>.md`; historical snapshots live in [GOALS_HISTORY.md](GOALS_HISTORY.md). Goal records never expand authorization beyond [AGENTS.md](AGENTS.md) and explicit user direction.

## Redesigned Max-Batch Wave Plan (Mode B, `Model: "pro"`, `--max-parallel 8`)

- **Wave 4A (6-way parallel — Event Core + All Foundations & Mobile Export):** `OMEN-EVENT-001` (P1 critical path) ‖ `OMEN-ART-GUIDE-001` (distinct faction visual identities) ‖ `OMEN-BALANCE-001` (card pool mechanics/cohesion/balance) ‖ `OMEN-LORE-001` (lore & flavor audit) ‖ `OMEN-AUDIO-001` (SFX design) ‖ `OMEN-MOBILE-EXPORT-001` (Android/iOS presets).
- **Wave 4B (6-way parallel — Replay, Visual Assets, Mechanics & Modern Website):** `OMEN-ENGINE-002` (P1 replay) ‖ `OMEN-CLIENT-UI-KIT-001` (UI asset kit) ‖ `OMEN-ART-004` (Essence cost icons) ‖ `OMEN-ART-003` (regenerate old card art) ‖ `OMEN-WEB-002` (modern webpage + folded `WEB-001`) ‖ `OMEN-MECHANICS-001` (5 candidate mechanics/faction).
- **Wave 5A (Serialized Cross-Stack & Proto):** `OMEN-SET-001` (multicolored → Set 2; rulings first) → `OMEN-PROTO-002` (P1 5 legacy prompts) → `OMEN-REVEAL-001` (P1 revealed-card visibility) → `OMEN-PROTO-003` (P2 delta sync).
- **Wave 5B (Client UI Overhaul, Observability & Engine DSL):** `OMEN-CLIENT-UI-001` (UI overhaul + post-draft `DeckBuilder`, consuming `UI-KIT-001` + `ART-004`) ‖ `OMEN-SERVER-OBS-001` (logs, `/health`, shutdown) → `OMEN-ENGINE-003` (rules refactor & card DSL).
- **Wave 6 (Tutorial Impl, UX, AI, Social & Infra):** `OMEN-TUTORIAL-002` (7-ch server tutorial) ‖ `OMEN-AI-001` → `OMEN-AI-002`, `OMEN-CLIENT-UX-001`, `OMEN-SOCIAL-001`, `OMEN-INFRA-001`.
- **Parallel safety:** Run `python3 .agents/scripts/goal_ctl.py plan --allow-any --max-parallel 8 <GOALS...>` before launches; never start Planned/Deferred goals without explicit authorization.

## Goal Register

| Goal ID | Priority | Status | Dependencies | Tracker |
| :--- | :--- | :--- | :--- | :--- |
| `OMEN-EVENT-001` | P1 | **Active** (**Wave 4A**: staged event engine; critical path) | `QA-001`, `PROTO-001`, `ENGINE-004` (done) | [EVENT-001](goals/OMEN-EVENT-001.md) |
| `OMEN-ART-GUIDE-001` | P2 | Planned (**Wave 4A**: distinct faction visual/art guidelines) | None | [ART-GUIDE-001](goals/OMEN-ART-GUIDE-001.md) |
| `OMEN-BALANCE-001` | P2 | Planned (**Wave 4A**: card pool mechanics, cohesion & balance) | None | [BALANCE-001](goals/OMEN-BALANCE-001.md) |
| `OMEN-LORE-001` | P2 | Planned (**Wave 4A**: game lore & flavor audit) | None | [LORE-001](goals/OMEN-LORE-001.md) |
| `OMEN-AUDIO-001` | P2 | Planned (**Wave 4A**: design-only SFX spec) | None | [AUDIO-001](goals/OMEN-AUDIO-001.md) |
| `OMEN-MOBILE-EXPORT-001` | P3 | Planned (**Wave 4A**: Android/iOS presets & packaging) | `CLIENT-HYGIENE-001` (done) | [MOBILE-001](goals/OMEN-MOBILE-EXPORT-001.md) |
| `OMEN-ENGINE-002` | P1 | Planned (**Wave 4B**: deterministic replay) | `ENGINE-001` (done), `EVENT-001` | [ENGINE-002](goals/OMEN-ENGINE-002.md) |
| `OMEN-CLIENT-UI-KIT-001` | P2 | Planned (**Wave 4B**: design & create client UI asset kit) | `CLIENT-HYGIENE-001` (done), `ART-GUIDE-001` | [UI-KIT-001](goals/OMEN-CLIENT-UI-KIT-001.md) |
| `OMEN-ART-004` | P2 | Planned (**Wave 4B**: replacement Essence cost number icons) | `CLIENT-HYGIENE-001` (done), `ART-GUIDE-001` | [ART-004](goals/OMEN-ART-004.md) |
| `OMEN-ART-003` | P2 | Planned (**Wave 4B**: regenerate old/letterboxed/low-res art) | `ART-002` (done), `ART-GUIDE-001` | [ART-003](goals/OMEN-ART-003.md) |
| `OMEN-WEB-002` | P2 | Planned (**Wave 4B**: modern webpage + folded `WEB-001` sync) | `RULES-001` (done), `ART-GUIDE-001`, `LORE-001` | [WEB-002](goals/OMEN-WEB-002.md) |
| `OMEN-MECHANICS-001` | P2 | Planned (**Wave 4B**: 5 new candidate mechanics per faction) | `BALANCE-001`, `LORE-001` | [MECHANICS-001](goals/OMEN-MECHANICS-001.md) |
| `OMEN-SET-001` | P2 | Planned (**Wave 5A**: multicolored cards → Set 2; rulings first) | `SERVER-001` (done) | [SET-001](goals/OMEN-SET-001.md) |
| `OMEN-PROTO-002` | P1 | Planned (**Wave 5A**: 5 legacy `PendingDecision` prompts) | `EVENT-001` | [PROTO-002](goals/OMEN-PROTO-002.md) |
| `OMEN-REVEAL-001` | P1 | Planned (**Wave 5A**: revealed-card visibility; after `PROTO-002`) | `PROTO-002` | [REVEAL-001](goals/OMEN-REVEAL-001.md) |
| `OMEN-PROTO-003` | P2 | Planned (**Wave 5A**: delta client-server sync) | `EVENT-001`, `PROTO-002`, `REVEAL-001` | [PROTO-003](goals/OMEN-PROTO-003.md) |
| `OMEN-CLIENT-UI-001` | P2 | Planned (**Wave 5B**: UI overhaul + reuse `DeckBuilder` post-draft) | `CLIENT-HYGIENE-001` (done), `UI-KIT-001`, `ART-004` | [UI-001](goals/OMEN-CLIENT-UI-001.md) |
| `OMEN-SERVER-OBS-001` | P2 | Planned (**Wave 5B**: structured logs, `/health`, shutdown) | `SERVER-001` (done) | [OBS-001](goals/OMEN-SERVER-OBS-001.md) |
| `OMEN-ENGINE-003` | P2 | Planned (**Wave 5B**: rules-engine refactor & card DSL) | `EVENT-001`, `ENGINE-002` | [ENGINE-003](goals/OMEN-ENGINE-003.md) |
| `OMEN-TUTORIAL-002` | P2 | Planned (**Wave 6**: implement 7-ch server-backed tutorial) | `TUTORIAL-001` (done), `CLIENT-UI-001` | [TUTORIAL-002](goals/OMEN-TUTORIAL-002.md) |
| `OMEN-CLIENT-UX-001` | P2 | Planned (**Wave 6**: settings, Action Log, deck I/O) | `CLIENT-UI-001`, `PROTO-003` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-AI-001` | P2 | Planned (**Wave 6**: seeded AI-vs-AI sim harness) | `ENGINE-002` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-AI-002` | P2 | Planned (**Wave 6**: strategy-driven AI/Draft improvements) | `AI-001`, `REVEAL-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-SOCIAL-001` | P3 | Planned (**Wave 6**: private lobbies & spectator mode) | `SERVER-001` (done), `PROTO-002`, `REVEAL-001` | [AUDIT-001](goals/OMEN-AUDIT-001.md) |
| `OMEN-INFRA-001` | P3 | Planned (**Wave 6**: Java/Jetty/Jakarta/Maven/Protobuf) | `QA-001`, `PROTO-001` (done) | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-CLIENT-TOUCH-001` | P2 | Verified (Automated) / Pending External Device Check | `MOBILE-EXPORT-001` (for device test) | [TOUCH-001](goals/OMEN-CLIENT-TOUCH-001.md) |
| `OMEN-SEC-001` | P1 | Deferred by user | Explicit resumption + auth design | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-NET-001` | P2 | Planned (blocked by `SEC-001`) | `SEC-001`, `QA-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-REPLAY-RECOVERY-001` | — | Future / Deferred | Separate from `EVENT-001` | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-WEB-001` | P2 | Closed (folded into `OMEN-WEB-002`) | — | [WEB-002](goals/OMEN-WEB-002.md) |
| `OMEN-SERVER-001`, `CLIENT-HYGIENE-001`, `TUTORIAL-001` | — | Complete (Wave 3B: `68af7ce`, `b0fcc69`, `44315c5`) | — | `goals/*.md` |
| `OMEN-ART-002`, `CI-001`, `ENGINE-004` | — | Complete (Wave 3A: `88cac35`, `572d51c`, `1390a34`) | — | `goals/*.md` |
| `OMEN-DOCS-001`, `QA-003`, `QA-002`, `AUDIT-001`, `RULES-001`, `DOCS-002` | — | Complete (Wave 2; `ART-001` closed → `WEB-002`/`CI-001`) | — | `goals/*.md` |
| `OMEN-CARDS-001`, `ENGINE-001`, `CLIENT-004`, `ART-QA-002`, `INFRA-PARALLEL-AGENTS` | — | Complete (Wave 1) | — | `goals/*.md` |
| `OMEN-QA-001`, `PROTO-001`, `CLIENT-001..003`, `CURSORS-001`, `POPUP-001`, `PREVIEW-001`, `KEYWORD-ICONS-001..002` | — | Complete (Wave 0) | — | [HISTORY](GOALS_HISTORY.md) |
| `OMEN-CARD-TEST-001`, `OMEN-AGENT-001`, `OMEN-AGENT-002` | — | Retired / Cancelled | — | [HISTORY](GOALS_HISTORY.md) |
