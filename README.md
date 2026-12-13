# Code Metrics & UML Analyzer

A Java 17 static analysis tool for understanding Java source code and evaluating software quality. It reconstructs UML structure, computes code metrics, detects code smells and package dependency cycles, and checks configurable architecture rules without executing the analyzed program.

The JavaFX desktop application, standalone command-line interface (CLI) and reusable Java API share the same analysis service. The CLI also supports HTML reporting and automated quality checks in CI pipelines.

## Features

- Java source parsing and semantic analysis using the JDK Compiler Tree API.
- UML class diagrams reconstructed from source declarations and structural relationships.
- Six code metrics: LOC, CC, CBO, LCOM4, DIT and NOC.
- Five code-smell detectors: Long Method, Long Parameter List, God Class, Feature Envy and Unused Private Members.
- Directed package dependency graphs and cycle detection using Tarjan's strongly connected components algorithm.
- Configurable forbidden package dependencies, quality thresholds and finding severities.
- Most-complex-class summary, interactive JavaFX workspace, PlantUML (`.puml`) and PNG exports, and HTML reports.
- Standalone CLI with meaningful exit codes, Docker distribution and a reusable Java analysis API.
- Explicit diagnostics, partial metrics and skipped checks when analysis cannot establish reliable results.

### Metrics

| Metric | Meaning |
| --- | --- |
| LOC | Physical source lines containing code, excluding blank and comment-only lines |
| CC | Cyclomatic complexity: 1 plus decision points per executable; class CC sums declared executable complexities |
| CBO | Number of distinct structural type dependencies |
| LCOM4 | Number of connected components of eligible instance methods |
| DIT | Depth of the explicit superclass hierarchy, excluding implicit inheritance from `Object` |
| NOC | Number of direct subclasses within the analyzed project |

Metric conventions are documented in [Code Metrics](analysis-core/METRICS.md). Smell findings are heuristic indications, not definitive judgments about code quality.

## Architecture

The project is organized into seven Maven modules. The shared model defines common data structures and interfaces; application-level orchestration separates analysis from presentation and delivery.

| Module | Responsibility | Direct production module dependencies |
| --- | --- | --- |
| `shared-model` | Immutable analysis data and interfaces | None |
| `analysis-core` | Java parsing, metrics, UML and dependency extraction | `shared-model` |
| `quality-engine` | Code smells, cycle detection, architecture and complexity checks | `shared-model` |
| `application` | Coordinates the analysis workflow through `AnalysisService` | `analysis-core`, `quality-engine` |
| `reporting` | HTML report generation | `application` |
| `cli` | Argument handling, analysis execution and exit-code policy | `application`, `reporting` |
| `desktop` | JavaFX workspace, visualization and exports | `application`, `reporting`, `shared-model` |

### Analysis workflow

```mermaid
flowchart LR
    A[Java source] --> B[Parser and semantic analysis]
    B --> C[Immutable ProjectModel]
    C --> D[Metric calculation]
    C --> E[Quality checks]
    D --> E
    C --> F[AnalysisResult]
    D --> F
    E --> F
    F --> G[CLI]
    F --> H[JavaFX]
    F --> I[HTML reporting]
```

`AnalysisService` validates the configuration, coordinates the parser, metrics engine and quality engine, and returns a shared `AnalysisResult`. The CLI and desktop application therefore do not maintain separate implementations of the analysis algorithms.

## Getting started

### Prerequisites

- JDK 17 (a full JDK is required for the Compiler Tree API).
- Git.
- Docker, only for container-based execution.
- A graphical desktop environment for JavaFX; Linux headless GUI tests require Xvfb.

Maven Wrapper is included (Maven 3.9.16). A separate Maven installation is not required. Set `JAVA_HOME` to the JDK 17 installation and ensure Java is on `PATH`.

```bash
java -version
javac -version
git clone https://github.com/hash-gdel/Code-Metrics-UML-Analyzer.git
cd Code-Metrics-UML-Analyzer
```

### Build and verify

From the repository root on macOS or Linux:

```bash
./mvnw clean verify
```

On Windows (PowerShell):

```powershell
.\mvnw.cmd clean verify
```

On a Linux machine without a display, use `xvfb-run -a bash ./mvnw clean verify` after installing Xvfb and xauth.

The verification phase includes unit tests, integration tests and JaCoCo coverage generation. The CLI standalone JAR is produced at `cli/target/cli-1.0-SNAPSHOT-standalone.jar`.

## Usage

### Desktop application

The desktop module uses JavaFX 17.0.12. Install the reactor artifacts into the local Maven repository, then start the JavaFX module:

```bash
./mvnw clean install
./mvnw -pl desktop javafx:run
```

On Windows, replace `./mvnw` with `.\mvnw.cmd`.

