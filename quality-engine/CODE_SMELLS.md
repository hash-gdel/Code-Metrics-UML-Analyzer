# Code Smell Detection

## 1. Overview

The Code Metrics & UML Analyzer project implements five
code-smell detectors:

1. Long Method
2. Long Parameter List
3. God Class
4. Feature Envy
5. Unused Private Members

Long Method and Long Parameter List were implemented
as part of Issue #12.

God Class was implemented as part of Issue #36.

Feature Envy and Unused Private Members were implemented
as part of Issue #37.

All five detectors are integrated into DefaultQualityEngine
and are accessible through the production AnalysisService.

## 2. Long Method Detector

**Class:** `LongMethodDetector.java`

Detects methods and constructors whose Lines of Code (LOC)
exceed a configurable threshold.

### Detection Rule

A violation occurs when:

    actual LOC > configured maximum LOC

A method or constructor with LOC equal to the threshold
is allowed.

### Implementation

The detector uses:

- `ProjectModel` to access classes and methods.
- `MetricsReport` to retrieve LOC metrics.
- `MethodInfo` to identify methods and constructors
  and their source locations.
- `QualityFinding` to report confirmed violations.
- `AnalysisDiagnostic` to report invalid or incomplete
  analysis.

Both regular methods and constructors with executable
bodies are checked.

Abstract and native methods are excluded because
they have no executable body.

Only complete, non-negative LOC metrics are used to
evaluate violations.

Missing, incomplete, duplicate or negative LOC metrics
produce an `INCOMPLETE_METRIC` diagnostic with ERROR
severity.

A negative LOC value is treated as invalid metric data,
never as a confirmed pass.

The detector indexes LOC metrics by method identifier
to avoid repeatedly searching the complete metrics report.

### Complexity

Let:

- M = number of methods and constructors.
- L = number of metric entries.

Expected time complexity: O(M + L).

Additional memory complexity: O(L), excluding findings
and diagnostics.

## 3. Long Parameter List Detector

**Class:** `LongParameterListDetector.java`

Detects methods and constructors with more parameters
than the configured maximum.

### Detection Rule

A violation occurs when:

    method.getParameters().size() > configured maximum

A method or constructor with a parameter count equal
to the threshold is allowed.

### Implementation

The detector uses:

- `ProjectModel` to access classes and methods.
- `MethodInfo` to retrieve parameter lists.
- `QualityFinding` to report violations.

Unlike Long Method, this detector does not require
`MetricsReport` because the parameters are already
available in `MethodInfo`.

Both regular methods and constructors are checked.

### Complexity

Let M be the number of methods and constructors.

Time complexity: O(M).

Additional memory is proportional to the number
of generated findings.

## 4. God Class Detector

**Class:** `GodClassDetector.java`

**Related issue:** #36

A God Class is a class that concentrates excessive
responsibilities and may become difficult to understand,
maintain and modify.

The detector uses a configurable heuristic based on
class size, complexity and structural coupling.

### Required Metrics

| Metric | Meaning |
|---|---|
| LOC | Class-level Lines of Code |
| CC | Aggregated complexity of declared executable methods and constructors |
| CBO | Number of distinct resolved structural dependencies |

All three class-level metrics use the qualified class
name as their element identifier.

The detector reuses existing metric results without
recalculating metrics or traversing the source AST.

### Detection Rule

A God Class finding is produced only when all three
required metrics are complete and valid and:

    LOC > maxLoc
    AND CC > maxCc
    AND CBO > maxCbo

The AND condition is intentionally conservative.

A large class is not necessarily a God Class if its
complexity or coupling remains below the configured limits.

Equality with any maximum threshold is permitted.

For example, using illustrative thresholds:

| LOC (max 100) | CC (max 20) | CBO (max 5) | Finding |
|---:|---:|---:|---|
| 150 | 30 | 10 | God Class |
| 150 | 10 | 10 | None |
| 150 | 30 | 3 | None |
| 80 | 30 | 10 | None |
| 100 | 20 | 5 | None |

These thresholds are examples, not hardcoded defaults.

### Configuration

The detector requires three threshold keys:

- `GOD_CLASS_LOC`
- `GOD_CLASS_CC`
- `GOD_CLASS_CBO`

Its finding and severity identifier is `GOD_CLASS`.

All three thresholds must be supplied to enable detection.

If any required threshold is absent:

- An optional God Class check is skipped.
- A mandatory God Class check configured with ERROR
  severity is rejected as invalid configuration.

