# Self-Analysis Quality Gates

## 1. Objective

This contribution addresses Issue #47.

Self-analysis, also known as dogfooding, consists of
using the Code Metrics and UML Analyzer to analyze
its own Java source code.

The objective is to enforce architectural constraints
and configurable class complexity limits through
automated quality gates.

A mandatory quality violation must cause the CI
pipeline to fail.

## 2. Architecture Rules

The initial self-analysis policy is defined in:

    config/self-analysis.rules

The rules protect:

- Independence of the shared model.
- Separation of analysis and presentation.
- Separation of quality analysis and presentation.

The configuration reuses the existing
ArchitectureRuleParser and ArchitectureRuleChecker.

Architecture rules use exact package names.

Example:

    forbid org.codemetrics.quality -> org.codemetrics.desktop

This prevents the quality-engine package from
depending directly on the desktop package.

The current policy contains ten forbidden package
dependencies.

It is an initial policy rather than an exhaustive
representation of every module dependency constraint.

## 3. Class Complexity Gate

ClassComplexityChecker is implemented in the
quality-engine module.

It reuses existing class-level cyclomatic complexity
metrics calculated by JavaMetricsEngine.

Class complexity is the sum of the complexities of
the declared executable methods and constructors.

The checker does not recalculate complexity.

### Configuration

| Property | Value |
|---|---|
| Threshold identifier | MAX_CLASS_CC |
| Finding identifier | MAX_CLASS_CC |
| Metric | Class-level CC |
| Default finding severity | WARNING |
| Mandatory gate severity | ERROR |

The threshold must be a finite, non-negative integer
within the supported integer range.

A finding is produced when:

    actual class complexity > configured threshold

Equality with the threshold is permitted.

The complexity gate operates independently of
God Class detection.

God Class requires LOC, CC and CBO thresholds to
be exceeded simultaneously. The standalone
complexity gate requires only excessive CC.

No default numerical complexity ceiling is hardcoded.

The final project-wide ceiling remains pending
reliable measurements and team agreement.

## 4. Configuration and Integration

The checker is integrated into DefaultQualityEngine.

QualityConfigurationValidator validates its
threshold and severity configuration.

The existing QualityEngine interface and
AnalysisService API remain unchanged.

If the threshold is absent, the optional check
is skipped and recorded in QualityReport.

If ERROR severity is configured without a
threshold, the configuration is rejected before
source analysis begins.

## 5. Incomplete Analysis

The checker requires exactly one complete,
non-negative CC metric for each analyzed class.

Missing, incomplete, duplicate or invalid
complexity metrics produce:

    INCOMPLETE_METRIC

with ERROR diagnostic severity.

An unreliable complexity value does not produce
a definitive complexity finding.

Analysis continues for independent classes.

Incomplete mandatory analysis must not silently
pass the quality gate.

## 6. Software Engineering Principles

### Single Responsibility Principle

Metric calculation remains in analysis-core.

The quality-engine module evaluates the calculated
metrics against the configured policy.

CLI exit-code handling and CI execution remain
outside the checker.

### Dependency Inversion Principle

The checker consumes shared model objects rather
than depending on concrete parser or metric
calculator implementations.

### DRY

Existing metrics, architecture rules, configuration
validation, findings and diagnostics are reused.

### KISS and YAGNI

A dedicated complexity checker is introduced
without a new framework or changes to the
shared public interfaces.

### Fail Fast

Invalid mandatory configuration is rejected
before source analysis.

Incomplete analysis is explicitly reported.

## 7. Testing

### ClassComplexityCheckerTest

Unit tests cover:

- Values below, equal to and above the threshold.
- Zero and maximum integer boundaries.
- All supported finding severities.
- Missing, incomplete and negative metrics.
- Identical and conflicting duplicate metrics.
- Distinction between method and class complexity.
- Multiple independent classes.
- Empty projects and invalid arguments.
- Finding evidence and source locations.

### DefaultQualityEngineComplexityTest

Integration tests cover:

- Execution through DefaultQualityEngine.
- Default and configured severities.
- Independent activation from God Class.
- Optional skipped checks.
- Missing mandatory thresholds.
- Invalid numerical configuration.
- Preservation of incomplete metric diagnostics.

