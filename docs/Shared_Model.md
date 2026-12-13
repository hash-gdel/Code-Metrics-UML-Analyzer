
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
- Diagnostic code
- Diagnostic message
- Severity
- Source location, when available
- Affected element identifier, when available

### Diagnostic Severity

INFO:
Provides additional information about the analysis.

WARNING:
Indicates a recoverable problem or potentially
incomplete analysis.

ERROR:
Indicates a significant analysis problem that prevents
some required information from being extracted reliably.

### Diagnostic Codes

The following diagnostic codes are defined:

- UNRESOLVED_TYPE
- UNRESOLVED_MEMBER
- PARSE_ERROR
- PARSE_WARNING
- PARSE_NOTE
- SOURCE_DISCOVERY_FAILED
- COMPILER_UNAVAILABLE
- MISSING_SOURCE_POSITION
- UNSUPPORTED_CONSTRUCT
- DUPLICATE_CLASS_IDENTIFIER
- INCOMPLETE_HIERARCHY
- INCOMPLETE_METRIC
- INCOMPLETE_ARCHITECTURE_CHECK

Diagnostic codes must remain consistent across modules.

DUPLICATE_CLASS_IDENTIFIER has ERROR severity and indicates
that the affected analysis cannot be considered complete.


### Missing Source Positions

The parser must not invent source coordinates.

If a required source location is unavailable, the parser
must report a diagnostic and omit the affected model
element when it cannot be represented correctly.

The affected analysis must be considered incomplete.

### Partial Analysis

Recoverable problems must not prevent the extraction
of other valid information.

The parser must preserve successfully extracted elements
and report problems through diagnostics.

Unresolved relationships must not be invented.

Metrics and quality checks must indicate when the available
information is insufficient for reliable results.

### Architecture Checks and CLI Behaviour

A mandatory architecture check must not report success
when missing information prevents reliable verification.

An incomplete metric must not be treated as a confirmed
quality threshold result.

CLI exit code 4 represents fatal or insufficient analysis,
including cases where mandatory checks cannot be completed
reliably.

The agreed CLI exit-code precedence, from highest
to lowest priority, is:

1. Exit code 5: Internal error
2. Exit code 3: Configuration or argument error
3. Exit code 4: Fatal or insufficient analysis
4. Exit code 1: Architecture violation
5. Exit code 2: Quality limit exceeded
6. Exit code 0: Successful analysis with passing checks

Configuration and argument validation must occur
before analysis begins.

When multiple findings exist, all available findings
must be preserved in the report, even though the CLI
returns only one exit code.

Exit code 0 must not be returned when a mandatory
check could not be completed reliably.

This precedence has been reviewed and approved by the team.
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

The field identifier follows the format:

qualifiedClassName#fieldName

Example:

school.Student#name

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

The method identifier follows the format:

qualifiedClassName#methodName(parameterTypes)

Parameter types are separated by commas without spaces.

Example:

school.Student#setName(java.lang.String)

Overloaded methods are distinguished by their parameter types.

Constructors use <init> instead of the method name.

Example:

school.Student#<init>(java.lang.String)

Return types and parameter names are not included in
the identifier.

decisionPointCount stores the number of AST decision
points, excluding the base complexity of 1.

### 2.6 ParameterInfo

Represents a method or constructor parameter.

Proposed attributes:
- name: String
- typeName: String

### 2.7 SourceLocation

Represents the source range of a declaration
or reference.

Attributes:
- filePath: Path
- startLine: int
- startColumn: int
- endLine: int
- endColumn: int

Source position conventions:

- Line and column numbers are 1-based.
- The start position is inclusive.
- The end position is exclusive.
- The end position must not precede the start position.
- Zero-length source ranges are allowed.

For example, the declaration `int x;` starting at
line 1, column 1 ends at line 1, column 7.

The parser must convert compiler source offsets into
line and column positions using these conventions.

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
- GENERIC_ARGUMENT

GENERIC_ARGUMENT represents a structural dependency
originating from a generic inheritance argument.

It contributes to structural coupling and package dependency
analysis, but does not represent an inheritance relationship
for DIT, NOC or UML generalization.

### 3.2 MemberReference

Represents a method call or field access.

Attributes:
- sourceClassName: String
- sourceElementId: String
- origin: MemberReferenceOrigin
- targetMemberId: Optional<String>
- targetOwnerClassName: Optional<String>
- kind: MemberReferenceKind
- location: SourceLocation

