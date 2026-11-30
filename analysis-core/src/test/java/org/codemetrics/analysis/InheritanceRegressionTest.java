package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InheritanceRegressionTest {

    @TempDir
    Path projectDir;

    @Test
    void excludesReferencesFromDuplicateClasses()
            throws IOException {

        Files.writeString(
                projectDir.resolve("First.java"),
                """
                package school;

                class Person {}

                class Student extends Person {}
                """
        );

        Files.writeString(
                projectDir.resolve("Second.java"),
                """
                package school;

                class Student extends Person {}
                """
        );

        Files.writeString(
                projectDir.resolve("Teacher.java"),
                """
                package school;

                class Teacher extends Person {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getTypeReferences().size());

        TypeReference reference =
                result.getTypeReferences().get(0);

        assertEquals(
                "school.Teacher",
                reference.getSourceClassName()
        );

        assertEquals(
                TypeReferenceKind.EXTENDS,
                reference.getKind()
        );

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals(
                                "DUPLICATE_CLASS_IDENTIFIER"
                        )
                        && d.getSeverity()
                                == DiagnosticSeverity.ERROR
                ));
    }

    @Test
    void excludesReferencesFromEnclosedDuplicateClasses()
            throws IOException {

        Files.writeString(
                projectDir.resolve("First.java"),
                """
                package school;

                class Person {}

                class Student {
                    class Notes extends Person {}
                }
                """
        );

        Files.writeString(
                projectDir.resolve("Second.java"),
                """
                package school;

                class Student {
                    class Address extends Person {}
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(result.getTypeReferences().isEmpty());
    }
}