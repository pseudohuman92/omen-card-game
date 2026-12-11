# OMEN Authentication, Session & Transport Security Audit & Design (`OMEN-SEC-001`)

**Status:** Phase 2 Implemented (2026-12-11 — All 5 design decisions `D1`–`D5` Option A approved and implemented; all 15 audit findings `SEC-01`–`SEC-15` remediated)
**Date:** 2026-12-11
**Scope:** Full security audit and Phase 2 implementation across OMEN HTTP & WebSocket endpoints, session/reconnect lifecycle, seat ownership, private-information isolation, client socket adapters, and transport boundaries.
**Base Revision:** `e7a6195` (`origin/main`)

---

## 1. Executive Summary

The OMEN rules engine already enforces strong **in-match game legality** (`MatchExecutor`, `PendingDecision`, `Deck.validateConstructedDecklist`) and **player-perspective snapshot redaction** (`Messaging.toGameState`, `Player.toPlayerMessage`, `MatchStateInvariants.validatePerspectivePrivacy`).

However, the **transport, identity, and session-ownership layer** currently has **zero authentication** and trusts caller-supplied URL path parameters (`{playerId}`, `{gameID}`, `{aiId}`, `{draftID}`, `{opponentId}`) as proof of identity. Combined with cross-endpoint confusion and missing origin/rate controls, the audit confirmed **15 security findings**:

| Severity | Count | Key Themes |
|---|---:|---|
| **Critical** | **5** | Caller-supplied profile identity (`SEC-01`), unauthenticated match/draft/tutorial seat hijack (`SEC-02`, `SEC-04`, `SEC-05`), and **cross-mode `/ai` / `/ai-vs-ai` PvP takeover & opponent hand leak** (`SEC-03`) |
| **High** | **5** | Missing WebSocket `Origin` validation / CSWSH (`SEC-06`), unbounded per-frame thread spawning & missing frame/rate/idle limits (`SEC-07`), malformed-input/log-injection gaps (`SEC-08`), reconnect split-brain (`SEC-09`), and plaintext transport / `VISITOR_SERVER_URL` downgrade (`SEC-10`) |
| **Medium** | **3** | Draft-game/AI-vs-AI queue validation gaps (`SEC-11`), minor privacy/NPE edge cases (`SEC-12`), and unauthenticated `/health` operational metadata (`SEC-13`) |
| **Low** | **2** | Low-entropy client guest ID `randi_range(1, 100000)` (`SEC-14`), unused legacy `LoadGame` proto message (`SEC-15`) |

> **Highest-Impact Exploit Confirmed (`SEC-03`):** In any live PvP match, `GameStateP` publicly exposes both `gameId` and `opponent.id`. Because `AiEndpoint` and `AiVsAiEndpoint` call `GameServer.addGameConnections(gameID, this, playerId, aiId)` without verifying match type or session ownership, **a PvP player can connect to `/ai-vs-ai/{opponentId}/{gameId}/{ownId}` to stream the opponent's unredacted hand, or `/ai/{ownId}/{gameId}/{opponentId}` to hijack the opponent's seat and have `AiPlayer` play their turns.**

---

## 2. Audited Attack Surface Inventory

