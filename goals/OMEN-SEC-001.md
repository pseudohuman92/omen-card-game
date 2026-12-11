# Goal: OMEN-SEC-001 — Authentication & Session Security

- **Goal ID:** `OMEN-SEC-001`
- **Status:** `Approved / Queued (Phase 2 starts right after OMEN-LORE-006 merges)` (user approved all 5 recommendations `D1`–`D5` Option A 2026-12-11: 256-bit `SecureRandom` opaque session tokens, first-message protobuf `Authenticate`, strict `sessionId` + `GameType` seat binding + takeover, reverse-proxy TLS/WSS + `OMEN_ALLOWED_ORIGINS`, inbound frame/rate/idle hardening + serialized draft executor)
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

- [ ] **Phase 1:** Deliver `Guides/docs/SECURITY_AUTH_DESIGN.md` with full endpoint/session/privacy audit and numbered auth/session/transport design decisions for explicit user sign-off.
- [ ] **Phase 2:** Implement approved player authentication & session ownership on connect/reconnect, prevent unauthorized match/draft/tutorial access and commands, verify private-information isolation, and document transport security requirements.
- [ ] Pass full local verification (`mvn -B -o test`, `Scripts/protocol_schema.py --check`, `Client/` 11/11 headless suites, `Scripts/run_backend_integration.py --port 0`, `Scripts/` Python tests).
