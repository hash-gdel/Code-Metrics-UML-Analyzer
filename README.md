# Code Metrics & UML Analyzer

A Java 17 desktop and command-line static analysis tool that reads Java projects using the JDK Compiler Tree API, reconstructs UML structure, measures code quality, detects smells and package cycles, checks architecture rules, and reports results for CI.

## Team workstreams
- **Soukaina K:** Java source analysis, metrics and PlantUML export (`analysis-core`).
- **Nada:** package graph, Tarjan SCC, architecture rules and code smells (`quality-engine`).
- **Soukaina J:** JavaFX, CLI, HTML reporting, Azure Pipelines and packaging (`application`, `desktop`, `cli`, `reporting`).
- **All:** shared contracts, integration, acceptance tests and reviews.

## First milestone: working vertical slice
1. Agree on an immutable shared data model and interfaces.
2. Create a Java 17 multi-module Maven skeleton with JUnit 5.
3. Parse sample Java classes, fields, methods and inheritance.
4. Calculate nonblank/non-comment LOC and AST-based cyclomatic complexity.
5. Build package dependency edges, detect cycles with Tarjan, and check a simple forbidden-dependency rule.
6. Connect the core to a minimal CLI and basic JavaFX display; demonstrate tests on small Java fixtures.
7. Run a basic Azure build/test pipeline.

This milestone is a foundation, **not a claim that the complete specification is implemented**.

## Agreed technical baseline
- JDK 17, multi-module Maven, JUnit 5, JaCoCo, JavaFX 17.x.
- Immutable shared model built from traditional Java classes (not records).
- Metric conventions: LOC (nonblank/non-comment physical lines), CC (AST decision points, base 1), CBO (structural coupling), LCOM4, DIT (explicit superclass hierarchy), NOC (direct subclasses inside analyzed source).
- CLI codes: `0` pass, `1` architecture violation, `2` quality limit exceeded, `3` configuration/argument error, `4` fatal or insufficient analysis, `5` internal error.
- Missing references are reported as diagnostics; mandatory CI checks must not silently pass on incomplete analysis.

## Collaboration
Use GitHub Issues for tasks, short-lived feature branches and pull requests for code changes, and the [GitHub Project board](https://github.com/users/hash-gdel/projects/1) to track status. Every issue defines its own acceptance criteria. A task is done when its implementation and tests pass and its PR is reviewed and merged.

The full 21-day work plan and detailed conventions remain the project reference; unfinalized contract signatures, thresholds and edge cases must be agreed by the team before implementation.
