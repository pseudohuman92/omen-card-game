# OMEN Dedicated Login Screen & Pluggable OAuth Seam (`OMEN-AUTH-UI-001`)

This document specifies OMEN's dedicated Dark Low Fantasy entry experience (`Client/src/Auth/LoginScreen.{tscn,gd}`), session auto-resume & sign-out contract, and the server-authoritative pluggable OAuth / OIDC provider seam (`OAuthProviderRegistry`, `OfflineMockOAuthProvider`, `GameServer`, `GeneralEndpoint`, and `PlayerProfileRecord`).

## 1. Entry & Session Lifecycle

1. **Application Entry (`Client/project.godot`):**
   - `run/main_scene` points to `res://src/Auth/LoginScreen.tscn`.
   - On startup, `LoginScreen` inspects `AccountStateStore.load_saved_session()` (`user://auth_session.cfg`).
2. **Auto-Resume Flow:**
   - When a saved `session_token` is present (saved when *"Remember me on this device"* is checked), `LoginScreen` immediately enters a clean `"Signing in..."` state (with a `"SWITCH ACCOUNT"` escape hatch), opens a profile WebSocket, and sends `Authenticate(sessionToken)`.
   - On valid `LoginResponse`, the client transitions seamlessly into `MainMenu.tscn`.
   - If the token was revoked, expired, or the server rejects it, `LoginScreen` clears the stale saved session and reveals the login form with a clear status banner.
3. **Sign-Out / Switch Account:**
   - Clicking **"SIGN OUT / SWITCH ACCOUNT"** in `MainMenu` → `AccountPanel` sends `Logout(all_devices)` to the server, revoking the current device token (or all tokens for that player when *"Revoke all devices"* is checked), clears `AccountStateStore` and `user://auth_session.cfg`, and returns cleanly to `LoginScreen.tscn`.

## 2. Supported Login Methods

- **Email & Password:**
  - *Sign In* and *Create Account* tabs, optional Display Name on registration, password visibility toggle (`SHOW`/`HIDE`), inline validation, Enter-to-submit, *"Remember me"* toggle, and clear error banners.
  - Backed directly by `OMEN-OPS-001`'s salted PBKDF2-HMAC-SHA256 `PasswordHasher`, failed-login throttling, and `ProfileRepository` (`InMemoryPersistenceProvider` / `DynamoDbProfileRepository`).
- **Federated / Social Login (`Google`, `Discord`, `GitHub`, `itch.io`):**
  - `LoginScreen` queries `GetAuthProviders` over the pre-auth profile socket.
  - Enabled providers return a fresh single-use cryptographic CSRF `state` token and provider `authorization_url`.
  - Unconfigured providers remain visible with `enabled = false` and a clear server-supplied setup message without crashing or exposing any secrets.
- **Play as Guest (Zero-Friction):**
  - Prominent one-click **"PLAY AS GUEST"** button creates or resumes a guest session immediately.
  - Guest players can upgrade later to Email & Password or link a federated OAuth provider onto their existing `playerId` without losing decks, rank, shards, or cosmetics.

## 3. Protocol Contract (Additive Protobuf)

- `ClientMessages.proto`:
  - `GetAuthProviders` (`ClientMessage.payload` tag `27`) — allowed before authentication on `GeneralEndpoint` without closing the socket.
  - `AuthenticateOAuth` (`ClientMessage.payload` tag `28`) — carries `provider_id`, `authorization_code`, `state`, `redirect_uri`, and optional `display_name`. Allowed both pre-auth (sign-in / create account) and post-auth (link provider to current session).
- `ServerMessages.proto`:
  - `AuthProviderInfoP` + `AuthProvidersResponse` (`ServerMessage.payload` tag `17`) — advertises all providers, their `enabled` state, fresh `state` + `authorization_url` when enabled, and `status_message`.
  - `LoginResponse.linked_providers` (tag `20`) and `AccountResponse.linked_providers` (tag `8`) — report linked OAuth provider IDs for the authenticated player.

## 4. Server Environment Variable Configuration (Zero Hardcoded Secrets)

`OAuthProviderRegistry` reads provider configuration **strictly from environment variables** at server startup. Zero client IDs or client secrets are hardcoded in source control.

| Provider | Provider ID | Environment Variable | Authorize Endpoint |
| --- | --- | --- | --- |
| Google | `google` | `OMEN_OAUTH_GOOGLE_CLIENT_ID` | `https://accounts.google.com/o/oauth2/v2/auth` |
| Discord | `discord` | `OMEN_OAUTH_DISCORD_CLIENT_ID` | `https://discord.com/oauth2/authorize` |
| GitHub | `github` | `OMEN_OAUTH_GITHUB_CLIENT_ID` | `https://github.com/login/oauth/authorize` |
| itch.io | `itch` | `OMEN_OAUTH_ITCH_CLIENT_ID` | `https://itch.io/user/oauth` |

Optional environment variables:
- `OMEN_OAUTH_REDIRECT_URI` — overrides the default callback URL (`https://omen.atalaymertileri.com/auth/callback`).
- `OMEN_OAUTH_OFFLINE_MOCK` — set to `true` **only** in isolated local test environments to enable deterministic `OfflineMockOAuthProvider` instances (never enabled by default).

## 5. Security & Account-Linking Rules

- **CSRF `state` Validation:** Every `AuthProvidersResponse` issues a 256-bit `SecureRandom` URL-safe `state` token bound to `(providerId, expiresAtEpochMs)` with a 10-minute TTL and bounded in-memory capacity (`4096`). `consumeAndValidateState` is single-use and atomic; missing, expired, replayed, or provider-mismatched states are rejected.
- **Provider-to-`playerId` Linking (`PlayerProfileRecord`):**
  - Persisted as `linkedOAuthAccounts` (`Map<String, String>` mapping `providerId -> providerSubjectId`) in both `InMemoryPersistenceProvider` and `DynamoDbProfileRepository`.
  - Linking resolution order on `AuthenticateOAuth`:
    1. Existing `(providerId, subjectId)` match → sign into that existing `playerId`.
    2. Authenticated session (`currentSessionId != null`) → link provider onto the active guest or registered profile, preserving all decks, rank, shards, and cosmetics.
    3. Verified provider email matches an existing profile → link provider onto that existing profile.
    4. Otherwise → create a new `playerId` and link the provider.
  - Attempting to link a `(providerId, subjectId)` already owned by a different `playerId` is rejected with an error.
