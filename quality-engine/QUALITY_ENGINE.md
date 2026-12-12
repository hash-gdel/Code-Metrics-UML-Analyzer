# Quality Engine Integration

## 1. Overview

DefaultQualityEngine implements the shared QualityEngine
interface and coordinates five quality analysis components:

- TarjanSCC
- ArchitectureRuleChecker
- LongMethodDetector
- LongParameterListDetector
- GodClassDetector

The engine combines their results into a single QualityReport.

The quality engine is integrated with the production
AnalysisService and validated using real Java source files.

See:

- [Code Smell Detection](CODE_SMELLS.md)
- [Production Analysis Service](../application/ANALYSIS_SERVICE.md)

## 2. Threshold Configuration

Thresholds are supplied through a Map<String, Double>.

| Configuration key | Meaning |
|---|---|
| LONG_METHOD | Maximum allowed method LOC |
| LONG_PARAMETER_LIST | Maximum allowed parameter count |
| GOD_CLASS_LOC | Maximum allowed class LOC |
| GOD_CLASS_CC | Maximum allowed class complexity |
| GOD_CLASS_CBO | Maximum allowed class structural coupling |

No default threshold values are hardcoded in the quality engine.

Thresholds must be finite, non-negative integers within
the supported integer range.

Invalid thresholds are rejected with an
IllegalArgumentException.

Maximum threshold violations use strictly greater-than
comparisons.

God Class detection requires LOC, CC and CBO to exceed
their respective thresholds simultaneously.

## 3. Severity Configuration

The shared QualityEngine interface accepts a
Map<String, FindingSeverity> parameter.

This allows the severity of each code smell detector
to be configured independently.

Supported severity identifiers are:

- LONG_METHOD
- LONG_PARAMETER_LIST
- GOD_CLASS

God Class uses one severity identifier for its three
required thresholds.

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

When required thresholds are absent, the corresponding
optional code smell detector is skipped.

| Detector | Required thresholds |
|---|---|
| LONG_METHOD | LONG_METHOD |
| LONG_PARAMETER_LIST | LONG_PARAMETER_LIST |
| GOD_CLASS | GOD_CLASS_LOC, GOD_CLASS_CC, GOD_CLASS_CBO |

An optional God Class detector is skipped if any of its
three required thresholds is missing.

The detector is recorded once in skippedChecks using
the identifier GOD_CLASS.

This distinguishes skipped checks from executed checks
that produced no findings.

Package cycle detection and architecture rule checking
do not depend on code smell thresholds.

The approved GUI behaviour is to request confirmation
before proceeding with missing optional thresholds.

GUI confirmation and CLI configuration support require
integration and joint validation.

Mandatory CI checks must not silently pass when skipped
or when their analysis cannot be completed reliably.

## 5. Incomplete Analysis

Long Method requires reliable method-level LOC.

God Class requires reliable class-level LOC, CC and CBO.

Missing, incomplete, duplicate or invalid required metrics
produce INCOMPLETE_METRIC diagnostics with ERROR severity.

The diagnostic severity is independent of the configured
finding severity.

DefaultQualityEngine preserves these diagnostics while
allowing independent quality checks to continue.

God Class analysis also continues for other classes when
one class has unreliable metric data.

Missing information must not be interpreted as confirmation
that no quality violation exists.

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

God Class integration does not require further changes
to shared interfaces or result models.

## 7. Software Engineering Principles

### Single Responsibility Principle (SRP)

Each detector is responsible for its own detection logic.

DefaultQualityEngine coordinates the quality components.

QualityConfigurationValidator is responsible for validating
quality configuration.

User interaction and CI enforcement remain outside
the detectors.

### Dependency Inversion Principle (DIP)

The application accesses the quality engine through
the shared QualityEngine interface.

Detectors consume shared model objects and existing metric
results rather than depending on concrete parser or metric
calculator implementations.

### Open/Closed Principle (OCP)

Thresholds and severities can be changed without modifying
individual detection algorithms.

The mapping of detector identifiers to required threshold
keys supports detectors with different configuration needs.

Adding a detector still requires explicit registration and
integration in DefaultQualityEngine.

### Information Hiding

QualityReport protects its internal collections through
immutable attributes and defensive copying.

The configuration validator keeps its supported threshold
mapping private and immutable.

### KISS and DRY

The implementation reuses existing detectors, shared
model classes and the FindingSeverity enum.

Configuration rules are centralized and shared between
AnalysisService and DefaultQualityEngine.

