# Goal: OMEN-OPS-001 — Multiplayer Resilience: Mid-Draft Reconnect, Timers, Anti-Abuse & Accounts

- **Goal ID:** `OMEN-OPS-001`
- **Status:** `Approved / Queued (Wave 10C — Next after CLIENT-VISUAL-FIXES-001)` (rules/product gate approved by user 2026-12-11: **90s PvP match disconnect grace / 60s Draft reconnect grace**; **Draft pick timer 45s scaling down to 15s on final picks with deterministic `MatchRng` auto-pick**; **automatic GitHub-hosted runner Pages deploy on push**)
- **Priority:** `P1`
- **Branch:** `work/omen-ops-001`
- **Dependencies:** `OMEN-SEC-001` (done), `OMEN-BO3-001` (done), `OMEN-RUNS-001` (done), `OMEN-CLIENT-VISUAL-FIXES-001`
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/game/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/MainMenu/`
  - `Client/src/Draft/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `.github/workflows/pages.yml`
  - `Scripts/test_parallel_agent_infra.py`
  - `AGENTS.md`
  - `goals/OMEN-OPS-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/server/`, or `.github/workflows/`. *(Never touch `Scripts/deploy-*.sh`; `pages.yml` is explicitly user-authorized on 2026-12-11 for automatic `push` to `main` on GitHub-hosted runners.)*

## Scope & Standing Invariants

Harden OMEN's multiplayer server, account lifecycle, and website deployment pipeline for production reliability:
1. **Mid-Draft & Typed Reconnect:** Scan `drafts`/`draftSeatOwners` in `GameServer.addAuthenticatedConnection`; apply **60s Draft reconnect grace** before evicting on transient socket drop; enrich `LoginResponse` additively with `game_type`, `ai_id`, and `series_id`.
2. **PvP Disconnect Grace & Deterministic Draft Pick Timers:** Enforce **90s PvP match/sideboard disconnect-forfeit countdown** on `GameEndpoint.onClose` (cancelling cleanly on reconnect); add server-authoritative **Draft pick timer (45s → 15s)** with deterministic `MatchRng` auto-pick (replacing unseeded `Math.random()` in `Draft.java`).
3. **Anti-Abuse & Registered Accounts:** Add per-IP connection rate limits, queue-dodge cooldown, explicit `Logout` token revocation, and optional account upgrade (email/password salted PBKDF2/Argon2 + display-name edit + multi-device login) while keeping zero-friction guest login intact.
4. **Scheduled Hygiene & Rich `/health`:** Wire periodic `SessionRegistry.evictExpired()`, `evictAbandonedDrafts()`, `evictAbandonedTutorials()`, and `completedBo3Series` TTL eviction into `GameServer`; remove dead unauthenticated legacy methods; expose `bo3Series`, queue depths, `AsyncMatchLogWriter` pending/dropped/failed counters, session count, and JVM memory/threads in `HealthHandler`.
5. **Automatic OMEN Website Deployment on GitHub-Hosted Runners (`.github/workflows/pages.yml`):** Switch `.github/workflows/pages.yml` from `[self-hosted, linux, omen-local]` to GitHub-hosted runners (`ubuntu-latest`) and enable automatic deployment on `push` to `main` (scoped cleanly to website/card/art/asset paths plus `workflow_dispatch`), preserving SHA-256 `git init --object-format=sha256` checkout, `Website/check-site.py`, Playwright `Website/smoke-test.cjs`, and `upload-pages-artifact@v3` + `deploy-pages@v4` (updating `AGENTS.md` / `Scripts/test_parallel_agent_infra.py` as needed while keeping `desktop-exports.yml` / `desktop-native-smoke.yml` `workflow_dispatch`-only).

## Acceptance Criteria

- [ ] Mid-Draft and mid-Bo3 reconnects restore seamlessly via typed `LoginResponse` within the 60s/90s grace windows without spurious eviction.
- [ ] PvP disconnect grace (90s) and Draft pick timers (45s→15s deterministic `MatchRng` auto-pick) execute authoritatively and notify clients cleanly.
- [ ] Optional registered account upgrade, display-name rename, `Logout` revocation, per-IP limits, and queue-dodge cooldowns implemented and tested.
- [ ] Scheduled TTL eviction & expanded `/health` metrics verified; `.github/workflows/pages.yml` runs on GitHub-hosted `ubuntu-latest` automatically on `push` to `main` (plus `workflow_dispatch`); full Server, Protocol, Client, Integration, Python, and `xvfb-run -a` checks pass.
