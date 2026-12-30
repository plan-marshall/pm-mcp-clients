# AGENTS.md

Guidance for coding agents working in this repository.

## Project

`pm-mcp-clients` holds the client contract of plan-marshall-mcp (PM-MCP) and everything that runs outside the daemon:
`pm-api`, the job launcher `pm-exec`, the relay `pm-relay` (binary `pm-mcp`), the operator CLI `pm-operator`, and the
web app with its tests. The daemon and the engine are in `plan-marshall/plan-marshall-mcp` and
`plan-marshall/pm-mcp-core`. The only listing of the repositories, the modules, their responsibilities and allowed
dependencies is the Module Structure Specification (`doc/specification/module-structure.adoc` in
`plan-marshall/plan-marshall-documentation`); name modules from there and never repeat the listing here.

Read `../plan-marshall-documentation/doc/developer/project-setup.adoc` before starting work. It is the reference for the
repositories and their checkouts, building, work packages, and the way of a change from a branch to `main`; this file
holds only what is specific to this repository.

## Specifications and Documentation

- The specifications of the client modules, their implementation watch and the traceability live here, beside the code
  (`doc/Specification.adoc` with `doc/specification/`, `doc/ImplementationWatch.adoc` with `doc/implementation-watch/`,
  `doc/Traceability.adoc`; ADR `doc/adr/001-specifications-of-the-clients.adoc`), and so does the design of the two
  clients in `doc/design/` (index `doc/design/README.adoc`), which states how a client shows what the specification
  requires and links it instead of restating it. Developer documentation is in `<module>/doc/developer/`.
- Requirements, use cases, roadmap, concept and user documentation and the specifications of `pm-mcp-parent` live in
  the documentation repository; those of the engine beside its code in `pm-mcp-core`, those of the daemon in the
  documentation repository until they move to `plan-marshall-mcp`.
- Every concrete implementation follows the project skill `traced-implementation`, which lives in the documentation
  repository with `doc-review`; the skills of the same names here only point to them.

## Build

Build and test through Maven and JUnit with the wrapper `./mvnw`; never run `javac` directly or write ad-hoc verifier
classes.

- Compile: `./mvnw compile`; full verify: `./mvnw verify`
- Quality gate: `./mvnw verify -Ppre-commit` (rewrites files: licence headers, OpenRewrite recipes, import order;
  review every resulting diff and commit it, then run the full verify again)
