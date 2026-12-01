package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.FieldInfo;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.SourceLocation;
import org.codemetrics.model.TypeKind;
import org.codemetrics.model.TypeReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PlantUmlDeterminismTest {

    @TempDir
    Path projectDir;

    private final JavaPlantUmlExporter exporter =
            new JavaPlantUmlExporter();

    @Test
    void producesSameOutputOnRepeatedCalls()
            throws IOException {

        ProjectModel project = analyze("""
                class Address {}

                class Student {
                    private Address address;

                    void update() {}
                }
                """);

        assertEquals(
                exporter.export(project, null),
                exporter.export(project, null)
        );
    }

    @Test
    void preservesOutputWhenModelOrderChanges()
            throws IOException {

        ProjectModel project = analyze("""
                class Address {}

                class Person {}

                class Student extends Person {
                    private Address office;
                    private Address home;

                    void update() {}

                    void reset() {}
                }
                """);

        List<ClassInfo> classes = new ArrayList<>();

        for (ClassInfo info : project.getClasses()) {
            classes.add(new ClassInfo(
                    info.getQualifiedName(),
                    info.getPackageName(),
                    info.getKind(),
                    info.getModifiers(),
                    info.getSuperclassName(),
                    info.getInterfaceNames(),
                    reversed(info.getFields()),
                    reversed(info.getMethods()),
                    info.getLocation()
            ));
        }

        List<TypeReference> references =
                reversed(project.getTypeReferences());

        ProjectModel reordered = new ProjectModel(
                project.getRootPath(),
                project.getSourceFiles(),
                reversed(classes),
                references,
                project.getMemberReferences(),
                project.getDependencies(),
                project.getDiagnostics()
        );

        assertEquals(
                exporter.export(project, null),
                exporter.export(reordered, null)
        );
    }

    @Test
    void exportsNestedClasses()
            throws IOException {

        ProjectModel project = analyze("""
                class Outer {
                    class Inner {}
                }
                """);

        String result = exporter.export(project, null);

        assertTrue(result.contains(
                "class \"Outer\" as C0"
        ));

        assertTrue(result.contains(
                "class \"Outer.Inner\" as C1"
        ));
    }

    @Test
    void exportsLocalClassWithSafeAlias()
            throws IOException {

        ProjectModel project = analyze("""
                class Outer {
                    void run() {
                        class Local {}
                    }
                }
                """);

        String result = exporter.export(project, null);

        ClassInfo local = project.getClasses().stream()
                .filter(info ->
                        info.getQualifiedName()
                                .contains("$local.Local@")
                )
                .findFirst()
                .orElseThrow();

        assertTrue(result.contains(
                "class \""
                + local.getQualifiedName()
                + "\" as C1"
        ));
    }

    @Test
    void preservesGenericFieldTypes()
            throws IOException {

        ProjectModel project = analyze("""
                import java.util.List;

                class Student {
                    private List<String> names;
                }
                """);

        String result = exporter.export(project, null);

        assertTrue(result.contains(
                "- names : List<String>"
        ));
    }

    @Test
    void normalizesMultilineTypeRepresentations() {

        ProjectModel project = createFieldProject(
                "Map<String,\r\nInteger>"
        );

        String result = exporter.export(project, null);

        assertTrue(result.contains(
                "value : Map<String, Integer>"
        ));

        assertFalse(result.contains("\r"));
    }

    @Test
    void explicitlyMarksFieldsContainingParentheses() {

        ProjectModel project = createFieldProject(
                "@Label(\"name\") String"
        );

        String result = exporter.export(project, null);

        assertTrue(result.contains(
                "{field} ~ value : @Label("
        ));
    }

    private ProjectModel analyze(String source)
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                source
        );

        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private <T> List<T> reversed(List<T> values) {
        List<T> copy = new ArrayList<>(values);

        Collections.reverse(copy);

        return copy;
    }

    private ProjectModel createFieldProject(
            String typeName
    ) {
        SourceLocation location = new SourceLocation(
                projectDir.resolve("Example.java"),
                1, 1, 3, 1
        );

        FieldInfo field = new FieldInfo(
                "Example#value",
                "Example",
                "value",
                typeName,
                Set.of(),
                location
        );

        ClassInfo info = new ClassInfo(
                "Example",
                "",
                TypeKind.CLASS,
                Set.of(),
                Optional.empty(),
                List.of(),
                List.of(field),
                List.of(),
                location
        );

        return new ProjectModel(
                projectDir,
                List.of(),
                List.of(info),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }
}