The skipped detector is recorded once as `GOD_CLASS`,
not separately for each missing threshold.

The heuristic and configuration identifiers remain
subject to final team review.

### Implementation

The detector uses:

- `ProjectModel` to retrieve analyzed classes.
- `ClassInfo` to retrieve qualified names and source
  locations.
- `MetricsReport` to retrieve existing metric results.
- `QualityFinding` to report confirmed God Class
  violations.
- `AnalysisDiagnostic` to report unreliable metric data.

Required metric entries are indexed by element
identifier and metric kind.

Each index entry stores a list of metric values rather
than a single value, allowing duplicate metrics to be
detected instead of silently overwritten.

A required metric is unreliable when:

- No matching metric exists.
- Multiple matching metrics exist.
- Its completeness flag is false.
- Its numerical value is unavailable.
- Its numerical value is negative.

Each unreliable required metric produces an
`INCOMPLETE_METRIC` diagnostic with ERROR severity.

A class with any unreliable required metric does not
produce a definitive God Class finding.

Analysis continues independently for other classes.

The current implementation evaluates the ClassInfo
objects provided by ProjectModel. No additional
type-kind exclusion policy has been introduced.

### Finding Evidence

A confirmed God Class finding contains:

- Finding identifier: `GOD_CLASS`.
- Configured finding severity.
- Qualified class identifier.
- Class source location.
- Actual LOC, CC and CBO values.
- Their respective configured thresholds.

### Complexity

Let:

- C = number of analyzed classes.
- M = number of metric entries.

Expected time complexity: O(M + C).

The metric index is built once, and each class requires
three metric lookups.

Additional memory complexity: O(M), excluding findings
and diagnostics.

### Limitations

God Class detection is a heuristic, not a formal proof
that a class violates the Single Responsibility Principle.

The AND rule may miss classes that exhibit only two
of the three symptoms.

The quality of the result depends on the completeness
and correctness of the underlying metrics.

CBO measures the structural coupling defined by the
existing metric conventions, not every possible runtime
dependency.

## 5. Feature Envy Detector

**Class:** `FeatureEnvyDetector.java`

**Related issue:** #37

Feature Envy identifies methods that access foreign
members more frequently than members belonging to
their own declaring class.

### Detection Rule

A Feature Envy finding is produced when:

    foreignAccesses > localAccesses
    AND foreignAccesses > maxForeignAccesses

Both conditions must hold.

A local access targets a member belonging to the
method's declaring class.

A foreign access targets a member belonging to
another class, including resolved external classes.

The detector counts access occurrences rather than
distinct referenced members.

Repeated accesses therefore count individually.

For example, using an illustrative threshold of 3:

| Local accesses | Foreign accesses | Finding |
|---:|---:|---|
| 0 | 0 | None |
| 0 | 3 | None |
| 0 | 4 | Feature Envy |
| 2 | 6 | Feature Envy |
| 4 | 4 | None |
| 6 | 4 | None |

The threshold is illustrative and is not a default value.

### Eligible Methods and References

Only regular methods with executable bodies are
evaluated.

Constructors, initializer blocks, abstract methods
and native methods are excluded as candidates.

The detector counts:

- `METHOD_CALL` references.
- `FIELD_ACCESS` references.

Method and constructor references using the Java ::
operator are excluded from Feature Envy access counts,
in accordance with the agreed reference contract.

References originating from another method or an
initializer do not contribute to the evaluated method's
access counts.

Overloaded methods are distinguished using stable
member identifiers.

### Configuration

- Threshold identifier: `FEATURE_ENVY`.
- Finding identifier: `FEATURE_ENVY`.
- Severity identifier: `FEATURE_ENVY`.
- Default finding severity: WARNING.

The threshold must be a non-negative integer.

If no threshold is supplied, the optional detector
is skipped.

An ERROR-level Feature Envy check requires a valid
threshold.

### Implementation

The detector uses:

- `ProjectModel` to access declarations, references
  and existing diagnostics.
- `ClassInfo` and `MethodInfo` to identify candidate
  methods.
- `MemberReference` to identify local and foreign
  accesses.
- `QualityFinding` to report detected smells.
- `AnalysisDiagnostic` to report incomplete analysis.

Supported references are indexed by source method
identifier.

This avoids repeatedly searching the complete
reference collection for each method.

Local and foreign access counts are calculated from
the existing reference information.

