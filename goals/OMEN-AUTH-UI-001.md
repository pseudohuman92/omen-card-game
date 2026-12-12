# Goal: OMEN-AUTH-UI-001 — Dedicated Login Screen (Common Login Methods & Play as Guest)

- **Goal ID:** `OMEN-AUTH-UI-001`
- **Status:** `Approved / Queued (Wave 12D — Promoted P1 Account Entry)` (approved by user 2026-12-12)
- **Priority:** `P1`
- **Branch:** `work/omen-auth-ui-001`
- **Dependencies:** `OMEN-OPS-001` (done), `OMEN-UI-ASSETS-001` (done), `OMEN-NET-TERMINOLOGY-001`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Guides/docs/AUTH_LOGIN_DESIGN.md`
  - `Guides/README.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/Auth/`
  - `Client/src/MainMenu/`
  - `Client/src/GlobalScripts/`
  - `Client/project.godot`
  - `Client/tests/`
  - `Scripts/test_impact.py`
  - `goals/OMEN-AUTH-UI-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/{server,persistence}/`, or `Client/src/MainMenu/`.

## Scope & Standing Invariants

Deliver a polished, Dark Low Fantasy **Login Screen** as the unified entry experience into OMEN, supporting standard email/password authentication, common federated login methods (OAuth/OIDC seam), and one-click Guest play:

1. **Dedicated Login Screen UI (`Client/src/Auth/LoginScreen.{tscn,gd}`):**
   - Styled with `OMEN-UI-ASSETS-001` PNG 9-patch `StyleBoxTexture` plates, OMEN crest, and live `ThemeManager` support across `1920×1080`, `1280×720`, and compact mobile viewports.
   - **Auto-Resume & Sign-Out Flow:** Automatically resumes an existing valid session token (with a clean `"Signing in..."` state) into `MainMenu`, while `"Sign Out / Switch Account"` in `MainMenu` / `AccountPanel` revokes the token and returns cleanly to `LoginScreen`.
   - **Common Login Methods:**
     - **Email & Password** (*Sign In* and *Create Account* tabs, password visibility toggle, inline validation & clear error banners, Enter-to-submit, *"Remember Me"* toggle) wired directly to `OMEN-OPS-001`'s salted PBKDF2/Argon2 server auth & `DynamoDbProfileRepository`.
     - **Federated / Social Login Buttons** (**Google**, **Discord**, **GitHub**, **itch.io**) styled cleanly with provider icons, querying server-advertised enabled providers (`GetAuthProviders` / `/auth/providers`) so configured providers launch their OAuth flow cleanly while unconfigured providers display clear setup status without crashing or exposing secrets.
     - Prominent zero-friction **"Play as Guest"** button creating/resuming a guest session immediately (preserving seamless guest-to-registered account upgrade later without losing decks, rank, shards, or cosmetics).
2. **Server-Authoritative Pluggable OAuth / Provider Seam (`Server/`):**
   - Add additive protobuf messages (`GetAuthProviders`, `AuthenticateOAuth`; never reuse field tags; verify `Scripts/protocol_schema.py --check`) and a clean `OAuthProviderRegistry` configured strictly via environment variables (`OMEN_OAUTH_GOOGLE_CLIENT_ID`, `OMEN_OAUTH_DISCORD_CLIENT_ID`, `OMEN_OAUTH_GITHUB_CLIENT_ID`, `OMEN_OAUTH_ITCH_CLIENT_ID` — zero hardcoded credentials), with CSRF `state` verification, provider-to-`playerId` linking in `PlayerProfileRecord` / `OMEN-DB-001`, and a deterministic `OfflineMockOAuthProvider` for local JUnit & integration tests.
   - Document provider env-var setup cleanly in `Guides/docs/AUTH_LOGIN_DESIGN.md` (indexed in `Guides/README.md`).
3. **Verification:**
   - Server JUnit tests (email/password login, OAuth mock exchange + CSRF rejection + account linking, guest login + upgrade, logout revocation), `Scripts/protocol_schema.py --check`, Godot headless regressions (mapped in `Scripts/test_impact.py`), `integration:full`, and `xvfb-run -a` screenshots (`LoginScreen` desktop/720p/mobile) inspected via `view_file`.

## Acceptance Criteria

- [x] Dedicated Dark Low Fantasy `LoginScreen` offers Email/Password (*Sign In* / *Create Account*), common federated login buttons (*Google*, *Discord*, *GitHub*, *itch.io*), and a prominent *"Play as Guest"* button, with auto-resume for valid sessions and clean Sign-Out back to `LoginScreen`.
- [x] Server-authoritative pluggable `OAuthProviderRegistry` + additive proto (`GetAuthProviders`, `AuthenticateOAuth`) supports env-configured providers, CSRF `state` checks, `PlayerProfileRecord` linking, and zero hardcoded secrets (`Guides/docs/AUTH_LOGIN_DESIGN.md` indexed in `Guides/README.md`).
- [x] Full local verification passes (`protocol_schema.py --check`, Server JUnit, Client headless suites, `--port 0` integration, Python suites, and `xvfb-run -a` screenshots).

## Local Verification (2026-12-12)

- `python3 Scripts/protocol_schema.py --check` → PASS (exit 0)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py server` → PASS (`tests=1661, failures=0, errors=0, skipped=0`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --suite all` → PASS (`11/11` suites: `regression`, `menu_and_assets` incl. `suite_auth_login.gd`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py python` → PASS (`tests=120, failures=0, errors=0, skipped=1`)
- `python3 Scripts/run_backend_integration.py --root . --report /tmp/auth_ui_int.json --port 0 --scenario full` → PASS (`checks=146, failures=0`)
- `OMEN_LOGIN_SHOTS_DIR=/tmp/omen-login-screenshots xvfb-run -a -s "-screen 0 1920x1080x24" godot --path Client --rendering-driver opengl3 res://tests/login_ui_visual_check.tscn` → PASS (4/4 screenshots inspected via `view_file`: `login_01_desktop_1080p.png`, `login_02_desktop_720p_create.png`, `login_03_mobile_compact.png`, `login_04_auto_resume.png`)