Select the Java source directory in the application, configure the analysis where needed, and inspect the resulting UML, metrics, quality findings and package dependencies. The workspace supports HTML report export, PlantUML (`.puml`) export and PNG export of the displayed UML diagram.

### Command-line interface

To build only the CLI and its dependencies:

```bash
./mvnw -pl cli -am clean verify
```

Run the standalone executable from the repository root (replace the source path with an existing Java source directory):

```bash
java -jar cli/target/cli-1.0-SNAPSHOT-standalone.jar /path/to/java/source --html report.html --allow-skipped
```

`--allow-skipped` explicitly permits unconfigured optional checks to be skipped. This basic example does not run all five smell detectors. Configure their required thresholds and severities to enable them; unused-private-member detection requires an explicit severity rather than a threshold. The flag does not disable mandatory configured checks or turn incomplete analysis into a successful result.

To list all supported options, checks, threshold keys and severities:

```bash
java -jar cli/target/cli-1.0-SNAPSHOT-standalone.jar --help
```

#### Architecture and quality policy example

Architecture rule files are UTF-8 text with one forbidden dependency per line. The repository includes a controlled fixture with the following rule:

```text
forbid ui -> database
```

Package names are exact and case-sensitive. Rules check direct dependencies, not transitive reachability. The following example uses the controlled validation fixture already included in the repository:

```bash
java -jar cli/target/cli-1.0-SNAPSHOT-standalone.jar \
  docs/validation/fixtures/controlled/src \
  --rules docs/validation/fixtures/controlled/rules.txt \
  --threshold MAX_CLASS_CC=35 \
  --severity MAX_CLASS_CC=ERROR \
  --allow-skipped --html controlled-report.html
```

The fixture intentionally contains a forbidden dependency and a package cycle. The documented architecture-violation exit code is `1`. Inspect the HTML report rather than treating this expected nonzero result as a crash.

Use `--classpath` with dependency paths when external types are required for semantic analysis. Thresholds are user-configurable; the example threshold is not a universal quality standard.

| Exit code | Meaning |
| --- | --- |
| `0` | Successful analysis with no failing mandatory checks |
| `1` | Architecture violation |
| `2` | Mandatory quality limit exceeded |
| `3` | Invalid arguments or configuration |
| `4` | Fatal or incomplete analysis |
| `5` | Internal application failure |

Failure precedence: `5 > 3 > 4 > 1 > 2 > 0`. Inspect exit codes with `echo $?` in Bash/Zsh or `$LASTEXITCODE` in PowerShell immediately after execution.

### Java API

The `application` module exposes `AnalysisService`, which accepts the source path, classpath, architecture rules, quality thresholds and severities. Consumers receive an immutable analysis result containing the project model, metrics and quality report. See [Production Analysis Service](application/ANALYSIS_SERVICE.md) for the API example and integration details.

A local Java API avoids an unnecessary network layer: both supported front ends execute the analysis locally.

### Docker

Build the multi-stage CLI image:

```bash
docker build -t codemetrics:local .
```

On macOS or Linux, set the input to an existing absolute source directory and the output to a writable directory:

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

The source mount is read-only; the HTML report persists in the output directory after the container exits. The container contains a JDK 17 runtime for source analysis and does not include JavaFX.

See [Packaging and Delivery](docs/Packaging.md) for distribution details and smoke tests.

## Testing and quality evidence

The test suite uses JUnit 5, TestFX, Maven Surefire and Failsafe. Tests cover normal, boundary and error cases, including malformed input, incomplete metrics, architecture violations and CLI exit behavior. Regression tests protect existing behavior during refactoring.

Run a focused module test:

```bash
./mvnw -pl quality-engine -am test
```

Run packaging smoke tests after building the standalone JAR and Docker image:

```bash
bash scripts/packaging-smoke.sh jar
bash scripts/packaging-smoke.sh docker
```

### Recorded project-wide verification

| Measurement | Result |
| --- | ---: |
| Test executions | 1,113 |
| Failures / errors / skips | 0 / 0 / 0 |
| Combined line coverage | 92.02% |
| Combined branch coverage | 83.70% |
| Combined instruction coverage | 93.29% |

These figures come from the documented local Maven verification of commit `73fd1d7`. Combined coverage is calculated from summed covered and missed counters across the seven module reports, not by averaging module percentages. They are a measured baseline, not a claim about an unverified later commit.

JaCoCo reports are generated under each applicable module's `target/site/jacoco/` directory. See [Testing and Coverage](TESTING.md) for the detailed results and limitations.

## Continuous integration and delivery

The Azure pipeline in [`azure-pipelines.yml`](azure-pipelines.yml) verifies builds on Linux and Windows, publishes JUnit test results and JaCoCo coverage, and runs a mandatory self-analysis quality gate on Linux. The gate analyzes the `quality-engine` production sources with a maximum class CC of 35 and configured architecture rules. Any nonzero CLI exit fails the gate.

