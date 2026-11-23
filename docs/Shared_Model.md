
# Shared Model — Required Information

## 1. Objective

The shared model represents information extracted from Java
source code by the analysis-core module.

It allows the metrics engine, quality engine, CLI, and JavaFX
application to use the same data without accessing the parser
implementation directly.

## 2. Required Information

### 2.1 Project Information

The model must represent:
- Project directory
- Source files and packages
- Classes and interfaces
- Analysis diagnostics

### 2.2 Class Information

For each declared class or interface:
- Fully qualified name
- Package name
- Declaration kind (class, interface, enum, etc.)
- Access modifiers
- Superclass
- Implemented or extended interfaces
- Declared fields
- Declared methods and constructors
- Source file and declaration location

### 2.3 Field Information

For each field:
- Name
- Declaring class
- Declared type
- Access modifiers
- Whether it is static
- Source location

### 2.4 Method Information

For each method or constructor:
- Name and signature
- Declaring class
- Return type, when applicable
- Parameters and their types
- Access modifiers
- Whether it is static
- Source location
- Decision points
- Method calls
- Field accesses

### 2.5 Relationships and Dependencies

The model must represent:
- Class inheritance
- Interface implementation and extension
- Structural type references
- Associations supported by source evidence
- Method calls
- Field accesses
- Dependencies between packages

References should identify their source and target when
resolution succeeds.

## 3. Information Required by Metrics

### LOC
Requires source locations and code-line information.
Counts nonblank, non-comment lines.

### Cyclomatic Complexity
Requires decision-point information from each method's AST.
Complexity starts at 1 per method.

### CBO
Requires distinct resolved structural type references:
field types, parameter types, return types, inheritance,
and implemented interfaces.

### LCOM4
Requires instance methods, resolved instance-field accesses,
and resolved calls between methods.

### DIT
Requires superclass relationships and information about
whether the inheritance hierarchy is complete.

### NOC
Requires direct subclass relationships within the analyzed
source project.

## 4. Information Required by Code Smell Detectors

### God Class
Requires class-level metrics and structural information.
The exact detection heuristic must be defined separately.

### Long Method
Requires method size information and its source location.

### Long Parameter List
Requires the parameters of each method or constructor.

### Feature Envy
Requires resolved method calls and field accesses,
including which classes own the referenced members.

### Unused Private Members
Requires private member declarations and resolved references
to those members.

The exact thresholds for these detectors will be defined
separately.

## 5. Information Required by Visualization

### UML Class Diagram
Requires class names, attributes, operations, modifiers,
inheritance, implementation, and supported associations.

### Package Dependency Graph
Requires directed dependency edges between packages,
including their source and destination.

The quality engine will use this graph to detect cycles.

## 6. Information Required by Architecture Rules

The model must provide package dependency information
so the quality engine can check rules such as:

forbid ui -> database

Each dependency should retain source evidence so detected
violations can be explained.

## 7. Diagnostics and Incomplete Analysis

The parser may encounter unresolved references,
invalid Java files, or unsupported constructs.

The model must preserve:
- Diagnostic message
- Severity
- Source location, when available
- Resolution or completeness status

Unresolved relationships must not be invented.

Metrics and quality checks must indicate when the available
information is incomplete.

## 8. Shared Model Design Principles

- Use traditional immutable Java classes.
- Keep the model independent of JavaFX.
- Do not expose mutable internal collections.
- Preserve source locations for reporting.
- Use consistent identifiers for classes and members.
- Allow independent testing with handcrafted model objects.
- Keep raw analysis information separate from calculated
  metrics and quality findings.

## 9. Expected Result

This document identifies the information required by
the application.

It will be used to design the shared model classes and
interfaces in the next steps.


---

# Shared Model Design — Version 1 (Draft)

## 1. Design Objective

The shared model will contain the structured information
extracted from Java source code.

It must be independent of the parser, JavaFX, and the
quality-checking algorithms.

The classes will be implemented as traditional immutable
Java classes using private final fields, constructors,
getters, and defensive copies of mutable data.

This design is a proposal until reviewed by the team.

## 2. Main Model Classes

### 2.1 ProjectModel

Represents an analyzed Java project.