| Endpoint / Component | Protocol | Source File | Auth Today |
|---|---|---|---|
| `/profiles/{playerId}` | WebSocket (binary protobuf) | `Server/src/main/java/com/visitor/server/GeneralEndpoint.java` | None (URL path string trusted as identity) |
| `/games/{playerId}/{gameID}` | WebSocket (binary protobuf) | `Server/src/main/java/com/visitor/server/GameEndpoint.java` | None (UUID membership check only) |
| `/ai/{playerId}/{gameID}/{aiId}` | WebSocket (binary protobuf) | `Server/src/main/java/com/visitor/server/AiEndpoint.java` | None (UUID membership check only) |
| `/ai-vs-ai/{playerId}/{gameID}/{aiId}` | WebSocket (binary protobuf) | `Server/src/main/java/com/visitor/server/AiVsAiEndpoint.java` | None (UUID membership check only) |
| `/drafts/{playerId}/{draftID}` | WebSocket (binary protobuf) | `Server/src/main/java/com/visitor/server/DraftEndpoint.java` | None (UUID membership check only) |
| `/tutorial/{playerId}/{gameID}/{opponentId}` | WebSocket (binary protobuf) | `Server/src/main/java/com/visitor/server/TutorialEndpoint.java` | None (UUID tuple match only) |
| `/health` | HTTP GET (JSON) | `Server/src/main/java/com/visitor/server/HealthServlet.java`, `HealthHandler.java` | None (read-only liveness/readiness) |
| Match coordination & queues | Server internal | `Server/src/main/java/com/visitor/server/GameServer.java` | Keyed by raw `username` string |
| Perspective privacy & connections | Game engine | `Server/src/main/java/com/visitor/game/parts/Messaging.java`, `MatchStateInvariants.java`, `Connections.java`, `Player.java`, `Draft.java` | Perspective redaction enforced; no session ownership |
| Client transport & sockets | Godot 4.7 GDScript (Desktop + WASM) | `Client/src/ServerSocket.gd`, `GameSocket.gd`, `Draft/DraftSocket.gd`, `GlobalScripts/GameState.gd`, `GlobalScripts/SocketTransport.gd`, `Tutorial/Tutorial.gd` | Generates `randi_range(1, 100000)`; passes all IDs in URL path |

---

## 3. Full Endpoint & Session Security Audit Matrix

