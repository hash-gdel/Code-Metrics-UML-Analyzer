# Production Analysis Service

## 1. Overview

AnalysisService provides a reusable Java API that
coordinates the complete source analysis workflow.

It is located in the application module and implements
the orchestration required by Issue #14.

The service combines three components:

- ProjectAnalyzer
- MetricsEngine
- QualityEngine

The service returns a single immutable AnalysisResult
containing the project model, metrics report and
quality report.

CLI, JavaFX and reporting components can consume
the same analysis result without duplicating analysis
logic.

## 2. Analysis Workflow

The service performs the following operations:

1. Validate the quality configuration.
2. Analyze the Java source files.
3. Calculate metrics from the extracted ProjectModel.
4. Execute quality checks using the project and metrics.
5. Return an AnalysisResult.

The quality engine internally coordinates:

- Package cycle detection using Tarjan's algorithm.
- Architecture rule checking.
- Long Method detection.
- Long Parameter List detection.
- God Class detection.
- Feature Envy detection.
- Unused Private Members detection.
- Standalone class complexity checking.

The same ProjectModel is used throughout the workflow.

God Class detection reuses class-level LOC, CC and
CBO metrics already calculated by the metrics engine.

Feature Envy and Unused Private Members reuse existing
member-reference information supplied by the parser.

No additional production changes to AnalysisService
were required to integrate these detectors because
the service delegates quality analysis through the
existing QualityEngine interface.

## 3. Public Java API

The AnalysisService constructor receives three
dependencies through shared interfaces:

    AnalysisService(
        ProjectAnalyzer projectAnalyzer,
        MetricsEngine metricsEngine,
        QualityEngine qualityEngine
    )

The public analysis operation is:

    AnalysisResult analyze(
        Path projectPath,
        List<Path> classpathEntries,
        List<ArchitectureRule> rules,
        Map<String, Double> thresholds,
        Map<String, FindingSeverity> severities
    )

### Parameters

| Parameter | Description |
|---|---|
| projectPath | Directory containing Java source files |
| classpathEntries | External dependencies required for type resolution |
| rules | Forbidden package dependency rules |
| thresholds | Configurable numerical quality thresholds |
| severities | Severity configuration and activation of Unused Private Members |

Empty collections are permitted when the corresponding
configuration is not required.

Threshold and severity maps must not be null.

## 4. Usage Example

```java
import org.codemetrics.application.AnalysisService;
import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.quality.DefaultQualityEngine;
import org.codemetrics.model.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class Example {

    public static void main(String[] args) {

        AnalysisService service = new AnalysisService(
                new JavaProjectAnalyzer(),
                new JavaMetricsEngine(),
                new DefaultQualityEngine()
        );

        AnalysisResult result = service.analyze(
                Path.of("path/to/project"),
                List.of(),
                List.of(
                        new ArchitectureRule("ui", "database")
                ),
                Map.of(
                        "LONG_METHOD", 50.0,
                        "LONG_PARAMETER_LIST", 5.0,
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0,
                        "FEATURE_ENVY", 3.0
                ),
                Map.of(
                        "LONG_METHOD", FindingSeverity.ERROR,
                        "LONG_PARAMETER_LIST", FindingSeverity.WARNING,
                        "GOD_CLASS", FindingSeverity.ERROR,
                        "FEATURE_ENVY", FindingSeverity.WARNING,
                        "UNUSED_PRIVATE_MEMBERS", FindingSeverity.WARNING
                )
        );

        ProjectModel project = result.getProject();
        MetricsReport metrics = result.getMetrics();
        QualityReport quality = result.getQuality();

        System.out.println(
                "Classes: " + project.getClasses().size()
        );

        System.out.println(
                "Metrics: " + metrics.getValues().size()
        );

        System.out.println(
                "Findings: " + quality.getFindings().size()
        );

        System.out.println(
                "Package cycles: " + quality.getPackageCycles()
        );

        System.out.println(
                "Skipped checks: " + quality.getSkippedChecks()
        );

        System.out.println(
                "Project diagnostics: "
                        + project.getDiagnostics().size()
        );

        System.out.println(
                "Quality diagnostics: "
                        + quality.getDiagnostics().size()
        );
    }
}
```

The thresholds in this example are illustrative values,
not hardcoded or agreed project defaults.

The example enables all five implemented code smell
detectors.

God Class requires three threshold values and uses
a single finding severity.

Feature Envy requires one threshold.

Unused Private Members does not require a numerical
threshold and is enabled through its explicit severity
configuration.

The example displays analysis results and does not
implement CLI exit-code handling.

## 5. Configuration Validation

Quality configuration is validated before source
analysis begins.

AnalysisService reuses QualityConfigurationValidator,
which is also used by DefaultQualityEngine.

The validator rejects:

- Null threshold maps.
- Null severity maps.
- Unknown or null threshold identifiers.
- Unknown or null severity identifiers.
- Null threshold values.
- Null severity values.
- Invalid numerical thresholds.
- Missing required thresholds for threshold-based
  checks configured with ERROR severity.
