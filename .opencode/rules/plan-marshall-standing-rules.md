# Plan Marshall standing rules (OpenCode bridge bridge-version: 1)

source: CLAUDE.md
source-sha256: 879295d91226b8cf230b1a779feedad280b3ee08321cead43084eb9f604dc86a

<!-- Generated from CLAUDE.md; edit the baseline, not this file. -->

# CLAUDE.md

Guidance for Claude Code (claude.ai/code) when working in this repository.

## Project

`pm-mcp-clients` holds the client contract of plan-marshall-mcp (PM-MCP) and everything that runs outside the
daemon: `pm-api`, the job launcher `pm-exec`, the relay `pm-relay` (binary `pm-mcp`) and the operator CLI
`pm-operator`. The daemon `pm-mcpd` and the engine are not here: they live in `plan-marshall/plan-marshall-mcp` and
`plan-marshall/pm-mcp-core`.

The only listing of the repositories, the modules, their responsibilities and allowed dependencies is the Module
Structure Specification of the product (`doc/specification/module-structure.adoc` in
`plan-marshall/plan-marshall-documentation`); name modules from there and never repeat the listing here. The
requirements, the use cases, the roadmap, the concept and user documentation and the specifications of `pm-mcp-parent`
live there, not in this repository; the developer documentation of each client module lives here, beside its code, in
`<module>/doc/developer/` (ADR `doc/adr/001-specifications-of-the-clients.adoc`). The specifications of the client modules, their implementation
watch and the traceability of the requirements they implement live **here**, beside the code
(`doc/Specification.adoc` and `doc/specification/`, `doc/ImplementationWatch.adoc` and `doc/implementation-watch/`,
`doc/Traceability.adoc`; ADR `doc/adr/001-specifications-of-the-clients.adoc`), and so does the design of the two
clients and of what they share in `doc/design/` (index `doc/design/README.adoc`), which states how a client shows what
the specification requires and links it instead of restating it. The specifications of the engine with their
implementation watch live beside its code in `plan-marshall/pm-mcp-core` (`doc/Specification.adoc`,
`doc/specification/`; the store schemas, the identifiers, the timeouts, the harness profiles and model work among
them), and those of the daemon in `plan-marshall/plan-marshall-documentation` until they move into
`plan-marshall/plan-marshall-mcp`. The use cases stay in the documentation, one set
for both clients. Every concrete
implementation follows the project skill `traced-implementation`, which lives there with `doc-review`; the skills of
the same names here only point to them.

Read `../plan-marshall-documentation/doc/developer/project-setup.adoc` before starting work. It is the reference for the
repositories and their checkouts, building, work packages, and the way of a change from a branch to `main`; this file
holds only what is specific to this repository.

## Build

- Compile: `./mvnw compile`
- Quality gate: `./mvnw verify -Ppre-commit` (rewrites files: licence headers, OpenRewrite recipes, import order;
  review every resulting diff and commit it, then run the full verify again)
- Full verify: `./mvnw verify`
- Scoped verify while working in one module: `./mvnw verify -pl <module> -am` (measured against the whole tree's
  10:20 min: about 1 min for `pm-web-app`, 8 min for `pm-operator`). The full verify and the quality gate stay
  mandatory before a pull request.
- Playwright suite: runs only with `-Pe2e` (`./mvnw verify -Pe2e -pl pm-web-e2e -am`, without the theme-readability audit); the default
  build runs lint, the ports guard and the setup-check tests of `pm-web-e2e` only. Run it locally when `pm-web-app`
  or `pm-web-e2e` changed; the theme-readability audit runs on pushes to `main` via `.github/workflows/theme-readability.yml`
  and locally in `pm-web-e2e` with `npm run test:theme`. Before the suite starts it stops with "run `npm ci` in `pm-web-app`" when the installed
  lock metadata (`pm-web-app/node_modules/.package-lock.json`) does not match `pm-web-app/package-lock.json` — it
  compares those two lockfiles and never installs — and the global setup rebuilds `pm-api` and `pm-mock-runtime` when
  their sources, scenarios or POMs are newer than the last mock build (the rule of `pm-mock-runtime/start.sh`,
  applied at millisecond precision). A mock already answering on the default port is reused, not rebuilt; an
  assigned `PM_MOCK_WEB_PORT` whose port is taken stops the run. Stop your own mock to get the rebuild, and never
  stop one you did not start.
