package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class DitCalculatorTest {

    @TempDir
    Path projectDir;

    @Test
    void calculatesInheritanceDepth() throws IOException {

        ProjectModel project = analyze("""
                class Person {}
                class Student extends Person {}
                class GraduateStudent extends Student {}
                """);

        assertDit(project, "Person", 0, true);
        assertDit(project, "Student", 1, true);
        assertDit(project, "GraduateStudent", 2, true);
    }

    @Test
    void ignoresImplementedInterfaces() throws IOException {

        ProjectModel project = analyze("""
                interface Learner {}

                class Student implements Learner {}
                """);

        assertDit(project, "Student", 0, true);
    }

    @Test
    void handlesGenericInheritance() throws IOException {

        ProjectModel project = analyze("""
                class Parent<T> {}
                class Student extends Parent<String> {}
                """);

        assertDit(project, "Student", 1, true);
    }

    @Test
    void handlesExternalSuperclass() throws IOException {

        ProjectModel project = analyze("""
                class Student
                        extends java.util.ArrayList<String> {}
                """);

        assertDit(project, "Student", 1, false);
    }

    @Test
    void handlesUnresolvedSuperclass() throws IOException {

        ProjectModel project = analyze("""
                class Student extends MissingParent {}
                """);

        assertDit(project, "Student", 0, false);
    }

    @Test
    void countsExplicitObjectInheritance() throws IOException {

        ProjectModel project = analyze("""
                class Student extends Object {}
                """);

        assertDit(project, "Student", 1, true);
    }

    @Test
    void handlesCyclicInheritance() throws IOException {

        ProjectModel project = analyze("""
                class A {}
                class B {}
                """);

        var location = project.getClasses()
                .get(0).getLocation();

        InheritanceHierarchy hierarchy =
                new InheritanceHierarchy(
                        project.getClasses(),
                        List.of(
                                new TypeReference(
                                        "A", "B",
                                        Optional.of("B"),
                                        TypeReferenceKind.EXTENDS,
                                        location
                                ),
                                new TypeReference(
                                        "B", "A",
                                        Optional.of("A"),
                                        TypeReferenceKind.EXTENDS,
                                        location
                                )
                        )
                );

        MetricValue result = DitCalculator.calculate(
                "A", hierarchy
        );

        assertFalse(result.isComplete());
        assertTrue(result.getValue().isEmpty());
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

    private void assertDit(
            ProjectModel project,
            String className,
            int expected,
            boolean complete
    ) {
        InheritanceHierarchy hierarchy =
                new InheritanceHierarchy(
                        project.getClasses(),
                        project.getTypeReferences()
                );

        MetricValue result = DitCalculator.calculate(
                className, hierarchy
        );

        assertEquals(MetricKind.DIT, result.getKind());
        assertEquals(className, result.getElementId());
        assertEquals(expected, result.getValue().orElseThrow());
        assertEquals(complete, result.isComplete());
    }
}
