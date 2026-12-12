# OMEN — Java, Jetty, Maven & Protobuf Toolchain Modernization (`OMEN-INFRA-001`)

This document records the audited local/offline toolchain baseline for `Server/` (`com.ccg:Visitor`), the safe offline-compatible modernizations completed in `OMEN-INFRA-001`, and the step-by-step online migration checklist for future major runtime/container jumps.

## 1. Audited Toolchain Baseline (2026-12-12)

| Component | Audited Version / Artifact | Notes & Compatibility Constraint |
| --- | --- | --- |
| **JDK** | OpenJDK `21.0.13.0.3` (`javac 21.0.13.0.3`, `/usr/lib/jvm/java-21-openjdk-amd64`) | Compiles with `--release 11` for Jetty 9.4 + JDK 11/17/21 compatibility |
| **Apache Maven** | `3.9.15` (`/usr/share/maven`) | Offline (`-B -o`) verification supported once lifecycle plugins are cached in `~/.m2/repository` |
| **Bytecode Target** | Java `11` LTS (`<release>11</release>`, classfile major `55`) | Highest LTS supported by Jetty `9.4.36` / ASM `9.0` (ceiling: Java 16 / `V16` major `60`) |
| **Jetty** | `org.eclipse.jetty:jetty-maven-plugin:9.4.36.v20210114` | Uses `javax.websocket` 1.0 & `javax.servlet` 3.1 (`jetty-annotations` depends on `org.ow2.asm:asm{,-commons,-tree,-analysis}:9.0`) |
| **Java EE Web API** | `javax:javaee-web-api:8.0.1` (`provided`) | Compile-time API for `javax.servlet.*` and `javax.websocket.*` endpoints |
| **Protobuf (Java)** | `com.google.protobuf:protobuf-java:4.27.5` & `protobuf-java-util:4.27.5` | Generated during `generate-sources` via `protoc-jar-maven-plugin:3.11.4` (`com.google.protobuf:protoc:4.27.5`, `libprotoc 27.5`) |
| **Protobuf (System / Client)** | System `libprotoc 3.21.12`; Godot `4.7.2` `Scripts/protocol_schema.py` | Authoritative schemas live strictly in `Server/src/main/proto/`; zero wire changes |
| **AWS SDK v2** | `software.amazon.awssdk:bom:2.29.52` (`dynamodb`, `url-connection-client`) | `netty-nio-client` and `apache-client` excluded for minimal WAR footprint |
| **Gson** | `com.google.code.gson:gson:2.8.9` | Explicitly declared (used directly by `SimulationReport`, `MatchRecorder`, `MatchReplayVerifier`, and tests) |
| **Guava** | `com.google.guava:guava:33.7.2-jre` | Pinned in `<dependencyManagement>` to override `protobuf-java-util`'s older transitive `32.0.1-jre` |
| **Commons Lang3** | `org.apache.commons:commons-lang3:3.20.0` | Upgraded from `3.18.0` using the cached `.m2` artifact (`TriConsumer`, `ExceptionUtils`) |
| **JUnit** | `junit:junit:4.13.2` (`test`) | Executed by `maven-surefire-plugin:3.5.4` |
| **Core Maven Plugins** | `clean:3.2.0`, `resources:3.4.0`, `compiler:3.13.0`, `surefire:3.5.4`, `war:3.4.0` | Explicitly pinned in `<pluginManagement>` for deterministic builds |

## 2. Offline-Safe Modernizations Completed in `OMEN-INFRA-001`

1. **Compiler & Reproducible Build Modernization (`Server/pom.xml`):**
   - Upgraded `maven-compiler-plugin:3.13.0` from EOL `<source>9</source><target>9</target>` + deprecated `<compilerArguments><endorseddirs>` to `<release>11</release>` and `<proc>none</proc>`, eliminating both the deprecated `compilerArguments` warning and the JDK 21 `system modules path not set in conjunction with -source 9` warning.
   - Removed the obsolete Java 7/8 `endorsed.dir` property and `maven-dependency-plugin` `validate`-phase copy of `javax:javaee-endorsed-api:7.0` (the Java endorsed standards override mechanism was removed in JDK 9).
   - Added `<project.reporting.outputEncoding>UTF-8</project.reporting.outputEncoding>` alongside `<project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>`, plus `<project.build.outputTimestamp>` for reproducible WAR archives under `maven-war-plugin:3.4.0`.
2. **Dependency & Plugin Hygiene (`Server/pom.xml`):**
   - Fixed the erroneous `<type>pom</type>` on `com.google.protobuf:protobuf-java` so the JAR is declared directly and shares `${protobuf.version}` across `protobuf-java`, `protobuf-java-util`, and `protoc-jar-maven-plugin`.
   - Explicitly declared `com.google.code.gson:gson:2.8.9` instead of relying on transitive resolution through `protobuf-java-util`.
   - Moved `com.google.guava:guava:33.7.2-jre` into `<dependencyManagement>` so it pins `protobuf-java-util`'s transitive Guava cleanly without declaring an unused direct compile dependency.
   - Upgraded `org.apache.commons:commons-lang3` from `3.18.0` to `3.20.0` (already cached in `~/.m2/repository`).
   - Removed unused `org.jetbrains:annotations:20.1.0` (zero usages across `Server/src/`) and unused `kr.motd.maven:os-maven-plugin:1.7.1` build extension (`protoc-jar-maven-plugin` performs its own platform detection).
   - Centralized all dependency/plugin versions in `<properties>` and `<pluginManagement>`, removing the duplicated `jetty-maven-plugin` version declaration inside `<profile id="jetty-wss">`.
