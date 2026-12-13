# Software Design Diagrams

The diagrams describe the implementation of the Code Metrics
& UML Analyzer itself, rather than UML diagrams generated
when analyzing external Java projects.

Related issue: #51.

## Class Diagram

![Class Diagram](class-diagram.svg)

The core class diagram illustrates the analysis service,
shared interfaces, concrete implementations and selected
algorithmic dependencies.

AnalysisService acts as a facade and receives its dependencies
through constructor injection. This supports dependency
inversion and independent testing.

The diagram intentionally excludes unrelated implementation
details to preserve readability.

## Component Diagram

![Component Diagram](component-diagram.svg)

The component diagram represents direct production dependencies
declared in the seven Maven module POM files.

Test-only dependencies and external libraries are omitted.

The shared model provides common contracts, while analysis,
quality evaluation and presentation remain separated.

## Sequence Diagram

![Sequence Diagram](sequence-diagram.svg)

The sequence diagram represents the shared analysis workflow:

1. Validate the quality configuration.
2. Analyze Java source.
3. Calculate metrics.
4. Evaluate quality and architecture policies.
5. Construct and return the analysis result.

The same workflow is reused by the CLI and desktop application.

Invalid quality configuration interrupts the workflow.
Incomplete source analysis is represented through diagnostics
and partial results when available.

## Reproduction

The editable PlantUML source files are stored alongside
the rendered diagrams.

Generate the SVG files with:

    plantuml -tsvg docs/design/*.puml

Generate PNG files for use in the academic report with:

    plantuml -tpng docs/design/*.puml
