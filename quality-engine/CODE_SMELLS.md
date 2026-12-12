
# Code Smell Detection

## 1. Overview

The Code Metrics & UML Analyzer project aims to support five code-smell detectors:

1. Long Method
2. Long Parameter List
3. God Class
4. Feature Envy
5. Unused Private Members

This document currently covers the first two detectors, implemented as part of GitHub Issue #12.

The remaining detectors are planned for future implementation.

## 2. Long Method Detector

**Class:** `LongMethodDetector.java`

Detects methods and constructors whose Lines of Code (LOC) exceed a configurable threshold.

### Detection Rule

A violation occurs when:

    actual LOC > configured maximum LOC

A method or constructor with LOC equal to the threshold is allowed.

### Implementation

The detector uses:

- `ProjectModel` to access classes and methods.
- `MetricsReport` to retrieve LOC metrics.
- `MethodInfo` to identify methods and constructors and their source locations.
- `QualityFinding` to report confirmed violations.
- `AnalysisDiagnostic` to report invalid or incomplete analysis.

Both regular methods and constructors with executable bodies are checked.

Abstract and native methods are excluded because they have no executable body.

Only complete, non-negative LOC metrics are used to evaluate violations.

Missing, incomplete, duplicate, or negative LOC metrics produce an `INCOMPLETE_METRIC` diagnostic with `ERROR` severity.

A negative LOC value is treated as invalid metric data, never as a confirmed pass.

The detector indexes LOC metrics by method identifier to avoid repeatedly searching the complete metrics report.

### Complexity

Let:

- M = number of methods and constructors.
- L = number of metric entries.

Expected time complexity: O(M + L).

Additional memory complexity: O(L), excluding findings and diagnostics.

## 3. Long Parameter List Detector

**Class:** `LongParameterListDetector.java`

Detects methods and constructors with more parameters than the configured maximum.

### Detection Rule

A violation occurs when:

    method.getParameters().size() > configured maximum

A method or constructor with a parameter count equal to the threshold is allowed.

### Implementation

The detector uses:

- `ProjectModel` to access classes and methods.
- `MethodInfo` to retrieve parameter lists.
- `QualityFinding` to report violations.

Unlike Long Method, this detector does not require `MetricsReport` because the parameters are already available in `MethodInfo`.

Both regular methods and constructors are checked.

### Complexity

Let M be the number of methods and constructors.

Time complexity: O(M).

Additional memory is proportional to the number of generated findings.

## 4. Findings and Diagnostics

Both detectors return a `QualityReport`.

Confirmed violations produce `QualityFinding` objects containing:

- Finding ID: `LONG_METHOD` or `LONG_PARAMETER_LIST`
- Configurable finding severity
- Method identifier
- Source location
- Actual measured value
- Configured threshold

Missing, incomplete, duplicate, or negative LOC metrics generate `AnalysisDiagnostic` objects with:

- Code: `INCOMPLETE_METRIC`
- Severity: `DiagnosticSeverity.ERROR`
- Affected method identifier
- Source location
- Diagnostic message

This prevents unreliable LOC data from being silently treated as successful.

An incomplete or invalid LOC value does not produce a confirmed Long Method violation.

## 5. Configuration

Thresholds are passed as arguments to the detectors.

No default threshold values are hardcoded.

Finding severity is configurable using `FindingSeverity`:

- `WARNING`: intended for non-blocking warnings.
- `ERROR`: intended for CI-blocking quality violations.

Diagnostic severity for invalid or incomplete LOC is always `DiagnosticSeverity.ERROR`.

The final decision about CI exit codes belongs to the application and CLI integration layers.

Negative thresholds are rejected with an `IllegalArgumentException`.

A violation occurs only when the actual value is strictly greater than the configured threshold.

## 6. Testing

JUnit tests verify:

- Values below the threshold
- Values equal to the threshold
- Values above the threshold
- Configurable finding severity
- Invalid thresholds
- Missing and incomplete LOC metrics
- Duplicate LOC metrics
- Negative LOC metrics
- Methods and constructors
- Abstract and native method exclusions
- Multiple methods and classes
- Overloaded methods
- Preservation of source locations and method identifiers
- Filtering unrelated metrics
- Empty projects
- Partial analysis

Test coverage includes:

- 17 tests for `LongMethodDetector`
- 13 tests for `LongParameterListDetector`

The shared test-only class `CodeSmellTestFixtures` provides reusable helpers for:

- Creating `ClassInfo` objects
- Creating `ProjectModel` objects
- Verifying source location coordinates

This avoids repeating the same test fixture logic across both detector test classes.

The detectors can be tested using hand-built shared-model objects without requiring the Java source parser or user interface.

Run the quality-engine tests from the repository root:

    ./mvnw -pl quality-engine -am clean test

## 7. Future Work

Three additional code-smell detectors remain to be implemented:

- God Class
- Feature Envy
- Unused Private Members

Their detection criteria, thresholds, implementations, and tests will be documented here when completed.

The shared test fixtures can be reused by additional detector tests.

The Long Method and Long Parameter List detectors are
integrated through DefaultQualityEngine, which implements
the shared QualityEngine interface.

The integration supports configurable thresholds,
independent finding severities, skipped checks and
incomplete metric diagnostics.

See [Quality Engine Integration](QUALITY_ENGINE.md)
for implementation details and integration tests.