The same required-threshold mapping is reused for
configuration validation and detector activation.

God Class reuses previously calculated metrics instead
of calculating LOC, CC or CBO again.

### Fail Fast

Invalid configuration is rejected before quality checks
are executed.

AnalysisService performs the same validation before
source parsing begins.

## 8. Testing

### DefaultQualityEngineTest

Integration tests use real quality components and manually
constructed shared-model objects.

The tests cover:

- Empty projects with missing thresholds.
- Package cycle detection.
- Forbidden dependency detection.
- Long Method detection and default severity.
- Long Parameter List detection and default severity.
- God Class detection and configurable severity.
- Combined quality results and independent severities.
- Invalid numerical thresholds for all supported keys.
- Incomplete metric diagnostics.
- Missing optional detector thresholds.
- Continued analysis when LOC is missing.
- Incomplete God Class metrics.
- Healthy projects with all detectors enabled.
- Skipping detectors on nonempty projects.
- Empty projects with all detectors enabled.

### DefaultQualityEngineConfigurationTest

Configuration tests cover:

- Unknown and null threshold identifiers.
- Unknown and null severity identifiers.
- Null configuration maps.
- Null threshold and severity values.
- Missing mandatory thresholds.
- Optional detector skipping.
- Every combination of present and absent God Class thresholds.
- Valid God Class configurations with all supported severities.
- Rejection of GOD_CLASS as a threshold identifier.
- Rejection of individual God Class threshold keys as
  severity identifiers.

### Detector Unit Tests

LongMethodDetectorTest, LongParameterListDetectorTest
and GodClassDetectorTest verify detection rules independently.

See [Code Smell Detection](CODE_SMELLS.md) for the
detailed detector test scenarios.

### Shared Model Tests

QualityReportTest contains tests verifying the immutability
and defensive copying of skippedChecks.

### Production Service Tests

AnalysisServiceTest verifies the integration using real
Java source files.

AnalysisServiceConfigurationTest verifies invalid
configuration is rejected before parsing.

The God Class integration includes real metric calculation,
incomplete CBO diagnostics and optional partial configuration.

### Validation Results

Full root Maven verification completed successfully:

    ./mvnw clean verify

- Quality engine: 167 tests.
- Application: 51 tests.
- Shared model: 29 tests.
- Total project tests: 664.
- All modules completed successfully.

Azure CI verification and peer review for the God Class
contribution remain pending.

### Test Commands

Run quality-engine tests:

    ./mvnw -pl quality-engine -am test

Run shared-model tests:

    ./mvnw -pl shared-model test

Run application integration tests:

    ./mvnw -pl application -am test

Run full project verification:

    ./mvnw clean verify

## 9. Remaining Integration Work

- Support threshold and severity configuration in
  the user-facing application.
- Implement confirmation for missing optional thresholds.
- Display skipped checks in user-facing reports.
- Verify CI enforcement and exit-code behaviour.
- Integrate Feature Envy and Unused Private Members.
- Complete team review of God Class configuration and
  detection semantics.

## 10. Configuration Validation

Following the review of PR #55, configuration validation
is performed before executing quality checks.

Validation is centralized in QualityConfigurationValidator,
which is reused by DefaultQualityEngine and AnalysisService.

The validator associates each detector identifier with a
set of required threshold keys.

For Long Method and Long Parameter List, each detector
requires one threshold.

For God Class, one detector requires three thresholds.

Supported threshold identifiers are derived from the
required-threshold mapping, avoiding a duplicated list
of accepted threshold keys.

The validator rejects:

- Null threshold maps.
- Null severity maps.
- Unknown or null threshold identifiers.
- Unknown or null severity identifiers.
- Null threshold values.
- Null severity values.
- Negative, fractional, non-finite or out-of-range thresholds.
- Missing required thresholds for checks configured
  with ERROR severity.

Invalid configurations produce an IllegalArgumentException
with an explanatory message.

AnalysisService validates the configuration before
invoking the source parser.

This follows the Fail Fast principle and prevents
mandatory checks from silently being skipped.

Empty configuration maps are permitted.

Missing required thresholds for optional checks remain
permitted and are recorded in skippedChecks.

A supplied invalid threshold is rejected even when the
corresponding optional detector would otherwise be skipped.

The existing five-argument QualityEngine interface is
preserved without adding a backward-compatible overload.

CLI integration must translate invalid configuration
into exit code 3.