Possible kinds:
- METHOD_CALL
- FIELD_ACCESS
- METHOD_REFERENCE

Explicit constructor invocations and enum constant constructor
references are represented as METHOD_CALL.

Compiler-generated implicit constructor invocations are excluded,
except for constructor usage associated with declared enum constants.

Method and constructor references using the Java :: operator
are represented as METHOD_REFERENCE.

Array constructor references are excluded because arrays do not
declare constructors.

METHOD_REFERENCE contributes to unused-private-member detection,
but does not represent a method invocation for LCOM4 or Feature Envy.

Actual field accesses within reference qualifiers remain FIELD_ACCESS.

Possible origins:
- METHOD
- CONSTRUCTOR
- FIELD_INITIALIZER
- STATIC_INITIALIZER
- INSTANCE_INITIALIZER

The source class identifies the class containing the reference.
The source element identifies the specific element from which
the reference originates.

A missing target identifier indicates that the reference
could not be fully resolved.

Member references are not restricted to method bodies.
They can also originate from constructors, field initializers
and initializer blocks.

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
- Intentionally skipped quality checks (skippedChecks).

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

## 7. Team Approval and Confirmed Decisions

The team has reviewed and approved the shared model
design, implementation contracts and technical conventions.

The confirmed decisions include:

- Class and enum names.
- Constructor and getter signatures.
- Class and member identifier formats.
- Detailed LOC counting rules.
- Cyclomatic complexity decision-point rules.
- Structural CBO inclusion and exclusion rules.
- LCOM4 graph construction and method eligibility.
- DIT handling of incomplete external hierarchies.
- NOC inclusion and exclusion rules.
- Unresolved reference representation.
- Incomplete metric representation.
- Diagnostic codes and severity semantics.
- CLI exit-code precedence.
- Shared test fixture configuration.
- Code smell detection heuristics.
- Default code smell thresholds.
- Threshold configuration file format.
- Package dependency deduplication and evidence handling.
- JavaFX version.

All team members have agreed on the shared contracts
and technical conventions.

These decisions constitute the common implementation
contract for all project modules.

Any subsequent modification to a shared contract must
be reviewed and approved by the team before integration.

Status: Reviewed and approved by all team members.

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
- evaluate(ProjectModel project,
  MetricsReport metrics,
  List<ArchitectureRule> rules,
  Map<String, Double> thresholds,
  Map<String, FindingSeverity> severities)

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


---

# Step 4 — Shared Model Design Validation

## 1. Objective

Validate that the proposed shared model can represent
the information required by all project features.

The goal is to identify missing information and
potential design problems before implementation.

## 2. Metrics Validation

### LOC

Required:
- Source file paths
- Code-containing line numbers
- Class and method source spans

Provided by:
- SourceFileInfo
- SourceLocation
- ClassInfo
- MethodInfo

The parser must distinguish code lines from blank
and comment-only lines.

### Cyclomatic Complexity

Required:
- Method declarations
- Number of AST decision points

Provided by:
- MethodInfo.decisionPointCount

The agreed calculation is:

CC = 1 + decisionPointCount

The parser must follow the agreed rules for if,
loops, catch, switch branches, ternary expressions,
and short-circuit boolean operators.

### CBO

Required:
- Structural type references
- Resolved class identities
- Distinct referenced classes

Provided by:
- TypeReference
- ClassInfo

Method calls alone do not increase CBO.

Unresolved structural references must be reported.

### LCOM4

Required:
- Eligible instance methods
- Instance-field accesses
- Calls between methods
- Resolved member identities

Provided by:
- MethodInfo
- FieldInfo
- MemberReference

Constructors and static methods are excluded.

### DIT

Required:
- Direct superclass relationships
- Resolved inheritance hierarchy
- Information about incomplete hierarchies

Provided by:
- ClassInfo
- TypeReference
- AnalysisDiagnostic

An incomplete external hierarchy must not be
silently treated as a complete hierarchy.

### NOC

Required:
- Direct subclass relationships
- Classes declared inside the analyzed project

Provided by:
- ProjectModel
- ClassInfo
- TypeReference

Only direct subclasses within the analyzed source
project are counted.

## 2.1 Detailed Metric Conventions

### LOC

- Count nonblank, non-comment physical source lines.
- A line containing both code and a comment counts once.
- Comment-only lines inside block comments are excluded.
- Nonblank lines containing string or text block content
  count as code lines.
