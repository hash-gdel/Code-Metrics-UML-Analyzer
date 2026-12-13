# Parser and Metrics Regression Validation

Part of Issue #45.

## Method and Constructor References

The parser previously did not extract references expressed
using the Java :: operator. This could cause false-positive
unused-private-member findings.

METHOD_REFERENCE distinguishes references from actual method
invocations.

Method references contribute to unused-private-member detection
but do not create method-call connections in LCOM4 or count as
method invocations in Feature Envy.

Array constructor references are excluded because arrays do not
declare constructors.

## Enum Source Positions

Compiler-generated enum type nodes may lack explicit source ranges.

Synthetic type references are excluded while enum constant
declarations remain represented in the project model.

When an enum constant constructor invocation lacks a source range,
the constant declaration location is used to preserve constructor
usage without introducing false missing-position diagnostics.

## Anonymous Class Resolution

Anonymous class base types are resolved during semantic analysis.

Resolved class inheritance is represented as EXTENDS and
interface implementation as IMPLEMENTS.

The resolved relationships also supplement missing ClassInfo
inheritance metadata.

Genuine unresolved types continue to produce diagnostics.

## Regression Strategy

The corrections are covered by focused parser, metric and
cross-module integration tests.

Regression cases include:

- Instance, static and overloaded method references.
- Constructor and external method references.
- References originating from field initializers.
- Unresolved references and array constructors.
- Enum constants and constructor usage.
- Anonymous superclass and interface resolution.
- Generic anonymous superclass resolution.
- Genuine unresolved anonymous inheritance.
- LCOM4 compatibility and inheritance metric correctness.
- Unused Private Members and Feature Envy integration.

Previously unsupported behavior is tested against its corrected
expected values. Invalid-source tests preserve incomplete-analysis
behavior.

## Design Rationale

The implementation reuses compiler semantic information, existing
reference extraction, immutable model objects and established
metric calculations.

The changes remain focused on correctness rather than introducing
additional frameworks or unrelated refactoring.

## Limitations

Static analysis cannot guarantee runtime reachability or detect
all reflective and dynamically resolved member usage.

Unresolved external dependencies and unsupported constructs may
still produce incomplete analysis results.

Project-wide acceptance, packaging validation and final self-analysis
gate verification are tracked separately.

## Self-Analysis Results

Validation was performed with JDK 17 against the production
Java sources of analysis-core.

| Measurement | Before | After |
|---|---:|---:|
| Parser diagnostics | 12 | 0 |
| Incomplete class CC metrics | 25 | 0 |

The earlier incomplete CC count comes from the preliminary
self-analysis baseline.

The corrected analysis identified 26 classes.

| Metric | Complete | Incomplete |
|---|---:|---:|
| LOC | 26 | 0 |
| CC | 26 | 0 |
| CBO | 26 | 0 |
| LCOM4 | 26 | 0 |
| DIT | 22 | 4 |
| NOC | 26 | 0 |

Overall, 152 of 156 class-level metric results are complete.

The four provisional DIT values originate from external
TreeScanner and TreePathScanner superclass hierarchies.
These results are intentionally marked incomplete according
to the established metric conventions.

## UML Regression Validation

Additional regression tests verify anonymous superclass
generalization, interface realization and the exclusion of
unresolved inheritance relationships.

## Test-Driven Development and Regression Methodology

The corrections follow an incremental regression-driven approach:

1. Identify incorrect or incomplete behavior.
2. Define a minimal Java fixture reproducing the defect.
3. Add a regression test expressing the expected behavior.
4. Correct the implementation without changing metric conventions.
5. Run focused tests and broader module verification.

During development, failing tests reproduced unsupported
method references, enum source-position problems and incomplete
anonymous inheritance before the corresponding corrections.

The regression tests protect both corrected behavior and
previously supported behavior.

| Test class | Responsibility |
|---|---|
| MethodReferenceRegressionTest | Semantic resolution of method and constructor references |
| EnumCompletenessTest | Enum declarations, constructor usage and source locations |
| AnonymousClassCompletenessTest | Anonymous superclass and interface resolution |
| Lcom4CalculatorTest | Preservation of cohesion calculation semantics |
| StructuralMetricsCompletenessTest | Inheritance metrics and incomplete results |
| PlantUmlInheritanceTest | Correct generalization and realization relationships |
| MethodReferenceIntegrationTest | Compatibility between parsing and quality detectors |

