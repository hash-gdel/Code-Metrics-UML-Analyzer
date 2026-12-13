# Quality Engine Integration

## 1. Overview

DefaultQualityEngine implements the shared QualityEngine
interface and coordinates four quality analysis components:

- TarjanSCC
- ArchitectureRuleChecker
- LongMethodDetector
- LongParameterListDetector

The engine combines their results into a single QualityReport.
The quality engine is integrated with the production
AnalysisService and validated using real Java source files.

See [Production Analysis Service](../application/ANALYSIS_SERVICE.md)
for the Java API, integration tests and usage example.

## 2. Threshold Configuration

Thresholds are supplied through a Map<String, Double>.

| Configuration key | Meaning |
|---|---|
| LONG_METHOD | Maximum allowed LOC |
| LONG_PARAMETER_LIST | Maximum allowed parameter count |

No default threshold values are hardcoded in the quality engine.

Thresholds must be finite, non-negative integers within
the supported integer range.

Invalid thresholds are rejected with an
IllegalArgumentException.

A violation occurs when the measured value is strictly
greater than the configured threshold.

## 3. Severity Configuration

Following team approval, the QualityEngine interface accepts
an additional Map<String, FindingSeverity> parameter.

This allows the severity of each code smell detector
to be configured independently.

The existing FindingSeverity enum supports:

- INFO: informational finding.
- WARNING: non-blocking quality violation.
- ERROR: quality violation intended to block CI.

If no severity is supplied for an enabled detector,
WARNING is used by default, as agreed by the team.

Thresholds determine whether a code smell exists.
Severity determines how the violation should be enforced.

Severity configuration does not modify the detection
algorithms.

Actual CI enforcement is handled separately by the
application and CLI integration layers.

## 4. Skipped Checks

When a threshold is absent, the corresponding optional
code smell detector is skipped.

The skipped detector is recorded in the skippedChecks
attribute of QualityReport.

This distinguishes skipped checks from executed checks
that produced no findings.

Package cycle detection and architecture rule checking
do not depend on code smell thresholds.

The approved GUI behaviour is to request confirmation
before proceeding with missing thresholds.

GUI confirmation and CLI configuration support remain
to be integrated.

Mandatory CI checks must not silently pass when skipped
or when their analysis cannot be completed reliably.

## 5. Incomplete Analysis

Missing, incomplete or invalid LOC metrics produce an
INCOMPLETE_METRIC diagnostic with ERROR severity.

DefaultQualityEngine preserves these diagnostics while
allowing independent quality checks to continue.

Missing information must not be interpreted as
confirmation that no quality violation exists.

An incomplete check is different from an intentionally
skipped check.

## 6. Shared Model and Immutability

QualityReport contains:

- Confirmed quality findings.
- Package dependency cycles.
- Analysis diagnostics.
- Skipped quality checks.

The skippedChecks attribute is private and final.

List.copyOf() is used to prevent external modification
and preserve the immutability of the shared model.

The original three-argument QualityReport constructor
is preserved for backward compatibility.

The addition of skippedChecks and the extension of
the QualityEngine interface were approved by the team.

## 7. Software Engineering Principles

### Single Responsibility Principle (SRP)

Each detector is responsible for its own detection logic.
DefaultQualityEngine coordinates the quality components.
User interaction and CI enforcement remain outside
the detectors.

### Dependency Inversion Principle (DIP)

The application can access the quality engine through
the shared QualityEngine interface.

### Open/Closed Principle (OCP)

Thresholds and severities can be changed without
modifying the individual detection algorithms.

### Information Hiding

QualityReport protects its internal collections through
immutable attributes and defensive copying.

### KISS and DRY

The implementation reuses existing detectors, shared
model classes and the FindingSeverity enum.

## 8. Testing

DefaultQualityEngineTest contains 15 integration tests
using real quality components and manually constructed
shared-model objects.

The tests cover:

- Empty projects with missing thresholds.
- Package cycle detection.
- Forbidden dependency detection.
- Long Method detection and default severity.
- Long Parameter List detection and default severity.
- Combined quality results and independent severities.
- Invalid numerical thresholds.
- Incomplete metric diagnostics.
- Missing Long Parameter List threshold.
- Missing Long Method threshold.
- Missing both thresholds.
- Continued analysis when LOC is missing.
- Healthy projects.
- Skipping detectors on nonempty projects.
- Empty projects with all detectors enabled.

QualityReportTest contains two additional tests
verifying the immutability and defensive copying
of skippedChecks.

### Validation Results

- Quality engine: 85 tests.
- Shared model: 29 tests.
- DefaultQualityEngineTest: 15 integration tests.
- DefaultQualityEngineConfigurationTest: 10 configuration tests.
- Root Maven clean verify: BUILD SUCCESS.
- All seven application modules completed successfully.
### Test Commands

Run quality-engine tests:

    ./mvnw -pl quality-engine -am test

Run shared-model tests:

    ./mvnw -pl shared-model test

Run all project tests:

    ./mvnw clean test

## 9. Remaining Integration Work

- Support threshold and severity configuration in
  the user-facing application.
- Implement confirmation for missing optional thresholds.
- Display skipped checks in user-facing reports.
- Verify CI enforcement and exit-code behaviour.
- Integrate the remaining code smell detectors.

## 10. Configuration Validation

Following the review of PR #55, configuration validation
is performed before executing quality checks.

Validation is centralized in QualityConfigurationValidator,
which is reused by DefaultQualityEngine and AnalysisService.

The validator rejects:

- Null threshold maps.
- Null severity maps.
- Unknown or null threshold identifiers.
- Unknown or null severity identifiers.
- Null threshold values.
- Null severity values.
- Invalid numerical thresholds.
- Missing thresholds for checks configured with ERROR severity.

Invalid configurations produce an IllegalArgumentException
with an explanatory message.

AnalysisService validates the configuration before invoking
the source parser.

This follows the Fail Fast principle and prevents
mandatory checks from silently being skipped.

Centralizing validation respects DRY and ensures consistent
configuration rules across both entry points.

Empty configuration maps are permitted.

Missing thresholds for optional checks remain permitted
and are recorded in skippedChecks.

The existing five-argument QualityEngine interface
is preserved without adding a backward-compatible overload.

DefaultQualityEngineConfigurationTest contains ten
configuration tests, including two regression tests
for null configuration maps.

AnalysisServiceConfigurationTest contains eight tests
verifying that invalid configuration is rejected
before parsing begins.

CLI integration must translate invalid configuration
into exit code 3.