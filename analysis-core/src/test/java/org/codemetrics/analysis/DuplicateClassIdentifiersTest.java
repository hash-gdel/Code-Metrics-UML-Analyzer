package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DuplicateClassIdentifiersTest {

    @TempDir
    Path projectDir;

    @Test
    void reportsDuplicateClassIdentifiersAcrossFiles()
            throws IOException {

        Path firstDirectory = Files.createDirectories(
                projectDir.resolve("module-a")
        );

        Path secondDirectory = Files.createDirectories(
                projectDir.resolve("module-b")
        );

        Path firstFile = firstDirectory.resolve("Student.java");
        Path secondFile = secondDirectory.resolve("Student.java");

        Files.writeString(
                firstFile,
                """
                package school;

                class Student {
                    int grade;
                }
                """
        );

        Files.writeString(
                secondFile,
                """
                package school;

                class Student {
                    String name;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        AnalysisDiagnostic diagnostic = result.getDiagnostics()
                .stream()
                .filter(d -> d.getCode().equals(
                        "DUPLICATE_CLASS_IDENTIFIER"
                ))
                .findFirst()
                .orElseThrow();

        assertEquals(
                DiagnosticSeverity.ERROR,
                diagnostic.getSeverity()
        );

        assertEquals(
                Optional.of("school.Student"),
                diagnostic.getAffectedElementId()
        );

        assertTrue(diagnostic.getLocation().isPresent());

        assertEquals(
                secondFile,
                diagnostic.getLocation()
                        .orElseThrow()
                        .getFilePath()
        );

        assertTrue(
                diagnostic.getMessage()
                        .contains(firstFile.toString())
        );

        assertTrue(
                diagnostic.getMessage()
                        .contains(secondFile.toString())
        );
    }

    @Test
    void excludesDuplicateClassesAndPreservesValidClasses()
            throws IOException {

        Files.writeString(
                projectDir.resolve("First.java"),
                """
                package school;

                class Student {
                    int grade;
                }
                """
        );

        Files.writeString(
                projectDir.resolve("Second.java"),
                """
                package school;

                class Student {
                    String name;
                }
                """
        );

        Files.writeString(
                projectDir.resolve("Teacher.java"),
                """
                package school;

                class Teacher {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        Set<String> classNames = result.getClasses()
                .stream()
                .map(ClassInfo::getQualifiedName)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of("school.Teacher"),
                classNames
        );

        assertEquals(1, result.getClasses().size());
        assertEquals(3, result.getSourceFiles().size());

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d -> d.getCode().equals(
                        "DUPLICATE_CLASS_IDENTIFIER"
                ) && d.getSeverity()
                        == DiagnosticSeverity.ERROR));
    }

    @Test
    void excludesClassesEnclosedByDuplicateDeclarations()
            throws IOException {

        Files.writeString(
                projectDir.resolve("First.java"),
                """
                package school;

                class Student {
                    class Notes {
                    }
                }
                """
        );

        Files.writeString(
                projectDir.resolve("Second.java"),
                """
                package school;

                class Student {
                    class Address {
                    }
                }
                """
        );

        Files.writeString(
                projectDir.resolve("Teacher.java"),
                """
                package school;

                class Teacher {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getClasses().size());

        assertEquals(
                "school.Teacher",
                result.getClasses().get(0).getQualifiedName()
        );
    }

    @Test
    void allowsIdenticalSimpleNamesInDifferentPackages()
            throws IOException {

        Files.writeString(
                projectDir.resolve("First.java"),
                """
                package school;

                class Student {
                }
                """
        );

        Files.writeString(
                projectDir.resolve("Second.java"),
                """
                package university;

                class Student {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        Set<String> classNames = result.getClasses()
                .stream()
                .map(ClassInfo::getQualifiedName)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of(
                        "school.Student",
                        "university.Student"
                ),
                classNames
        );

        assertEquals(2, result.getClasses().size());

        assertFalse(result.getDiagnostics().stream()
                .anyMatch(d -> d.getCode().equals(
                        "DUPLICATE_CLASS_IDENTIFIER"
                )));
    }
}