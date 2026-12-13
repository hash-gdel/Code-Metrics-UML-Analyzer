# Quality Engine Integration

## 1. Overview

DefaultQualityEngine implements the shared QualityEngine
interface and coordinates eight quality analysis components:

- TarjanSCC
- ArchitectureRuleChecker
- LongMethodDetector
- LongParameterListDetector
- GodClassDetector
- FeatureEnvyDetector
- UnusedPrivateMembersDetector
- ClassComplexityChecker

The engine combines their results into a single
QualityReport.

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
| FEATURE_ENVY | Maximum permitted foreign access count used by the Feature Envy heuristic |
| MAX_CLASS_CC | Maximum allowed class cyclomatic complexity |

Unused Private Members does not require a numerical
threshold.

No default threshold values are hardcoded in the
quality engine.

Thresholds must be finite, non-negative integers
within the supported integer range.

Invalid thresholds are rejected with an
IllegalArgumentException.

Maximum threshold violations use strictly greater-than
comparisons.

God Class detection requires LOC, CC and CBO to
exceed their respective thresholds simultaneously.

Feature Envy requires foreign accesses to exceed
both the configured threshold and local access count.

## 3. Severity Configuration

The shared QualityEngine interface accepts a
Map<String, FindingSeverity> parameter.

This allows the severity of each configurable quality check
to be configured independently.

Supported severity identifiers are:

- LONG_METHOD
- LONG_PARAMETER_LIST
- GOD_CLASS
- FEATURE_ENVY
- UNUSED_PRIVATE_MEMBERS
- MAX_CLASS_CC

God Class uses one severity identifier for its
three required thresholds.

The existing FindingSeverity enum supports:

- INFO: informational finding.
- WARNING: intended for non-blocking quality violations.
- ERROR: quality violation intended to block CI.

For enabled threshold-based detectors, WARNING is
used when no severity is supplied.

Unused Private Members is enabled by explicitly
supplying its severity identifier.

Its absence means the detector is disabled.

Thresholds determine whether threshold-based code
smell conditions are satisfied.

Severity determines the intended enforcement level
of the resulting finding.

Severity configuration does not modify the detection
algorithms.

Actual CI enforcement is handled by the appropriate
CLI and application integration layers.

## 4. Detector Activation and Skipped Checks

The engine distinguishes executed checks from
intentionally skipped checks.

| Detector | Activation requirement |
|---|---|
| LONG_METHOD | LONG_METHOD threshold |
| LONG_PARAMETER_LIST | LONG_PARAMETER_LIST threshold |
| GOD_CLASS | GOD_CLASS_LOC, GOD_CLASS_CC and GOD_CLASS_CBO thresholds |
| FEATURE_ENVY | FEATURE_ENVY threshold |
| UNUSED_PRIVATE_MEMBERS | Explicit UNUSED_PRIVATE_MEMBERS severity |
| MAX_CLASS_CC | MAX_CLASS_CC threshold |

When required thresholds are absent, the corresponding
optional threshold-based detector is skipped.

An optional God Class detector is skipped if any of
its three required thresholds is missing.

The detector is recorded once in skippedChecks using
the identifier GOD_CLASS.

Feature Envy is skipped when its threshold is absent,
unless its configured severity is ERROR, in which
case the configuration is invalid.

Unused Private Members is skipped when its severity
identifier is absent.

It requires no numerical threshold, including when
configured with ERROR severity.

Skipped detectors are recorded in QualityReport.

The current execution and skipped-check ordering is:

1. LONG_METHOD
2. LONG_PARAMETER_LIST
3. GOD_CLASS
4. FEATURE_ENVY
5. UNUSED_PRIVATE_MEMBERS
6. MAX_CLASS_CC

This distinguishes skipped checks from executed checks
that produced no findings.

Package cycle detection and architecture rule checking
do not depend on code smell thresholds.

The approved GUI behaviour is to request confirmation
before proceeding with intentionally omitted optional
checks.

User-facing confirmation and CLI configuration support
require joint integration and validation.

Mandatory CI checks must not silently pass when their
analysis cannot be completed reliably.

