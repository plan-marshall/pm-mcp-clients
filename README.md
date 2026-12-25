# pm-mcp-clients

## Status

[![Java CI with Maven](https://github.com/plan-marshall/pm-mcp-clients/actions/workflows/maven.yml/badge.svg)](https://github.com/plan-marshall/pm-mcp-clients/actions/workflows/maven.yml)
[![Integration Tests](https://github.com/plan-marshall/pm-mcp-clients/actions/workflows/integration-tests.yml/badge.svg)](https://github.com/plan-marshall/pm-mcp-clients/actions/workflows/integration-tests.yml)
[![License: proprietary](https://img.shields.io/badge/license-proprietary-lightgrey.svg)](LICENSE.md)

[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=plan-marshall_pm-mcp-clients&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=plan-marshall_pm-mcp-clients)
[![Lines of Code](https://sonarcloud.io/api/project_badges/measure?project=plan-marshall_pm-mcp-clients&metric=ncloc)](https://sonarcloud.io/summary/new_code?id=plan-marshall_pm-mcp-clients)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=plan-marshall_pm-mcp-clients&metric=coverage)](https://sonarcloud.io/summary/new_code?id=plan-marshall_pm-mcp-clients)

[![Theme Readability Audit](https://github.com/plan-marshall/pm-mcp-clients/actions/workflows/theme-readability.yml/badge.svg?branch=main)](https://github.com/plan-marshall/pm-mcp-clients/actions/workflows/theme-readability.yml)

The Theme Readability Audit guards WCAG 2.1 contrast, axe-core accessibility, declared view coverage and interface-text parity across all views; it runs on every merge to `main` (never blocking a merge) and locally from `pm-web-e2e` with `npm run test:theme`.

## What is it?

The client contract of [plan-marshall-mcp](https://github.com/plan-marshall/plan-marshall-mcp) and everything that runs outside the daemon: the contract of the daemon's API, the job launcher, the relay, the terminal client, the mock runtime and the web app with its browser tests. The modules, what each holds and what it may depend on are listed only in the [Module Structure Specification](../plan-marshall-documentation/doc/specification/module-structure.adoc#modules) of `plan-marshall-documentation` (the repositories checked out beside each other).

The modules are proprietary software; see [LICENSE.md](LICENSE.md). They are deployed as `SNAPSHOT` versions to the GitHub Packages registry of the organisation `plan-marshall` on every merge to `main` and are never released; the product consumes them from there.

A machine that builds needs a token for the registry; the one-time setup is described in [Registry Setup](../plan-marshall-documentation/doc/developer/registry-setup.adoc). The Maven CLI reads the registry profile from [`.mvn/settings.xml`](.mvn/settings.xml) through `.mvn/maven.config`; the Java extension's m2e importer resolves the same file differently, so keep the same `plan-marshall` profile and repositories in `~/.m2/settings.xml` beside the token as well. Without it the editor can report the parent POM as unresolvable while `./mvnw` builds. In VS Code, set `java.autobuild.enabled` to `false` and `java.configuration.updateBuildConfiguration` to `automatic` in your user or workspace settings (`.vscode/` stays local and is not tracked): Maven is the build, and a background JDT build competes with `./mvnw` for CPU and output folders.

## Documentation

The requirements, use cases, roadmap, shared specifications and user documentation live in
[plan-marshall-documentation](https://github.com/plan-marshall/plan-marshall-documentation). The
specifications of the client modules, their implementation watch, traceability and design live beside the code:

* [Specification](doc/Specification.adoc) — the index of the technical specifications implemented here
* [Implementation Watch](doc/ImplementationWatch.adoc) — the watch items of those specifications
* [Traceability](doc/Traceability.adoc) — what each implemented requirement is implemented by, verified by and documented in
* [Design](doc/design/README.adoc) — the design of the clients and of what they share
* [Architecture Decision Records](doc/adr/README.adoc) — the ADR index of the repository
* [Work Packages](doc/plans/README.adoc) — the work-package index and its package files

## Build

The build is Maven through the wrapper; the module-level commands are in the "Build" section of
[CLAUDE.md](CLAUDE.md#build). The mandatory path before a pull request is:

```bash
./mvnw verify -Ppre-commit   # Quality gate: rewrites licence headers and OpenRewrite recipes (review and commit the diff)
./mvnw verify                # Full verify
```

---

## Manual Testing & Local Development

For local development and manual verification of the operator interfaces, the repository provides [`pm-mock-runtime`](pm-mock-runtime/README.adoc), an in-memory, scenario-driven mock server. It provides both the Unix domain socket for CLI tools and loopback HTTP for web interfaces without requiring a live daemon.

### 1. Starting the Mock Runtime

Launch the mock runtime using its lifecycle script (with an incremental build and a menu of the canonical scenarios):

```bash
# Choose a scenario from the menu:
./pm-mock-runtime/start.sh

# Or specify scenario and web port directly:
./pm-mock-runtime/start.sh --scenario onboarding-happy --web-port 7420

# The web port can also be passed via PM_MOCK_WEB_PORT:
PM_MOCK_WEB_PORT=7420 ./pm-mock-runtime/start.sh --scenario onboarding-happy

# Stop mock runtime:
./pm-mock-runtime/stop.sh
```

Or via the Maven wrapper:
```bash
./mvnw -pl pm-mock-runtime exec:java -Dexec.args="--scenario onboarding-happy --web-port 7420"
```

The mock runtime logs its connection coordinates:
```text
Mock runtime started successfully:
  Base (PM_MCP_BASE): /tmp/pm-mock-xyz/b
  Unix Socket:        /tmp/pm-mock-xyz/b/run/runtime.sock
  Loopback Web Port:  7420 (http://127.0.0.1:7420)
  Scenario:           onboarding-happy
  Runtime Token:      mock-token-abcde-12345
  Pairing Code:       MOCKMOCK
  Web App URL:        http://mbp-oliver.local:5173/pair#code=MOCKMOCK
```

The URL names the machine rather than `localhost`, so a phone on the same network can reach the development server; `PM_WEB_HOST` overrides the name. The printed host is the canonical lower-case form without a trailing dot, because Vite compares the browser's lower-case `Host` header with `server.allowedHosts` by exact string equality; every machine name and every `PM_WEB_ALLOWED_HOSTS` addition is canonicalized the same way. The mock's web device secret is one file per machine at `~/.plan-marshall-mcp/mock-web-device-secret` (mode `0600`; `PM_MOCK_DEVICE_SECRET_FILE` overrides the path), so a paired browser survives `mvn clean`, a mock restart, and a switch to another worktree. To reset the development session, stop the mock and delete that file. The stable base still carries the scenario state: removing the printed `Base` directory (or `pm-mock-runtime/target/machine`) resets the scenario but not the device secret. When a code was already consumed, `POST /mock/pairing` returns the open code or issues the next one; the consumed code stays refused.

---

### 2. Manually Testing the CLI (`pm-operator`)

Detailed instructions and architecture details are available in [`pm-operator/README.md`](pm-operator/README.md).

#### Pointing to the Mock Runtime
In another terminal, export `PM_MCP_BASE` using the path logged by the mock server:
```bash
export PM_MCP_BASE=/tmp/pm-mock-xyz/b
```

#### Running Commands
You can run verbs directly via the lifecycle script (with implicit incremental build), via the Maven wrapper, via the executable JAR, or as a native binary:

```bash
# 1. Via Lifecycle Scripts (start.sh & stop.sh)
./pm-operator/start.sh status
./pm-operator/start.sh config show
./pm-operator/start.sh                 # opens interactive console
./pm-operator/start.sh -d status       # background mode (target/pm-operator.pid)
./pm-operator/stop.sh                  # stops background instance

# 2. Via Maven Wrapper
./mvnw -pl pm-operator exec:java -Dexec.args="status"
./mvnw -pl pm-operator exec:java -Dexec.args="config show"
./mvnw -pl pm-operator exec:java -Dexec.args="web pair"
./mvnw -pl pm-operator exec:java -Dexec.args="project add ."

# 3. Via Standalone Executable JAR
./mvnw package -DskipTests -pl pm-operator
java -jar pm-operator/target/pm-operator-0.1.0-SNAPSHOT.jar status
java -jar pm-operator/target/pm-operator-0.1.0-SNAPSHOT.jar config show

# 4. Interactive Console (JLine)
# Running pm-operator without arguments launches the interactive terminal console:
java -jar pm-operator/target/pm-operator-0.1.0-SNAPSHOT.jar

# 5. GraalVM Native Image
./mvnw package -Pnative -DskipTests -pl pm-operator
./pm-operator/target/pm-operator status
./pm-operator/target/pm-operator # opens console
```

#### Operator Security Preconditions (`PM-SEC-3`)
- An operator act requires an **interactive terminal** (`System.console() != null`) and is refused (exit code `4`) if harness signals (`ANTIGRAVITY_AGENT`, `CLAUDE_CODE`, `OPENCODE_CLIENT`, `CODEX_*`) are present in the environment. The reads (`status`, `config show`, `plans`, …) and the console itself run without these checks.
- To run an act inside an IDE or assistant terminal session where these variables are set, clear them:
  ```bash
  env -u CLAUDECODE -u CLAUDE_CODE -u OPENCODE -u OPENCODE_CLIENT -u ANTIGRAVITY_AGENT -u GEMINI_CLI java -jar pm-operator/target/pm-operator-0.1.0-SNAPSHOT.jar runtime stop
  ```

---

### 3. Manually Testing the Web Interface (`pm-web-app`)

Detailed instructions are available in [`pm-web-app/README.md`](pm-web-app/README.md).

#### Running the Development Server
With `pm-mock-runtime` running on port 7420 (or custom `PM_MOCK_WEB_PORT`):
```bash
# Start Vite in background (default, target/pm-web-app.pid):
./pm-web-app/start.sh

# Or start with custom web port and mock port:
./pm-web-app/start.sh -p 5173 -m 7420

# Environment variables PM_WEB_PORT and PM_MOCK_WEB_PORT are also respected:
PM_WEB_PORT=5173 PM_MOCK_WEB_PORT=7420 ./pm-web-app/start.sh

# Or start in foreground:
./pm-web-app/start.sh --foreground

# Stop Vite background instance:
./pm-web-app/stop.sh

# Or manually via npm:
cd pm-web-app
npm install
npm run dev
```

Open `http://localhost:5173` (or the configured `PM_WEB_PORT`) in your browser. Vite automatically proxies `/api` and `/mock` endpoints to `http://127.0.0.1:7420` (or `PM_MOCK_WEB_PORT`).

#### Testing User Flows
- **Pairing Flow**: Navigate to `http://localhost:5173/pair#code=<code>` with the pairing code the mock printed to verify browser pairing.
- **Onboarding Setup**: Test the multi-step configuration wizard.
- **Mock State Transitions**: Switch scenarios or inspect state via `/mock/` endpoints while the web app is running.

#### Running Component and End-to-End Tests
```bash
# Unit & Component Tests (Vitest)
cd pm-web-app
npm test

# End-to-End Tests (Playwright)
cd ../pm-web-e2e
npm install
npx playwright install --with-deps
npm test            # headless
npm run test:headed # visible browser window
npm run test:ui     # interactive Playwright UI
```
