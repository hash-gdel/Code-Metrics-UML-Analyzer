
# Java Source Analysis

## 1. Objective

The analysis-core module extracts declarations, structural type
references, member references and package dependencies from Java
source code using the JDK Compiler Tree API.

The results are represented through the immutable shared model.

## 2. Components

| Class | Responsibility |
|---|---|
| JavaProjectAnalyzer | Coordinates source discovery, parsing, semantic analysis and diagnostics |
| DeclarationScanner | Extracts source declarations and structural type usages |
| SourceLocations | Converts compiler offsets into source locations |
| CodeLineExtractor | Identifies physical code-containing lines |
| DecisionPointCounter | Counts AST decision points inside method bodies |
| TypeReferenceResolver | Resolves structural type references |
| MemberIdentifierNormalizer | Normalizes method and constructor identifiers |
| PackageDependencyExtractor | Constructs directed package dependencies |
| MemberReferenceScanner | Extracts and resolves method calls and field accesses |

JavaProjectAnalyzer implements the ProjectAnalyzer interface.

## 3. Analysis Pipeline

1. Discover Java source files.
2. Parse source files into abstract syntax trees.
3. Extract declarations, structural type usages, code lines and decision points.
4. Detect and exclude conflicting class declarations.
5. Perform semantic analysis using compiler symbols.
6. Resolve structural type references.
7. Normalize member identifiers.
8. Extract directed package dependencies.
9. Extract and resolve member references.
10. Evaluate analysis completeness.
11. Return an immutable ProjectModel.

The compiler targets Java 17 with annotation processing disabled.

Analyzed programs are not executed or compiled into class files.

## 4. Supported Declarations

- Packages.
- Classes, interfaces, enums, records and annotations.
- Nested, local and anonymous class declarations.
- Fields and enum constants.
- Methods and constructors.
- Method and constructor parameters.
- Explicit and supported implicit modifiers.
- Explicit superclass and interface declarations.
- Source locations.

Compiler-generated declarations are not intentionally
included in the declaration model.

## 5. Structural Type References

Supported reference kinds:

- FIELD_TYPE
- PARAMETER_TYPE
- RETURN_TYPE
- EXTENDS
- IMPLEMENTS
- INTERFACE_EXTENDS
- GENERIC_ARGUMENT

Structural references include array component types,
parameterized types and supported generic arguments.

Generic inheritance arguments are distinguished from
actual inheritance relationships.

Primitive types, void and type variables themselves
are excluded from structural class dependencies.

Imports and local variable declarations alone do not
create structural dependencies.

Resolved references contain the target class identity.

Unresolved references retain their source representation,
source location and an empty resolved target.

Parameterized enclosing types and their generic arguments
are included in structural reference extraction.

## 6. Member Identifiers

Field identifiers:

    school.Student#grade

Method identifiers:

    school.Student#setGrade(int)
    school.Student#setName(java.lang.String)
    school.Student#register(java.util.List)

Constructor identifiers:

    school.Student#<init>(int)

Resolved parameter types use fully qualified names.

Generic parameter types use type erasure.

Varargs are represented as arrays.

Unresolved parameter types retain their source representation.

Local and anonymous class identifiers include the enclosing
declaration identifier and their source position.

Ambiguous member identifiers are distinguished using
source coordinates and reported through diagnostics.

## 7. Member References

The analyzer extracts method calls, explicit constructor
invocations and field accesses.

Supported reference origins:

- METHOD
- CONSTRUCTOR
- FIELD_INITIALIZER
- STATIC_INITIALIZER
- INSTANCE_INITIALIZER

Explicit constructor invocations are represented as METHOD_CALL.

Implicit compiler-generated superclass constructor calls
are excluded.

References to project members reuse their model identifiers.

External member identifiers are constructed from available
compiler symbols.

Unresolved or partially resolved member references
produce diagnostics.

Member references provide information required by LCOM4
and future code smell detection.

## 8. Package Dependencies

Package dependencies are directed.

An edge is created when a resolved structural reference
connects two different packages.

Both project and resolved external packages are supported.

Each edge preserves:

- Source package.
- Target package.
- Dependency reason.
- Source location.

Multiple references between the same packages preserve
their individual source evidence.

Same-package references do not create package edges.

Unresolved types do not create invented dependency edges.

The extracted dependencies can be consumed directly by
TarjanSCC and ArchitectureRuleChecker.

## 9. Source Locations

Source locations contain a file path and one-based
line and column coordinates.

The start position is inclusive.
The end position is exclusive.

Missing required source positions are reported through
diagnostics rather than replaced with invented coordinates.

## 10. Diagnostics and Completeness

Important diagnostic codes include:

- SOURCE_DISCOVERY_FAILED
- COMPILER_UNAVAILABLE
- PARSE_ERROR
- PARSE_WARNING
- PARSE_NOTE
- SEMANTIC_ERROR
- SEMANTIC_WARNING
- SEMANTIC_NOTE
- DUPLICATE_CLASS_IDENTIFIER
- MISSING_SOURCE_POSITION
- UNSUPPORTED_CONSTRUCT
- UNRESOLVED_TYPE
- UNRESOLVED_MEMBER
- INCOMPLETE_METRIC
- INCOMPLETE_ARCHITECTURE_CHECK

Recoverable errors preserve unaffected declarations
whenever possible.

Conflicting class declarations and their enclosed classes
are excluded from the returned model.

Architecture incompleteness is reported when detected
resolution problems prevent reliable dependency analysis.

Compiler errors are treated conservatively as blocking
architecture analysis.

LOC and cyclomatic complexity decision-point extraction
are implemented.

See [METRICS.md](METRICS.md) for calculation conventions,
completeness handling and supported constructs.

## 11. Testing

Tests use JUnit 5 and temporary Java source fixtures.

Coverage includes:

- Declaration extraction.
- Inheritance relationships.
- Semantic type resolution.
- Arrays and parameterized types.
- Generic inheritance arguments.
- Internal and external package dependencies.
- Member references and their origins.
- Overloaded and normalized member identifiers.
- External member and constructor resolution.
- Duplicate declarations.
- Analysis completeness.

DependencyAnalysisIntegrationTest in the application
module validates the extracted dependencies against
TarjanSCC and ArchitectureRuleChecker.

Run analysis-core tests:

    ./mvnw -pl analysis-core -am clean test

Run application integration tests:

    ./mvnw -pl application -am clean test

Run complete project verification:

    ./mvnw clean verify

## 12. Current Limitations

- Java Unicode escape preprocessing is not fully supported for LOC.
- Anonymous class base-type resolution remains incomplete.
- Structural references to local classes are not fully resolved.
- Method references using the :: operator are not extracted.
- Unresolved field detection is conservative.
- Module-aware class identifiers are not supported.
- Source-root filtering is not implemented.

The absence of a diagnostic does not guarantee support
for every Java language construct.

## 13. Module Independence

The analysis-core module depends on the JDK Compiler
Tree API and shared-model.

It does not depend on JavaFX, the CLI, reporting or
the quality engine.

Cross-module integration tests are located in the
application module.

## 14. PlantUML Export

The parsed ProjectModel can be exported as a PlantUML
class diagram using JavaPlantUmlExporter.

See [PLANTUML.md](PLANTUML.md) for supported declarations,
relationships, filtering conventions and limitations.