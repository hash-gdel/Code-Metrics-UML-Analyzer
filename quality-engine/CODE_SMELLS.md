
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

Detects methods whose Lines of Code (LOC) exceed a configurable threshold.

### Detection Rule

A violation occurs when:

    actual LOC > configured maximum LOC

A method with LOC equal to the threshold is allowed.

### Implementation

The detector uses:

- `ProjectModel` to access classes and methods.
- `MetricsReport` to retrieve method LOC metrics.
- `MethodInfo` to identify methods and their source locations.
- `QualityFinding` to report confirmed violations.
- `AnalysisDiagnostic` to report incomplete analysis.

Only complete LOC metrics are used to confirm violations.

Missing, incomplete, or duplicate LOC metrics produce an `INCOMPLETE_METRIC` diagnostic.

Abstract and native methods are excluded because they have no executable body.

## 3. Long Parameter List Detector

**Class:** `LongParameterListDetector.java`

Detects methods and constructors with more parameters than the configured maximum.

### Detection Rule

A violation occurs when:

    method.getParameters().size() > configured maximum

A method with a parameter count equal to the threshold is allowed.

### Implementation

The detector uses:

- `ProjectModel` to access classes and methods.
- `MethodInfo` to retrieve parameter lists.
- `QualityFinding` to report violations.

Unlike Long Method, this detector does not require `MetricsReport` because the parameters are already available in `MethodInfo`.

Both regular methods and constructors are checked.

## 4. Findings and Diagnostics

Both detectors return a `QualityReport`.

Confirmed violations produce `QualityFinding` objects containing:

- Finding ID: `LONG_METHOD` or `LONG_PARAMETER_LIST`
- Configurable finding severity
- Method identifier
- Source location
- Actual measured value
- Configured threshold

Incomplete LOC analysis produces an `AnalysisDiagnostic` with the code `INCOMPLETE_METRIC`.

This prevents incomplete analysis from being silently treated as successful.

## 5. Configuration

Thresholds are passed as arguments to the detectors.

No default threshold values are hardcoded.

Finding severity is configurable using `FindingSeverity`:

- `WARNING`: intended for non-blocking warnings.
- `ERROR`: intended for CI-blocking quality violations.

The final decision about CI exit codes belongs to the application and CLI integration layers.

Negative thresholds are rejected with an `IllegalArgumentException`.

## 6. Testing

JUnit tests verify:

- Values below the threshold
- Values equal to the threshold
- Values above the threshold
- Configurable severity
- Invalid thresholds
- Missing and incomplete LOC metrics
- Duplicate LOC metrics
- Methods and constructors
- Multiple methods
- Preservation of source locations and method identifiers

The detectors can be tested using hand-built shared-model objects without requiring the Java source parser or user interface.

Run the quality-engine tests from the repository root:

    ./mvnw -pl quality-engine -am test

## 7. Future Work

Three additional code-smell detectors remain to be implemented:

- God Class
- Feature Envy
- Unused Private Members

Their detection criteria, thresholds, implementations, and tests will be documented here when completed.

The individual detectors will eventually be integrated through the shared `QualityEngine` interface to produce a combined quality report.