| ID | Severity | Endpoint / Component | File & Line Citations | Exploit Vector & Impact | Remediation (Phase 2) |
|---|---|---|---|---|---|
| **SEC-01** | **CRITICAL** | `/profiles/{playerId}` | `GeneralEndpoint.java:25,38-50`; `GameServer.java:552-574`; `Client/src/ServerSocket.gd:92-95`; `GameState.gd:129-130` | Any caller can connect as `/profiles/{victimName}`. `GameServer.addConnection` overwrites `playerConnections.put(username, connection)` without closing the victim's socket, scans all live `games`, and returns the victim's live `gameId` + `playerId` in `LoginResponse` (`GameServer.java:562-570`). Combined with `randi_range(1, 100000)` client IDs, attackers can trivially enumerate active players, steal queue/profile notifications, and harvest live match credentials. | Issue cryptographically random server session tokens (`D1`), authenticate via first-message protobuf (`D2`), bind `LoginResponse` strictly to the authenticated `sessionId`, and never look up active matches by caller-supplied display name. |
| **SEC-02** | **CRITICAL** | `/games/{playerId}/{gameID}` | `GameEndpoint.java:21,33-53`; `GameServer.java:614-638`; `Connections.java:17-20` | Zero credential check on connect. `addGameConnections` checks only `game.isPlayer(player)` (`GameServer.java:627`). Anyone knowing `(gameID, playerId)` can connect, overwrite `game.connections.putIn(playerId, connection)` without closing the victim's socket, receive the victim's private hand/Forecast prompt via `resendLastMessage`, and send `CONCEDE` or arbitrary plays as the victim. | Require verified `session_token` bound to the seat's owning `sessionId` (`D2`, `D3`); reject unauthorized sockets with `VIOLATED_POLICY (1008)` before binding or resending state; enforce single-active-session takeover (`D3`). |
| **SEC-03** | **CRITICAL** | `/ai/{playerId}/{gameID}/{aiId}` & `/ai-vs-ai/{playerId}/{gameID}/{aiId}` | `AiEndpoint.java:21,35-56,86-89`; `AiVsAiEndpoint.java:30,42-55,100-120`; `GameServer.java:618-638`; `Player.java:368`; `Messaging.java:478` | **Cross-mode PvP hijack & private hand leak.** Neither endpoint checks that `gameID` is an AI / AI-vs-AI match or that `aiId` is an `AiPlayer`. In any PvP match, `GameStateP` exposes `gameId` and `opponent.id`. A malicious PvP player can open `/ai-vs-ai/{opponentId}/{gameId}/{ownId}` to receive `game.toGameState(opponentId, false)` (full opponent hand leak) or `/ai/{ownId}/{gameId}/{opponentId}` to replace the opponent's socket and have `AiPlayer.getResponse()` auto-play the opponent's turns. | Bind every `Game` to its authoritative `GameType` and owning `sessionId`(s). Enforce strict endpoint-to-`GameType` matching (`/games` = PvP only, `/ai` = AI human+AI only with `aiId instanceof AiPlayer`, `/ai-vs-ai` = `AI_VS_AI` spectator-owner only) + session-token auth (`D2`, `D3`). |
| **SEC-04** | **CRITICAL** | `/drafts/{playerId}/{draftID}` | `DraftEndpoint.java:22,30-52,92-97`; `GameServer.java:1190-1214`; `Draft.java:227-242` | Zero session-ownership check; only `draft.isPlayer(playerId)` is tested (`GameServer.java:1192`). Anyone with `(draftID, playerId)` can hijack the draft seat, view the victim's private booster pack via `resendLastMessage()`, and submit `PICKCARDRESPONSE`. Furthermore, `DraftEndpoint.onOpen` calls `resendLastMessage()` unconditionally after `addDraftConnection` even when rejected (`DraftEndpoint.java:38-39`). | Require `session_token` bound to the draft seat's owning `sessionId` (`D2`, `D3`); move `resendLastMessage()` inside authenticated `addDraftConnection` after ownership verification; close displaced socket on legitimate reconnect. |
| **SEC-05** | **CRITICAL** | `/tutorial/{playerId}/{gameID}/{opponentId}` | `TutorialEndpoint.java:29,39-62`; `GameServer.java:987-1069,1091-1121` | Authenticates solely via URL UUIDs. Any caller with `(gameID, playerId, opponentId)` can hijack or reset (`TUTORIAL_SKIP` / `TUTORIAL_JUMP_CHAPTER`) another user's tutorial session. `handleTutorialMessage` also falls through to `handleGameMessage` when `tutorialSessions.get(gameID)` is null (`GameServer.java:1037-1039`), and `handleTutorialControl` does not verify `sender.equals(session.getPlayerId())`. | Bind `TutorialSession` to owning `sessionId`, require authenticated `session_token` (`D2`, `D3`), remove fallback to `handleGameMessage` when session is absent, and verify `sender` on all tutorial controls. |
| **SEC-06** | **HIGH** | All 6 WebSocket endpoints | `GeneralEndpoint.java:25`; `GameEndpoint.java:21`; `AiEndpoint.java:21`; `AiVsAiEndpoint.java:30`; `DraftEndpoint.java:22`; `TutorialEndpoint.java:29` | No `ServerEndpointConfig.Configurator.checkOrigin(...)` is configured on any endpoint. Jetty accepts arbitrary browser `Origin` headers, enabling Cross-Site WebSocket Hijacking (CSWSH) from malicious websites. | Attach a shared `OmenEndpointConfigurator` to all `@ServerEndpoint` classes validating `Origin` against `OMEN_ALLOWED_ORIGINS` with `localhost`/`127.0.0.1` and empty-Origin (native client) policy (`D4`). |
| **SEC-07** | **HIGH** | All 6 WebSocket endpoints | `DraftEndpoint.java:42-52`; `GeneralEndpoint.java:45-46,123-134`; `GameEndpoint.java:40,44`; `AiEndpoint.java:43,47`; `AiVsAiEndpoint.java:52,57`; `TutorialEndpoint.java:50,54` | **DoS / resource exhaustion:** (1) `DraftEndpoint.onMessage` spawns an unbounded `new Thread(...).start()` per WebSocket frame (`DraftEndpoint.java:44-51`); (2) 5 MiB inbound `maxMessageSize` on gameplay sockets and 1 MiB on profile socket; (3) `setMaxIdleTimeout(0)` (infinite idle connections); (4) zero per-connection rate limiting on `GETCOLLECTION` (full card catalog serialization), `JOINQUEUE` (unbounded match/executor spawning), or gameplay frames. | Replace `DraftEndpoint` per-frame threads with a bounded/serialized executor; tighten inbound `maxMessageSize` (64 KiB gameplay/draft/tutorial, 256 KiB profile); enforce finite idle & auth timeouts; add per-connection token-bucket rate limits and max-1-active-match/draft per session (`D5`). |
| **SEC-08** | **HIGH** | All 6 WebSocket endpoints | `GeneralEndpoint.java:39-41,53-57`; `GameEndpoint.java:36-37,45-53`; `AiEndpoint.java:38-40,48-56`; `AiVsAiEndpoint.java:47-49,58-69`; `DraftEndpoint.java:33-34,43-52`; `TutorialEndpoint.java:45-47,55-62` | (1) `GameEndpoint`, `AiEndpoint`, `DraftEndpoint`, and `TutorialEndpoint` catch `InvalidProtocolBufferException` and keep the socket open (enabling `SEVERE` log flooding); (2) `GeneralEndpoint.onMessage` leaves parse errors uncaught; (3) all UUID-based `@OnOpen` methods call `UUID.fromString` unguarded; (4) `GeneralEndpoint` accepts unbounded/unsanitized `playerName` strings (log injection via `\r`/`\n`). | Close sockets with `VIOLATED_POLICY (1008)` on first malformed protobuf, invalid UUID, or protocol violation; sanitize and bound display names (1–32 printable chars, strip control chars) (`D5`). |
| **SEC-09** | **HIGH** | `GameServer`, `Connections`, `Draft` | `GameServer.java:559,997`; `Connections.java:17-20`; `Draft.java:233` | Reconnecting or replacing a connection overwrites map entries (`playerConnections.put`, `connections.putIn`, `tutorialEndpoints.put`) **without closing the previous `Session`**. Displaced sockets remain open and can continue sending accepted commands (split-brain control). | Close the superseded `Session` immediately with a dedicated close code/reason when an authenticated reconnect replaces an active socket (`D3`). |
| **SEC-10** | **HIGH** | Transport & Client URL config | `Client/src/GlobalScripts/GameState.gd:114-145`; `Server/pom.xml:147-184`; `Scripts/deploy-ec2.sh:16,35` | (1) Production Jetty listens on plain HTTP `:8080` without documented/enforced loopback binding + TLS reverse proxy; (2) Web export `GameState.gd:122-126` permits `ws://` via `window.VISITOR_SERVER_URL` on non-localhost origins; (3) URL paths carry session/player/game IDs that leak to proxy/access logs. | Document and enforce reverse-proxy TLS/WSS termination (`nginx`/Caddy -> `127.0.0.1:8080`), reject non-localhost `ws://` in `GameState.gd` outside explicit test mode, and keep session tokens out of URLs (`D2`, `D4`). |
| **SEC-11** | **MEDIUM** | `GameServer` matchmaking queues | `GameServer.java:690-729,777-806,864-895`; `GeneralEndpoint.java:99-106` | (1) `startAiVsAiGame` skips `Deck.validateConstructedDecklist` on both `decklist` and `aiDecklist`, allowing arbitrary/oversized decklists; (2) `GeneralEndpoint` does not cap `decklist`/`aiDecklist` list sizes before passing to `GameServer`; (3) `joinP2DraftGameQueue` / `startAiDraftGame` authorize solely by raw `username` string. | Validate `AI_VS_AI` decklists (when non-empty) via `Deck.validateConstructedDecklist`, cap inbound decklist counts (`<= 120` entries), and authorize draft-to-game transitions by authenticated `sessionId`. |
| **SEC-12** | **MEDIUM** | Perspective Privacy & Notification Safety | `Messaging.java:128-134,468-539`; `MatchStateInvariants.java:290-376`; `Player.java:364-409`; `GameServer.java:716,720,746,749,769,797,827,830,853` | **Perspective privacy core is solid** (`Messaging.toGameState` + `Player.toPlayerMessage` + `redactCandidates` properly hide opponent hand, opponent deck colors, and hidden target candidates). Three residual issues: (1) bypassed entirely by `SEC-03` (`/ai-vs-ai` cross-mode); (2) `Messaging.optionalEventSummary` (`128-134`) interpolates `card.name` for `MoveCard` without checking if the card is in a hidden zone; (3) `GameServer` notification callbacks dereference `playerConnections.get(username)` without null checks, risking NPEs if a player disconnects mid-matchmaking. | Fix `SEC-03`; redact `card.name` to `"a hidden card"` in `optionalEventSummary` when `fromZone` is `Deck` or opponent's unrevealed `Hand`; null-check `playerConnections.get(...)` in all `registerGame`/draft callbacks. |
| **SEC-13** | **MEDIUM** | `GET /health` | `HealthServlet.java:13-20`; `HealthHandler.java:17-47` | Publicly exposes live operational counts (`activeMatches`, `activeDrafts`, `activeConnections`, `uptimeSeconds`, `startedAtEpochMs`) and omits `X-Content-Type-Options: nosniff`. No PII or IDs are leaked, so risk is limited to traffic/load reconnaissance. | Add `X-Content-Type-Options: nosniff`; restrict `/health` to loopback/monitoring CIDRs at the reverse proxy (or gate verbose counters behind loopback/admin check). |
| **SEC-14** | **LOW** | Client guest ID & logging | `Client/src/ServerSocket.gd:65,92-93`; `GameState.gd:43` | Client invents `GS.userId = str(randi_range(1, 100000))` (~16.6 bits entropy; ~50% collision probability at ~370 users) and prints `GameID`/`PlayerId` to stdout. | Replace client-invented IDs with server-issued opaque session identity (`D1`); avoid printing session tokens or secret IDs to client/server logs. |
| **SEC-15** | **LOW** | Unused legacy proto messages | `Server/src/main/proto/ClientMessages.proto:16-22,30-31` | `LoadGame { string filename = 1; }` and `RegisterGameConnection` exist in the proto schema (currently unhandled). If `LoadGame` were ever implemented naively, it would introduce arbitrary file-read/path-traversal risk. | Mark `LoadGame` and `RegisterGameConnection` as deprecated/unsupported (keep field numbers reserved per `Server/src/main/proto/AGENTS.md`) and reject them explicitly with `VIOLATED_POLICY` if received. |