- A class or method LOC value is calculated using its
  source range and the file's code-containing lines.
- An exclusive end position at column 1 excludes
  that final line from the range.
- Enclosing class LOC includes nested class source lines.
- File LOC counts each code-containing line only once.

### Cyclomatic Complexity

Start at 1 for each analyzed method or constructor
with an executable body.

Add 1 for each:

- if statement
- for loop
- enhanced for loop
- while loop
- do-while loop
- catch clause
- conditional ternary expression
- short-circuit AND operator (&&)
- short-circuit OR operator (||)
- non-default switch case group

A switch case group containing multiple labels
counts as one decision.

Do not increase complexity for:

- else without an additional if
- try
- finally
- default switch branch
- return
- break
- continue
- non-short-circuit boolean operators

Decisions inside nested methods or nested classes
must not increase the enclosing method's complexity.

Abstract and native methods without executable bodies
do not receive executable-method complexity values.

### CBO

Count distinct resolved structural type dependencies
originating from:

- Field types
- Method and constructor parameter types
- Method return types
- Superclasses
- Implemented and extended interfaces

Include resolved project, standard-library and
external types.

Exclude:

- Primitive types and void
- References to the declaring class itself
- Implicit inheritance from java.lang.Object
- Dependencies originating only from method calls,
  local variables or imports

For arrays, consider the component type.

For parameterized types, consider the raw type and
resolved type arguments.

Type variables themselves are not counted as classes.

Repeated references to the same resolved class count
only once.

Unresolved structural references may make the CBO
value incomplete.

### LCOM4

Represent each eligible instance method as a graph vertex.

Connect two vertices when:

- Both methods access the same instance field
  declared in the analyzed class.
- One method calls the other method.

Treat graph connections as undirected.

The LCOM4 value is the number of connected components.

Exclude:

- Constructors
- Static methods
- Methods without executable bodies
- Static fields
- Inherited fields

Include getters and setters.

A class with no eligible methods has LCOM4 equal to 0.

A class with one eligible method has LCOM4 equal to 1.

Unresolved relevant member references may make the
LCOM4 value incomplete.

### DIT

Calculate inheritance depth using direct superclass
relationships.

A class without an explicitly declared superclass
has depth 0.

Each explicit superclass relationship increases
depth by 1.

Implicit inheritance from java.lang.Object is excluded.

Implemented interfaces do not increase DIT.

DIT is not calculated for interfaces.

When an external superclass hierarchy cannot be
fully determined, the available depth must be
reported as provisional rather than complete.

### NOC

Count direct subclasses declared inside the analyzed
source project.

Do not count:

- Indirect descendants
- Subclasses outside the analyzed source project
- Classes implementing an interface
- Interfaces extending another interface

A class without known direct subclasses has NOC
equal to 0 when the relevant analysis is complete.

## 3. Code Smell Validation

### God Class

Requires class-level metrics and structural information.

Detection thresholds and exact criteria must be defined
and tested separately.

### Long Method

Requires method LOC values and source locations.

### Long Parameter List

Requires method and constructor parameter lists.

### Feature Envy

Requires resolved external and local member accesses.

### Unused Private Members

Requires private declarations and sufficiently complete
references to fields, methods, and constructors.

Unresolved references must not produce unsupported
claims that a member is unused.

## 4. UML and Architecture Validation

UML generation requires:
- Type declarations
- Attributes and methods
- Visibility and signatures
- Inheritance and implementation relationships
- Structural relationships between classes

Package dependency analysis requires:
- Source package
- Target package
- Dependency evidence

Tarjan's algorithm operates on the resulting directed
package graph.

Architecture rules evaluate the dependency edges.

## 5. Issues Identified During Validation

### 5.1 Reference Resolution

The model must distinguish resolved references from
unresolved references.

#### Type References

A resolved type reference contains a resolvedTargetName.

An unresolved type reference retains its original
referencedTypeName and has an empty resolvedTargetName.

A resolved type may belong to the analyzed project,
the Java standard library or an external dependency.

External types are not automatically considered unresolved.

#### Member References

A fully resolved member reference contains a targetMemberId
and a targetOwnerClassName.

A partially resolved member reference may contain a
targetOwnerClassName without a targetMemberId.

An unresolved member reference has no resolved target
member identifier or target owner.

Member references must use stable identifiers so
method overloads can be distinguished.

