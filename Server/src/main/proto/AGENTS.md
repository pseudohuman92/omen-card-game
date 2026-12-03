# Shared Protocol Repository Guide

## Purpose and ownership

This repository defines the wire contract shared by the Visitor rules engine and Godot client. It is mounted as a Git submodule at `visitor-rules-engine/src/main/proto`. The schema files here are authoritative; the engine generates Java protocol classes from them, while the client mirrors the `.proto` files and generates GDScript classes.

## Schema files

- `Types.proto` — common enums and structured game/card state, including card properties.
- `ClientMessages.proto` — profile, queue, collection, and connection requests.
- `ServerMessages.proto` — login, new game/draft, and collection responses.
- `ClientGameMessages.proto` — in-match player actions and responses to prompts.
- `ServerGameMessages.proto` — game-state updates, decisions, combat assignments, and draft picks.

Keep messages focused on the direction and lifecycle they represent. Prefer existing property messages and `oneof` payloads over duplicating the same fields across the card model or message envelopes.

## Compatibility rules

- Treat field numbers as permanent wire identifiers. Never renumber or reuse a field number, even after removing a field; use `reserved` declarations when appropriate.
- Preserve enum numeric values. Add new values without changing existing meanings; keep a zero/default value where protobuf requires one.
- Review optional/repeated fields, `oneof` membership, defaults, and old-client/server behavior whenever a field changes.
- Avoid redundant copies of card-property state. Establish one authoritative representation and update both producers and consumers together.
- Do not edit generated Java or GDScript output in this repository; generated files belong to their consuming projects.

## Coordinated update workflow

1. Inspect status in this repository, the rules-engine superproject, and the client before editing.
2. Change the schema here and review every message that consumes the affected type.
3. In the rules engine, build so Maven regenerates the Java protocol classes, then update serialization/deserialization and server tests as needed.
4. Copy the matching `.proto` changes to `visitor-godot-client/src/proto`, regenerate affected GDScript with the protobuf addon as described in that directory’s `README.md`, and run `tools/sync_card_property_accessors.py` when card accessors are involved.
5. Check both sides for compatibility and serialization behavior. For requested integration verification, exercise a representative AI-vs-AI match and inspect state round-trips.
6. Commit schema changes in this repository first; then update and review the submodule pointer in the rules engine. Keep the client changes in its own repository.

## Review and safety

- Check all three worktrees and submodule pointers before and after protocol work. Do not discard unrelated changes.
- Run schema/build/integration checks only when the user asks for tests or verification.
- Do not commit or push unless explicitly requested.
- Keep changes limited to the wire contract; make generated outputs and application changes in their respective repositories.