- Coverage: `./mvnw verify -Pcoverage` (minimum 80% instruction and branch coverage per module)
- Integration tests: `./mvnw verify -Pintegration-tests`
- Native binaries and their integration tests: `./mvnw verify -Pnative,integration-tests` with `GRAALVM_HOME` and
  `JAVA_HOME` set to a GraalVM 25 installation
- Native-image job: `.github/workflows/native-image.yml` builds all three native binaries with GraalVM 25 and runs
  `./mvnw verify -Pnative,integration-tests -Dpm.it.native.required=true`; with that property a missing native binary,
  an empty `GRAALVM_HOME` or `JAVA_HOME`, or `-Dpm.it.jvm=true` fails instead of falling back to the JVM
- Always build and test through Maven and JUnit; never run `javac` directly or write ad-hoc verifier classes.
- The compiler runs with `failOnWarning`: fix deprecations and warnings, don't suppress them.
- `.mvn/maven.config` passes `.mvn/settings.xml` (the organisation's package registry, no token) as global
  settings; the token is the server `plan-marshall` of `~/.m2/settings.xml`.

## Dependencies and Versions

- Parent `de.planmarshall:pm-mcp-parent`, resolved from the organisation's registry. It supplies the Java release,
  the managed third-party versions, the plugin management, the quality-gate recipes and the deployment target.
- Never add a dependency or a plugin without asking the user first.
- Pre-1.0: no deprecation cycles, no backward-compatibility shims.

## Dependency Rules (enforced by the build)

The enforcer executions of the root POM fail the build for a violation; `BuildGuardsIT` of `pm-api` proves each of
them with a fixture project below `src/guard-controls`:

- No module depends on a module of the product other than `pm-api`, and none on Quarkus. `pm-relay` and
  `pm-operator` depend on `pm-api` only and never on each other.
- `pm-exec` depends on no other module of the product.
- `pm-api` depends on the streaming API of `jackson-core` only, never on `jackson-databind`.
- The coordinates of the product come from the organisation registry: `.mvn/settings.xml` lists it before Maven
  Central, and the group id filter of `.mvn/rrf` (switched on in `.mvn/maven.config`) lets it be asked for
  `de.planmarshall` only. This check is inherited from the parent POM; its fixture here has its own `.mvn` with Maven
  Central listed first.
- No module carries model-facing content: nothing below `workflows/`, `roles/`, `bundles/` or `skills/` in a JAR.
  Test fixtures are written for the test, never copied from the content of the product.

## Code Standards

- Java 25, Lombok (`@UtilityClass`, `@Value`, `@Builder`), prefer records, `var` for obvious types, final fields,
  package-private over public where possible. No Quarkus, no CDI.
- Every package has a `package-info.java` with Javadoc; every public type is documented.
- Never catch or throw generic `Exception`/`RuntimeException` in production code.
- No `System.out`/`System.err` except where a CLI writes its own output.
- JUnit 5 only (`@DisplayName`, `@Nested`, AAA, `@ParameterizedTest` for 3+ variants). Forbidden: Mockito,
  PowerMock, Hamcrest.
- Input test data comes from `Generators` (`de.cuioss.test:cui-test-generator`), and every test class that takes
  input data carries `@EnableGeneratorController`; a hand-written literal is not input. The expected value of a
  contract — catalogue text, wire name, golden capture — stays literal, because it is the expectation, not input.
- Logging uses `CuiLogger`; INFO and above logs through `LogRecord` constants of one DSL-style `LogMessages` class per
  module that logs, never one holder for the repository. `LogAsserts` covers every `LogRecord`.
- `@NullMarked` (`org.jspecify.annotations`) sits on every package of a module that declares JSpecify.
- Behaviour of the packaged binaries belongs in `*IT` tests (run with `-Pintegration-tests`, natively with
  `-Pnative`). The CLI modules run against the mock runtime `pm-mock-runtime` with its scenarios; the binaries against
  the real `pm-mcpd` are covered by `pm-e2e` in `plan-marshall/plan-marshall-mcp`.
- `pm-exec`'s Linux-only kernel class `LinuxCalls` is excluded from the JaCoCo report and check on macOS only
  (profile `macos-coverage` in its POM); on Linux it counts in full.

## Web Standards

The web modules (`pm-web-app`, `pm-web-e2e`) follow the `pm-dev-frontend` and `pm-dev-frontend-cui` standards. The
hard rules:

- ES modules only: `"type": "module"` and `import`/`export`, no CommonJS in new code.
- A flat ESLint config (`eslint.config.js`) only — no `.eslintrc.*` files.
- No `innerHTML`, `outerHTML`, `insertAdjacentHTML` or `{@html}` with untrusted or model-written text. Render text
  through a text-treating sink (a text node, `{expression}` or `textContent`). A sanitizer is a dependency and needs
  the operator's decision; there is none today.
- No arbitrary timer wait in a test: no `waitForTimeout` and no `setTimeout` that only passes time. Wait on the
  condition the code produces — an awaited event, a `waitFor` or fake timers.
- `svelte/store` stays the state model of `pm-web-app`; no migration to rune classes, also where
  `svelte-core-bestpractices` recommends one. Costly deep reactivity is fixed with `$state.raw` and store slices.
- The npm scripts `lint`, `format`, `test`, `test:ci-strict` and `quality` stay in every web `package.json`. `quality`
  is the module's local full check (`lint` plus `format:check` in `pm-web-e2e`, `lint` plus `test:ci` in `pm-web-app`);
  the Maven build runs `lint` and the tests that need no browser (`test:ci` in `pm-web-app`, `test:ports-guard` and
  `test:setup` in `pm-web-e2e`).
- The Svelte and SvelteKit layout under `src/` is this project's own structure and stands in for the standard project
  types of `pm-dev-frontend-cui:cui-javascript-project` (no `src/main/resources/static/js/`, `src/main/webapp/js/` or
  `src/main/js/`).

## Publishing Only to the Organisation's Registry

The product is proprietary. Artifacts go to the GitHub Packages registry of the organisation `plan-marshall`
(`https://maven.pkg.github.com/plan-marshall/pm-mcp-clients`) and nowhere else, never to Maven Central or another
registry. The modules are deployed as `SNAPSHOT` versions on every merge to `main` and are never released. The
deployment target, its pin and the build check that guards it come from the parent POM; `pm.repository` in the root
POM names this repository. No workflow receives a Sonatype or GPG credential. Never weaken any of this, and never
add a deployment target, without the user's explicit decision.

## Work Packages

The work of this repository is planned as work packages in `doc/plans/` (index `doc/plans/README.adoc`). How work
packages are planned, when one is ready, what its file holds and what happens when it is done is stated only in
`../plan-marshall-documentation/doc/developer/project-setup.adoc` (_Planning the Work_).

## Git Workflow

The way from a branch to `main` is in `../plan-marshall-documentation/doc/developer/project-setup.adoc` (_From a Branch
to `main`_). The hard rules:

- `main` is protected by rulesets and the merge queue; nobody pushes to `main`.
- A run of `/plan-marshall`, of the runbook lane or of `/land-spec` (`.claude/skills/land-spec/SKILL.md`, which the user
  starts with the spec path to implement one staged orchestrator spec) merges its own pull request once the process's
  gates hold (the reviews handled, the build and Sonar green); it needs no further word of the user. Outside those runs,
  do not merge without the user's word.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`.

CI: reusable workflows of `cuioss/cuioss-organization`, pinned by full SHA with a version comment; configuration in
`.github/project.yml`.

## Temporary Files

Use `.plan/temp/` for ALL temporary and generated files (covered by `Edit(.plan/**)` permission — avoids permission prompts).

## Tool Usage

- Read, change and create files with the Read, Edit and Write tools, not with shell commands such as `cat` or `echo`.
- Search with the Glob and Grep tools where the session has them, otherwise with `find`, `grep` and `ls` through Bash.
