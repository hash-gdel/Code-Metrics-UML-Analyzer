package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.model.ProjectModel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PlantUmlPackageFilterTest {

    @TempDir
    Path projectDir;

    private ProjectModel project;

    private final JavaPlantUmlExporter exporter =
            new JavaPlantUmlExporter();

    @BeforeEach
    void prepareProject() throws IOException {

        writeSource("Root.java", """
                class Root {}
                """);

        writeSource("model/Person.java", """
                package model;

                public class Person {}
                """);

        writeSource("model/Address.java", """
                package model;

                public class Address {}
                """);

        writeSource("model/Student.java", """
                package model;

                public class Student extends Person {
                    private Address address;
                }
                """);

        writeSource("service/StudentService.java", """
                package service;

                import model.Student;

                public class StudentService {
                    private Student student;
                }
                """);

        writeSource("model/extra/Extra.java", """
                package model.extra;

                public class Extra {}
                """);

        project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    @Test
    void exportsAllPackagesWithoutFilter() {

        String result = exporter.export(project, null);

        assertTrue(result.contains("\"Root\""));
        assertTrue(result.contains("\"model.Person\""));
        assertTrue(result.contains("\"model.Student\""));
        assertTrue(result.contains("\"model.Address\""));
        assertTrue(result.contains("\"service.StudentService\""));
        assertTrue(result.contains("\"model.extra.Extra\""));
    }

    @Test
    void exportsOnlySelectedPackage() {

        String result = exporter.export(project, "model");

        assertTrue(result.contains("\"model.Person\""));
        assertTrue(result.contains("\"model.Student\""));
        assertTrue(result.contains("\"model.Address\""));

        assertFalse(result.contains("\"Root\""));
        assertFalse(result.contains("\"service.StudentService\""));
        assertFalse(result.contains("\"model.extra.Extra\""));
    }

    @Test
    void preservesRelationshipsInsideSelectedPackage() {

        String result = exporter.export(project, "model");

        assertTrue(result.contains("C1 <|-- C2"));
        assertTrue(result.contains("C2 --> C0"));
    }

    @Test
    void excludesRelationshipsToFilteredClasses() {

        String result = exporter.export(project, "service");

        assertTrue(result.contains(
                "class \"service.StudentService\" as C0"
        ));

        assertFalse(result.contains("-->"));
        assertFalse(result.contains("<|--"));
        assertFalse(result.contains("<|.."));
    }

    @Test
    void exportsDefaultPackage() {

        String result = exporter.export(project, "");

        assertTrue(result.contains("\"Root\""));
        assertFalse(result.contains("\"model.Person\""));
        assertFalse(result.contains("\"service.StudentService\""));
    }

    @Test
    void returnsEmptyDiagramForUnknownPackage() {

        String result = exporter.export(project, "unknown");

        assertEquals(
                "@startuml\n@enduml\n",
                result
        );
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