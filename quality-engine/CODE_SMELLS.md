# Code Smell Detection

## 1. Overview

The Code Metrics & UML Analyzer project aims to support five
code-smell detectors:

1. Long Method
2. Long Parameter List
3. God Class
4. Feature Envy
5. Unused Private Members

The first two detectors were implemented as part of Issue #12.
God Class was implemented as part of Issue #36.

Feature Envy and Unused Private Members remain to be implemented.

## 2. Long Method Detector

**Class:** `LongMethodDetector.java`

Detects methods and constructors whose Lines of Code (LOC)
exceed a configurable threshold.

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

Missing, incomplete, duplicate, or negative LOC metrics produce an
`INCOMPLETE_METRIC` diagnostic with `ERROR` severity.

A negative LOC value is treated as invalid metric data,
never as a confirmed pass.

The detector indexes LOC metrics by method identifier
to avoid repeatedly searching the complete metrics report.

### Complexity

Let:

- M = number of methods and constructors.
- L = number of metric entries.

Expected time complexity: O(M + L).

Additional memory complexity: O(L), excluding findings and diagnostics.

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

Additional memory is proportional to the number of generated findings.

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

All three class-level metrics use the qualified class name
as their element identifier.

The detector reuses the existing metric results without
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

The exact heuristic and configuration identifiers require
team review before final acceptance.

### Implementation

The detector uses:

- `ProjectModel` to retrieve analyzed classes.
- `ClassInfo` to retrieve qualified names and source locations.
- `MetricsReport` to retrieve existing metric results.
- `QualityFinding` to report confirmed God Class violations.
- `AnalysisDiagnostic` to report unreliable metric data.

Required metric entries are indexed by element identifier
and metric kind.

Each index entry stores a list of metric values rather
than a single value, allowing duplicate metrics to be detected
instead of silently overwritten.

A required metric is unreliable when:

- No matching metric exists.
- Multiple matching metrics exist.
- Its completeness flag is false.
- Its numerical value is unavailable.
- Its numerical value is negative.

Each unreliable required metric produces an
`INCOMPLETE_METRIC` diagnostic with `ERROR` severity.

A class with any unreliable required metric does not
produce a definitive God Class finding.

Analysis continues independently for other classes.

The current implementation evaluates the ClassInfo objects
provided by ProjectModel. No additional type-kind exclusion
policy has been introduced.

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

The AND rule may miss classes that exhibit only two of
the three symptoms.

The quality of the result depends on the completeness
and correctness of the underlying metrics.

CBO measures the structural coupling defined by the
existing metric conventions, not every possible runtime
dependency.

## 5. Findings and Diagnostics

All three detectors return a `QualityReport`.

Confirmed violations produce `QualityFinding` objects
containing:

- Finding identifier.
- Configurable finding severity.
- Affected method or class identifier.
- Source location.
- Actual measured values.
- Configured thresholds.

Missing, incomplete, duplicate or negative required metrics
generate `AnalysisDiagnostic` objects containing:

- Code: `INCOMPLETE_METRIC`.
- Severity: `DiagnosticSeverity.ERROR`.
- Affected element identifier.
- Source location.
- Diagnostic message.

Long Method requires method-level LOC.

God Class requires class-level LOC, CC and CBO.

Long Parameter List uses parameter information from MethodInfo.

Incomplete metric data must not be silently interpreted
as a successful check.

An incomplete check is distinct from an intentionally
skipped check.

## 6. Configuration

Thresholds are passed as arguments to the detectors.

No default threshold values are hardcoded.

Finding severity is configurable using `FindingSeverity`:

- `INFO`: informational finding.
- `WARNING`: intended for non-blocking warnings.
- `ERROR`: intended for CI-blocking quality violations.

Negative thresholds are rejected with an
IllegalArgumentException.

Maximum threshold comparisons use strictly greater-than
semantics.

God Class additionally requires all three maximum
thresholds to be exceeded.

Diagnostic severity for unreliable required metrics is
always DiagnosticSeverity.ERROR, independently of the
configured finding severity.

The final decision about CI exit codes belongs to the
application and CLI integration layers.

See [Quality Engine Integration](QUALITY_ENGINE.md)
for supported configuration keys and validation rules.

## 7. Testing

JUnit tests verify:

- Values below, equal to and above configured thresholds.
- Configurable finding severity.
- Invalid thresholds.
- Missing and incomplete required metrics.
- Duplicate metric entries.
- Negative metric values.
- Methods and constructors.
- Abstract and native method exclusions for Long Method.
- Multiple methods and classes.
- Overloaded methods.
- Preservation of identifiers and source locations.
- Filtering unrelated metrics.
- Empty projects.
- Partial analysis.

GodClassDetectorTest additionally verifies:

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

Parameterized tests are used to cover combinations
without duplicating test logic.

The existing detector suites include:

- 17 tests for LongMethodDetector.
- 13 tests for LongParameterListDetector.
- Parameterized and individual tests for GodClassDetector.

The shared test-only class CodeSmellTestFixtures
provides reusable helpers for:

- Creating ClassInfo objects.
- Creating ProjectModel objects.
- Verifying source location coordinates.

The detectors can be tested using hand-built shared-model
objects without requiring the source parser or user interface.

Integration tests additionally verify God Class using
real Java source files, class-level metric results and
incomplete CBO diagnostics through AnalysisService.

Run the quality-engine tests from the repository root:

    ./mvnw -pl quality-engine -am clean test

Run application integration tests:

    ./mvnw -pl application -am test

## 8. Integration

Long Method, Long Parameter List and God Class are
integrated through DefaultQualityEngine, which implements
the shared QualityEngine interface.

The integration supports configurable thresholds,
independent finding severities, skipped checks and
incomplete metric diagnostics.

No shared interface changes were required for God Class.

See:

- [Quality Engine Integration](QUALITY_ENGINE.md)
- [Production Analysis Service](../application/ANALYSIS_SERVICE.md)

## 9. Remaining Work

- Implement Feature Envy detection.
- Implement Unused Private Members detection.
- Complete team review of the God Class heuristic and
  configuration contract.
- Integrate detector configuration and results into
  the user-facing application.
- Verify mandatory quality enforcement through the CLI.