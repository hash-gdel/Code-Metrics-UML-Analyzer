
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