- One module: `./mvnw verify -pl <module> -am` (most of the whole tree's time goes into `pm-operator`). The full verify
  and the quality gate stay mandatory before a pull request.
- Coverage: `./mvnw verify -Pcoverage` (minimum 80% instruction and branch coverage per module)
- Integration tests: `./mvnw verify -Pintegration-tests`
- Native binaries and their integration tests: `./mvnw verify -Pnative,integration-tests` with `GRAALVM_HOME` and
  `JAVA_HOME` set to a GraalVM 25 installation. The workflow `native-image.yml` adds
  `-Dpm.it.native.required=true`, under which a missing binary or installation, or `-Dpm.it.jvm=true`, fails instead
  of falling back to the JVM.
- Playwright suite: `./mvnw verify -Pe2e -pl pm-web-e2e -am`; run it when `pm-web-app` or `pm-web-e2e` changed. The
  default build runs only lint, the ports guard and the setup checks of `pm-web-e2e`. The theme-readability audit is
  not part of the run: it runs on pushes to `main` and locally with `npm run test:theme` in `pm-web-e2e`.
  - The run stops with "run `npm ci` in `pm-web-app`" when the installed lock metadata does not match
    `pm-web-app/package-lock.json`; run that command (the setup never installs).
  - It rebuilds a stale mock itself, but reuses a mock already answering on the default port: stop your own mock to
    get the rebuild, and never stop one you did not start.
- The compiler runs with `failOnWarning`: fix deprecations and warnings, don't suppress them.
- The registry token is the server `plan-marshall` of `~/.m2/settings.xml`.

## Ports

Each plan uses the block its spec names in Standing Constraints: mock web port `20000 + 10 × NN`, app port
`20000 + 10 × NN + 1`, where `NN` is the plan number (PLAN-76 uses `20760` and `20761`); the rest of the block is
reserved. Without a block the defaults apply: `7420` (mock web port) and `5173` (app port), which is the operator's own
loop. `PM_MOCK_WEB_PORT` sets the mock's web port and `PM_WEB_PORT` the app port.

An assigned port that is in use is a blocker, never a reason to take another port or kill foreign processes.

## Browser Checks

Before driving the running web app with an automated browser, read `pm-web-app/doc/developer/browser-checks.adoc`
(startup of mock and app, pairing codes, persistence).

## Audits and Design Work

The project skills `/ui-audit` (finds defects) and `/ui-design` (boards of alternatives for the operator) under
`.claude/skills/` look at the clients without changing them. An app they start takes a free port pair of `29900` to
`29990`, never a plan's block and never the defaults. Their reports, pictures and boards stay under `.plan/temp/` and
are never committed; `/ui-design` changes nothing of `doc/design/` before the operator has decided.

## Dependencies and Versions

- Never add a dependency or a plugin without asking the user first. A sanitizer counts as one.
- The parent `de.planmarshall:pm-mcp-parent` supplies the Java release, the managed third-party versions, the plugin
  management, the quality-gate recipes and the deployment target.
- Pre-1.0: no deprecation cycles, no backward-compatibility shims.

## Dependency Rules (enforced by the build)

The enforcer executions of the root POM fail the build for a violation; `BuildGuardsIT` of `pm-api` proves each of
them with a fixture project below `src/guard-controls`:

- No module depends on a module of the product other than `pm-api`, and none on Quarkus. `pm-relay` and `pm-operator`
  depend on `pm-api` only and never on each other.
- `pm-exec` depends on no other module of the product.
- `pm-api` depends on the streaming API of `jackson-core` only, never on `jackson-databind`.
- The coordinates of the product come from the organisation registry: `.mvn/settings.xml` lists it before Maven
  Central, and the group id filter of `.mvn/rrf` (switched on in `.mvn/maven.config`) lets it be asked for
  `de.planmarshall` only.
- No module carries model-facing content: nothing below `workflows/`, `roles/`, `bundles/` or `skills/` in a JAR. Test
  fixtures are written for the test, never copied from the content of the product.

## Code Standards

- Java 25, Lombok (`@UtilityClass`, `@Value`, `@Builder`), prefer records, `var` for obvious types, final fields,
  package-private over public where possible. No Quarkus, no CDI.
- Every package has a `package-info.java` with Javadoc; every public type is documented. `@NullMarked`
  (`org.jspecify.annotations`) sits on every package of a module that declares JSpecify.
- Never catch or throw generic `Exception`/`RuntimeException` in production code.
- No `System.out`/`System.err` except where a CLI writes its own output.
- Logging uses `CuiLogger`; INFO and above logs through `LogRecord` constants of one DSL-style `LogMessages` class per
  module that logs, never one holder for the repository. `LogAsserts` covers every `LogRecord`.
- JUnit 5 only (`@DisplayName`, `@Nested`, AAA, `@ParameterizedTest` for 3+ variants). Forbidden: Mockito, PowerMock,
  Hamcrest.
- The test classes of `pm-mock-runtime` run concurrently and share the recorded log. A test there asserts the line it
  caused, with the text that tells it from another class's line, never that a message occurs exactly once.
- Input test data comes from `Generators` (`de.cuioss.test:cui-test-generator`), and every test class that takes input
  data carries `@EnableGeneratorController`; a hand-written literal is not input. The expected value of a contract
  (catalogue text, wire name, golden capture) stays literal, because it is the expectation, not input.
- Behaviour of the packaged binaries belongs in `*IT` tests. The CLI modules run against the mock runtime
  `pm-mock-runtime` with its scenarios; the binaries against the real daemon are covered by `pm-e2e` in
  `plan-marshall-mcp`.
- `pm-exec`'s Linux-only class `LinuxCalls` is excluded from JaCoCo on macOS only (profile `macos-coverage`); on Linux
  it counts in full.

## Web Standards

The web modules (`pm-web-app`, `pm-web-e2e`) follow the `pm-dev-frontend` and `pm-dev-frontend-cui` standards. The hard
rules:

- ES modules only (`"type": "module"`, `import`/`export`), no CommonJS in new code.
- A flat ESLint config (`eslint.config.js`) only, no `.eslintrc.*` files.
- No `innerHTML`, `outerHTML`, `insertAdjacentHTML` or `{@html}` with untrusted or model-written text. Render text
  through a text-treating sink (a text node, `{expression}` or `textContent`).
- No arbitrary timer wait in a test: no `waitForTimeout` and no `setTimeout` that only passes time. Wait on the
  condition the code produces (an awaited event, a `waitFor` or fake timers).
- `svelte/store` stays the state model of `pm-web-app`; no migration to rune classes, also where
  `svelte-core-bestpractices` recommends one. Costly deep reactivity is fixed with `$state.raw` and store slices.
- The npm scripts `lint`, `format`, `test`, `test:ci-strict` and `quality` stay in every web `package.json`. `quality`
  is the module's local full check.
- The Svelte and SvelteKit layout under `src/` is this project's own structure and stands in for the standard project
  types of `pm-dev-frontend-cui:cui-javascript-project`.

## Publishing Only to the Organisation's Registry

The product is proprietary. Artifacts go to the GitHub Packages registry of the organisation `plan-marshall`
(`https://maven.pkg.github.com/plan-marshall/pm-mcp-clients`) and nowhere else, never to Maven Central or another
registry. The modules are deployed as `SNAPSHOT` versions on every merge to `main` and are never released. The
deployment target, its pin and the build check that guards it come from the parent POM; `pm.repository` in the root
POM names this repository. No workflow receives a Sonatype or GPG credential. Never weaken any of this, and never add a
deployment target, without the user's explicit decision.

## Work Packages

Work is planned as work packages in `doc/plans/` (index `doc/plans/README.adoc`); Project Setup (_Planning the Work_)
alone says how.

## Git Workflow

Project Setup (_From a Branch to `main`_) holds the way from a branch to `main`. The hard rules:

- `main` is protected by rulesets and the merge queue; nobody pushes to `main`.
- A run of `/plan-marshall`, of the runbook lane or of `/land-spec` (`.claude/skills/land-spec/SKILL.md`, which the user
  starts with the spec path to implement one staged orchestrator spec) merges its own pull request once the process's
  gates hold (the reviews handled, the build and Sonar green); it needs no further word of the user. Outside those runs,
  do not merge without the user's word.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`.

CI: reusable workflows of `cuioss/cuioss-organization`, pinned by full SHA with a version comment (`.github/project.yml`).

## Temporary Files

Use `.plan/temp/` for all temporary and generated files.