The detector does not parse source files or
recalculate structural metrics.

### Incomplete Analysis

A reference without a resolved target member
identifier or target owner is treated as incomplete
when it belongs to the evaluated reference set.

Existing parser diagnostics are also considered,
including:

- `UNRESOLVED_MEMBER`.
- `MISSING_SOURCE_POSITION`.
- `UNSUPPORTED_CONSTRUCT`.
- `DUPLICATE_CLASS_IDENTIFIER`.
- Parser ERROR diagnostics.

Known incomplete relevant information prevents an
unsupported Feature Envy finding.

An `INCOMPLETE_REFERENCE_ANALYSIS` diagnostic with
ERROR severity is produced for the affected candidate.

Independent methods remain eligible for analysis
when incompleteness can be localized.

Broader source-analysis errors are handled
conservatively.

### Finding Evidence

Each finding contains:

- Finding identifier: `FEATURE_ENVY`.
- Configured finding severity.
- Stable method identifier.
- Method source location.
- Local access count.
- Foreign access count.
- Configured threshold.

### Limitations

Feature Envy detection is a heuristic.

Frequent accesses to another class do not necessarily
indicate poor design.

Resolved external library calls also contribute to
foreign access counts.

The result depends on the completeness and correctness
of the reference information supplied by the parser.

## 6. Unused Private Members Detector

**Class:** `UnusedPrivateMembersDetector.java`

**Related issue:** #37

Detects potentially unused private fields, methods
and constructors.

### Detection Rule

A private member is potentially unused when:

- It is declared private.
- No supported resolved reference targets its stable
  member identifier.
- Relevant known reference incompleteness does not
  prevent a reliable finding.

The detector evaluates references throughout the
analyzed project, not only within the member's
declaring class.

This allows supported references from nested classes
to count as usage.

Public, protected and package-private declarations
are excluded.

### Supported Usage

References originating from the following contexts
are considered:

- Regular methods.
- Constructors.
- Field initializers.
- Static initializer blocks.
- Instance initializer blocks.
- Supported nested classes.

Both method calls and field accesses count as usage.

All supported reference kinds are considered,
including method and constructor references when
provided by the parser.

Overloaded methods and constructors are distinguished
using stable member identifiers.

A reference to one overload does not establish
usage of another overload.

### Configuration

- Finding identifier: `UNUSED_PRIVATE_MEMBERS`.
- Severity identifier: `UNUSED_PRIVATE_MEMBERS`.
- Numerical threshold: not applicable.

The detector is enabled when its severity is
explicitly configured.

If the severity identifier is absent, the detector
is recorded as skipped.

No artificial numerical threshold is introduced.

### Implementation

The detector uses:

- `ProjectModel` to access declarations, member
  references and diagnostics.
- `FieldInfo` to identify private fields.
- `MethodInfo` to identify private methods and
  constructors.
- `MemberReference` to identify referenced targets.
- `QualityFinding` to report potentially unused
  members.
- `AnalysisDiagnostic` to report incomplete analysis.

Referenced member identifiers are collected in a set.

Each private declaration is checked against this set.

Repeated references do not change whether a member
is considered referenced.

Using stable identifiers avoids comparing members
only by their names.

### Incomplete Analysis

Known unresolved or unsupported reference information
suppresses unsupported unused-member findings.

When a partially resolved reference identifies its
target owner, incompleteness can be limited to that
owner.

When the target owner is unavailable, the detector
uses a conservative project-wide suppression policy.

Existing source-analysis diagnostics are also
considered.

A member with a confirmed reference remains
referenced even when other information is incomplete.

A candidate whose usage cannot be determined reliably
produces an `INCOMPLETE_REFERENCE_ANALYSIS` diagnostic
with ERROR severity instead of an unused-member finding.

### Finding Evidence

Each finding contains:

- Finding identifier: `UNUSED_PRIVATE_MEMBERS`.
- Configured finding severity.
- Stable member identifier.
- Member source location.
- Member kind: field, method or constructor.
- Evidence that no resolved reference was found.

Findings are described as potentially unused rather
than definitively unused.

### Limitations

The detector measures the absence of supported
static references, not runtime reachability.

Self-recursive and mutually recursive private
methods are considered referenced when their
references are resolved.

The detector does not perform call-graph
reachability analysis and does not claim that
referenced members necessarily execute at runtime.

Reflection and dynamic invocation may use private
members without exposing a statically resolved
reference.

