# Rules Engine Repository Guide

## Project overview

This is the Java server and rules engine for Visitor. It is a Maven WAR project (`com.ccg:Visitor`) targeting Java 9, with JUnit 4 tests and Jetty endpoints. The protobuf schema is maintained in the `src/main/proto` Git submodule; Maven generates Java protocol classes during the build.

## Source layout

- `src/main/java/com/visitor/card/` — base card model, card containers, card properties, and card types.
- `src/main/java/com/visitor/game/` — players, decks, match execution, AI strategy, draft, events, clocks, and pending choices.
- `src/main/java/com/visitor/game/parts/` — game rules organized into parts/layers.
- `src/main/java/com/visitor/server/` — WebSocket endpoints, queues, and server coordination.
- `src/main/java/com/visitor/sets/` — card definitions, grouped into `base`, `test`, and `token` sets.
- `src/main/java/com/visitor/helpers/` — shared utility code.
- `src/main/proto/` — protocol schema submodule. Read its `AGENTS.md` before schema work.
- `src/test/java/com/visitor/` — rules, AI, draft, legality, ordering, routing, and serialization tests.
- `docs/` — rules-engine guide, match execution notes, and implementation plans.
- `scripts/deploy-ec2.sh` — release deployment helper; deployment is an external operation and must only be run when requested.

Cards are referenced by set-qualified IDs such as `base.CardName`. Keep set identifiers and catalog registration consistent with client decklists and card art paths.

## Card implementation

- After implementing all requested new cards, test them for correct behavior.
- Ask the user for rule or implementation clarification when necessary.
- Reuse existing server features and keep changes minimal where possible.
- When new functionality is needed, make it general purpose and reusable for future cards rather than specific to the current change.

## Rules and concurrency invariants

- Keep game mutations serialized per match through the existing `MatchExecutor`/server coordination path. Do not mutate a live match from an unrelated thread or bypass the match queue.
- Preserve the existing rules-part/effect ordering model. When changing resolution, make ordering explicit and keep legality checks in the authoritative server path.
- Keep AI decisions legal under the same rules as human actions. `AiStrategy` covers match decisions; `DraftAi` handles draft picks and color/deck planning.
- Keep card-property behavior in the appropriate property classes (`card/properties`) instead of adding unrelated state to `Card` or duplicating derived fields.
- Serialization must include the property data required by the client while maintaining stable card identity, zones, and targets.

## Protocol workflow

The protocol submodule is the shared schema source of truth. Make schema changes in that repository, preserve all existing field tags, regenerate Java through Maven, and coordinate corresponding copies/generated GDScript in `visitor-godot-client/src/proto`. Never reuse a removed protobuf field number. When a submodule commit changes, update the engine’s submodule pointer deliberately and review both repository statuses.

## Build, run, and tests

- Build/package: `mvn install`
- Run unit tests: `mvn test`
- Run local HTTP/WebSocket server: `mvn jetty:run`
- Optional local WSS profile: see the root `README.md`; provide keystore settings at runtime and never commit keystores/passwords.
- Deployment instructions and rollback behavior are documented in `README.md`; use `scripts/deploy-ec2.sh --help` before a requested deployment.

Useful test areas include `DeckTest`, `CardCatalogTest`, `DraftAiTest`, `NewCardsIntegrationTest`, `ClientActionLegalityTest`, `EffectOrderingTest`, `ZoneAndDeckRoutingTest`, and `MatchSerializationTest`. Run tests when the user asks for tests or verification, or when implementing new cards. Do not deploy or alter a remote service as part of local verification.

## Change discipline

- Inspect `git status` and the submodule status before editing; preserve work already present.
- This project commonly uses the `work` branch for development. Follow the current branch and user direction; do not silently switch branches or merge.
- Keep rules changes focused and include server-side legality and serialization implications in review.
- Follow the root autonomous implementation policy for scoped commits and pushes; otherwise require explicit approval.
- Add and run relevant tests during approved implementation or when requested; report commands and results.