- Numerical thresholds for UNUSED_PRIVATE_MEMBERS.

Invalid configuration produces an
IllegalArgumentException with an explanatory message.

Centralizing validation avoids duplicating configuration
rules between the application and quality engine.

### Optional Detector Activation

Optional threshold-based detectors without all
required thresholds are skipped and recorded in
QualityReport.

For God Class, all three threshold identifiers must
be present to enable the detector.

If God Class is configured with ERROR severity and
any required threshold is absent, the configuration
is rejected before parsing begins.

Feature Envy is enabled when its threshold is
provided.

If Feature Envy is configured with ERROR severity
but its threshold is absent, the configuration is
rejected before parsing begins.

Unused Private Members is enabled when its
severity is explicitly configured.

If the severity identifier is absent, the detector
is skipped.

An ERROR-level Unused Private Members check does
not require a numerical threshold.

See [Quality Engine Integration](../quality-engine/QUALITY_ENGINE.md)
for supported keys and configuration rules.

## 6. Error Handling and Incomplete Analysis

AnalysisService preserves diagnostics produced by
the parser and quality engine.

Examples include:

- SOURCE_DISCOVERY_FAILED
- PARSE_ERROR
- UNRESOLVED_TYPE
- UNRESOLVED_MEMBER
- MISSING_SOURCE_POSITION
- UNSUPPORTED_CONSTRUCT
- INCOMPLETE_ARCHITECTURE_CHECK
- INCOMPLETE_METRIC
- INCOMPLETE_REFERENCE_ANALYSIS

An invalid project directory is handled by the
existing parser implementation rather than by
duplicating directory validation in AnalysisService.

An empty existing directory is distinguished from
an invalid directory.

Confirmed findings remain available even when other
parts of the analysis are incomplete.

### Incomplete Metric Analysis

Incomplete structural references may produce an
incomplete CBO metric.

If God Class detection is enabled, unreliable CBO
prevents a definitive God Class finding for the
affected class and produces an INCOMPLETE_METRIC
diagnostic.

### Incomplete Reference Analysis

Feature Envy and Unused Private Members depend on
reference information extracted during source analysis.

Known incomplete relevant references can prevent
reliable detection.

The quality engine preserves INCOMPLETE_REFERENCE_ANALYSIS
diagnostics generated by these detectors.

The detectors suppress unsupported findings when
relevant incompleteness is known.

Confirmed usage remains valid for Unused Private
Members even when other reference information
is incomplete.

The current parser does not extract method and
constructor references using the Java :: operator.

This limitation can affect unused-member detection.

The planned parser correction and compatibility
tests are assigned to Issue #45.

Reflection, dynamic invocation and runtime
reachability limitations are documented in
[Code Smell Detection](../quality-engine/CODE_SMELLS.md).

### Interpretation of Results

An empty findings list does not necessarily indicate
successful analysis.

Consumers must also inspect project diagnostics,
quality diagnostics and skipped checks.

The application service does not assign CLI exit codes.

Exit-code mapping and mandatory quality enforcement
must be handled by the appropriate integration layer.

## 7. Software Engineering Principles

### Facade Pattern

AnalysisService provides one entry point for the
analysis workflow.

Consumers do not need to coordinate parser, metrics
and quality components individually.

### Single Responsibility Principle (SRP)

AnalysisService coordinates the workflow.

Parsing, metric calculation and quality detection
remain the responsibilities of their respective
components.

Presentation and exit-code handling remain outside
the analysis service.

### Dependency Inversion Principle (DIP)

The three main analysis dependencies are injected
through shared interfaces.

This reduces coupling and allows alternative
implementations and test doubles to be supplied.

### Open/Closed Principle (OCP)

New quality detectors can be integrated within the
quality engine without modifying the analysis service.

God Class, Feature Envy and Unused Private Members
demonstrate this property.

AnalysisService and its public API remain unchanged
while new detection capabilities are introduced
through QualityEngine.

### DRY

The service reuses existing analysis components,
shared models and the centralized configuration
validator.

Parser validation and quality detection logic
are not duplicated.

Metric-based detectors reuse calculated metrics.

Reference-based detectors reuse extracted member
references.

### Fail Fast

Invalid quality configuration is rejected before
the parser is invoked.

Required constructor dependencies cannot be null.

### Immutability

The service returns the existing immutable shared
AnalysisResult without introducing mutable result
models or modifying shared contracts.

### KISS and YAGNI

The implementation uses a straightforward Java facade
without introducing unnecessary frameworks, additional
orchestration services or speculative abstractions.

## 8. Testing

### AnalysisServiceTest

Integration tests cover:

1. Real Java source parsing, LOC, CC and code smells.
2. Architecture violations and package cycles.
3. Healthy projects with mandatory checks enabled.
4. Incomplete architecture diagnostics.
5. Incomplete LOC diagnostics.
6. Empty projects.
7. Invalid project directory diagnostics.
8. Java syntax error diagnostics.
9. Confirmed findings during incomplete analysis.
10. Valid acyclic package dependencies.
11. External classpath resolution.
12. Null ProjectAnalyzer dependency.
13. Null MetricsEngine dependency.
14. Null QualityEngine dependency.
15. God Class detection using real class-level metrics.
16. Incomplete God Class diagnostics from unresolved types.
17. Optional God Class skipping with partial configuration.
18. Feature Envy and Unused Private Members detection
    from real Java source.
