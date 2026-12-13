# Analysis Integration and Validation

## Objective

Validate the consistency of the parser, metrics engine,
PlantUML exporter and package dependency analysis using
a common Java source project.

## Integration Approach

The project is parsed once into an immutable ProjectModel.
The metrics engine, UML exporter and dependency analysis
consume the same model.

This avoids duplicate parsing and ensures consistency
between analysis components.

## Validation Fixture

The fixture contains three classes across two packages:

- ui.BaseView
- ui.Dashboard
- database.Repository

Dashboard extends BaseView and references Repository.
Repository references Dashboard.

These relationships create a package dependency cycle.

## Expected Metrics

| Class | LOC | CC | CBO | DIT | NOC | LCOM4 |
|---|---:|---:|---:|---:|---:|---:|
| BaseView | 1 | 0 | 0 | 0 | 1 | 0 |
| Dashboard | 9 | 3 | 2 | 1 | 0 | 1 |
| Repository | 3 | 0 | 1 | 0 | 0 | 0 |

The expected values are calculated manually and used
as independent test assertions.

LCOM4 is zero for classes without eligible instance methods.
Dashboard has one eligible instance method and therefore
one connected component. Constructors are excluded.

## Architecture Validation

The expected package cycle contains ui and database.

The rule `forbid ui -> database` produces one
forbidden dependency finding with a source location.

A clean-project scenario verifies that an allowed dependency
from ui to core produces no package cycles or architecture
violations. It also checks that no error or incomplete
architecture diagnostic is reported.

## PlantUML Validation

The generated diagram contains:

- Three class declarations.
- One inheritance relationship.
- Two associations.
- Extracted fields and method signatures.

Unresolved types must not produce invented classes
or relationships.

## Incomplete Analysis

Validation covers:

- Unresolved structural references.
- External superclass hierarchies.
- Invalid Java syntax.
- Preservation of available metric values.
- Propagation of completeness diagnostics.
- Preservation of provisional LCOM4 values when semantic
  information is incomplete.
- Incomplete LCOM4 results following parsing errors.

Incomplete structural results are explicitly identified
rather than presented as definitive measurements.

## Automated Tests

AnalysisIntegrationTest verifies consistent results
across the analysis components.

IncompleteAnalysisIntegrationTest verifies behavior
when source information is incomplete.

Run the integration tests:

    ./mvnw -pl application -am test -Dtest=AnalysisIntegrationTest,IncompleteAnalysisIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false

Run complete project verification:

    ./mvnw clean verify

## Design Decisions

The shared immutable model maintains consistency
and reduces coupling between components.

Existing interfaces are preserved according to the
Dependency Inversion Principle.

The integration tests use temporary source directories
to ensure isolation and reproducibility.

## Remaining Validation

Production analysis service validation is covered by
the separate application integration contribution.

CLI exit codes, JavaFX behavior and HTML reporting
require final application-level validation.

## Integration Coordination

Integration is performed incrementally through focused
contribution branches and independently reviewed pull requests.

The analysis components expose their functionality through
existing shared interfaces, allowing the production service
and presentation components to integrate without modifying
the analysis implementation.

A common validation fixture provides consistent reference
results for the metrics engine, CLI, graphical interface,
PlantUML exporter and HTML reporting.

Independent contributions are merged after successful
verification and peer review. Final end-to-end validation
is performed jointly once all required components are available.