## 5. Incomplete Analysis

### Metric-Based Detectors

Long Method requires reliable method-level LOC.

God Class requires reliable class-level LOC, CC and CBO.

The standalone class complexity check requires reliable
class-level CC independently of God Class detection.

Missing, incomplete, duplicate or invalid required
metrics produce INCOMPLETE_METRIC diagnostics with
ERROR severity.

God Class analysis continues for other classes when
one class has unreliable metric data.

### Reference-Based Detectors

Feature Envy requires reliable relevant method calls
and field accesses.

Unused Private Members requires sufficiently complete
supported member-reference information.

Known incomplete relevant reference information
produces INCOMPLETE_REFERENCE_ANALYSIS diagnostics
with ERROR severity.

The detectors consider existing parser diagnostics
and unresolved or partially resolved references.

Feature Envy suppresses unsupported findings for
affected methods.

Unused Private Members preserves confirmed usage
and suppresses unsupported unused-member findings
when relevant references are incomplete.

When incomplete reference information cannot be
localized reliably, conservative suppression is used.

### Diagnostic Preservation

Diagnostic severity is independent of the configured
finding severity.

DefaultQualityEngine aggregates diagnostics from all
enabled detectors while allowing independent checks
to continue.

Missing information must not be interpreted as
confirmation that no quality violation exists.

An incomplete check is different from an intentionally
skipped check.

Consumers must inspect findings, diagnostics and
skipped checks before interpreting the analysis result.

### Current Parser Limitations

The current parser does not extract method and
constructor references using the Java :: operator.

This can affect unused-member detection.

The approved reference contract introduces
METHOD_REFERENCE for these references.

Feature Envy explicitly counts only METHOD_CALL
and FIELD_ACCESS.

Unused Private Members is designed to accept all
supported resolved reference kinds.

Parser extraction and dedicated compatibility tests
remain planned under Issue #45.

See [Code Smell Detection](CODE_SMELLS.md) for further
details about reflection, dynamic invocation and
runtime reachability limitations.

## 6. Shared Model and Immutability

QualityReport contains:

- Quality findings.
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

The reference-based detectors consume existing
immutable MemberReference objects from ProjectModel.

God Class and the reference-based detector integration
do not require further changes to the QualityEngine
interface or result models.

The future reference-kind extension is a separate,
approved shared-model and parser task.

## 7. Software Engineering Principles

### Single Responsibility Principle (SRP)

Each detector is responsible for its own detection logic.

DefaultQualityEngine coordinates the quality components.

QualityConfigurationValidator is responsible for
validating quality configuration.

User interaction and CI enforcement remain outside
the detectors.

### Dependency Inversion Principle (DIP)

The application accesses the quality engine through
the shared QualityEngine interface.

Detectors consume shared model objects, existing
metric results and reference information rather than
depending on concrete parser or metric calculator
implementations.

### Open/Closed Principle (OCP)

Thresholds and severities can be changed without
modifying individual detection algorithms.

The mapping of detector identifiers to required
threshold keys supports detectors with different
configuration needs.

Adding a detector still requires explicit registration
and integration in DefaultQualityEngine.

New detectors can be integrated without changing
the public AnalysisService API.

### Information Hiding

QualityReport protects its internal collections
through immutable attributes and defensive copying.

The configuration validator keeps its supported
threshold mapping private and immutable.

### KISS and DRY

The implementation reuses existing detectors, shared
model classes and the FindingSeverity enum.

Configuration rules are centralized and shared
between AnalysisService and DefaultQualityEngine.

The same required-threshold mapping is reused for
configuration validation and threshold-based detector
activation.

God Class reuses previously calculated metrics
instead of calculating LOC, CC or CBO again.

Feature Envy and Unused Private Members reuse
existing member references without duplicating
source parsing.

### Fail Fast

Invalid configuration is rejected before quality
checks are executed.

AnalysisService performs the same validation before
source parsing begins.

### Test Maintainability

Quality engine integration tests are organized by
responsibility instead of being concentrated in one
large test class.

