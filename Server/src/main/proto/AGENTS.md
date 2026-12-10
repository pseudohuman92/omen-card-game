# Shared Protocol Repository Guide

## Purpose and ownership

This directory defines the wire contract shared by the OMEN rules engine and Godot client. Its schemas are tracked directly in the OMEN repository, not mounted as a Git submodule. The server generates Java protocol classes from these files; the client generates GDScript from the same authoritative files.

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

1. Inspect OMEN repository status and current branch before editing.
2. Change authoritative schemas here and review every consumer of affected types.
3. Run the server Maven build to regenerate Java classes and update server tests as needed.
4. Regenerate GDScript from this directory with `python3 Scripts/protocol_schema.py --generate`, including the card accessor synchronization.
5. Check both consumers for compatibility and serialization behavior; verify a representative AI-vs-AI match when integration verification is requested.
6. Commit schema and generated-binding changes together in OMEN; no separate protocol submodule publication is required.

## Review and safety

- Check the OMEN worktree and affected schema/generated files before and after protocol work. Do not discard unrelated changes.
- Run local schema, build, and affected server/client regression checks during approved implementation or when requested, and act directly according to their results.
- Follow the root autonomous implementation policy for dedicated per-goal branches, scoped commits, and guarded pushes; otherwise require explicit approval.
- Keep schema edits focused on the wire contract and update generated bindings and consumers coherently in the same repository.