### AnalysisServiceComplexityTest

Real-source tests cover:

- Parsing actual Java source files.
- Calculation of class complexity.
- Threshold boundary behavior.
- Optional and mandatory configuration.
- Independent evaluation of multiple classes.
- Simultaneous architecture and complexity violations.

Existing regression tests were preserved.

Skipped-check expectations were updated to include
MAX_CLASS_CC.

## 8. Preliminary Self-Analysis

Preliminary measurements were performed through
the existing Java analysis API using JShell.

Only production Java sources were analyzed.

### Quality Engine

No parser diagnostics were printed during the
preliminary quality-engine analysis.

Selected class complexity results:

| Class | CC |
|---|---:|
| FeatureEnvyDetector | 28 |
| UnusedPrivateMembersDetector | 24 |
| QualityConfigurationValidator | 20 |
| TarjanSCC | 17 |
| GodClassDetector | 16 |
| LongMethodDetector | 13 |
| ClassComplexityChecker | 12 |
| DefaultQualityEngine | 7 |

These values are preliminary class-level metrics.

High class-level complexity does not necessarily
indicate a complex individual method.

Further maintainability assessment should consider
method-level complexity and class responsibilities.

### Analysis Core

Preliminary analysis of analysis-core returned
25 class complexity metrics marked incomplete.

Selected incomplete values:

| Class | Provisional CC |
|---|---:|
| MemberReferenceScanner | 116 |
| DeclarationScanner | 86 |
| JavaProjectAnalyzer | 46 |
| TypeReferenceResolver | 46 |
| JavaMetricsEngine | 45 |

The parser reported:

- MISSING_SOURCE_POSITION for enum declarations.
- UNRESOLVED_TYPE for an anonymous TreePathScanner.
- Missing member reference source locations.
- INCOMPLETE_ARCHITECTURE_CHECK.

These incomplete values cannot establish a reliable
project-wide complexity baseline.

Parser and metric completeness investigation
belongs to Issue #45.

## 9. CLI and CI Integration

The complexity gate is integrated into the CLI and
supports configurable thresholds, severity levels,
architecture rules, classpath entries and HTML output.

Example invocation:

```bash
java -jar cli/target/cli-1.0-SNAPSHOT-standalone.jar \
  quality-engine/src/main/java \
  --classpath shared-model/target/classes \
  --rules config/self-analysis.rules \
  --threshold MAX_CLASS_CC=35 \
  --severity MAX_CLASS_CC=ERROR \
  --allow-skipped \
  --html self-analysis.html
```

The CLI supports the following exit codes:

| Code | Meaning |
|---:|---|
| 0 | Successful analysis |
| 1 | Architecture violation |
| 2 | Mandatory quality limit exceeded |
| 3 | Invalid configuration |
| 4 | Incomplete analysis |
| 5 | Internal error |

PR #69 integrated the mandatory quality gate into
the Azure pipeline for quality-engine production sources.

Full-project local verification is documented in Section 13.

## 10. Implementation and Verification Status

### Completed

- Implementation of the configurable complexity checker.
- Definition of ten self-analysis architecture rules.
- Integration of MAX_CLASS_CC into the CLI and GUI.
- Runnable standalone CLI packaging.
- Full-project local self-analysis.
- Verification of passing and failing complexity thresholds.
- Verification of non-blocking complexity warnings.
- Generation of self-analysis HTML reports.
- Integration of the quality-engine gate into Azure CI.

### Remaining Work

- Verify the final integrated Azure revision and remaining
    artifact downloads.
- Obtain team approval for the proposed full-project
  automated quality policy.
- Consider future maintainability refactoring of highly
  complex classes.

The local self-analysis and complexity gate verification
are complete. Automated Azure self-analysis currently
remains restricted to quality-engine.
## 11. Final Local Verification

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

## 12. Initial Automated CI Policy

