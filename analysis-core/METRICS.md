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
| Lcom4Calculator | Calculate method cohesion through connected components |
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

## 16. Lack of Cohesion of Methods (LCOM4)

LCOM4 measures the number of connected components in an
undirected graph of eligible instance methods.

### Calculation Rules

Each eligible instance method is represented by a vertex.

Two methods are connected when:

- They access the same instance field declared in the class.
- One method calls the other.

Constructors, static methods, abstract methods and native
methods are excluded. Static and inherited fields are also
excluded.

Getters and setters are included when eligible.

A class without eligible methods has an LCOM4 value of zero.
A class with one eligible method has an LCOM4 value of one.

Higher values may indicate separate responsibilities within
a class, but do not automatically establish a design defect.

### Algorithm

Lcom4Calculator constructs an adjacency list using stable
method identifiers.

Field accesses are indexed by their first eligible accessor.
Subsequent accessors are connected to the first accessor.

This preserves connected components without constructing
all pairwise edges between methods sharing a field.

Method calls between eligible methods also create
undirected connections.

An iterative depth-first search counts the connected
components.

For a class with M methods, F fields and R project member
references, the expected calculation time is O(M + F + R),
assuming constant-time hash collection operations.

The calculator currently scans the project member references
for each analyzed class. Reference indexing across classes
could improve performance for larger projects if needed.

### Completeness

Unresolved references originating from eligible methods
make the result provisional when they may affect connections
within the analyzed class.

References originating from excluded methods and references
with a known external target owner do not independently
invalidate the calculator result.

The engine additionally considers parser diagnostics,
missing source positions, unsupported constructs and
invalid method declarations.

Semantic errors affecting the same source file may
conservatively mark LCOM4 as incomplete.

Known connections are preserved when calculating provisional
values. Incomplete values must not be interpreted as
definitive measurements.

### Design Justifications

- SRP: Lcom4Calculator isolates cohesion calculation from
  parsing, reporting and metric orchestration.
- DRY: Existing member references and shared completeness
  checks are reused instead of repeating AST traversal.
- KISS: An adjacency list and iterative DFS are sufficient
  to compute undirected connected components.
- YAGNI: No additional graph library or shared-model
  abstraction is introduced.
- Information hiding: Graph construction and traversal
  remain internal implementation details.
- Low coupling: The calculator depends only on shared
  model objects and standard Java collections.
- Efficiency: Connecting field accessors through a single
  representative avoids quadratic pairwise edge creation.

The existing MetricsEngine interface and immutable shared
model remain unchanged.

### Validation

Development follows Red-Green-Refactor cycles.

Lcom4CalculatorTest covers:

- Empty and single-method classes.
- Connected and disconnected methods.
- Shared instance fields.
- Direct and transitive method calls.
- Combined field and method-call connections.
- Constructor, static and bodyless method exclusions.
- Static and inherited field exclusions.
- Overloaded and recursive methods.
- Interface default methods.
- Initializer exclusions.
- Unresolved and partially resolved references.

ExtendedMetricsIntegrationTest verifies LCOM4 integration
with the parser and metrics engine, including incomplete
analysis and malformed Java source.

JavaMetricsEngineTest verifies that LCOM4 is included in
the combined metrics report.

### Verification Commands

Targeted validation:

    ./mvnw -pl analysis-core -am test -Dtest=Lcom4CalculatorTest,ExtendedMetricsIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false

Analysis regression suite:

    ./mvnw -pl analysis-core -am clean test

Complete project verification:

    ./mvnw clean verify

Interrupted semantic analysis reported through an
INCOMPLETE_ARCHITECTURE_CHECK error also makes LCOM4
provisional because member reference extraction may
not have completed.

Architecture warnings alone do not invalidate LCOM4.
Regression tests verify both diagnostic severities.
