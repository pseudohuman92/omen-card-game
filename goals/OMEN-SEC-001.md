# Goal: OMEN-SEC-001 — Authentication & Session Security

- **Goal ID:** `OMEN-SEC-001`
- **Status:** `Ready for Merge (Phase 2 Verified Locally)` (user approved `D1`–`D5` Option A 2026-12-11; all 15 findings `SEC-01`–`SEC-15` closed and verified locally)
- **Priority:** `P1`
- **Branch:** `work/omen-sec-001`
- **Dependencies:** `OMEN-QA-001` (done), explicit user unblocking (2026-12-11)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Guides/docs/SECURITY_AUTH_DESIGN.md`
  - `Server/src/main/proto/` *(Phase 2 only)*
  - `Server/src/main/java/com/visitor/server/` *(Phase 2 only)*
  - `Server/src/test/java/com/visitor/` *(Phase 2 only)*
  - `Client/src/proto/` *(Phase 2 only)*
  - `Client/src/` *(Phase 2 only)*
  - `Client/tests/` *(Phase 2 only)*
  - `goals/OMEN-SEC-001.md`
- **Conflicts With (Serialize in Phase 2):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/server/`, or `Client/src/GameSocket.gd`. *(Phase 1 audit is 100% read-only on code and runs in parallel.)*

## Scope & Standing Invariants

Audit all WebSocket endpoints, session establishment, reconnect ownership, unauthorized command prevention, private-information isolation, and transport security requirements — **escalating the authentication/credential/session-token contract for explicit user sign-off in Phase 1 before mutating `Server/` or `Client/`**:
1. **Phase 1 — Endpoint Audit & Auth Design Proposal (`Guides/docs/SECURITY_AUTH_DESIGN.md`):**
   - Audit `/profiles/{playerId}`, `/games/{playerId}/{gameId}`, `/drafts/{playerId}/{draftId}`, `/tutorials/...`, and `/health` in `Server/src/main/java/com/visitor/server/` plus `Client/src/GameSocket.gd` / `ProfileSocket.gd`.
   - Catalog every confirmed vulnerability or gap (e.g., caller-supplied `/profiles/{playerId}` name-as-identity, unauthenticated match/draft/tutorial seat hijack or spoofed `playerId`, reconnect ownership, message origin/rate validation, TLS/WSS reverse-proxy boundary).
   - Escalate concrete options & recommendations for: (1) player authentication & session-token model (e.g., server-issued signed/opaque ephemeral session tokens for guest play + optional future account upgrade vs. password/OAuth accounts), (2) WebSocket handshake/header vs. first-message token auth (accounting for Godot `WebSocketPeer` / WebAssembly browser WebSocket API constraints!), (3) match/draft/tutorial seat ownership & reconnect enforcement, and (4) transport security (TLS/WSS termination, CORS/Origin checks, dev localhost exemption).
2. **Phase 2 (Post-Approval):** Implement approved auth/session-token contract across `Server/`, `Proto`, and `Client/`, fix all confirmed endpoint/session/privacy defects, and add consolidated security regressions + full local verification (`mvn -B -o test`, `protocol_schema.py --check`, `Client/` 11/11, `run_backend_integration.py --port 0`, `Scripts/` Python).

## Acceptance Criteria

- [x] **Phase 1:** Deliver `Guides/docs/SECURITY_AUTH_DESIGN.md` with full endpoint/session/privacy audit and numbered auth/session/transport design decisions for explicit user sign-off.
- [x] **Phase 2:** Implement approved player authentication & session ownership on connect/reconnect, prevent unauthorized match/draft/tutorial access and commands, verify private-information isolation, and document transport security requirements.
- [x] Pass full local verification (`mvn -B -o test`, `Scripts/protocol_schema.py --check`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).

## Phase 1 Audit Summary & Sign-Off Gate (2026-12-11)