---

## 4. Private-Information Isolation Audit Summary

A targeted audit of `Server/src/main/java/com/visitor/game/parts/Messaging.java`, `Player.java`, `MatchStateInvariants.java`, and `Draft.java` verified:

- **Opponent Hand Redaction (`Player.java:382-403`):** Unrevealed opponent hand cards are omitted from `Types.Player.hand`; only `handSize` is exposed. Explicitly revealed opponent hand cards have `canPlay`, `canStudy`, `canActivate`, `playTargets`, and `activateTargets` stripped.
- **Deck Redaction (`Player.java:382-386`, `MatchStateInvariants.java:344-347`):** Remaining deck card identities are never serialized; `deckColors` is serialized only for the viewer (`player == true`), never for the opponent.
- **Prospective Target Redaction (`Messaging.java:499-535`):** `hiddenCardIds(playerId)` + `redactCandidates(...)` strips opponent hand IDs and both decks' card IDs from all `playTargets`, `activateTargets`, `SelectFrom` candidates, `OrderCards` (Forecast) cards, and `RevealCards` payloads.
- **Forecast Privacy (`Messaging.java:244-270`):** Sent solely to `playerId` via `ask(playerId, ...)`.
- **Decision Validation (`PendingDecision.java:71-162`, `Draft.java:408-424`):** Server validates `sender.equals(playerId)`, exact `decisionId` UUID, candidate membership, and bounds.
- **Confirmed Privacy Breaks to Fix in Phase 2:**
  1. `SEC-01` (`LoginResponse` leaks `gameId` + `playerId` to any impersonator).
  2. `SEC-02` / `SEC-03` / `SEC-04` (unauthenticated socket bind + `/ai-vs-ai` cross-mode PvP perspective bypass).
  3. `SEC-12` (`Messaging.optionalEventSummary` `MoveCard` hidden-zone card name check).

