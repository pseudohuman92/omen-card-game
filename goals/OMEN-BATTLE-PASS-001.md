# Goal: OMEN-BATTLE-PASS-001 — Seasonal Cosmetic Battle Pass System

- **Goal ID:** `OMEN-BATTLE-PASS-001`
- **Status:** `Approved / Queued (Wave 13C — Seasonal Battle Pass & Cosmetic Wildcards)` (approved by user 2026-12-12)
- **Priority:** `P2`
- **Branch:** `work/omen-battle-pass-001`
- **Dependencies:** `OMEN-STORE-001` (done), `OMEN-TEXTLESS-VARIANTS-001` (done), `OMEN-BOOSTER-OPENING-001`, `OMEN-PROGRESSION-001`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Declared Write Prefixes:**
  - `Guides/docs/PROGRESSION_AND_SEASONS_DESIGN.md`
  - `Server/src/main/proto/`
  - `Server/src/main/java/com/visitor/progression/`
  - `Server/src/main/java/com/visitor/store/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/main/java/com/visitor/persistence/`
  - `Server/src/test/java/com/visitor/`
  - `Client/src/proto/`
  - `Client/src/Progression/`
  - `Client/src/Store/`
  - `Client/src/MainMenu/`
  - `Client/tests/`
  - `goals/OMEN-BATTLE-PASS-001.md`
- **Conflicts With (Serialize):** Any goal editing `Server/src/main/proto/`, `Server/src/main/java/com/visitor/{progression,store,server,persistence}/`, or `Client/src/Progression/`.

## Scope & Standing Invariants

Implement a strictly **cosmetics-only** seasonal **Battle Pass** integrated with `OMEN-PROGRESSION-001`, `OMEN-STORE-001`, and `OMEN-BOOSTER-OPENING-001` (zero pay-to-win gameplay power):
1. **Server-Authoritative Battle Pass Engine & Persistence (`Server/`):**
   - Define a seasonal **30-tier (extensible to 50) Battle Pass** synchronized with `OMEN-PROGRESSION-001`'s active season (`seasonId`), featuring a **Free Track** (open to every player) and an optional **Premium Cosmetic Track** (unlockable with Omen Shards via `CosmeticStoreService` — immediately testable with guest `999,999` Omen Shards — retroactively unlocking all reached Premium tier rewards).
   - Award Battle Pass XP server-authoritatively from completed matches (Casual/Ranked/Bo3/Draft/Runs) and Daily/Weekly Quest completions.
   - Populate Free & Premium tracks with strictly cosmetic rewards: Omen Shards, **Cosmetic Wildcards** (exchangeable 1:1 for **any unowned card cosmetic** — alternate art, foil shader, textless frame, or 3D parallax upgrade), **Set-Specific Cosmetic Boosters** (`OMEN-BOOSTER-OPENING-001`), Card Backs, Character Avatars, Emotes, direct card variants, and seasonal titles/badges.
   - Persist player `cosmeticWildcardBalance` in `PlayerProfileRecord` / `OMEN-DB-001` and add server-authoritative `RedeemCosmeticWildcard` (atomically decrementing 1 wildcard and granting the chosen unowned card cosmetic; cleanly rejecting if balance is 0 or the target cosmetic is already owned so a wildcard can never be wasted).
   - Add additive protobuf messages (`GetBattlePass`, `UnlockPremiumBattlePass`, `ClaimBattlePassReward`, `ClaimAllBattlePassRewards`, `RedeemCosmeticWildcard`; never reuse field tags; verify `Scripts/protocol_schema.py --check`) backed by idempotent atomic persistence in `PlayerProfileRecord` / `OMEN-DB-001` (preventing double-claims).
2. **Dark Low Fantasy Battle Pass UI & Wildcard Redemption (`Client/src/Progression/` & `Client/src/Store/`):**
   - Build a PNG 9-patch `StyleBoxTexture`-skinned **Battle Pass** screen accessible from `MainMenu` / `Progression` / `Store`:
     - Season header with countdown, current Tier & XP progress bar, current **Cosmetic Wildcards** balance badge, and `"Unlock Premium Pass"` CTA (with Omen Shard price & confirmation).
     - Horizontally scrollable tier track showing Free & Premium reward cells per tier with locked / claimable (highlighted) / claimed states, live reward previews (`CardPreview` + foil/parallax shaders for card cosmetics), `"Claim"` per cell, and `"Claim All"` button.
     - Seamless jump into `BoosterOpeningScreen` when claiming a set-specific cosmetic booster reward, plus `"Redeem with Wildcard (1)"` option in `Store` and `CardVariantPickerModal` for any unowned card cosmetic whenever `cosmeticWildcardBalance > 0`.
3. **Offline/Preview Fallback & Local Verification:**
   - Support deterministic local preview state when offline so UI tests and visual checks run cleanly.
   - Verify with Server JUnit tests (XP progression, tier rollover, Premium retroactive unlock, idempotent claim guards, zero duplicate claims, Cosmetic Wildcard grant + 1:1 unowned card cosmetic redemption + already-owned/zero-balance rejection, season reset), Godot headless regressions, `Scripts/protocol_schema.py --check`, `integration:full`, and `xvfb-run -a` screenshots inspected via `view_file`.

## Acceptance Criteria

- [ ] Server-authoritative seasonal Battle Pass tracks XP from matches & quests across Free and Premium cosmetic tracks, supports retroactive Premium unlock via Omen Shards, persists idempotent reward claims (Shards, Cosmetic Wildcards, set-specific Cosmetic Boosters, card variants, backs, avatars, emotes, titles) in `OMEN-DB-001`, and allows redeeming 1 Cosmetic Wildcard for any unowned card cosmetic (rejecting already-owned/0-balance cleanly).
- [ ] Dark Low Fantasy Battle Pass screen renders Free/Premium tracks, XP bar, Cosmetic Wildcard balance, live cosmetic previews, `"Claim"` / `"Claim All"`, `"Unlock Premium Pass"`, and `"Redeem with Wildcard"` controls cleanly across `1920×1080` and `1280×720` (`xvfb-run -a` inspected).
- [ ] Full local verification passes (`protocol_schema.py --check`, Server JUnit, Client headless suites, `--port 0` integration, and Python suites).
