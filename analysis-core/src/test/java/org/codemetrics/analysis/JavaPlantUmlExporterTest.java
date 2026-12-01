package org.codemetrics.analysis;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.codemetrics.api.PlantUmlExporter;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.SourceLocation;
import org.codemetrics.model.TypeKind;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JavaPlantUmlExporterTest {

    private final PlantUmlExporter exporter =
            new JavaPlantUmlExporter();

    @Test
    void exportsEmptyDiagram() {
        String result = exporter.export(
                createProject(List.of()),
                null
        );

        assertEquals(
                "@startuml\n@enduml\n",
                result
        );
    }

    @Test
    void exportsClassDeclaration() {
        ClassInfo student = createClass(
                "school.Student",
                "school",
                TypeKind.CLASS,
                Set.of()
        );

        String result = exporter.export(
                createProject(List.of(student)),
                null
        );

        assertTrue(result.contains(
                "class \"school.Student\" as C0"
        ));
    }

    @Test
    void exportsInterfaceDeclaration() {
        ClassInfo service = createClass(
                "school.Service",
                "school",
                TypeKind.INTERFACE,
                Set.of()
        );

        String result = exporter.export(
                createProject(List.of(service)),
                null
        );

        assertTrue(result.contains(
                "interface \"school.Service\" as C0"
        ));
    }

    @Test
    void exportsEnumDeclaration() {
        ClassInfo status = createClass(
                "school.Status",
                "school",
                TypeKind.ENUM,
                Set.of()
        );

        String result = exporter.export(
                createProject(List.of(status)),
                null
        );

        assertTrue(result.contains(
                "enum \"school.Status\" as C0"
        ));
    }

    @Test
    void exportsAbstractClass() {
        ClassInfo person = createClass(
                "school.Person",
                "school",
                TypeKind.CLASS,
                Set.of(Modifier.ABSTRACT)
        );

        String result = exporter.export(
                createProject(List.of(person)),
                null
        );

        assertTrue(result.contains(
                "abstract class \"school.Person\" as C0"
        ));
    }

    @Test
    void exportsAnnotationDeclaration() {
        ClassInfo annotation = createClass(
                "school.Valid",
                "school",
                TypeKind.ANNOTATION,
                Set.of()
        );

        String result = exporter.export(
                createProject(List.of(annotation)),
                null
        );

        assertTrue(result.contains(
                "annotation \"school.Valid\" as C0"
        ));
    }

    @Test
    void exportsRecordDeclaration() {
        ClassInfo record = createClass(
                "school.Point",
                "school",
                TypeKind.RECORD,
                Set.of()
        );

        String result = exporter.export(
                createProject(List.of(record)),
                null
        );

        assertTrue(result.contains(
                "class \"school.Point\" as C0 <<record>>"
        ));
    }

    @Test
    void distinguishesClassesWithSameSimpleName() {
        ClassInfo first = createClass(
                "school.Student",
                "school",
                TypeKind.CLASS,
                Set.of()
        );

        ClassInfo second = createClass(
                "university.Student",
                "university",
                TypeKind.CLASS,
                Set.of()
        );

        String result = exporter.export(
                createProject(List.of(first, second)),
                null
        );

        assertTrue(result.contains(
                "class \"school.Student\" as C0"
        ));

        assertTrue(result.contains(
                "class \"university.Student\" as C1"
        ));
    }

    @Test
    void exportsClassesInDeterministicOrder() {
        ClassInfo first = createClass(
                "school.A",
                "school",
                TypeKind.CLASS,
                Set.of()
        );

        ClassInfo second = createClass(
                "school.B",
                "school",
                TypeKind.CLASS,
                Set.of()
        );

        String result1 = exporter.export(
                createProject(List.of(first, second)),
                null
        );

        String result2 = exporter.export(
                createProject(List.of(second, first)),
                null
        );

        assertEquals(result1, result2);

        assertTrue(
                result1.indexOf("school.A")
                < result1.indexOf("school.B")
        );
    }

    private ClassInfo createClass(
            String name,
            String packageName,
            TypeKind kind,
            Set<Modifier> modifiers
    ) {
        return new ClassInfo(
                name,
                packageName,
                kind,
                modifiers,
                Optional.empty(),
                List.of(),
                List.of(),
                List.of(),
                new SourceLocation(
                        Path.of("Example.java"),
                        1, 1, 2, 1
                )
        );
    }

    private ProjectModel createProject(
            List<ClassInfo> classes
    ) {
        return new ProjectModel(
                Path.of("."),
                List.of(),
                classes,
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }
}