---

## 5. Mandatory Security & Authentication Design Decisions (`D1`–`D5`) — Awaiting User Sign-Off

Per `AGENTS.md` §2 (Mandatory Escalation of Unresolved Design Decisions), **Phase 2 (`Server/`, `Proto`, `Client/` mutations) is gated on explicit user approval of `D1`–`D5`**:

### D1 — Player Identity & Credential Model
- **Ambiguity:** OMEN currently has no user database, no passwords, and relies on instant frictionless play (especially for the WebAssembly browser client, AI matches, and tutorial), yet requires cryptographic proof of session ownership across profile, match, draft, and tutorial sockets.
- **Options:**
  1. **Option A (Recommended) — Server-Issued Opaque Ephemeral Session Tokens (Guest-First, Account-Ready):**
     - On `/profiles` connect, if the client presents no valid token (or requests a new guest session), the server generates a `256-bit` `SecureRandom` Base64URL `session_token` and an immutable server-assigned `sessionId` (UUID), stored in an in-memory `SessionRegistry` with sliding TTL (e.g., 24h) and optional sanitized `displayName` (1–32 chars).
     - Client stores `session_token` in memory (and optionally `user://` / `sessionStorage` for browser reload reconnect).
     - Zero database/PII/password storage required today; the `SessionRegistry` interface cleanly supports plugging in persistent accounts/OAuth later without changing gameplay socket auth.
  2. **Option B — Stateless HMAC-SHA256 Signed Tokens (JWT-style):**
     - Signed with a runtime server secret (`OMEN_SESSION_SECRET`). Still requires an in-memory revocation/active-socket table for single-session enforcement (`D3`), adds secret-management/rotation overhead, and offers no real advantage while matches live in a single JVM.
  3. **Option C — Full Username + Password (Argon2id) / OAuth2 Account System:**
     - Requires persistent DB, registration/login UI, password reset, rate-limited auth endpoints, and PII handling. Breaks instant guest play and dramatically expands `OMEN-SEC-001` scope.