The current parser does not extract Java method
and constructor references using the :: operator.

This limitation can cause false-positive unused-member
findings until the planned parser correction under
Issue #45 is integrated.

The approved reference contract introduces
`METHOD_REFERENCE` as an additional reference kind.

The detector is designed to consume this reference
kind without requiring changes to its detection
algorithm.

Dedicated compatibility tests and parser-level
regression tests remain part of the planned
Issue #45 work.

## 7. Findings and Diagnostics

All five detectors return a `QualityReport`.

Quality findings contain:

- Finding identifier.
- Configured finding severity.
- Affected class or member identifier.
- Source location.
- Detection evidence.
- Measured values and thresholds where applicable.

Missing, incomplete, duplicate or invalid required
metrics generate diagnostics with:

- Code: `INCOMPLETE_METRIC`.
- Severity: `DiagnosticSeverity.ERROR`.
- Affected element identifier.
- Source location.
- Diagnostic message.

Known incomplete relevant reference information
generates diagnostics with:

- Code: `INCOMPLETE_REFERENCE_ANALYSIS`.
- Severity: `DiagnosticSeverity.ERROR`.
- Affected element identifier.
- Source location.
- Diagnostic message.

Long Method requires method-level LOC.

God Class requires class-level LOC, CC and CBO.

Long Parameter List uses parameter information
from MethodInfo.

Feature Envy and Unused Private Members reuse the
existing member references.

Diagnostic severity is independent of the configured
finding severity.

An empty findings list does not necessarily indicate
a successful or complete analysis.

An incomplete check is distinct from an intentionally
skipped check.

## 8. Configuration

No default numerical threshold values are hardcoded.

Finding severity is configurable using FindingSeverity:

- INFO: informational finding.
- WARNING: intended for non-blocking warnings.
- ERROR: intended for CI-blocking quality violations.

| Detector | Required threshold keys | Severity identifier |
|---|---|---|
| Long Method | LONG_METHOD | LONG_METHOD |
| Long Parameter List | LONG_PARAMETER_LIST | LONG_PARAMETER_LIST |
| God Class | GOD_CLASS_LOC, GOD_CLASS_CC, GOD_CLASS_CBO | GOD_CLASS |
| Feature Envy | FEATURE_ENVY | FEATURE_ENVY |
| Unused Private Members | None | UNUSED_PRIVATE_MEMBERS |

Maximum threshold comparisons use strictly greater-than
semantics.

God Class requires all three maximum thresholds
to be exceeded.

Feature Envy additionally requires foreign accesses
to exceed local accesses.

Unused Private Members uses explicit severity
configuration instead of a numerical threshold.

Invalid numerical thresholds are rejected with an
IllegalArgumentException.

The final decision about CI exit codes belongs to
the appropriate integration layer.

See [Quality Engine Integration](QUALITY_ENGINE.md)
for configuration and validation rules.

## 9. Software Engineering Principles

### Single Responsibility Principle

Each detector is responsible for its own detection
algorithm.

Parsing, metric calculation, configuration validation,
quality orchestration and presentation remain separate
responsibilities.

### Dependency Inversion Principle

Detectors consume shared model objects rather than
depending on concrete parser implementations.

### Immutability

The detectors read the existing immutable ProjectModel
and MetricsReport objects.

They do not modify source declarations, metrics or
references.

Their findings and diagnostics are returned through
the existing immutable QualityReport.

### DRY

Existing metrics and references are reused instead of
duplicating source parsing or metric calculation.

Shared test fixtures reduce unnecessary duplication
in unit tests.

### KISS and YAGNI

Each detector uses a straightforward detection rule
without introducing unnecessary frameworks.

Reference-based detection uses existing member
identifiers and reference information instead of
introducing a separate parser or speculative
call-graph framework.

### Test Organization

Detector unit tests verify individual detection rules.

Quality engine integration tests verify configuration,
detector activation and result aggregation.

Application integration tests verify behavior using
real Java source files.

## 10. Testing

### Long Method and Long Parameter List

Existing JUnit tests verify:

- Values below, equal to and above configured thresholds.
- Configurable finding severity.
- Invalid thresholds.
- Missing and incomplete required LOC.
- Duplicate and negative LOC values.
- Methods and constructors.
- Abstract and native method exclusions for Long Method.
- Multiple methods and classes.
- Overloaded methods.
- Preservation of identifiers and source locations.
- Filtering unrelated metrics.
- Empty projects.
- Partial analysis.

