# Goal: OMEN-SOCIAL-002 — Friends List, Online Presence & Direct Challenge

- **Goal ID:** `OMEN-SOCIAL-002`
- **Status:** `Approved / Queued (Wave 13D — Friends List, Presence & Direct Challenge)` (approved by user 2026-12-11)
- **Priority:** `P2`
- **Branch:** `work/omen-social-002`
- **Dependencies:** `OMEN-SOCIAL-001` (done), `OMEN-OPS-001` (done), `OMEN-UI-ASSETS-001` (done), `OMEN-BATTLE-PASS-001`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Guides/docs/SOCIAL_FRIENDS_DESIGN.md`
  - `Guides/README.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/MainMenu/`
  - `Client/src/GameBoard/`
  - `Client/tests/`
  - `goals/OMEN-SOCIAL-002.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/{server,persistence}/`, or `Client/src/MainMenu/`.

## Scope & Standing Invariants

Extend `OMEN-SOCIAL-001`'s private lobby & spectator foundation with a full server-authoritative **Friends List, Live Presence, and One-Click Direct Challenge** system:

1. **Friends Graph & Persistence (`Server/` + `OMEN-DB-001`):**
   - Server-authoritative `FriendsService` persisted via `PlayerProfileRecord` (`InMemoryPersistenceProvider` + `DynamoDbProfileRepository`): send friend request by display name / friend code, accept/decline/cancel pending requests, remove friend, and block/unblock (preventing spam requests & direct challenges from blocked accounts).
   - Strict rate-limiting and bounded friend/pending list caps (`<= 100` friends, `<= 25` pending requests) with zero PII exposure.
2. **Live Presence & Direct Challenge (`GameServer` + `PrivateLobbyManager`):**
   - Push real-time presence transitions (`OFFLINE`, `ONLINE`, `IN_QUEUE`, `IN_MATCH`, `IN_DRAFT`) only to mutually accepted friends.
   - **Direct Challenge:** Challenge an online friend directly (selecting Format: Constructed Bo1/Bo3 or Draft, deck/sideboard, and `allowSpectators`); target receives a live non-blocking incoming challenge toast with `Accept` (with deck picker for Constructed) / `Decline` / automatic TTL expiry (`60s`); accepting seamlessly launches a private match via `PrivateLobbyManager` without touching public queues or Ranked MMR.
   - **One-Click Spectate Friend:** If a friend is `IN_MATCH` with `allowSpectators == true`, expose a `Spectate` button directly in the Friends Drawer reusing `OMEN-SOCIAL-001`'s zero-leak `/spectate/{gameID}` flow.
3. **Additive Protocol & Dark Low Fantasy Client UI (`Server/src/main/proto/` + `Client/`):**
   - Add additive protobuf messages (`GetFriendsList`, `SendFriendRequest`, `RespondFriendRequest`, `RemoveFriend`, `SendDirectChallenge`, `RespondDirectChallenge`, `FriendsListResponse`, `FriendPresenceUpdate`, `IncomingChallengeNotification`) without reusing tags (`Scripts/protocol_schema.py --generate` & `--check`).
   - Build a Dark Low Fantasy PNG-framed **Friends Drawer** accessible from `MainMenu` (with online count badge, search/add by name or code, pending requests tab, friend presence pills, `Challenge` & `Spectate` buttons) plus a global incoming-challenge notification toast (`ThemeManager` + `MotionTokens` + Reduced Motion aware).

## Acceptance Criteria

- [ ] Friend requests, accept/decline, remove, block, and live presence (`ONLINE`/`IN_MATCH`/`OFFLINE`) persist cleanly in `InMemory` + `DynamoDB` and are covered by Server JUnit tests.
- [ ] Direct Challenge (Bo1/Bo3/Draft) launches a private match cleanly without altering public queues or Ranked MMR, rejects blocked/offline/busy targets, expires cleanly after `60s`, and supports one-click friend spectating when permitted.
- [ ] Additive protobuf messages pass `Scripts/protocol_schema.py --check`; Friends Drawer & Incoming Challenge toast verified via headless Godot tests and `xvfb-run -a` screenshots inspected locally via `view_file`.
- [ ] Full local verification passes (`mvn -B -o test`, Client headless suites, `Scripts/run_backend_integration.py --port 0`, Python tests incl. `Guides/README.md` indexing).
