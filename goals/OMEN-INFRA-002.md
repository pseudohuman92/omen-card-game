# Goal: OMEN-INFRA-002 — Online Major Toolchain Migration: Jetty 12 EE10 (Jakarta), Java 21 LTS, Protobuf Plugin & JUnit 5

- **Goal ID:** `OMEN-INFRA-002`
- **Status:** `Approved / Queued (Wave 14C — Online Toolchain Pass)` (requested & approved by user 2026-12-11; tracks all deferred online upgrades from `Guides/docs/TOOLCHAIN_MODERNIZATION.md` §3)
- **Priority:** `P3`
- **Branch:** `work/omen-infra-002`
- **Dependencies:** `OMEN-INFRA-001` (done), `OMEN-ENGINE-005`
- **Recommended Quota Track:** `Orchestrator (Pro)`
- **Prerequisites / Gates:** Requires online Maven Central access (to download Jetty 12 / Jakarta / Protobuf plugin / JUnit 5 artifacts and re-warm `~/.m2/repository` for subsequent `-B -o` builds), confirmation that the production EC2 host runs OpenJDK 21 (`java -version`), and explicit user approval before modifying `Scripts/deploy-ec2.sh` if Jetty 12 CLI flags differ.
- **Declared Write Prefixes:**
  - `Server/pom.xml`
  - `Server/src/main/jetty/`
  - `Server/src/main/java/com/visitor/server/`
  - `Server/src/test/java/com/visitor/`
  - `Scripts/test_toolchain.py`
  - `Scripts/run_backend_integration.py`
  - `Guides/docs/TOOLCHAIN_MODERNIZATION.md`
  - `goals/OMEN-INFRA-002.md`
- **Conflicts With (Serialize):** Any goal editing `Server/pom.xml`, `Server/src/main/java/com/visitor/server/`, or `Scripts/run_backend_integration.py`. *(Never touch `Scripts/deploy-ec2.sh` without explicit user approval.)*

## Scope & Standing Invariants

Execute the four online major toolchain upgrades deferred from `OMEN-INFRA-001` (`Guides/docs/TOOLCHAIN_MODERNIZATION.md` §3) while preserving 100% protobuf wire compatibility with `Client/src/proto/` and deterministic offline (`mvn -B -o`) verification afterwards:

1. **Phase A — Jetty 9.4 (`javax.*`) → Jetty 12 EE10 (`jakarta.*`):**
   - Replace `javax:javaee-web-api:8.0.1` (`provided`) with `jakarta.servlet:jakarta.servlet-api:6.0+` and `jakarta.websocket:jakarta.websocket-api:2.1+` (`provided`).
   - Replace `org.eclipse.jetty:jetty-maven-plugin:9.4.36.v20210114` with `org.eclipse.jetty.ee10:jetty-ee10-maven-plugin:12.0.x` (ASM `9.7+`, unlocking Java 17/21 bytecode scanning).
   - Migrate `javax.websocket.*` / `javax.servlet.*` imports across `Server/src/main/java/com/visitor/server/*.java` and server tests to `jakarta.websocket.*` / `jakarta.servlet.*` (keeping JDK `javax.crypto.*` untouched).
   - Update `Server/src/main/jetty/jetty-wss.xml` for Jetty 12 connector/SSL schema and verify `mvn jetty:run -Djetty.http.port=...` compatibility with `Scripts/run_backend_integration.py` (and escalate if `Scripts/deploy-ec2.sh` needs any flag change).
2. **Phase B — Java 11 → Java 21 LTS (`<java.release>21</java.release>`):**
   - Bump `<java.release>11</java.release>` → `<java.release>21</java.release>` in `Server/pom.xml` (classfile major `65`) and update `Scripts/test_toolchain.py` + `ToolchainConfigurationTest.java` expectations.
3. **Phase C — Maintained Protobuf Maven Plugin:**
   - Replace unmaintained `com.github.os72:protoc-jar-maven-plugin:3.11.4` with a maintained plugin (`io.github.ascopes:protobuf-maven-plugin` or `org.xolstice.maven.plugins:protobuf-maven-plugin`) keeping `protobuf-java`, `protobuf-java-util`, and `protoc` locked to `${protobuf.version}` with zero wire changes (`Scripts/protocol_schema.py --check` green).
4. **Phase D — JUnit 5 (Jupiter) & Dependency Refreshes:**
   - Add `org.junit:junit-bom` + `junit-jupiter` + `junit-vintage-engine` under `maven-surefire-plugin:3.5.4` for zero-breakage JUnit 5 support alongside existing JUnit 4 suites.
   - Refresh `gson` (`2.8.9` → `2.11+`), `software.amazon.awssdk:bom` (`2.29.52` → latest 2.x), and `guava`, re-warm `~/.m2/repository` so `mvn -B -o test` and `mvn -B -o -DskipTests clean package` stay 100% offline-reproducible, and update `Guides/docs/TOOLCHAIN_MODERNIZATION.md`.

## Acceptance Criteria

- [ ] Server compiles cleanly on Java 21 LTS (`--release 21`, 0 compiler/deprecation warnings) and runs on Jetty 12 EE10 (`jakarta.websocket` / `jakarta.servlet`) with updated `jetty-wss.xml`.
- [ ] Maintained Protobuf Maven plugin generates identical wire-compatible Java classes (`Scripts/protocol_schema.py --check` and `run_quiet_tests.py protocol` pass).
- [ ] JUnit 5 (`junit-jupiter` + `junit-vintage-engine`) and refreshed `gson` / AWS SDK / `guava` dependencies work cleanly offline (`mvn -B -o test` and `mvn -B -o -DskipTests clean package` pass after cache warm).
- [ ] Full local verification passes (`mvn -B -o test`, `Scripts/run_backend_integration.py --port 0 --scenario full`, Client headless suites, and Python tests incl. updated `Scripts/test_toolchain.py`).
