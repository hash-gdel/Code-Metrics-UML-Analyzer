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

class NocCalculatorTest {

    @TempDir
    Path projectDir;

    @Test
    void countsOnlyDirectSubclasses() throws IOException {

        ProjectModel project = analyze("""
                class Person {}
                class Student extends Person {}
                class Teacher extends Person {}
                class GraduateStudent extends Student {}
                """);

        assertNoc(project, "Person", 2, true);
        assertNoc(project, "Student", 1, true);
        assertNoc(project, "Teacher", 0, true);
        assertNoc(project, "GraduateStudent", 0, true);
    }

    @Test
    void handlesClassWithoutChildren() throws IOException {

        ProjectModel project = analyze("""
                class Person {}
                """);

        assertNoc(project, "Person", 0, true);
    }

    @Test
    void ignoresInterfaceRelationships() throws IOException {

        ProjectModel project = analyze("""
                interface Learner {}
                interface AdvancedLearner extends Learner {}
                class Person implements Learner {}
                class Student extends Person {}
                """);

        assertNoc(project, "Person", 1, true);
        assertNoc(project, "Student", 0, true);
    }

    @Test
    void handlesGenericInheritance() throws IOException {

        ProjectModel project = analyze("""
                class Parent<T> {}
                class Student extends Parent<String> {}
                """);

        assertNoc(project, "Parent", 1, true);
    }

    @Test
    void handlesUnresolvedInheritance() throws IOException {

        ProjectModel project = analyze("""
                class Person {}
                class Student extends Person {}
                class Other extends MissingParent {}
                """);

        assertNoc(project, "Person", 1, false);
    }

    @Test
    void ignoresExternalSuperclass() throws IOException {

        ProjectModel project = analyze("""
                class Person {}
                class Student extends java.util.ArrayList<String> {}
                """);

        assertNoc(project, "Person", 0, true);
    }

    @Test
    void doesNotCountDuplicateReferences() throws IOException {

        ProjectModel project = analyze("""
                class Person {}
                class Student extends Person {}
                """);

        TypeReference reference = project.getTypeReferences()
                .stream()
                .filter(ref -> ref.getKind()
                        == TypeReferenceKind.EXTENDS)
                .findFirst()
                .orElseThrow();

        InheritanceHierarchy hierarchy =
                new InheritanceHierarchy(
                        project.getClasses(),
                        List.of(reference, reference)
                );

        MetricValue result = NocCalculator.calculate(
                "Person", hierarchy
        );

        assertEquals(1, result.getValue().orElseThrow());
        assertEquals(true, result.isComplete());
    }

    @Test
    void ignoresSubclassOutsideAnalyzedProject()
            throws IOException {

        ProjectModel project = analyze("""
                class Person {}
                """);

        TypeReference reference = new TypeReference(
                "ExternalStudent",
                "Person",
                Optional.of("Person"),
                TypeReferenceKind.EXTENDS,
                project.getClasses().get(0).getLocation()
        );

        InheritanceHierarchy hierarchy =
                new InheritanceHierarchy(
                        project.getClasses(),
                        List.of(reference)
                );

        MetricValue result = NocCalculator.calculate(
                "Person", hierarchy
        );

        assertEquals(0, result.getValue().orElseThrow());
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

    private void assertNoc(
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

        MetricValue result = NocCalculator.calculate(
                className, hierarchy
        );

        assertEquals(MetricKind.NOC, result.getKind());
        assertEquals(className, result.getElementId());
        assertEquals(expected, result.getValue().orElseThrow());
        assertEquals(complete, result.isComplete());
    }
}
