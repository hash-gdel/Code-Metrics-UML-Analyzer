# Code Metrics & UML Analyzer

A Java 17 desktop and command-line static analysis tool that reads Java projects using the JDK Compiler Tree API, reconstructs UML structure, measures code quality, detects smells and package cycles, checks architecture rules, and reports results for CI.

## First milestone: working vertical slice
1. Agree on an immutable shared data model and interfaces.
2. Create a Java 17 multi-module Maven skeleton with JUnit 5.
3. Parse sample Java classes, fields, methods and inheritance.
4. Calculate nonblank/non-comment LOC and AST-based cyclomatic complexity.
5. Build package dependency edges, detect cycles with Tarjan, and check a simple forbidden-dependency rule.
6. Connect the core to a minimal CLI and basic JavaFX display; demonstrate tests on small Java fixtures.
7. Run a basic Azure build/test pipeline.

This milestone is a foundation, **not a claim that the complete specification is implemented**.

## Agreed technical baseline
- JDK 17, multi-module Maven, JUnit 5, JaCoCo, JavaFX 17.x.
- Immutable shared model built from traditional Java classes (not records).
- Metric conventions: LOC (nonblank/non-comment physical lines), CC (AST decision points, base 1), CBO (structural coupling), LCOM4, DIT (explicit superclass hierarchy), NOC (direct subclasses inside analyzed source).
- CLI codes: `0` pass, `1` architecture violation, `2` quality limit exceeded, `3` configuration/argument error, `4` fatal or insufficient analysis, `5` internal error.
- Missing references are reported as diagnostics; mandatory CI checks must not silently pass on incomplete analysis.

## Collaboration

Development is organized through assigned GitHub Issues,
tracked on our [GitHub Project board](https://github.com/users/hash-gdel/projects/1).

Each team member works on their assigned tasks.
Shared contracts, integration, code reviews and acceptance
tests are joint responsibilities.

## Development setup

### Prerequisites

- JDK 17
- Git
- IntelliJ IDEA (recommended)

The project uses Maven Wrapper with Maven 3.9.16
(the recommended team version). A separate Maven
installation is not required.

Configure JAVA_HOME to point to the JDK 17 installation
and ensure Java is available on PATH.

Verify the Java installation:

```bash
java -version
javac -version
```
### Build and test

On Windows:

```powershell
.\mvnw.cmd clean test
```

On Linux and macOS:

```bash
./mvnw clean test
```
### Test an individual module

For example, to test the quality engine and its dependencies:

```powershell
.\mvnw.cmd -pl quality-engine -am test
```

On Linux and macOS, use `./mvnw` instead.
### Code coverage

Run the verification phase:

```powershell
.\mvnw.cmd clean verify
```

JaCoCo coverage reports are generated in each applicable
module under `target/site/jacoco/`.

For the project-wide testing strategy, final verification
results, detailed module coverage and known limitations,
see [TESTING.md](TESTING.md).

### Module dependencies

- shared-model: independent shared contracts.
- analysis-core: depends on shared-model.
- quality-engine: depends on shared-model.
- application: depends on analysis-core and quality-engine.
- cli: depends on application.
- desktop: depends on application.
- reporting: depends on application.

JavaFX must remain isolated from the analysis and quality
modules. The exact JavaFX patch version is pending team
confirmation.

## Production Analysis Service

The application module provides a reusable Java analysis
service that coordinates source parsing, metric calculation
and quality analysis.

AnalysisService returns a shared immutable AnalysisResult
that can be consumed by the CLI, JavaFX and reporting modules.

Configuration validation is performed before source analysis.
Diagnostics, confirmed findings and skipped checks are
preserved in the analysis result.

For the public Java API, usage example, design decisions
and integration tests, see:

[Production Analysis Service](application/ANALYSIS_SERVICE.md)

Run application integration tests on Linux and macOS:

```bash
./mvnw -pl application -am test
```

On Windows:

```powershell
.\mvnw.cmd -pl application -am test
```

## Command-line interface (CLI)

The CLI accepts a Java project directory as an argument.

### Build

Windows:

```powershell
.\mvnw.cmd -pl cli -am clean test
```

Linux:

```bash
./mvnw -pl cli -am clean test
```

### Execution

Windows:

```powershell
java -cp "cli/target/classes;shared-model/target/classes" org.codemetrics.cli.Main .
$LASTEXITCODE
```

Linux:

```bash
java -cp "cli/target/classes:shared-model/target/classes" org.codemetrics.cli.Main .
echo $?
```

Replace "." with the path of the Java project to analyze.

### Exit codes

| Code | Meaning |
| --- | --- |
| 0 | Successful analysis |
| 1 | Architecture violation |
| 2 | Quality threshold exceeded |
| 3 | Invalid arguments or configuration |
| 4 | Fatal or incomplete analysis |
| 5 | Internal application failure |

Failure precedence: 5 > 3 > 4 > 1 > 2 > 0.

### Current limitations

The real analysis service is not connected yet.
A valid project path returns exit code 4 until integration.

The CLI supports an injected analysis service and the
shared HtmlReporter interface.

The CLI does not depend on JavaFX.