### GodClassDetectorTest

Tests additionally verify:

- All eight Boolean combinations of the three conditions.
- Equality with each threshold.
- Zero thresholds and zero metric values.
- Maximum integer threshold boundaries.
- All supported finding severities.
- Missing LOC, CC and CBO independently.
- Incomplete metrics with known or unknown values.
- Identical and conflicting duplicate metrics.
- Negative values for each required metric.
- Multiple independent classes.
- Continued analysis when one class is incomplete.
- Null detector arguments.

### FeatureEnvyDetectorTest

Tests verify:

- Local and foreign access comparisons.
- Values below, equal to and above the threshold.
- Zero accesses and zero thresholds.
- Repeated accesses.
- Method calls and field accesses.
- Overloaded methods.
- References belonging to independent methods.
- Exclusion of constructors and non-method origins.
- Exclusion of abstract and native methods.
- Fully unresolved and partially resolved references.
- Missing reference owner information.
- Missing source position diagnostics.
- Continued analysis of independent methods.
- Finding severity and source evidence.
- Maximum integer threshold boundaries.
- Negative thresholds and null detector arguments.
- Empty projects.

### UnusedPrivateMembersDetectorTest

Tests verify:

- Used and unused private fields.
- Used and unused private methods.
- Used and unused private constructors.
- Exclusion of non-private declarations.
- References from every supported reference origin.
- Supported nested-class references.
- Overloaded methods and constructors.
- Repeated and unrelated references.
- Multiple unused declarations.
- All supported finding severities.
- Fully unresolved and partially resolved references.
- References with known unrelated target owners.
- Confirmed usage during incomplete analysis.
- Missing source positions.
- Unsupported source constructs.
- Parsing errors.
- Unrepresented unresolved-reference diagnostics.
- Self-recursive private methods.
- Mutually recursive private methods.
- Empty projects and classes.
- Null detector arguments.

### Shared Test Fixtures

CodeSmellTestFixtures provides reusable helpers for:

- Creating ClassInfo objects.
- Creating ProjectModel objects.
- Verifying source location coordinates.

Parameterized tests cover combinations without
duplicating test logic.

The detectors can be tested using manually constructed
shared-model objects without requiring the parser
or user interface.

### Integration Tests

Quality engine integration tests are organized into:

- DefaultQualityEngineTest.
- DefaultQualityEngineMetricSmellsTest.
- DefaultQualityEngineReferenceSmellsTest.
- DefaultQualityEngineConfigurationTest.

The reference-based integration tests cover independent
detector activation, default and configured severities,
disabled checks, incomplete diagnostics and combined
execution of all five smell detectors.

Application integration tests verify God Class,
Feature Envy and Unused Private Members using real
Java source files through AnalysisService.

### Verification

Run quality-engine tests:

    ./mvnw -pl quality-engine -am clean test

Run application integration tests:

    ./mvnw -pl application -am test

Run full project verification:

    ./mvnw clean verify

The full root Maven verification completed successfully
on December 13, 2026.

| Module | Test executions |
|---|---:|
| quality-engine | 261 |
| application | 64 |
| Full project | 771 |

The previous God Class verification recorded 664
project-wide test executions.

The reference-based detector contribution increased
this total by 107 test executions.

## 11. Integration

All five smell detectors are integrated through
DefaultQualityEngine, which implements the shared
QualityEngine interface.

The integration supports:

- Configurable numerical thresholds where applicable.
- Independent finding severities.
- Explicit detector activation.
- Skipped checks.
- Incomplete metric diagnostics.
- Incomplete reference analysis diagnostics.

No additional changes to the QualityEngine interface,
QualityReport or AnalysisService public API were
required for these detector integrations.

See:

- [Quality Engine Integration](QUALITY_ENGINE.md)
- [Production Analysis Service](../application/ANALYSIS_SERVICE.md)

## 12. Remaining Work

- Complete team review of the detector heuristics
  and configuration conventions.
- Validate configuration and results in the CLI
  and JavaFX application.
- Verify mandatory quality enforcement through
  self-analysis and CLI quality gates under Issue #47.
- Integrate the planned method-reference extraction
  correction and compatibility tests under Issue #45.
- Review JaCoCo coverage and address meaningful
  regression gaps under Issue #45.
- Complete Azure CI verification and peer review.

The reference-based detector implementation and
quality-engine integration are complete locally.

Final acceptance remains subject to joint integration,
CI verification and peer review.