- **Deliverable:** `Guides/docs/SECURITY_AUTH_DESIGN.md` (read-only audit; zero mutations to `Server/`, `Client/`, `Scripts/`, `Website/`, or `GOALS.md`).
- **Confirmed Findings (15 total):**
  - **5 Critical:** `SEC-01` caller-supplied `/profiles/{playerId}` identity & `LoginResponse` active-match leak; `SEC-02` unauthenticated `/games` seat hijack; `SEC-03` cross-mode `/ai` & `/ai-vs-ai` PvP hijack + opponent hand leak; `SEC-04` unauthenticated `/drafts` seat hijack; `SEC-05` unauthenticated `/tutorial` hijack & control bypass.
  - **5 High:** `SEC-06` missing WebSocket `Origin` validation (CSWSH); `SEC-07` `DraftEndpoint` per-frame `new Thread(...).start()` DoS + 5 MiB limits + infinite idle timeout + missing rate limits; `SEC-08` malformed protobuf/UUID handling & log injection; `SEC-09` stale-socket reconnect split-brain; `SEC-10` plaintext transport & unvalidated web `VISITOR_SERVER_URL`.
  - **3 Medium:** `SEC-11` `AI_VS_AI` deck validation bypass & queue spoofing; `SEC-12` `optionalEventSummary` hidden-zone card-name edge case & async notification NPEs (core `Messaging.toGameState` / `MatchStateInvariants.validatePerspectivePrivacy` verified strong); `SEC-13` `/health` operational metadata & missing `X-Content-Type-Options`.
  - **2 Low:** `SEC-14` low-entropy client guest ID (`randi_range(1, 100000)`); `SEC-15` unused legacy `LoadGame`/`RegisterGameConnection` proto messages.
- **Decisions Approved (2026-12-11 — all Option A):** `D1`–`D5`.

## Phase 2 Implementation & Verification Summary (2026-12-11)

- **Proto Wire Contract (Zero Tag Reuse):**
  - `ClientMessages.proto`: `Authenticate { sessionToken = 1; displayName = 2; }`, `ClientMessage.payload.authenticate = 5`; `LoadGame` (`3`) & `RegisterGameConnection` (`2`) deprecated & rejected (`1008`).
  - `ServerMessages.proto`: `LoginResponse.sessionToken = 3`, `sessionId = 4`, `displayName = 5`.
  - `ClientGameMessages.proto`: `AuthenticateGame { sessionToken = 1; }`, `ClientGameMessage.payload.authenticate = 19`.
- **Server & Client Implementation:**
  - Added `SessionRegistry` (256-bit `SecureRandom` tokens, SHA-256 hash-keyed, 24h sliding TTL), `OmenEndpointConfigurator` (`OMEN_ALLOWED_ORIGINS` + localhost/empty-Origin policy), `TokenBucketRateLimiter` (`20/s` burst `40` game, `5/s` burst `10` profile), and `EndpointSecuritySupport` (`64 KiB`/`256 KiB` limits, `5s` auth timeout, finite idle timeouts, `1008` fail-closed, `4001` takeover close, log/display-name sanitization).
  - Enforced strict `sessionId` + `GameType` seat binding across all 6 endpoints (`GeneralEndpoint`, `GameEndpoint`, `AiEndpoint`, `AiVsAiEndpoint`, `DraftEndpoint`, `TutorialEndpoint`) and `GameServer`, serialized `Draft.pickExecutor`, hidden-zone redaction in `Messaging.optionalEventSummary`, `X-Content-Type-Options: nosniff` in `HealthHandler`, and `AI_VS_AI` decklist validation + `<= 120` entry cap.
  - Updated `GameState.gd` (`validate_server_url` production `wss://` guard, session token state, legal 45-card AI demo deck), `ServerSocket.gd`, `GameSocket.gd`, and `DraftSocket.gd` for first-message protobuf authentication.
- **Regressions Added/Adapted:** `Server/src/test/java/com/visitor/server/EndpointSecurityAndAuthTest.java`, `Client/tests/suite_socket_transport.gd`, `Client/tests/integration_smoke.gd`.
- **Phase 2 Local Verification (all PASS):**
  - `python3 Scripts/protocol_schema.py --check` → PASS
  - `python3 -B -W error -m unittest discover -s Scripts -v` → `77/77 OK`
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server --root /tmp/omen-wt/omen-sec-001` (`mvn -B -o test`) → `1432/1432 PASS` (0 failures, 0 errors, 0 skipped)
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all --root /tmp/omen-wt/omen-sec-001` → `11/11 PASS` (`socket_transport`: 43/43, `deck_collection`: 20/20)
  - `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py integration --root /tmp/omen-wt/omen-sec-001` (`--port 0`) → `120/120 PASS` (0 failures, 0 diagnostics)