The original DefaultQualityEngineTest was split into
three focused classes.

Existing test behavior, assertions and helper methods
were preserved during this organizational refactoring.

Configuration tests remain in their existing dedicated
test class.

## 8. Testing

Integration tests use real quality components and
manually constructed shared-model objects.

### DefaultQualityEngineTest

Tests general quality engine behavior, including:

- Empty projects.
- Package cycle detection.
- Forbidden dependency detection.
- Combined architecture and metric smell results.
- Independent finding severities.
- Invalid numerical thresholds.
- Missing optional detector configuration.
- Skipped-check reporting.
- Healthy projects.
- Disabled checks on nonempty projects.

### DefaultQualityEngineMetricSmellsTest

Tests the integration of Long Method, Long Parameter
List and God Class, including:

- Long Method detection and default severity.
- Long Parameter List detection and default severity.
- God Class detection and configurable severity.
- Incomplete LOC diagnostics.
- Continued analysis when LOC is missing.
- Incomplete God Class metrics.

### DefaultQualityEngineReferenceSmellsTest

Tests the integration of Feature Envy and Unused
Private Members, including:

- Combined reference-based smell findings.
- Default WARNING severity for Feature Envy.
- Configured severities.
- Disabled detectors on projects containing smells.
- Optional Feature Envy without a threshold.
- Independent Unused Private Members activation.
- Preservation of incomplete reference diagnostics.
- Disabled detectors with incomplete references.
- Combined execution of all five smell detectors.
- Preservation of finding identifiers and locations.

### DefaultQualityEngineConfigurationTest

Configuration tests cover:

- Unknown and null threshold identifiers.
- Unknown and null severity identifiers.
- Null configuration maps.
- Null threshold and severity values.
- Invalid numerical thresholds.
- Missing mandatory thresholds.
- Optional detector skipping.
- Every combination of present and absent God Class
  thresholds.
- Valid God Class configurations with all supported
  severities.
- Rejection of GOD_CLASS as a threshold identifier.
- Rejection of individual God Class threshold keys
  as severity identifiers.
- Invalid Feature Envy thresholds.
- Missing mandatory Feature Envy thresholds.
- Optional Feature Envy configuration.
- Default Feature Envy severity configuration.
- Severity-only Unused Private Members activation.
- Rejection of numerical thresholds for Unused
  Private Members.

### Detector Unit Tests

The following test classes verify the detection
algorithms independently:

- LongMethodDetectorTest
- LongParameterListDetectorTest
- GodClassDetectorTest
- FeatureEnvyDetectorTest
- UnusedPrivateMembersDetectorTest

See [Code Smell Detection](CODE_SMELLS.md) for
detailed detector test scenarios.

### Shared Model Tests

QualityReportTest contains tests verifying the
immutability and defensive copying of skippedChecks.

### Production Service Tests

AnalysisServiceTest verifies integration using
real Java source files.

AnalysisServiceConfigurationTest verifies that
invalid configuration is rejected before parsing.

God Class integration includes real metric calculation,
incomplete CBO diagnostics and optional partial
configuration.

Reference-based integration includes:

- Feature Envy detection from resolved foreign calls.
- Used and unused private members.
- References from initializers and nested classes.
- Incomplete reference analysis.
- Fail-fast reference-detector configuration validation.

### Historical Validation Results — Reference-Based Detectors

Full root Maven verification completed successfully
on December 13, 2026:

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

The reference-based detector contribution added:

- 94 quality-engine test executions.
- 13 application test executions.
- 107 additional project-wide test executions.

The reorganization of quality engine test classes
preserved the existing tests.

Azure CI verification and peer review remain
part of final acceptance.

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

- Validate threshold and severity configuration
  in the user-facing application.
- Validate confirmation for intentionally omitted
  optional checks.
- Validate findings, diagnostics and skipped checks
  in user-facing reports.
- Verify CI enforcement and exit-code behaviour
  under Issue #47.
- Complete team review of detector configuration
  and detection semantics.
- Integrate the planned method-reference parser
  correction and compatibility tests under Issue #45.
