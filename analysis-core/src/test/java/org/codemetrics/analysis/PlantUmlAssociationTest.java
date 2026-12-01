package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.model.ProjectModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlantUmlAssociationTest {

    @TempDir
    Path projectDir;

    @Test
    void exportsFieldAssociation()
            throws IOException {

        String result = export("""
                class Address {}

                class Student {
                    private Address address;
                }
                """);

        assertTrue(result.contains("C1 --> C0"));
    }

    @Test
    void exportsArrayFieldAssociation()
            throws IOException {

        String result = export("""
                class Address {}

                class Student {
                    private Address[] addresses;
                }
                """);

        assertTrue(result.contains("C1 --> C0"));
    }

    @Test
    void exportsGenericFieldAssociation()
            throws IOException {

        String result = export("""
                import java.util.List;

                class Address {}

                class Student {
                    private List<Address> addresses;
                }
                """);

        assertTrue(result.contains("C1 --> C0"));
    }

    @Test
    void avoidsDuplicateAssociations()
            throws IOException {

        String result = export("""
                class Address {}

                class Student {
                    private Address home;
                    private Address office;
                }
                """);

        long count = result.lines()
                .filter(line -> line.equals("C1 --> C0"))
                .count();

        assertEquals(1L, count);
    }

    @Test
    void doesNotTreatMethodTypesAsAssociations()
            throws IOException {

        String result = export("""
                class Address {}

                class Student {
                    Address getAddress() {
                        return null;
                    }

                    void update(Address address) {}
                }
                """);

        assertFalse(result.contains("-->"));
    }

    @Test
    void ignoresPrimitiveAndExternalFieldTypes()
            throws IOException {

        String result = export("""
                class Student {
                    private int grade;
                    private String name;
                }
                """);

        assertFalse(result.contains("-->"));
    }

    @Test
    void ignoresUnresolvedFieldTypes()
            throws IOException {

        String result = export("""
                class Student {
                    private MissingType value;
                }
                """);

        assertFalse(result.contains("-->"));
    }

    @Test
    void preservesInheritanceAndAssociation()
            throws IOException {

        String result = export("""
                class Address {}

                class Person {}

                class Student extends Person {
                    private Address address;
                }
                """);

        assertTrue(result.contains("C1 <|-- C2"));
        assertTrue(result.contains("C2 --> C0"));
    }

    @Test
    void excludesSelfAssociationsFromBaseline()
            throws IOException {

        String result = export("""
                class Node {
                    private Node next;
                }
                """);

        assertFalse(result.contains("C0 --> C0"));
    }

    private String export(String source)
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                source
        );

        ProjectModel project =
                new JavaProjectAnalyzer()
                        .analyze(projectDir, List.of());

        return new JavaPlantUmlExporter()
                .export(project, null);
    }
}