19. Private member usage through initializers and
    supported nested classes.
20. Suppression of unsupported reference-based findings
    when reference resolution is incomplete.

Existing skipped-check assertions account for all
five smell detectors and the standalone class complexity check.

The integration tests distinguish skipped checks,
completed checks and incomplete results.

### AnalysisServiceConfigurationTest

Configuration tests verify that invalid quality
configuration is rejected before parsing.

A manually implemented test double replaces
ProjectAnalyzer and fails the test if parsing occurs.

The scenarios include:

- Unknown configuration keys.
- Invalid numerical thresholds.
- Missing mandatory thresholds.
- Null configuration values and maps.
- Missing required God Class thresholds.
- Invalid or null God Class threshold values.
- Null God Class severity.
- Incorrect use of detector and threshold identifiers.
- Missing mandatory Feature Envy thresholds.
- Invalid Feature Envy threshold values.
- Numerical thresholds supplied for Unused
  Private Members.
- Null reference-detector severities.

Parameterized tests exercise different invalid
configurations without duplicating test logic.

This verifies Fail Fast behaviour independently
of the real parser implementation.

### Other Application Tests

DependencyAnalysisIntegrationTest verifies dependency
analysis integration.

MetricAnalysisIntegrationTest verifies integration
with the metrics engine.

SharedFixtureTest and SmokeTest provide additional
application-level verification.

### Validation Results

Application and upstream module tests can be executed
using:

    ./mvnw -pl application -am test

Following the reference-based detector implementation,
the application module contains 64 recorded test
executions.

The previous God Class verification recorded 51
application test executions.

The contribution therefore added 13 application-level
test executions.

### Historical Full Project Verification

The full project passed Maven verification on
December 13, 2026:

    ./mvnw clean verify

| Module | Previous verification | Current verification |
|---|---:|---:|
| shared-model | 29 | 29 |
| analysis-core | 294 | 294 |
| quality-engine | 167 | 261 |
| application | 51 | 64 |
| cli | 39 | 39 |
| desktop | 73 | 73 |
| reporting | 11 | 11 |
| **Total** | **664** | **771** |

All modules completed successfully.

The project gained 107 test executions compared
with the previous verification.

The successful root build also verifies compatibility
with the existing downstream modules at the tested
revision.

Azure CI verification and peer review remain part
of final acceptance.

## 9. Remaining Integration Work

- Validate CLI and JavaFX integration with
  AnalysisService.
- Validate user-facing detector configuration
  and confirmation of intentionally skipped checks.
- Validate presentation of findings, diagnostics
  and skipped checks.
- Verify mandatory quality enforcement and CLI
  exit-code precedence under Issue #47.
- Validate HTML and PlantUML integration.
- Integrate and verify the planned method-reference
  parser correction under Issue #45.
- Review JaCoCo coverage and important regression
  scenarios under Issue #45.
- Complete Azure CI verification and peer review.

The production analysis service contribution is
part of Issue #14.

The God Class extension is part of Issue #36.

Feature Envy and Unused Private Members are part
of Issue #37.

All five smell detectors are implemented and
integrated locally through the existing analysis
service workflow.

Final acceptance requires joint end-to-end validation
with the remaining application components.

## 10. Class Complexity Gate Integration

AnalysisService supports the new MAX_CLASS_CC check
through the existing QualityEngine interface.

No production changes to AnalysisService or its public
API are required.

Example mandatory configuration:

    Map.of("MAX_CLASS_CC", 50.0)
    Map.of("MAX_CLASS_CC", FindingSeverity.ERROR)

The value 50 is illustrative, not an agreed project limit.

The centralized validator rejects missing mandatory
thresholds and invalid numerical values.

AnalysisServiceComplexityTest adds seven real-source
test executions covering threshold boundaries,
optional activation, mandatory configuration, multiple
classes and combined architecture/complexity findings.

Incomplete metrics are preserved through quality
diagnostics rather than interpreted as successful checks.

See [Self-Analysis Quality Gates](../SELF_ANALYSIS.md)
for the complete policy and remaining integration work.

### Self-Analysis Gate Verification — Issue #47

Full Maven verification completed successfully on
December 13, 2026:

    ./mvnw clean verify

| Module | Previous | Current |
|---|---:|---:|
| shared-model | 29 | 29 |
| analysis-core | 294 | 294 |
| quality-engine | 261 | 318 |
| application | 64 | 71 |
| cli | 39 | 39 |
| desktop | 73 | 73 |
| reporting | 11 | 11 |
| **Total** | **771** | **835** |

All 835 test executions passed, with zero failures,
errors or skipped tests.

The contribution added 57 quality-engine and
7 application test executions, for a total of
64 additional test executions.

These results validate the current development branch,
not the final merged application.
