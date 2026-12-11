# Goal: OMEN-INFRA-001 — Java, Jetty, Maven & Protobuf Toolchain Modernization

- **Goal ID:** `OMEN-INFRA-001`
- **Status:** `Approved / Queued (Wave 9B — Last)`
- **Priority:** `P3`
- **Branch:** `work/omen-infra-001`
- **Dependencies:** `OMEN-QA-001` (done), `OMEN-PROTO-001` (done)
- **Recommended Quota Track:** `Orchestrator (Pro)` / `Claude Opus 5.5`
- **Declared Write Prefixes:**
  - `Server/pom.xml`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/test/java/`
  - `Scripts/protocol_schema.py`
  - `goals/OMEN-INFRA-001.md`
- **Conflicts With (Serialize):** Run last in Wave 9B after feature goals settle.

## Scope & Standing Invariants

Audit and cleanly modernize the `Server/pom.xml` build, compiler, test, and dependency baseline compatible with the offline Maven cache (`mvn -B -o`) and installed VM toolchain, while preserving 100% wire compatibility with `Client/src/proto/` and all existing WebSocket endpoints and tests.

## Acceptance Criteria

- [ ] Audit installed JDK/Maven/offline `.m2` cache capabilities and upgrade/clean `Server/pom.xml` plugins, compiler settings, and dependencies cleanly without breaking offline `-B -o` builds.
- [ ] Preserve 100% protobuf wire & `Scripts/protocol_schema.py --check` compatibility.
- [ ] Pass full local verification (`mvn -B -o test`, Client headless suites, `Scripts/run_backend_integration.py --port 0`, Python tests).