- Review JaCoCo coverage and address meaningful
  regression gaps under Issue #45.
- Complete Azure CI verification and peer review.

All five smell detectors are implemented and integrated
into DefaultQualityEngine.

Final acceptance requires joint integration with
the remaining application components.

## 10. Configuration Validation

Following the review of PR #55, configuration
validation is performed before executing quality checks.

Validation is centralized in QualityConfigurationValidator,
which is reused by DefaultQualityEngine and AnalysisService.

The validator associates each detector identifier
with a set of required threshold keys.

Long Method, Long Parameter List, Feature Envy and
the standalone class complexity check each require one threshold.

God Class requires three thresholds.

Unused Private Members requires no threshold and
is activated through its explicit severity configuration.

Supported threshold identifiers are derived from
the required-threshold mapping, avoiding a duplicated
list of accepted threshold keys.

The validator rejects:

- Null threshold maps.
- Null severity maps.
- Unknown or null threshold identifiers.
- Unknown or null severity identifiers.
- Null threshold values.
- Null severity values.
- Negative, fractional, non-finite or out-of-range
  thresholds.
- Missing required thresholds for threshold-based
  checks configured with ERROR severity.
- Numerical threshold configuration for
  UNUSED_PRIVATE_MEMBERS.

Invalid configurations produce an IllegalArgumentException
with an explanatory message.

AnalysisService validates the configuration before
invoking the source parser.

This follows the Fail Fast principle and prevents
configured mandatory checks from silently being skipped.

Empty configuration maps are permitted.

Missing required thresholds for optional checks remain
permitted and are recorded in skippedChecks.

A supplied invalid threshold is rejected even when
the corresponding optional detector would otherwise
be skipped.

An explicit ERROR severity for Unused Private Members
is valid without numerical thresholds.

The existing five-argument QualityEngine interface
is preserved without adding another overload.

CLI integration must translate invalid configuration
into exit code 3.

## 11. Standalone Class Complexity Gate

Issue #47 introduces ClassComplexityChecker as an
independent quality check, not an additional code smell.

The checker consumes existing class-level CC metrics.
It produces MAX_CLASS_CC findings when the configured
maximum is strictly exceeded.

The MAX_CLASS_CC identifier is used for both threshold
and severity configuration.

Equality is permitted. No numerical default is hardcoded.

WARNING is the default finding severity.
ERROR is used for mandatory enforcement.

Missing optional configuration causes the check to be
recorded in skippedChecks.

Missing mandatory configuration is rejected before
source analysis.

Missing, incomplete, duplicate or negative CC metrics
produce INCOMPLETE_METRIC diagnostics with ERROR severity.

The existing shared interfaces remain unchanged.

ClassComplexityCheckerTest verifies the standalone
checker through 31 test executions.

DefaultQualityEngineComplexityTest verifies configuration,
activation, severity and diagnostic propagation through
26 test executions.

See [Self-Analysis Quality Gates](../SELF_ANALYSIS.md)
for the architecture policy, preliminary measurements
and remaining CLI and CI integration requirements.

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

## Refactoring and Regression Testing — Issue #45

The quality engine was refactored to improve maintainability
while preserving existing behavior and public interfaces.

### Internal Design

- MetricIndex centralizes metric indexing and validation.
- DefaultQualityEngine uses a common check execution workflow.
- Reference-based detectors separate reference processing,
  completeness assessment and finding construction.
- Configuration validation is organized into focused methods.
- Private immutable records encapsulate related analysis data.

### Verification Results

| Metric | Before | After |
|---|---:|---:|
| Maximum method LOC | 134 | 59 |
| Maximum method CC | 23 | 7 |
| Quality-engine tests | 318 | 355 |
| Line coverage | 98.78% | 99.83% |
| Branch coverage | 92.80% | 99.61% |
| Method coverage | 97.92% | 100% |

Full Maven verification passed with 872 test executions,
zero failures, errors or skipped tests.

See [REFACTORING.md](../REFACTORING.md) for the complete
refactoring summary, measured improvements and limitations.

These results describe the test/regression-coverage branch.
Final integrated application verification remains pending.
