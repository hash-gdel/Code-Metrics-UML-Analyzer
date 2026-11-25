
# Architecture Rules

## 1. Overview

The quality-engine module supports checking forbidden direct dependencies between Java packages.

Architecture rules are parsed using `ArchitectureRuleParser` and evaluated using `ArchitectureRuleChecker`.

Both components use the classes defined in the shared-model module.

## 2. Rule Syntax

Each rule follows this format:

    forbid sourcePackage -> targetPackage

Example:

    forbid ui -> database
    forbid service -> ui
    forbid com.app.ui -> com.app.database

Package names must match exactly and are case-sensitive.

Wildcards and partial package matching are not supported.

## 3. Rule File Format

Rules can be stored in a UTF-8 text file.

- One rule per line.
- Empty lines are ignored.
- Lines starting with `#` are comments.
- Extra whitespace around package names and the arrow is allowed.
- Duplicate rules are rejected.

Malformed rules produce an error identifying the line number.

Duplicate-rule errors report both the original and duplicate line numbers.

## 4. Dependency Checking

The checker uses `DependencyEdge` objects from the shared model.

A dependency violates a rule when:

- The dependency's source package matches the rule's source package.
- The dependency's target package matches the rule's target package.

Only direct dependencies are checked.

For example:

    ui -> service
    service -> database

The rule `forbid ui -> database` does not detect a violation because no direct dependency exists between `ui` and `database`.

Dependency direction matters.

## 5. Violation Reporting

Each detected violation produces a `QualityFinding` containing:

- Finding ID: `FORBIDDEN_DEPENDENCY`
- Severity: `ERROR`
- A message identifying the forbidden dependency and its reason
- The source package as the affected element
- The source location from the corresponding `DependencyEdge`

Multiple matching dependency edges can produce multiple findings, preserving their individual source evidence.

## 6. Error Handling

Malformed rules and duplicate rules cause an `IllegalArgumentException`.

The parser does not silently ignore invalid configuration.

The CLI can catch these errors and report a configuration error using exit code 3.

## 7. Testing

JUnit tests cover:

- Valid rules and qualified package names
- Whitespace, blank lines and comments
- Invalid syntax and unsupported wildcards
- Duplicate rules and line-numbered errors
- Reading rules from files
- Forbidden and allowed dependencies
- Direct dependencies only
- Multiple violations
- Exact, case-sensitive package matching
- Empty rule lists

Run the tests from the repository root:

    ./mvnw -pl quality-engine -am test