- **Recommendation:** **Option A** (server-issued 256-bit `SecureRandom` opaque session tokens for frictionless guest play, cleanly extensible to persistent accounts later).

### D2 — WebSocket Token Transport (Godot Desktop + WebAssembly Browser Compatible)
- **Constraint:** In Godot WebAssembly exports (`OS.has_feature("web")`), the browser `window.WebSocket` API **cannot send custom HTTP headers** (`Authorization: Bearer ...` is impossible; `WebSocketPeer.handshake_headers` is ignored on Web).
- **Options:**
  1. **Option A (Recommended) — First-Message Protobuf Authentication (`Authenticate` / `session_token`):**
     - Client opens WebSocket to clean, secret-free paths (`/profiles`, `/games/{gameID}`, `/ai/{gameID}`, `/ai-vs-ai/{gameID}`, `/drafts/{draftID}`, `/tutorial/{gameID}` — or keeps existing path shapes for backward compatibility during transition, ignoring untrusted path identity in favor of the authenticated token).
     - **First frame** sent by the client must be a protobuf `Authenticate` message carrying `session_token` (and optional `display_name` on `/profiles`, or `player_id` / `ai_id` / `opponent_id` as needed).
     - Server enforces a strict **5-second authentication deadline** and rejects any non-auth message before authentication succeeds with `VIOLATED_POLICY (1008)`. No private state (`LoginResponse`, `resendLastMessage`, `NewGame`) is sent until authenticated.
     - Works identically across **Godot Desktop**, **Godot WebAssembly**, and **Python integration tests** (`Scripts/run_backend_integration.py`), and **never leaks tokens into URLs, reverse-proxy logs, or browser history**.
  2. **Option B — URL Query Parameter (`?token=...`):**
     - Works in browsers and desktop, but leaks session tokens into reverse-proxy access logs, browser DevTools/history, and crash reports.
  3. **Option C — `Sec-WebSocket-Protocol` Subprotocol Smuggling (`["omen-v1", "auth.<token>"]`):**
     - Works in browsers, but abuses the WebSocket subprotocol negotiation header, requires custom JSR-356 `Configurator.getNegotiatedSubprotocol` handling, and is fragile with proxies and Godot's `supported_protocols`.
- **Recommendation:** **Option A** (first-message protobuf authentication with a 5-second auth timeout and zero tokens in URLs).

