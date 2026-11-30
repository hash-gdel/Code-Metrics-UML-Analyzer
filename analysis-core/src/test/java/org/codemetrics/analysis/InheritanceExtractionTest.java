package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InheritanceExtractionTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsClassInheritanceReference()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Person {
                }

                class Student extends Person {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getTypeReferences().size());

        TypeReference reference =
                result.getTypeReferences().get(0);

        assertEquals(
                "school.Student",
                reference.getSourceClassName()
        );

        assertEquals(
                "Person",
                reference.getReferencedTypeName()
        );

        assertEquals(
                TypeReferenceKind.EXTENDS,
                reference.getKind()
        );
    }

    @Test
    void extractsInterfaceImplementationReference()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                interface Learner {
                }

                class Student implements Learner {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getTypeReferences().size());

        TypeReference reference =
                result.getTypeReferences().get(0);

        assertEquals(
                "school.Student",
                reference.getSourceClassName()
        );

        assertEquals(
                "Learner",
                reference.getReferencedTypeName()
        );

        assertEquals(
                TypeReferenceKind.IMPLEMENTS,
                reference.getKind()
        );
    }

    @Test
    void extractsInterfaceInheritanceReference()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Learner.java"),
                """
                package school;

                interface Learner {
                }

                interface AdvancedLearner extends Learner {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getTypeReferences().size());

        TypeReference reference =
                result.getTypeReferences().get(0);

        assertEquals(
                "school.AdvancedLearner",
                reference.getSourceClassName()
        );

        assertEquals(
                "Learner",
                reference.getReferencedTypeName()
        );

        assertEquals(
                TypeReferenceKind.INTERFACE_EXTENDS,
                reference.getKind()
        );
    }

    @Test
    void extractsMultipleImplementedInterfaces()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                interface Learner {
                }

                interface Worker {
                }

                class Student implements Learner, Worker {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(2, result.getTypeReferences().size());

        assertTrue(result.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getReferencedTypeName()
                                .equals("Learner")
                        && reference.getKind()
                                == TypeReferenceKind.IMPLEMENTS
                ));

        assertTrue(result.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getReferencedTypeName()
                                .equals("Worker")
                        && reference.getKind()
                                == TypeReferenceKind.IMPLEMENTS
                ));
    }

    @Test
    void extractsExactInheritanceReferenceLocation()
            throws IOException {

        Path file = projectDir.resolve("Student.java");

        Files.writeString(
                file,
                """
                class Person {}
                class Student extends Person {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getTypeReferences().size());

        TypeReference reference =
                result.getTypeReferences().get(0);

        assertEquals(
                file,
                reference.getLocation().getFilePath()
        );

        assertEquals(
                2,
                reference.getLocation().getStartLine()
        );

        assertEquals(
                23,
                reference.getLocation().getStartColumn()
        );

        assertEquals(
                2,
                reference.getLocation().getEndLine()
        );

        assertEquals(
                29,
                reference.getLocation().getEndColumn()
        );
    }

    @Test
    void doesNotExtractImplicitObjectInheritance()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(result.getTypeReferences().isEmpty());
    }
}