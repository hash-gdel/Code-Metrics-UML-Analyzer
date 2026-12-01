# LOC and Cyclomatic Complexity

## 1. Overview

The analysis-core module implements physical Lines of Code (LOC) and Cyclomatic Complexity (CC) metrics.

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

Only LOC and CC are implemented by JavaMetricsEngine at this stage. The remaining metrics will be implemented separately.