3. **Java 11 API Parity & Deprecation Warning Cleanup (`Server/src/`):**
   - Switching from `-source 9 -target 9` (which linked against JDK 21's boot classpath without `--release`) to `--release 11` immediately caught a latent Java 16 `Stream.toList()` leak in `Draft.java` (and `DeckTest.java`); replaced with Java 10+ `Collectors.toUnmodifiableList()` / `Collectors.toList()` so compiled bytecode runs safely on genuine JDK 11 as well as JDK 17/21.
   - Replaced the deprecated `com.visitor.helpers.Hashmap` fields (`P2DraftGameQueue`, `P2Bo3DraftGameQueue`) in `GameServer.java` with standard `Map<UUID, QueuePlayer>` backed by `LinkedHashMap` (and removed an unused `Hashmap` import in `Draft.java`), achieving zero deprecation warnings across main Java sources.
   - Replaced deprecated `LogRecord.setMillis(long)` with `LogRecord.setInstant(Instant.ofEpochMilli(...))` in `ServerObservabilityTest.java`, and scoped `@SuppressWarnings("deprecation")` strictly to the three test methods in `StagedMatchTransactionTest.java` that intentionally verify the legacy deprecated `commit(Validator, Publisher)` overload.
4. **Deployment & Wire Compatibility Preserved:**
   - Zero changes to `Server/src/main/proto/*.proto`, `Client/src/proto/*.gd`, or `Scripts/deploy-ec2.sh`.
   - `mvn -B -o test`, `mvn -B -o -DskipTests clean package`, `mvn -B -ntp -DskipTests -Djetty.http.port=<port> jetty:run`, `Scripts/protocol_schema.py --check`, and `Scripts/run_backend_integration.py --port 0 --scenario full` remain 100% compatible.

## 3. Online Migration Checklist for Future Major Jumps

The major upgrades below require online Maven Central downloads and coordinated API/deployment migration (intentionally deferred from `OMEN-INFRA-001` to keep offline builds and `Scripts/deploy-ec2.sh` untouched):

### Phase A — Jetty 9.4 (`javax.*`) -> Jetty 12 EE10 (`jakarta.*`)
- [ ] Replace `javax:javaee-web-api:8.0.1` (`provided`) with `jakarta.servlet:jakarta.servlet-api:6.0+` and `jakarta.websocket:jakarta.websocket-api:2.1+` (`provided`).
- [ ] Replace `org.eclipse.jetty:jetty-maven-plugin:9.4.36.v20210114` with `org.eclipse.jetty.ee10:jetty-ee10-maven-plugin:12.0.x` (brings ASM `9.7+`, unlocking Java 17/21 bytecode scanning).
- [ ] Migrate imports across the 13 `Server/src/main/java/com/visitor/server/*.java` and test files from `javax.websocket.*` / `javax.servlet.*` to `jakarta.websocket.*` / `jakarta.servlet.*` (note: `javax.crypto.*` stays in the JDK standard library!).
- [ ] Update `Server/src/main/jetty/jetty-wss.xml` for Jetty 12 class/config schema (`org.eclipse.jetty.server.ServerConnector`, `SslContextFactory$Server`, HTTP/TLS connector configuration).
- [ ] Verify `Scripts/deploy-ec2.sh` (explicit user approval required before modifying deploy scripts!) and `Scripts/run_backend_integration.py` `mvn jetty:run -Djetty.http.port=...` goal/property flags against `jetty-ee10-maven-plugin`.

### Phase B — Java 11 -> Java 21 LTS (`<release>21</release>`)
- [ ] Prerequisite: Phase A complete (Jetty 12 / ASM `9.5+`) and confirm production EC2 instance runs OpenJDK 21 (`java -version`).
- [ ] Bump `<java.release>11</java.release>` -> `<java.release>21</java.release>` in `Server/pom.xml`.
- [ ] Re-run full `mvn -B -o test`, `mvn -B -o -DskipTests clean package`, and `Scripts/run_backend_integration.py --port 0 --scenario full`.

### Phase C — Protobuf Plugin & Runtime Maintenance
- [ ] Evaluate replacing `com.github.os72:protoc-jar-maven-plugin:3.11.4` (unmaintained) with `io.github.ascopes:protobuf-maven-plugin` or `org.xolstice.maven.plugins:protobuf-maven-plugin`.
- [ ] Keep `protobuf-java`, `protobuf-java-util`, and `protoc` versions locked via `${protobuf.version}` and verify binary wire round-trip compatibility with Godot's `Client/addons/protobuf/protobuf_cmdln.gd` via `Scripts/protocol_schema.py --check` + `Scripts/run_backend_integration.py --port 0 --scenario full`.

### Phase D — JUnit 4 -> JUnit 5 (Jupiter) & Routine Dependency Refreshes
- [ ] Introduce `org.junit:junit-bom` + `junit-jupiter` + `junit-vintage-engine` under `maven-surefire-plugin:3.5.4` for incremental zero-breakage test migration across the `Server/src/test/java/` suite.
- [ ] Refresh `com.google.code.gson:gson` (`2.8.9` -> `2.11+`), `software.amazon.awssdk:bom` (`2.29.52` -> latest 2.x), and `com.google.guava:guava` in dedicated online maintenance passes, re-warming `~/.m2/repository` afterwards so `-B -o` builds remain deterministic.
