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
containing the project model, metrics report and quality
report.

CLI, JavaFX and reporting components can consume the
same analysis result without duplicating analysis logic.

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

The same ProjectModel is used throughout the workflow.

God Class detection reuses the class-level LOC, CC
and CBO metrics already calculated by the metrics engine.

No changes to AnalysisService were required to integrate
God Class, because the service delegates quality analysis
through the existing QualityEngine interface.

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
| thresholds | Configurable code smell thresholds |
| severities | Severity configuration for code smell detectors |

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
                        "GOD_CLASS_CBO", 5.0
                ),
                Map.of(
                        "LONG_METHOD", FindingSeverity.ERROR,
                        "LONG_PARAMETER_LIST", FindingSeverity.WARNING,
                        "GOD_CLASS", FindingSeverity.ERROR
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

The example enables all three implemented code smell detectors.

God Class requires three threshold values and uses a
single finding severity.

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
- Missing required thresholds for checks configured
  with ERROR severity.

Invalid configuration produces an
IllegalArgumentException with an explanatory message.

Centralizing validation avoids duplicating configuration
rules between the application and quality engine.

Optional detectors without all required thresholds are
skipped and recorded in QualityReport.

For God Class, all three threshold identifiers must be
present to enable the detector.

If God Class is configured with ERROR severity and
any required threshold is absent, the configuration
is rejected before parsing begins.

See [Quality Engine Integration](../quality-engine/QUALITY_ENGINE.md)
for the supported keys and configuration rules.

## 6. Error Handling and Incomplete Analysis

AnalysisService preserves diagnostics produced by
the parser and quality engine.

Examples include:

- SOURCE_DISCOVERY_FAILED
- PARSE_ERROR
- UNRESOLVED_TYPE
- INCOMPLETE_ARCHITECTURE_CHECK
- INCOMPLETE_METRIC

An invalid project directory is handled by the existing
parser implementation rather than by duplicating
directory validation in AnalysisService.

An empty existing directory is distinguished from an
invalid directory.

Confirmed findings remain available even when other
parts of the analysis are incomplete.

For example, incomplete structural references may
produce an incomplete CBO metric.

If God Class detection is enabled, unreliable CBO
prevents a definitive God Class finding and produces
an INCOMPLETE_METRIC diagnostic.

An empty findings list does not necessarily indicate
successful analysis.

Consumers must also inspect diagnostics and skipped checks.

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

Parsing, metric calculation and quality detection remain
the responsibilities of their respective components.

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

God Class integration demonstrates this property:
AnalysisService and its public API remain unchanged.

### DRY

The service reuses existing analysis components,
shared models and the centralized configuration
validator.

Parser validation and quality detection logic are not
duplicated.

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

Contains 17 tests covering:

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

Existing healthy-project and empty-project tests enable
all three implemented detectors.

Existing skipped-check assertions account for God Class
when it has not been configured.

### AnalysisServiceConfigurationTest

Contains 23 test executions verifying that invalid
configuration is rejected before parsing.

A manually implemented test double replaces
ProjectAnalyzer and fails the test if parsing occurs.

The scenarios include:

- Unknown configuration keys.
- Invalid thresholds.
- Missing mandatory thresholds.
- Null configuration values and maps.
- Missing required God Class thresholds.
- Invalid or null God Class threshold values.
- Null God Class severity.
- Incorrect use of detector and threshold identifiers.

Parameterized tests exercise each God Class threshold
independently.

This verifies Fail Fast behaviour independently
of the real parser implementation.

### Validation Results

The following command was executed successfully:

    ./mvnw -pl application -am test

Application module:

| Test class | Tests |
|---|---:|
| AnalysisServiceTest | 17 |
| AnalysisServiceConfigurationTest | 23 |
| DependencyAnalysisIntegrationTest | 4 |
| MetricAnalysisIntegrationTest | 5 |
| SharedFixtureTest | 1 |
| SmokeTest | 1 |
| Total | 51 |

- Failures: 0
- Errors: 0
- Skipped: 0

All modules included in the Maven reactor build
completed successfully.

### Full Project Verification

The God Class contribution passed full Maven verification:

    ./mvnw clean verify

| Module | Tests |
|---|---:|
| shared-model | 29 |
| analysis-core | 294 |
| quality-engine | 167 |
| application | 51 |
| cli | 39 |
| desktop | 73 |
| reporting | 11 |
| **Total** | **664** |

All modules completed successfully.

Azure CI verification and peer review for the God Class
contribution remain pending.

## 9. Remaining Integration Work

- Connect the CLI and JavaFX to AnalysisService.
- Support user-facing configuration and confirmation
  of intentionally skipped optional checks.
- Display findings, diagnostics and skipped checks.
- Verify mandatory quality enforcement and CLI
  exit-code precedence.
- Validate HTML and PlantUML integration.
- Integrate Feature Envy and Unused Private Members.
- Verify God Class Azure CI checks on Linux and Windows.

The production analysis service contribution is part
of Issue #14.

The God Class extension is part of Issue #36.

Final acceptance requires joint end-to-end validation
with the remaining application components.