The standalone CLI packaging job depends on successful verification and publishes the `standalone-cli` artifact. The pipeline also publishes coverage and self-analysis reports. [Azure CI](AZURE_CI.md) records the verified development-branch run and remaining final artifact checks; pipeline configuration alone is not proof of successful final execution.

Full-project self-analysis has been demonstrated locally. Automated enforcement currently covers the quality-engine module rather than the entire project. See [Self-Analysis](SELF_ANALYSIS.md).

## Software engineering practices

| Practice | Application and rationale |
| --- | --- |
| Facade | `AnalysisService` exposes one reusable operation and hides orchestration details from the front ends. |
| Dependency inversion | The service receives shared analyzer and engine interfaces, allowing implementations to be replaced and tested independently. |
| Visitor-style traversal | Compiler Tree API scanners separate syntax traversal from model extraction. |
| SRP and information hiding | Parsing, metric calculation, quality policies and presentation have separate responsibilities. Immutable shared data protects analysis results. |
| DRY | CLI and GUI reuse the same service; quality checks reuse existing metrics and centralized metric validation. |
| KISS and YAGNI | Standard Java/Maven tooling, a local API and a CLI-only Docker image avoid unnecessary deployment complexity. |
| TDD and regression safety | Red–Green–Refactor was used for targeted behavior changes; focused regression tests and peer review support incremental refactoring. |

For example, PR #63 reduced the measured maximum method complexity in the quality engine from 23 to 7 and maximum method LOC from 134 to 59, while increasing its test executions from 318 to 355. See [Refactoring](REFACTORING.md) for the implementation rationale and measured results.

Development is coordinated through assigned GitHub Issues, focused branches, pull requests and the [project board](https://github.com/users/hash-gdel/projects/1). Shared interfaces and cross-module integration are joint responsibilities.

## Validation

The analyzer was evaluated against Apache Commons CSV 1.8 (revision `660f7c9f853092ec8abf5d6c81d260e3c80c2194`) and a controlled architecture fixture.

| Evidence | Recorded result |
| --- | --- |
| External project | 12 source files, 15 type declarations |
| Metric results | 472 total, 446 complete, 26 partial |
| Quality findings | 40 |
| Most complex class | `CSVFormat`, CC = 244; independently checked |
| Controlled fixture | 1 package cycle, forbidden dependency, exit code 1 |
| GUI and CLI | Representative outputs and exports manually compared |
| Standalone JAR and Docker | Functional smoke tests passed for exit codes 0–4 |

The external analysis reported incomplete results; partial metrics were retained rather than silently accepted. These checks establish representative correctness, not exhaustive correctness or scalability. See [Real-Project Validation](docs/validation/Real_Project_Validation.md) and [Packaging and Delivery](docs/Packaging.md) for reproduction commands and outstanding checks.

## Known limitations

- External type resolution depends on the supplied classpath; some metrics may be partial when the necessary information is missing.
- Unicode escapes may lead to incomplete LOC measurements and affected quality checks.
- Code-smell detection is heuristic; reflection and serialization can produce false-positive unused-member findings.
- UML is derived from structural source information and does not infer composition, aggregation or multiplicities.
- Architecture rules currently support exact package names and direct dependencies, not wildcard rules.
- External validation covers one pinned project and controlled fixtures, not a large-scale benchmark.
- Full-project automated quality enforcement, native Windows/Linux installers and automated release publication remain outstanding.

## Technical documentation

| Topic | Document |
| --- | --- |
| Shared data model | [Shared Model](docs/Shared_Model.md) |
| Source parsing | [Parser](analysis-core/PARSER.md) |
| Metric conventions | [Metrics](analysis-core/METRICS.md) |
| Parser regression corrections | [Parser Regression](docs/Parser_Regression.md) |
| Code-smell detectors | [Code Smells](quality-engine/CODE_SMELLS.md) |
| Architecture policy | [Architecture Rules](quality-engine/ARCHITECTURE_RULES.md) |
| Analysis API | [Analysis Service](application/ANALYSIS_SERVICE.md) |
| Testing and coverage | [Testing](TESTING.md) |
| Refactoring | [Refactoring](REFACTORING.md) |
| CI and quality gates | [Azure CI](AZURE_CI.md), [Self-Analysis](SELF_ANALYSIS.md) |
| Distribution | [Packaging](docs/Packaging.md) |
| External validation | [Real-Project Validation](docs/validation/Real_Project_Validation.md) |

## Contributors

Developed as a Software Engineering course project at UM6P.

- [Soukaina El Kessiri](https://github.com/hash-gdel) — source analysis, metrics, UML, validation and packaging.
- [Nada El Farissi](https://github.com/Nada-El-Farissi) — quality engine, architecture analysis, refactoring and testing.
- [Soukaina El Jaouhari](https://github.com/soukaina-elj) — application integration, GUI, CLI, reporting and CI/CD.