#### General Rules

Unresolved references must not be silently discarded.

The parser must not invent target identifiers or
dependency relationships.

Unresolved references must be accompanied by diagnostics
when they affect the completeness of the analysis.

### 5.2 Incomplete Metrics

A metric is complete when sufficient information is
available to calculate it according to its convention.

MetricValue supports three states:

- Complete: complete is true and value is present.
- Provisional: complete is false and value is present.
- Unknown: complete is false and value is absent.

An unknown value must not automatically be reported
as zero.

An unresolved reference does not automatically make
every metric incomplete.

Only metrics affected by missing information must
be marked as incomplete.

For example:

- LOC may remain complete when an external type
  cannot be resolved.
- Cyclomatic complexity may remain complete when
  method bodies have been parsed successfully.
- CBO may be incomplete when structural type
  references cannot be resolved.
- LCOM4 may be incomplete when relevant member
  references cannot be resolved.
- DIT may be incomplete when part of the required
  superclass hierarchy cannot be determined.

Provisional metric values must not be presented
as definitive results.

### 5.3 Class and Member Identification

Identifiers must be stable, deterministic and consistent
across all modules.

#### Classes

Classes are identified by their fully qualified names.

Examples:

- school.Student
- school.Student.Address

Classes in the default package use their simple names.

Local and anonymous classes use deterministic identifiers
derived from their enclosing declaration and source position.

Local class format:

    enclosingDeclaration.$local.ClassName@line:column

Anonymous class format:

    enclosingDeclaration.$anonymous@line:column

The enclosing declaration may be a method, constructor,
field initializer or initialization block.

Line and column numbers are one-based.

#### Fields

Fields use the declaring class identifier followed by
the field name.

Example:

school.Student#name

#### Methods

Methods use the declaring class identifier, method name
and ordered parameter types.

Examples:

- school.Student#getName()
- school.Student#setName(java.lang.String)
- school.Student#setName(java.lang.String,java.lang.String)

Resolved parameter types use their fully qualified names.

Primitive types retain their Java names.

Array types use the [] suffix.

Varargs are represented as arrays.

Generic parameter types use their erased types when
type resolution succeeds.

Unresolved parameter types retain their source representation.

If a member identifier is already used within its declaring
class, the starting source line and column are appended:

    memberIdentifier@line:column

An UNSUPPORTED_CONSTRUCT diagnostic reports the ambiguity.

Semantic resolution must normalize resolved parameter types
according to the agreed identifier conventions.
#### Constructors

Constructors use <init> instead of the method name.

Examples:

- school.Student#<init>()
- school.Student#<init>(java.lang.String)

#### Field Initializers

References originating from field initializers use
the identifier of the corresponding field.

Example:

school.Student#name

Their origin is FIELD_INITIALIZER.

#### Static Initializer Blocks

Static initializer blocks use <clinit> followed by
a zero-based index in source declaration order.

Examples:

- school.Student#<clinit>:0
- school.Student#<clinit>:1

#### Instance Initializer Blocks

Instance initializer blocks use <instance-init> followed
by a zero-based index in source declaration order.

Examples:

- school.Student#<instance-init>:0
- school.Student#<instance-init>:1

The MemberReferenceOrigin value distinguishes the different
reference origins.

### 5.4 Dependency Evidence

Dependency edges must retain the source evidence
needed to explain architecture violations.

### 5.5 Threshold Configuration

Code smell thresholds must be configurable.

Thresholds must be passed to the quality engine
through its configuration rather than hardcoded
inside individual detectors.

For maximum permitted values, a violation occurs
when the measured value is strictly greater than
the configured threshold.

A value equal to the threshold is permitted.

An incomplete metric must not be treated as a
confirmed threshold violation or confirmed pass
without sufficient evidence.

The following decisions require team approval:

- Exact threshold names
- Default threshold values
- Configuration file format
- God Class detection heuristic
- Feature Envy detection heuristic

Each detector must have a documented detection rule
and corresponding unit tests before integration.

### 5.6 Source Analysis Completeness

The model must preserve enough information to distinguish
a complete analysis from one containing unresolved or
unsupported references.

This is necessary for reliable CI quality checks.

## 6. Validation Conclusion

The proposed model contains the main structures needed
for the project's requirements.

The design is suitable as an implementation starting point,
subject to resolving the identified issues.

The team must confirm the final class definitions,
identifiers, interface signatures, and incomplete-analysis
semantics before approving version 1.

