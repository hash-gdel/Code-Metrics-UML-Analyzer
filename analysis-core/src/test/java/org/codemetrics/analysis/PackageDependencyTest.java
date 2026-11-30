package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PackageDependencyTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsInheritancePackageDependency()
            throws IOException {

        writeSource(
                "people/Person.java",
                """
                package people;

                public class Person {}
                """
        );

        writeSource(
                "school/Student.java",
                """
                package school;

                import people.Person;

                public class Student extends Person {}
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getDependencies().size());

        DependencyEdge edge =
                result.getDependencies().get(0);

        assertEquals("school", edge.getSourcePackage());

        assertEquals("people", edge.getTargetPackage());

        assertEquals("EXTENDS", edge.getReason());
    }

    @Test
    void extractsFieldPackageDependency()
            throws IOException {

        writeSource(
                "people/Person.java",
                """
                package people;

                public class Person {}
                """
        );

        writeSource(
                "school/Student.java",
                """
                package school;

                import people.Person;

                public class Student {
                    private Person person;
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getDependencies().size());

        DependencyEdge edge =
                result.getDependencies().get(0);

        assertEquals("school", edge.getSourcePackage());

        assertEquals("people", edge.getTargetPackage());

        assertEquals("FIELD_TYPE", edge.getReason());
    }

    @Test
    void preservesMultipleDependencyReasons()
            throws IOException {

        writeSource(
                "people/Person.java",
                """
                package people;

                public class Person {}
                """
        );

        writeSource(
                "school/Student.java",
                """
                package school;

                import people.Person;

                public class Student extends Person {

                    private Person guardian;

                    public Person getGuardian() {
                        return guardian;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(3, result.getDependencies().size());

        Set<String> reasons = result.getDependencies()
                .stream()
                .map(DependencyEdge::getReason)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of(
                        "EXTENDS",
                        "FIELD_TYPE",
                        "RETURN_TYPE"
                ),
                reasons
        );

        assertTrue(result.getDependencies().stream()
                .allMatch(edge ->
                        edge.getSourcePackage().equals("school")
                        && edge.getTargetPackage().equals("people")
                ));
    }

    @Test
    void excludesSamePackageDependencies()
            throws IOException {

        writeSource(
                "school/Student.java",
                """
                package school;

                class Person {}

                class Student extends Person {
                    private Person guardian;
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(2, result.getTypeReferences().size());

        assertTrue(result.getDependencies().isEmpty());
    }

    @Test
    void excludesUnresolvedPackageDependencies()
            throws IOException {

        writeSource(
                "school/Student.java",
                """
                package school;

                class Student {
                    private missing.Person person;
                }
                """
        );

        ProjectModel result = analyze();

        assertTrue(result.getDependencies().isEmpty());

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals("UNRESOLVED_TYPE")
                ));
    }

    @Test
    void preservesDependencyDirection()
            throws IOException {

        writeSource(
                "school/Student.java",
                """
                package school;

                import people.Person;

                public class Student {
                    private Person person;
                }
                """
        );

        writeSource(
                "people/Person.java",
                """
                package people;

                import school.Student;

                public class Person {
                    private Student student;
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(2, result.getDependencies().size());

        Set<String> directions = result.getDependencies()
                .stream()
                .map(edge ->
                        edge.getSourcePackage()
                        + "->"
                        + edge.getTargetPackage()
                )
                .collect(Collectors.toSet());

        assertEquals(
                Set.of(
                        "school->people",
                        "people->school"
                ),
                directions
        );
    }

    @Test
    void preservesExactDependencySourceLocation()
            throws IOException {

        writeSource(
                "people/Person.java",
                """
                package people;

                public class Person {}
                """
        );

        writeSource(
                "school/Student.java",
                """
                package school;

                import people.Person;

                public class Student {
                    private Person person;
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getDependencies().size());

        DependencyEdge edge =
                result.getDependencies().get(0);

        assertEquals(
                projectDir.resolve("school/Student.java"),
                edge.getLocation().getFilePath()
        );

        assertEquals(
                6,
                edge.getLocation().getStartLine()
        );

        assertEquals(
                13,
                edge.getLocation().getStartColumn()
        );

        assertEquals(
                19,
                edge.getLocation().getEndColumn()
        );
    }

    @Test
    void resolvesPackageOfNestedClass()
            throws IOException {

        writeSource(
                "people/Person.java",
                """
                package people;

                public class Person {
                    public static class Address {}
                }
                """
        );

        writeSource(
                "school/Student.java",
                """
                package school;

                import people.Person.Address;

                public class Student {
                    private Address address;
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getDependencies().size());

        DependencyEdge edge =
                result.getDependencies().get(0);

        assertEquals("school", edge.getSourcePackage());

        assertEquals("people", edge.getTargetPackage());
    }

    private ProjectModel analyze() {
        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private void writeSource(
            String relativePath,
            String content
    ) throws IOException {

        Path file = projectDir.resolve(relativePath);

        Files.createDirectories(file.getParent());

        Files.writeString(file, content);
    }
}