Proposed attributes:
- rootPath: Path
- sourceFiles: List<SourceFileInfo>
- classes: List<ClassInfo>
- typeReferences: List<TypeReference>
- memberReferences: List<MemberReference>
- dependencies: List<DependencyEdge>
- diagnostics: List<AnalysisDiagnostic>

Relationships:
- Contains source-file and class information.
- Contains references and package dependencies.
- Contains warnings and errors from source analysis.

### 2.2 SourceFileInfo

Represents one Java source file.

Proposed attributes:
- path: Path
- packageName: String
- codeLines: Set<Integer>

codeLines contains physical line numbers containing Java
code, excluding blank lines and comment-only lines.

This information supports LOC calculation.

### 2.3 ClassInfo

Represents a declared Java type.

Proposed attributes:
- qualifiedName: String
- packageName: String
- kind: TypeKind
- modifiers: Set<Modifier>
- superclassName: Optional<String>
- interfaceNames: List<String>
- fields: List<FieldInfo>
- methods: List<MethodInfo>
- location: SourceLocation

TypeKind distinguishes classes, interfaces, enums,
records, and annotation types.

Relationships:
- Contains zero or more fields.
- Contains zero or more methods and constructors.
- May extend a superclass.
- May implement or extend interfaces.

### 2.4 FieldInfo

Represents a declared field.

Proposed attributes:
- id: String
- declaringClassName: String
- name: String
- typeName: String
- modifiers: Set<Modifier>
- location: SourceLocation

The identifier must uniquely identify a field within
the analyzed project.

### 2.5 MethodInfo

Represents a method or constructor.

Proposed attributes:
- id: String
- declaringClassName: String
- name: String
- kind: MemberKind
- returnTypeName: Optional<String>
- parameters: List<ParameterInfo>
- modifiers: Set<Modifier>
- location: SourceLocation
- decisionPointCount: int

MemberKind distinguishes methods and constructors.

Constructors have no declared return type.

The method identifier must distinguish overloaded methods.

decisionPointCount stores the number of AST decision
points, excluding the base complexity of 1.

### 2.6 ParameterInfo

Represents a method or constructor parameter.

Proposed attributes:
- name: String
- typeName: String

### 2.7 SourceLocation

Represents the source position of a declaration
or reference.

Proposed attributes:
- filePath: Path
- startLine: int
- startColumn: int
- endLine: int
- endColumn: int

Line and column numbers are 1-based.

## 3. Relationships and References

### 3.1 TypeReference

Represents a structural relationship or type usage.

Proposed attributes:
- sourceClassName: String
- referencedTypeName: String
- resolvedTargetName: Optional<String>
- kind: TypeReferenceKind
- location: SourceLocation

Possible kinds:
- FIELD_TYPE
- PARAMETER_TYPE
- RETURN_TYPE
- EXTENDS
- IMPLEMENTS
- INTERFACE_EXTENDS

The resolved target identifies the actual type when
symbol resolution succeeds.

These references support UML relationships and CBO.

### 3.2 MemberReference

Represents a method call or field access.

Proposed attributes:
- sourceMethodId: String
- targetMemberId: Optional<String>
- targetOwnerClassName: Optional<String>
- kind: MemberReferenceKind
- location: SourceLocation

Possible kinds:
- METHOD_CALL
- FIELD_ACCESS

A missing target identifier indicates that the reference
could not be fully resolved.

These references support LCOM4, Feature Envy, and
unused-private-member detection.

### 3.3 DependencyEdge

Represents a directed dependency between two packages.

Proposed attributes:
- sourcePackage: String
- targetPackage: String
- reason: String
- location: SourceLocation

An edge A -> B means package A depends on package B.

Multiple source references may produce dependencies
between the same two packages.

The package graph can combine them into one logical edge
while preserving their source evidence.

### 3.4 AnalysisDiagnostic

Represents a warning or error encountered during analysis.

Proposed attributes:
- code: String
- severity: DiagnosticSeverity
- message: String
- location: Optional<SourceLocation>
- affectedElementId: Optional<String>

Possible severities:
- INFO
- WARNING
- ERROR

Diagnostics must preserve unresolved-reference information
instead of silently assuming missing relationships.

## 4. Results Shared Between Components

### 4.1 MetricValue

Represents a calculated metric.

Proposed attributes:
- metricKind: MetricKind
- elementId: String
- value: Number
- complete: boolean

