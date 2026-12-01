# PlantUML Class Diagram Export

## 1. Overview

The analysis-core module provides deterministic PlantUML class diagram export from the immutable ProjectModel.

JavaPlantUmlExporter implements the shared PlantUmlExporter interface.

The exporter generates PlantUML text without depending on JavaFX, external executables or additional libraries.

## 2. Supported Declarations

- Classes and abstract classes.
- Interfaces.
- Enumerations.
- Annotations.
- Records represented using a record stereotype.
- Nested, local and anonymous classes available in the parsed model.

Each declaration uses its qualified name and a unique alias.

## 3. Attributes and Operations

The exporter supports:

- Field names and types.
- Method names and return types.
- Constructors.
- Parameter names and types.
- Overloaded methods.
- Public, private, protected and package-private visibility.
- Static and abstract member modifiers.

Constructors are exported without return types.

## 4. Relationships

Relationships are extracted from resolved structural type references.

| Reference kind | UML relationship |
|---|---|
| EXTENDS | Generalization |
| INTERFACE_EXTENDS | Generalization |
| IMPLEMENTS | Realization |
| FIELD_TYPE | Association |

Associations include resolved array component types and generic field type arguments.

Duplicate relationships are removed.

Both endpoints must correspond to declarations included in the diagram. Unresolved references do not produce invented relationships.

## 5. Package Filtering

The exporter follows the existing desktop package filtering convention.

| Filter | Behavior |
|---|---|
| null | All packages |
| Empty string | Default package |
| Package name | Exact package match |
| Unknown package | Empty diagram |

Subpackages are not included automatically.

Relationships involving excluded declarations are omitted.

## 6. Deterministic Output

Classes are sorted by qualified name.

Fields and methods are sorted by their identifiers.

Aliases are assigned according to the sorted class order.

Relationships are sorted and deduplicated using TreeSet.

The exporter does not modify the input ProjectModel.

## 7. Usage

    ProjectAnalyzer analyzer = new JavaProjectAnalyzer();

    ProjectModel project = analyzer.analyze(
            projectPath,
            List.of()
    );

    PlantUmlExporter exporter = new JavaPlantUmlExporter();

    String diagram = exporter.export(project, null);

The resulting string can be saved as a .puml file.

## 8. Testing

Tests cover type declarations, visibility, attributes, operations, inheritance, associations, package filtering, deterministic ordering and unusual type representations.

The integration test compares the complete generated diagram against manually constructed expected PlantUML text.

Run exporter tests:

    ./mvnw -pl analysis-core -am '-Dtest=*PlantUml*Test' -Dsurefire.failIfNoSpecifiedTests=false test

Run complete project verification:

    ./mvnw clean verify

## 9. Current Limitations

- Graphical rendering is outside the responsibility of the exporter.
- External and unresolved relationship targets are excluded.
- Self-associations are omitted.
- Associations represent structural field-type evidence rather than verified runtime object relationships.
- Aggregation, composition and multiplicities are not inferred.
- Method parameter and return types do not generate association arrows.
- Special-character handling is limited to baseline formatting.
- Comprehensive PlantUML rendering validation is not included.