- Scope: quality-engine production Java sources.
- Maximum class cyclomatic complexity: 35.
- Mandatory severity: ERROR.
- Current measured maximum: 34 after the quality-engine refactoring in PR #63. The initial CI ceiling of 35 is based on this updated baseline.
- Existing architecture rules remain unchanged.
- Optional unconfigured checks are explicitly skipped.
- The Linux CI job executes the standalone CLI quality gate.
- Any nonzero CLI exit code fails the pipeline.
- The HTML report is published as the self-analysis artifact.

The threshold is specific to our CI policy, not a default imposed on external users.

Local negative verification confirmed exit code 2 for threshold 27 and exit code 4 for incomplete analysis.

Full-project self-analysis has since been successfully
demonstrated locally, as documented in Section 13.

Automated Azure self-analysis remains restricted to
quality-engine.

Azure run 20261213.58 successfully completed Linux and
Windows verification on the coverage development branch.
The Linux coverage artifact was downloaded and inspected.

See [AZURE_CI.md](AZURE_CI.md) for the recorded CI evidence.
Verification of the final integrated revision and remaining
artifact downloads is tracked separately.

## 13. Full-Project Self-Analysis Verification

Following the integration of the quality-engine refactoring
and parser corrections, full-project self-analysis was
successfully performed locally.

All seven production modules were analyzed together.
Test sources were excluded, and the required JavaFX
dependencies were supplied through the CLI classpath.
### Reproducing Full-Project Self-Analysis

After building the project with Maven, execute the
following commands from the repository root using
Bash or Zsh:

```bash
sources=$(mktemp -d)

for module in shared-model analysis-core quality-engine application cli desktop reporting; do
    mkdir -p "$sources/$module"
    cp -R "$module/src/main/java/." "$sources/$module/"
done

classpath_args=()

while IFS= read -r jar; do
    classpath_args+=(--classpath "$jar")
done < <(find "$HOME/.m2/repository/org/openjfx" \
    -type f -path '*/17.0.12/*' -name '*.jar')

mkdir -p target/self-analysis

java -jar cli/target/cli-1.0-SNAPSHOT-standalone.jar \
    "$sources" \
    "${classpath_args[@]}" \
    --rules config/self-analysis.rules \
    --threshold MAX_CLASS_CC=35 \
    --severity MAX_CLASS_CC=WARNING \
    --allow-skipped \
    --html target/self-analysis/full-project-final.html

echo "Exit code: $?"
```

For mandatory boundary verification, repeat the
invocation with ERROR severity and thresholds
131 and 130 respectively.

The temporary source directory excludes test sources.
JavaFX dependencies are supplied explicitly to support
analysis of the desktop module.

### Measured Results

| Measurement | Result |
|---|---:|
| Modules analyzed | 7 |
| Java source files | 92 |
| Classes | 119 |
| Packages | 9 |
| Metrics | 1786 |
| Package cycles | 0 |
| Architecture violations | 0 |
| Maximum class CC | 131 |

The most complex class was MemberReferenceScanner
in the analysis-core module.


### Complexity Gate Verification

| Threshold | Severity | Findings | Exit code |
|---|---|---:|---:|
| 131 | ERROR | 0 | 0 |
| 130 | ERROR | 1 | 2 |
| 35 | WARNING | 12 | 0 |

These results confirm that:

- Equality with the threshold is accepted.
- Exceeding a threshold configured as ERROR causes
  the quality gate to fail.
- Exceeding a threshold configured as WARNING produces
  findings without failing execution.

Following PR #69, full-project self-analysis with
a threshold of 35 and WARNING severity reported
12 complexity findings and returned exit code 0.

### Complexity and Maintainability

Class-level cyclomatic complexity is cumulative.
It represents the sum of the complexities of declared
executable methods and constructors.

Consequently, a high class-level complexity does not
necessarily indicate that every individual method is
complex.

MemberReferenceScanner remains a candidate for future
refactoring to improve separation of responsibilities
and maintainability.

### Quality Policy

The existing automated Azure gate applies a mandatory
complexity threshold of 35 to quality-engine.

Full-project local analysis has also been demonstrated.
A non-blocking complexity policy using WARNING severity
is proposed for broader project-wide adoption.

This allows existing technical debt to remain visible
without preventing delivery solely because of complexity.

Full-project automated enforcement and Azure execution
verification remain separate from local validation.