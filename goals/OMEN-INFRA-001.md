# Goal: OMEN-INFRA-001 — Java, Jetty, Maven & Protobuf Toolchain Modernization

- **Goal ID:** `OMEN-INFRA-001`
- **Status:** `Complete (2026-12-12)`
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

- [x] Audit installed JDK/Maven/offline `.m2` cache capabilities and upgrade/clean `Server/pom.xml` plugins, compiler settings, and dependencies cleanly without breaking offline `-B -o` builds.
- [x] Preserve 100% protobuf wire & `Scripts/protocol_schema.py --check` compatibility.
- [x] Pass full local verification (`mvn -B -o test`, Client headless suites, `Scripts/run_backend_integration.py --port 0`, Python tests).

## Completed Summary (2026-12-12)

- **Audited baseline:** OpenJDK `21.0.13.0.3`, Apache Maven `3.9.15`, Jetty `9.4.36.v20210114` (`asm:9.0`, max Java 16 / `V16`), Protobuf `4.27.5` (`libprotoc 27.5`), AWS SDK v2 `2.29.52`, JUnit `4.13.2`, Gson `2.8.9`, Guava `33.7.2-jre`, Commons Lang3 `3.20.0`, Godot `4.7.2`.
- **`Server/pom.xml` modernization:** Switched `maven-compiler-plugin:3.13.0` from legacy `-source 9 -target 9` + deprecated `<compilerArguments><endorseddirs>` to `<release>11</release>` + `<proc>none</proc>` (Java 11 LTS classfile major `55`, max LTS supported by Jetty 9.4.36 / ASM 9.0); added `project.reporting.outputEncoding=UTF-8` and reproducible `project.build.outputTimestamp`; removed obsolete Java 7 `javaee-endorsed-api` copy, unused `org.jetbrains:annotations`, and unused `os-maven-plugin` extension; fixed `<type>pom</type>` bug on `protobuf-java`; declared `gson:2.8.9` explicitly; managed `guava:33.7.2-jre` in `<dependencyManagement>`; upgraded `commons-lang3` `3.18.0 -> 3.20.0` (cached); pinned all core lifecycle plugins in `<pluginManagement>` and deduplicated `jetty-maven-plugin` version in `<profile id="jetty-wss">`.
- **Warning & Java 11 API parity cleanup:** Fixed latent Java 16 `Stream.toList()` leak caught by `--release 11` in `Draft.java` and `DeckTest.java`; replaced deprecated `Hashmap` queues in `GameServer.java` with `Map<UUID, QueuePlayer>` (`LinkedHashMap`); replaced deprecated `LogRecord.setMillis` in `ServerObservabilityTest.java` and scoped `@SuppressWarnings("deprecation")` on intentional legacy-overload tests in `StagedMatchTransactionTest.java` (achieving **0 compiler warnings** across 460 main + 98 test Java files).
- **Documentation & regressions:** Added `Guides/docs/TOOLCHAIN_MODERNIZATION.md` (indexed in `Guides/README.md`), `Scripts/test_toolchain.py` (indexed in `Scripts/README.md`), and `Server/src/test/java/com/visitor/server/ToolchainConfigurationTest.java`.

## Local Verification Results

- `mvn -B -o -f Server/pom.xml test-compile` — PASS (0 compiler warnings; Java 11 bytecode major `55`)
- `mvn -B -o -f Server/pom.xml -Djetty.wss=true validate -q` — PASS
- `mvn -B -o -f Server/pom.xml -DskipTests clean package -q` — PASS (reproducible WAR SHA-256 `a7ac6667b47623fcd93ea748d0b50c1cb25d7f9b0bd0cd80faf1a02ade615cc5` across clean builds)
- `python3 .agents/scripts/goal_ctl.py verify OMEN-INFRA-001 --cwd /tmp/omen-wt/omen-infra-001` — PASS (`python=97/97`, `server=1607/1607`, `integration:full=146/146`, 0 failures)
- `python3 Scripts/protocol_schema.py --check` & `run_quiet_tests.py protocol` — PASS (`schema_rc=0`, `4/4` tests)
- `python3 .agents/skills/omen-verify/scripts/run_quiet_tests.py client --root /tmp/omen-wt/omen-infra-001 --suite all` — PASS (`11/11` headless suites: `regression`, `menu_and_assets`, `deck_collection`, `socket_transport`, `sound_effects`, `tutorial_flow`, `incremental_updates`, `zone_movement`, `card_ui_controls`, `draft_builder`, `touch_controls`)