## Software Engineering Principles

| Principle | Application and justification |
|---|---|
| SRP | Declaration extraction, member resolution and metric calculation retain separate responsibilities. |
| DRY | Existing semantic resolution and member-reference extraction are reused instead of introducing a second parser. |
| KISS | Corrections use the existing JDK Compiler Tree API and model rather than introducing additional frameworks. |
| YAGNI | Changes address demonstrated correctness problems without unrelated feature development. |
| Information hiding | Compiler-specific details remain inside the analysis module. |
| Immutability | Normalized class information is represented using existing immutable model objects. |
| Fail-safe analysis | Genuine unresolved references retain diagnostics and incomplete results rather than being silently accepted. |

The existing AST Visitor approach is extended through
visitMemberReference. This preserves the established traversal
mechanism while supporting an additional Java construct.

The METHOD_REFERENCE distinction prevents method references
from incorrectly influencing invocation-based metrics and
detectors while preserving evidence of private-member usage.

## Reproducing Regression Validation

Use JDK 17 and execute the following commands from the
repository root on Linux or macOS.

Focused regression tests:

    ./mvnw -pl application -am \
      -Dtest=MethodReferenceRegressionTest,EnumCompletenessTest,AnonymousClassCompletenessTest,Lcom4CalculatorTest,StructuralMetricsCompletenessTest,PlantUmlInheritanceTest,MethodReferenceIntegrationTest \
      -Dsurefire.failIfNoSpecifiedTests=false test

Module verification and coverage:

    ./mvnw -pl application -am clean verify

Full project verification:

    ./mvnw clean verify

On Windows, use mvnw.cmd instead of ./mvnw.

JUnit test reports are available under each module's
target/surefire-reports directory.

JaCoCo reports are available under each applicable module's
target/site/jacoco directory.

Coverage is used to identify meaningful behavioral gaps,
not to justify correctness solely through a percentage.

## Implementation Traceability

The parser, metrics and UML corrections were integrated
through PR #64 as part of Issue #45.

| Commit | Contribution |
|---|---|
| 070a200 | Method and constructor reference extraction |
| e89f344 | Enum source-position corrections |
| e0f1bda | Anonymous inheritance and parser regression validation |
| cd1403e | UML regression tests and self-analysis evidence |

PR #64 passed Azure verification on Linux and Windows,
as well as GitGuardian security checks.

The measured self-analysis results above concern the
analysis-core production sources, not the entire application.

Final project-wide test totals, coverage, self-analysis gates
and packaging acceptance must be verified against the
integrated project before Issue #45 is closed.

The consolidated validation evidence is coordinated with
the quality-engine contribution and Issue #48.

## Test Execution Results

Verification was performed with JDK 17 using:

    ./mvnw -pl application -am clean verify

| Module | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| shared-model | 29 | 0 | 0 | 0 |
| analysis-core | 350 | 0 | 0 | 0 |
| application | 104 | 0 | 0 | 0 |
| Total for listed modules | 483 | 0 | 0 | 0 |

All 483 reported test executions passed.

## JaCoCo Coverage Results

| Coverage metric | shared-model | analysis-core | application |
|---|---:|---:|---:|
| Instruction | 79.53% | 91.63% | 99.28% |
| Branch | 78.57% | 81.04% | 87.50% |
| Line | 76.00% | 90.88% | 100.00% |
| Complexity | 56.91% | 73.86% | 92.31% |
| Method | 56.88% | 93.92% | 100.00% |
| Class | 80.77% | 100.00% | 100.00% |

The analysis-core module achieves 90.88% line coverage
and 81.04% branch coverage.

The application module achieves 100% line coverage.
However, complete line coverage does not establish that
every decision or possible input has been tested.

The shared-model module has lower coverage. Additional
tests should prioritize meaningful contract and validation
behavior rather than artificially increasing percentages.

Remaining uncovered branches and exceptional paths are
not considered verified merely because the existing
regression suite passes.

These measurements concern the three listed modules.
They are not aggregate project-wide coverage results.

Final integrated verification and consolidated coverage
remain coordinated under Issue #45.

Tested source revision: `c87c225710a987babdce329a9adb97139d92f735`.
