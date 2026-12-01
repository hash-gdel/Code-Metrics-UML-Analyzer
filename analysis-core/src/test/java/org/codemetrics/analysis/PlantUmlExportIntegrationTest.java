package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.api.PlantUmlExporter;
import org.codemetrics.api.ProjectAnalyzer;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.DiagnosticSeverity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PlantUmlExportIntegrationTest {

    @TempDir
    Path projectDir;

    private ProjectModel project;

    private final PlantUmlExporter exporter =
            new JavaPlantUmlExporter();

    @BeforeEach
    void prepareProject() throws IOException {

        writeSource("school/Address.java", """
                package school;

                public class Address {
                    private String city;
                }
                """);

        writeSource("school/Person.java", """
                package school;

                public class Person {
                    private String name;
                }
                """);

        writeSource("school/Printable.java", """
                package school;

                public interface Printable {
                    void print();
                }
                """);

        writeSource("school/Student.java", """
                package school;

                public class Student extends Person
                        implements Printable {

                    private Address address;
                    private int grade;

                    public int getGrade() {
                        return grade;
                    }

                    @Override
                    public void print() {}
                }
                """);

        ProjectAnalyzer analyzer =
                new JavaProjectAnalyzer();

        project = analyzer.analyze(
                projectDir,
                List.of()
        );
    }

    @Test
    void exportsCompleteClassDiagram() {

        String expected = """
                @startuml
                class "school.Address" as C0 {
                    - city : String
                }
                class "school.Person" as C1 {
                    - name : String
                }
                interface "school.Printable" as C2 {
                    {abstract} + print() : void
                }
                class "school.Student" as C3 {
                    - address : Address
                    - grade : int
                    + getGrade() : int
                    + print() : void
                }
                C1 <|-- C3
                C2 <|.. C3
                C3 --> C0
                @enduml
                """;

        assertEquals(
                expected,
                exporter.export(project, null)
        );
    }

    @Test
    void exportsSameDiagramWhenSelectingSchoolPackage() {

        assertEquals(
                exporter.export(project, null),
                exporter.export(project, "school")
        );
    }

    @Test
    void doesNotModifyParsedModel() {

        int classCount = project.getClasses().size();

        int referenceCount =
                project.getTypeReferences().size();

        String before = exporter.export(project, null);

        exporter.export(project, "unknown");

        assertEquals(
                classCount,
                project.getClasses().size()
        );

        assertEquals(
                referenceCount,
                project.getTypeReferences().size()
        );

        assertEquals(
                before,
                exporter.export(project, null)
        );
    }

    @Test
    void analyzesValidProjectWithoutErrors() {

        assertEquals(4, project.getClasses().size());

        assertFalse(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getSeverity()
                                == DiagnosticSeverity.ERROR
                ));
    }

    private void writeSource(
            String relativePath,
            String source
    ) throws IOException {

        Path file = projectDir.resolve(relativePath);

        Files.createDirectories(file.getParent());

        Files.writeString(file, source);
    }
}