MetricKind identifies LOC, CC, CBO, LCOM4, DIT, or NOC.

An incomplete metric must also have an explanation
available through the analysis diagnostics.

### 4.2 MetricsReport

Contains the calculated metric values for classes
and methods.

### 4.3 QualityFinding

Represents a detected code smell or architecture violation.

Proposed attributes:
- findingId: String
- severity: FindingSeverity
- message: String
- elementId: Optional<String>
- location: Optional<SourceLocation>

### 4.4 QualityReport

Contains:
- Detected code smells
- Architecture rule violations
- Detected package cycles
- Quality-check diagnostics

### 4.5 AnalysisResult

Combines:
- ProjectModel
- MetricsReport
- QualityReport

This object can be consumed by the CLI, JavaFX application,
and HTML reporting component.

## 5. Relationship Summary

ProjectModel
- Contains SourceFileInfo objects.
- Contains ClassInfo objects.
- Contains TypeReference objects.
- Contains MemberReference objects.
- Contains DependencyEdge objects.
- Contains AnalysisDiagnostic objects.

ClassInfo
- Contains FieldInfo objects.
- Contains MethodInfo objects.

MethodInfo
- Contains ParameterInfo objects.

AnalysisResult
- Contains ProjectModel.
- Contains MetricsReport.
- Contains QualityReport.

## 6. Design Constraints

- Shared model classes must be immutable.
- Collections must not expose mutable internal state.
- The model must not depend on JavaFX.
- The model must not depend on compiler AST classes.
- Unique identifiers must be stable and deterministic.
- Resolved and unresolved references must be distinguishable.
- Incomplete analysis must be reported explicitly.
- Classes must be independently constructible for tests.

## 7. Decisions Requiring Team Review

Before implementation, the team must confirm:

- Exact Java class and enum names.
- Exact constructor and getter signatures.
- Identifier format for classes, fields, and methods.
- How unresolved references are represented.
- How incomplete metric values are represented.
- Package dependency semantics and evidence.
- Whether additional fields are required for all detectors.

The agreed metric definitions remain unchanged.

## 8. Completion Criteria

The design must support:

- UML class and relationship generation
- All six required metrics
- All five required code-smell detectors
- Package dependency graph generation
- Architecture-rule checking
- Diagnostics for incomplete analysis

Once reviewed and approved, the design becomes the
implementation contract for the shared-model module.


---

# Module Interfaces — Version 1 (Draft)

## Objective

Define the operations required for communication between
the source analysis, metrics, quality, and reporting modules.

These interfaces allow independent implementation while
using the same shared data model.

## 1. ProjectAnalyzer

Operation:
- analyze(Path projectPath, List<Path> classpathEntries)

Returns:
- ProjectModel

Responsibility:
Analyze a Java project's source files and produce
structured information about their declarations and
relationships.

## 2. MetricsEngine

Operation:
- calculate(ProjectModel project)

Returns:
- MetricsReport

Responsibility:
Calculate the six agreed software metrics using the
information provided by the shared model.

## 3. QualityEngine

Operation:
- evaluate(ProjectModel project, MetricsReport metrics,
           List<ArchitectureRule> rules,
           Map<String, Double> thresholds)

Returns:
- QualityReport

Responsibility:
Detect code smells, architecture violations, and
other design-quality issues.

The threshold configuration representation is provisional
until reviewed by the team.

## 4. PlantUmlExporter

Operation:
- export(ProjectModel project, String packageFilter)

Returns:
- String containing PlantUML text

Responsibility:
Generate UML class diagram definitions from the
shared model, optionally filtered by package.

## 5. HtmlReporter

Operation:
- write(AnalysisResult result, Path destination)

Returns:
- void

Responsibility:
Write an HTML report containing the analysis results.

## Dependency Rules

- shared-model must not depend on the other modules.
- analysis-core depends on shared-model.
- quality-engine depends on shared-model.
- Neither analysis-core nor quality-engine depends on JavaFX.
- The application module coordinates the analysis and
  quality components.
- The CLI and desktop application use the shared contracts.
- The same underlying analysis must be used by CLI and UI.

## Design Status

The interface signatures are proposed contracts.

They must be checked against the shared model design
and approved by the team before being treated as final.