### D3 — Match / Draft / Tutorial Seat Ownership & Reconnect Semantics
- **Ambiguity:** How should the server bind seats to sessions, prevent cross-endpoint abuse (`SEC-03`), and handle a second connection for the same seat?
- **Options:**
  1. **Option A (Recommended) — Strict `sessionId` Seat Binding + Endpoint Type Enforcement + Single-Active-Session Takeover:**
     - Every created `Game`, `Draft`, and `TutorialSession` records the authoritative `GameType` and maps each human seat `playerId -> ownerSessionId` (plus `spectatorSessionId` for `AI_VS_AI`).
     - Every gameplay/draft/tutorial endpoint verifies: (a) valid `session_token`, (b) `token.sessionId` owns the requested seat (or spectator seat), and (c) the endpoint matches the match's `GameType` (and for `/ai`, `aiId` is an actual `AiPlayer` in that match).
     - When the **legitimate owner** reconnects with a valid `session_token`, the server **immediately closes the prior `Session`** (`4001` / `"Replaced by newer session"`) before binding the new socket and replaying `lastMessage`. Unauthorized callers are closed with `1008 (VIOLATED_POLICY)` without affecting the active player.
  2. **Option B — Reject Second Connection While First Is Open:**
     - Prevents takeover, but locks out legitimate players after half-open TCP drops (Wi-Fi/cellular switches) until idle timeout expires.
- **Recommendation:** **Option A** (strict `sessionId` + `GameType` binding with authenticated single-active-session takeover).

### D4 — Transport Security & Origin Policy
- **Ambiguity:** How should TLS/WSS, browser `Origin` checks, and `/health` exposure be enforced across local development, integration tests, and production EC2 + GitHub Pages web hosting?
- **Options:**
  1. **Option A (Recommended) — Reverse-Proxy TLS/WSS + Configurable `OMEN_ALLOWED_ORIGINS` + Production `wss://` Enforcement:**
     - **Server TLS boundary:** Production terminates TLS/WSS at `nginx`/Caddy (`:443`) proxying to Jetty bound to `127.0.0.1:8080` (keeping `jetty-wss` profile for optional direct TLS testing). Document exact `nginx`/Caddy WebSocket proxy headers (`Upgrade`, `Connection`, `X-Forwarded-Proto`, `Origin`, `/health` loopback/monitoring restriction).
     - **Server `Origin` check:** Shared JSR-356 `OmenEndpointConfigurator.checkOrigin(String)` reads `OMEN_ALLOWED_ORIGINS` env var (or `-Domen.allowedOrigins=...`). Allows: (1) configured production origins (e.g., `https://omen.atalaymertileri.com`, `https://pseudohuman92.github.io`), (2) `http://localhost:*` / `http://127.0.0.1:*` / `https://localhost:*` when dev-localhost mode is enabled (default on loopback), and (3) absent `Origin` header (native Godot desktop clients & CLI integration tests, optionally toggleable via `OMEN_REQUIRE_ORIGIN=true` for browser-only deployments).
     - **Client `wss://` enforcement:** In `GameState.gd`, reject `ws://` from `window.VISITOR_SERVER_URL` unless the target host is `localhost` or `127.0.0.1` (while preserving `OMEN_TEST_PORT` loopback integration mode).
     - **`/health` hardening:** Add `X-Content-Type-Options: nosniff`; keep `GET /health` minimal/read-only and recommend reverse-proxy IP allowlisting in deployment docs.
  2. **Option B — Direct Jetty TLS Only (No Reverse Proxy) + Strict Origin Always Required:**
     - Complicates Let's Encrypt certificate renewal and breaks native Godot desktop clients (which omit `Origin`).
- **Recommendation:** **Option A**.

