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
