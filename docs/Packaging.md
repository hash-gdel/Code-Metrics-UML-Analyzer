# Application Packaging and Delivery

Related to Issues #45 and #49.

## Objectives

The application provides a standalone command-line
distribution and a Docker-based execution environment.

Both distributions reuse the production analysis service
without requiring JavaFX or an IDE at runtime.

## Prerequisites

- JDK 17 for local compilation and execution.
- Git and the repository's Maven Wrapper.
- Docker for container-based execution.
- Bash for the packaging smoke-test script.

A separate Maven installation is not required.

## Standalone CLI

The Maven Shade plugin packages the CLI and its runtime
dependencies into a standalone executable JAR.

The ordinary Maven artifact is preserved, while the
standalone distribution uses the standalone classifier.

The manifest declares org.codemetrics.cli.Main as
the application entry point.

### Build

From the repository root on Linux or macOS:

```bash
./mvnw -pl cli -am clean verify
```

On Windows:

```cmd
mvnw.cmd -pl cli -am clean verify
```

The resulting executable is:

    cli/target/cli-1.0-SNAPSHOT-standalone.jar

### Execution

```bash
java -jar cli/target/cli-1.0-SNAPSHOT-standalone.jar \
  /path/to/project \
  --html /path/to/report.html \
  --allow-skipped
```

Replace the example paths with existing source and
writable output locations.

The allow-skipped option explicitly permits unconfigured
optional checks. It is not a substitute for configuring
mandatory quality gates.

## Docker Distribution

The Dockerfile uses a multi-stage build.

The build stage compiles the required Maven modules,
executes verification and generates the standalone JAR.

The runtime stage copies only the packaged application
into a JDK 17 environment.

A full JDK is retained because source analysis depends
on the Java compiler and its Tree API.

JavaFX is deliberately excluded from the CLI distribution.

### Build the image

```bash
docker build -t codemetrics:local .
```

### Execute an analysis

From Linux or macOS, define the input and output paths:

```bash
INPUT="/absolute/path/to/project"
OUTPUT="/absolute/path/to/output"

mkdir -p "$OUTPUT"

docker run --rm \
  --mount "type=bind,source=$INPUT,target=/input,readonly" \
  --mount "type=bind,source=$OUTPUT,target=/output" \
  codemetrics:local \
  /input --html /output/report.html --allow-skipped
```

The source directory is mounted read-only to protect
the analyzed project from unintended modification.

The output directory is writable so generated reports
remain available after the container terminates.

The container is removed automatically after execution.

## Packaging Regression Tests

StandaloneJarIT contains four integration tests:

| Test | Purpose |
|---|---|
| containsExecutableEntryPoint | Verify the executable manifest |
| containsRequiredRuntimeDependencies | Verify required application classes are packaged |
| excludesJavaFxDependencies | Preserve CLI independence from JavaFX |
| executesOutsideMavenWithInvalidArguments | Verify independent execution and exit-code handling |

Maven Failsafe executes these tests after the package
phase, when the standalone artifact is available.

The external process test uses a temporary working
directory and removes the inherited CLASSPATH.

Integration test reports are generated under:

    cli/target/failsafe-reports/

## Functional Smoke Tests

The packaging smoke-test script creates isolated Java
fixtures and verifies observable application behavior.

| Scenario | Expected exit code |
|---|---:|
| Clean analysis and HTML generation | 0 |
| Forbidden architecture dependency | 1 |
| Mandatory quality violation | 2 |
| Invalid arguments | 3 |
| Incomplete source analysis | 4 |

The clean scenario also verifies that the generated
HTML report exists, is nonempty and contains the
analyzed class name.

The same fixtures and assertions are reused for the
standalone JAR and Docker distribution.

Run standalone JAR smoke tests:

```bash
bash scripts/packaging-smoke.sh jar
```

Run Docker smoke tests after building the image:

```bash
bash scripts/packaging-smoke.sh docker
```

Exit code 5 represents an internal application error.
It is covered by CLI-level tests rather than deliberately
inducing an internal failure in the packaging smoke tests.

## Design Decisions

| Principle | Application |
|---|---|
| SRP | Packaging remains separate from parsing, metrics and quality analysis. |
| DRY | Both distributions reuse the same executable JAR and smoke-test fixtures. |
| KISS | Standard Maven plugins and Docker are used instead of custom deployment infrastructure. |
| YAGNI | The desktop application is not containerized because the required container workflow is command-line analysis. |
| Low coupling | CLI execution does not require JavaFX or an IDE. |
| Fail-fast behavior | Maven verification and smoke-test assertions prevent failed checks from being treated as successful. |
| Portability | JDK 17 provides a consistent execution baseline. |
| Regression safety | Artifact-level tests verify behavior beyond ordinary unit testing. |

The Docker build excludes Git metadata, IDE configuration,
compiled classes and previous build outputs through
.dockerignore.

Plugin versions are explicitly specified. The Docker base
image uses a Java 17 tag; byte-identical builds are not
claimed because the tag is not pinned to an image digest.

## Continuous Integration Coordination

PR #69 integrates standalone CLI artifact publication
into the Azure pipeline.

Surefire and Failsafe test reports are published together.

The packaging job depends on successful Linux and Windows
verification, including the mandatory Linux quality gate.

The executable JAR is published as the standalone-cli
pipeline artifact.

## Final Validation Results

Validated revision: `847c689ae66aa91a6a37510f564c2af2e0d8ecc1`

Environment: macOS, JDK 17 and Docker.

Both distributions passed the functional smoke tests.

| Scenario | Expected exit | JAR | Docker |
|---|---:|---|---|
| Clean analysis and HTML generation | 0 | Pass | Pass |
| Architecture violation | 1 | Pass | Pass |
| Mandatory quality violation | 2 | Pass | Pass |
| Invalid arguments | 3 | Pass | Pass |
| Incomplete source analysis | 4 | Pass | Pass |

The controlled architecture fixture from Issue #46
was also analyzed inside Docker.

The input source directory was mounted read-only.
The HTML report was generated in a writable output
directory and remained available after container removal.

The architecture violation produced the expected
exit code of 1.

## Limitations

Native Windows and Linux installers, platform-specific
installation tests and automatic release publication
remain outstanding.

JavaFX is intentionally excluded from the Docker
distribution.

Byte-identical image builds are not guaranteed because
the base image is not pinned to a digest.

These limitations must remain visible in the final
academic report.

## Traceability

PR #67 implements standalone CLI packaging, Docker
support and packaging regression tests.

Parser and metrics regression corrections are documented
separately in docs/Parser_Regression.md.

