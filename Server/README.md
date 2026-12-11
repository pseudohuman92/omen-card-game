# OMEN — Rules Engine & Server

This directory contains OMEN's authoritative Java rules engine and WebSocket server (preserving the legacy `com.visitor.*` package namespace and `com.ccg:Visitor` Maven artifact coordinates).

For architecture, match execution, and protocol details, see [OMEN_Implementation_Guide.md](../Guides/Implementation/OMEN_Implementation_Guide.md), [RULES_ENGINE_GUIDE.md](../Guides/docs/RULES_ENGINE_GUIDE.md), and [MATCH_EXECUTION.md](../Guides/docs/MATCH_EXECUTION.md).

## Requirements

- **Java** (JDK 11+ / 21; `pom.xml` targets Java 9 bytecode)
- **Apache Maven** (`mvn`; downloads and runs `protoc` automatically during protobuf source generation — no separate global `protoc` installation is required for Java builds)

## Build, Test & Run Locally

From `Server/` (or with `-f Server/pom.xml` from the repository root):

```sh
# Compile and run the full JUnit test suite (offline mode once dependencies are cached)
mvn -B -o test

# Package the WAR
mvn -B -o package

# Start the local Jetty WebSocket server on http://localhost:8080
mvn jetty:run
```

Stop a running server with `<CTRL+C>` or `mvn jetty:stop` (if started in the background).

### Protocol Regeneration

Authoritative `.proto` schemas live in [`Server/src/main/proto/`](src/main/proto/README.md). After editing a `.proto` file:

1. Regenerate Java sources via `mvn -B -o test-compile` in `Server/`.
2. Regenerate Godot GDScript bindings from the repository root:
   ```sh
   python3 Scripts/protocol_schema.py --generate
   python3 Scripts/protocol_schema.py --check
   ```

## Local Secure WebSockets (`wss://`)

The WebSocket endpoints are transport-neutral and can run over either `ws` or `wss`. The default `mvn jetty:run` setup is HTTP-only for local development. To enable Jetty's optional HTTPS connector alongside HTTP, supply a PKCS12 keystore at runtime with `-Djetty.wss=true`:

```sh
mvn jetty:run \
  -Djetty.wss=true \
  -Djetty.ssl.keystore=/absolute/path/to/omen.p12 \
  -Djetty.ssl.password='<keystore-password>'
```

This serves the same WebSocket endpoints over `ws://localhost:8080` and `wss://localhost:8443`. Override the ports with `-Djetty.http.port=...` and `-Djetty.ssl.port=...`. Never commit keystores or passwords. A browser must trust the certificate and its hostname must match the certificate.

In production, TLS is typically terminated by a reverse proxy in front of the WAR forwarding WebSocket upgrade requests to the server.

## EC2 Deployment Helper

Deployment is handled manually via `Scripts/deploy-ec2.sh` from the repository root (never run deployments without explicit approval):

```sh
Scripts/deploy-ec2.sh --help
```

The script deploys the target branch onto the configured EC2 instance, runs `mvn verify` in a new release directory, restarts the systemd service, verifies `http://127.0.0.1:8080/`, and rolls back to the previous release if startup fails.