### D5 — Input Hardening, Thread Safety & Rate/Frame Limits
- **Ambiguity:** What concrete bounds should govern frame sizes, message rates, idle timeouts, and malformed payloads without disrupting legitimate gameplay or `GetCollectionResponse`?
- **Options:**
  1. **Option A (Recommended) — Tight Per-Endpoint Limits + Token-Bucket Rate Limiter + Fail-Closed Malformed-Frame Policy:**
     - **Inbound `maxMessageSize`:** `64 KiB` on `/games`, `/ai`, `/ai-vs-ai`, `/drafts`, `/tutorial`; `256 KiB` on `/profiles` (outbound `GetCollectionResponse` is unaffected by inbound limits).
     - **Thread safety:** Replace `DraftEndpoint.onMessage` `new Thread(...).start()` with serialized per-draft executor dispatch.
     - **Rate limits (per connection, configurable via system properties for testability):**
       - Gameplay/Draft/Tutorial: `20 msg/s` sustained, burst `40`.
       - Profile (`/profiles`): `5 msg/s` sustained, burst `10`; max `1` active match and `1` active draft per session (joining a new queue while already in an active match/draft is rejected cleanly or replaces only solo AI/tutorial sessions).
     - **Idle & auth timeouts:** `5s` unauthenticated handshake timeout; `10 min` idle timeout on `/profiles`; `25 min` idle timeout on `/games`/`/ai`/`/drafts`/`/tutorial` (exceeding the 20-min match clock).
     - **Malformed input policy:** Close immediately with `VIOLATED_POLICY (1008)` on first malformed protobuf, invalid UUID, oversize frame, or rate-limit abuse; sanitize display names (1–32 printable chars, no control chars); validate `AI_VS_AI` decklists and cap decklist entry counts (`<= 120`).
  2. **Option B — Log-and-Ignore Malformed Frames / Soft Rate Throttling:**
     - Leaves log-flooding and zombie-connection DoS vectors open.
- **Recommendation:** **Option A**.

---

## 6. Recommended Sign-Off Summary

Approving **Option A for `D1`–`D5`** enables Phase 2 to execute cleanly with zero external infrastructure dependencies (no DB required), full Godot Desktop + WebAssembly compatibility, and complete closure of all 15 audit findings (`SEC-01` through `SEC-15`).

---

## 7. Phase 2 Implemented Wire Contract & Transport Security Operations (2026-12-11)

- **Proto Tags Added (Zero Tag Reuse):**
  - `ClientMessages.proto`: `Authenticate { string sessionToken = 1; string displayName = 2; }`, `ClientMessage.payload.authenticate = 5`; `LoadGame` (tag `3`) and `RegisterGameConnection` (tag `2`) marked deprecated and rejected with `VIOLATED_POLICY (1008)`.
  - `ServerMessages.proto`: `LoginResponse.sessionToken = 3`, `LoginResponse.sessionId = 4`, `LoginResponse.displayName = 5`.
  - `ClientGameMessages.proto`: `AuthenticateGame { string sessionToken = 1; }`, `ClientGameMessage.payload.authenticate = 19`.
- **Reverse-Proxy TLS/WSS Termination (`D4` / `SEC-10` & `SEC-13`):**
  - Bind Jetty to loopback (`127.0.0.1:8080`) in production and terminate TLS 1.2+/WSS on `:443` via `nginx` or Caddy.
  - Forward `Upgrade`, `Connection: upgrade`, `Host`, `Origin`, `X-Real-IP`, and `X-Forwarded-Proto: https`; disable proxy buffering on WebSocket routes (`/profiles/`, `/games/`, `/ai/`, `/ai-vs-ai/`, `/drafts/`, `/tutorial/`).
  - Restrict `GET /health` at the reverse proxy to loopback/monitoring CIDRs (`allow 127.0.0.1; allow <monitoring-cidr>; deny all;`); `HealthHandler` also sets `Cache-Control: no-store` and `X-Content-Type-Options: nosniff`.
  - Default production origins include `https://omen.atalaymertileri.com`, `https://pseudohuman92.github.io`, and itch.io HTML5 embed CDNs (`https://html-classic.itch.zone`, `https://html.itch.zone`, `https://*.itch.zone`); override via `OMEN_ALLOWED_ORIGINS="..."` (supports exact origins and `https://*.domain.tld` subdomain wildcards) and optionally `OMEN_ALLOW_LOCALHOST_ORIGINS=false` in production (`OMEN_REQUIRE_ORIGIN=true` for browser-only deployments).
  - Client WebAssembly exports enforce `GameState.validate_server_url(...)`: `wss://` is required for all non-loopback hosts (`ws://` permitted only for `localhost`, `127.0.0.1`, `[::1]`, or `OMEN_TEST_PORT`).