## 7. Approval Checklist

- [ ] All six metrics are supported.
- [ ] All five code smell detectors are supported.
- [ ] UML relationships can be represented.
- [ ] Package dependencies can be represented.
- [ ] Unresolved references are handled explicitly.
- [ ] Incomplete metrics cannot be mistaken for valid results.
- [ ] Module interfaces are consistent with the model.
- [ ] All three team members have reviewed the contracts.

Status: Pending team approval.

---

# Shared Model Implementation

## 1. Implementation Approach

The shared model is implemented in Java 17 using final classes.

Each class contains:
- Private final attributes
- A constructor to initialize the attributes
- Public getters to access the attributes

No setters are provided.

This design prevents objects from being modified after creation.

## 2. Immutability

The shared model uses defensive copying to protect collections.

For example:

- List.copyOf() for lists
- Set.copyOf() for sets
- Collections.unmodifiableSet() for ordered sets

This ensures that modifying an original collection does not
change the corresponding model object.

## 3. Model Organization

The implementation is organized into two packages.

### org.codemetrics.model

Contains the classes representing:

- Java source files, classes, fields, and methods
- Type and member references
- Package dependencies
- Analysis diagnostics
- Metrics and quality findings
- Complete analysis results

### org.codemetrics.api

Contains the interfaces defining communication between modules:

- ProjectAnalyzer
- MetricsEngine
- QualityEngine
- PlantUmlExporter
- HtmlReporter

## 4. Design Decisions

### Modifier Representation

A custom Modifier enum is used instead of exposing
compiler-specific modifier types.

The parser will convert Java compiler modifiers into
the shared representation.

### Metric Completeness

MetricValue distinguishes between:

- A complete metric with a known value
- An incomplete metric with a provisional value
- An incomplete metric with no known value

An unknown metric is not automatically assigned zero.

### Source Locations

SourceLocation stores file paths and one-based line
and column positions.

The start position is inclusive and the end position
is exclusive.

Invalid source positions are rejected by the constructor.

All modules must interpret source ranges using the
same convention.

Unavailable compiler source positions must not be
replaced with invented coordinates. The parser must
report the missing location through a diagnostic.

### Module Independence

The shared model does not depend on:

- JavaFX
- The parser implementation
- The metrics engine implementation
- The CLI
- The HTML reporting implementation

Other modules will depend on the shared model.

## 5. Testing

Shared model unit tests are maintained in:

shared-model/src/test/java/org/codemetrics/model/SharedModelTest.java

The tests cover:

- ProjectModel defensive copying.
- ClassInfo collection immutability.
- MethodInfo parameter immutability.
- FieldInfo modifier immutability.
- SourceFileInfo code line immutability.
- QualityReport defensive copying.
- Source location validation and range representation.
- Member references originating from field initializers.
- Resolved, partially resolved and unresolved references.
- Diagnostics with unavailable source locations.
- Complete, provisional and unknown metric values.
- Negative decision-point count rejection.
- Constructor return type validation.
- Preservation of overloaded method identifiers.

Additional tests validate the handwritten project
fixture and its accessibility from the quality-engine
and application modules.

### Shared Test Fixture

A reusable handwritten project model is available in:

shared-model/src/test/java/org/codemetrics/fixtures/SampleProjectFactory.java

The factory exposes the following method:

    ProjectModel create()

The sample contains:

- Three source files
- Three classes distributed across two packages
- Fields and methods
- An inheritance relationship
- Structural type references
- Method calls and field accesses
- A package dependency
- Source locations and code line information

The sample is constructed without using the parser.

It is available to analysis-core, quality-engine and
application through a Maven test-jar dependency.

Modules can use the fixture as follows:

    ProjectModel project = SampleProjectFactory.create();

The fixture is restricted to test usage and is not
included in the production shared-model JAR.

### Current Testing Status

The shared-model Maven module has been successfully integrated
following the completion of Issue #2.

All JUnit tests have been executed successfully using:

    ./mvnw clean verify

All modules compiled successfully, with no test failures or errors.

## 6. Validation Status

- [x] Confirm the model contracts with the team.
- [x] Integrate the shared-model Maven module.
- [x] Execute all JUnit tests.
- [x] Verify that no compilation or test failures remain.
- [x] Review the implementation through a Pull Request.
- [x] Merge the shared model into main.

Status: Implementation, testing, team review and integration completed.
