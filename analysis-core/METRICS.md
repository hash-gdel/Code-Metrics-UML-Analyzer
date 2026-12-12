# Code Metrics

## 1. Overview

The analysis-core module implements LOC, CC, CBO, DIT and NOC metrics.

JavaMetricsEngine implements the MetricsEngine interface and calculates metrics using the immutable ProjectModel.

## 2. Components

| Component | Responsibility |
|---|---|
| CodeLineExtractor | Identifies physical lines containing code |
| LocCalculator | Calculates file, class and method LOC |
| DecisionPointCounter | Counts decision points in the AST |
| CyclomaticComplexityCalculator | Calculates CC from method information |
| JavaMetricsEngine | Produces the final MetricsReport |

## 3. Lines of Code

LOC counts nonblank, non-comment physical source lines.

The extractor supports single-line comments, block comments, Javadoc, string literals, character literals, escaped quotation marks and text blocks.

Lines containing both code and comments are counted once.

File LOC counts all code-containing lines in the file. Class and method LOC are calculated using their source locations.

Source ranges are start-inclusive and end-exclusive. An end position at column 1 excludes the final line.

Enclosing class LOC includes nested class source lines.

## 4. Cyclomatic Complexity

Cyclomatic complexity is calculated as:

    CC = 1 + decisionPointCount

The decision-point counter uses the JDK Compiler Tree API to traverse method bodies.

One decision point is added for each:

- If statement
- For and enhanced for loop
- While and do-while loop
- Catch clause
- Ternary expression
- Short-circuit AND and OR operator
- Non-default switch case group

Multiple labels belonging to the same switch case group count as one decision.

Constructors are included. Decisions inside nested classes are excluded from the enclosing method.

Abstract and native methods do not receive CC values.

## 5. Metric Identifiers

File LOC uses the source file path as its identifier.

Class LOC uses the qualified class name.

Method and constructor metrics use the normalized member identifier.

Examples:

    school.Student
    school.Student#getGrade()
    school.Student#<init>(int)

## 6. Completeness

Metrics are represented as complete, provisional or unknown.

Parsing errors conservatively mark metrics in the affected file as provisional.

Potential Unicode escapes produce a file-scoped INCOMPLETE_METRIC diagnostic and mark LOC as provisional.

Invalid methods without executable bodies produce a method-scoped INCOMPLETE_METRIC diagnostic and an unknown CC value.

Unresolved external types do not automatically invalidate LOC or CC.

## 7. Testing

Unit and integration tests cover comment handling, source boundaries, nested classes, multiline declarations, decision-point counting, constructors, method eligibility and metric completeness.

Cross-module integration tests verify that the Long Method detector consumes actual LOC values and rejects incomplete metrics.

Run analysis tests:

    ./mvnw -pl analysis-core -am clean test

Run application integration tests:

    ./mvnw -pl application -am clean test

Run complete project verification:

    ./mvnw clean verify

## 8. Current Limitations

Java Unicode escape preprocessing is not fully supported by the LOC extractor.

Decisions within lambda expressions are currently attributed to their enclosing method unless they occur inside a nested class.

LCOM4 is implemented separately.
## 9. Coupling Between Objects (CBO)

CBO counts distinct resolved structural dependencies of a class.

The calculation includes field types, parameter types, return
types, explicit inheritance, implemented interfaces, generic
arguments and array component types.

Primitive types, self-references, duplicate dependencies and
implicit Object inheritance are excluded.

A HashSet prevents duplicate dependencies from being counted.

Unresolved references make the result provisional. The reported
value represents the number of known distinct dependencies.

## 10. Class-Level Cyclomatic Complexity

Class complexity is the sum of the cyclomatic complexity values
of its declared executable methods and constructors.

Abstract and native methods are excluded. Implicit constructors
are not counted.

Nested classes have independent complexity values.

A class without executable methods has a complexity of zero.

The calculation reuses existing method-level CC values instead
of traversing the AST again.

Incomplete method metrics propagate to the class-level result.
If all required values are unknown, class complexity is unknown.

Class-level CC uses MetricKind.CC with the qualified class name
as the element identifier.

## 11. Depth of Inheritance Tree (DIT)

DIT counts explicit superclass relationships from a class
towards the root of its inheritance hierarchy.

A class without an explicit superclass has DIT equal to zero.

Implemented interfaces and implicit Object inheritance are
excluded. Explicit Object inheritance counts as one edge.

External hierarchies that cannot be fully inspected produce
provisional values. Unresolved superclass references also
produce provisional values.

A visited set prevents infinite traversal in cyclic hierarchies.

## 12. Number of Children (NOC)

NOC counts distinct direct subclasses within the analyzed project.

Indirect descendants, external subclasses and interface
relationships are excluded.

A class without direct subclasses has NOC equal to zero.

Unresolved inheritance relationships conservatively make NOC
results provisional.

DIT and NOC are not produced for interfaces or annotations.

## 13. Design Decisions

| Component | Responsibility |
|---|---|
| CboCalculator | Calculate distinct structural coupling |
| ClassComplexityCalculator | Aggregate method and constructor complexity |
| InheritanceHierarchy | Index superclass and subclass relationships |
| DitCalculator | Calculate inheritance depth |
| NocCalculator | Count direct subclasses |
| JavaMetricsEngine | Coordinate calculations and propagate completeness |

Dedicated calculators follow the Single Responsibility Principle
and maintain high cohesion.

The inheritance hierarchy is shared by DIT and NOC to avoid
duplicating inheritance lookup logic.

Existing type references and method complexity values are reused,
avoiding repeated AST traversal.

Internal calculators remain package-private to hide implementation
details from other modules.

The existing MetricsEngine interface and immutable shared model
remain unchanged.

## 14. Validation

Development follows Red-Green-Refactor cycles.

Tests cover normal cases, boundary values, generic types, arrays,
duplicate dependencies, unresolved references, external inheritance,
nested classes and malformed inheritance hierarchies.

Integration tests verify the complete parser-to-metrics pipeline.

Regression tests protect existing LOC, method complexity and
quality analysis behavior.

## 15. Additional Limitations

CBO measures structural coupling rather than every possible
runtime or behavioral dependency.

External superclass hierarchies are not traversed beyond the
available project model.

Anonymous class inheritance resolution remains limited.

Semantic and structural extraction errors may conservatively
mark otherwise unaffected structural metrics as provisional.

Interrupted semantic analysis makes structural metrics provisional.
Architecture-only warnings do not automatically invalidate metrics.

Missing source positions and unsupported declarations may make
class-level complexity provisional because some executable members
could be absent from the extracted model.

