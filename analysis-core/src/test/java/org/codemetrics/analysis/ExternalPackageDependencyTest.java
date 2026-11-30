package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExternalPackageDependencyTest {

    @TempDir
    Path tempDir;

    @Test
    void extractsStandardLibraryDependency()
            throws IOException {

        Files.writeString(
                tempDir.resolve("Student.java"),
                """
                package school;

                import java.time.LocalDate;

                class Student {
                    private LocalDate birthDate;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(tempDir, List.of());

        assertEquals(1, result.getDependencies().size());

        DependencyEdge edge =
                result.getDependencies().get(0);

        assertEquals("school", edge.getSourcePackage());

        assertEquals("java.time", edge.getTargetPackage());

        assertEquals("FIELD_TYPE", edge.getReason());
    }

    @Test
    void extractsGenericExternalPackageDependencies()
            throws IOException {

        Files.writeString(
                tempDir.resolve("Student.java"),
                """
                package school;

                import java.util.List;

                class Student {
                    private List<String> names;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(tempDir, List.of());

        Set<String> targetPackages = result.getDependencies()
                .stream()
                .map(DependencyEdge::getTargetPackage)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of("java.util", "java.lang"),
                targetPackages
        );

        assertEquals(2, result.getDependencies().size());
    }

    @Test
    void resolvesActualPackageOfExternalNestedClass()
            throws IOException {

        Files.writeString(
                tempDir.resolve("Student.java"),
                """
                package school;

                import java.util.Map.Entry;

                class Student {
                    private Entry entry;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(tempDir, List.of());

        assertEquals(1, result.getDependencies().size());

        DependencyEdge edge =
                result.getDependencies().get(0);

        assertEquals("java.util", edge.getTargetPackage());
    }

    @Test
    void extractsExternalClasspathDependency()
            throws IOException {

        Path projectDir = Files.createDirectories(
                tempDir.resolve("project")
        );

        Path librarySource = Files.createDirectories(
                tempDir.resolve("library-source/external")
        );

        Path libraryClasses = Files.createDirectories(
                tempDir.resolve("library-classes")
        );

        Path externalFile =
                librarySource.resolve("Person.java");

        Files.writeString(
                externalFile,
                """
                package external;

                public class Person {}
                """
        );

        JavaCompiler compiler =
                ToolProvider.getSystemJavaCompiler();

        assertNotNull(compiler);

        int compilationResult = compiler.run(
                null,
                null,
                null,
                "--release",
                "17",
                "-proc:none",
                "-d",
                libraryClasses.toString(),
                externalFile.toString()
        );

        assertEquals(0, compilationResult);

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import external.Person;

                class Student extends Person {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(
                        projectDir,
                        List.of(libraryClasses)
                );

        assertEquals(1, result.getClasses().size());

        assertEquals(1, result.getDependencies().size());

        DependencyEdge edge =
                result.getDependencies().get(0);

        assertEquals("school", edge.getSourcePackage());

        assertEquals("external", edge.getTargetPackage());

        assertEquals("EXTENDS", edge.getReason());
    }

    @Test
    void excludesUnusedExternalImports()
            throws IOException {

        Files.writeString(
                tempDir.resolve("Student.java"),
                """
                package school;

                import java.util.List;

                class Student {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(tempDir, List.of());

        assertTrue(result.getDependencies().isEmpty());
    }

    @Test
    void doesNotInventUnresolvedExternalPackages()
            throws IOException {

        Files.writeString(
                tempDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private unknown.library.Person person;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(tempDir, List.of());

        assertTrue(result.getDependencies().isEmpty());

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals("UNRESOLVED_TYPE")
                ));
    }

    @Test
    void extractsDependencyFromDefaultPackage()
            throws IOException {

        Files.writeString(
                tempDir.resolve("Student.java"),
                """
                import java.time.LocalDate;

                class Student {
                    private LocalDate birthDate;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(tempDir, List.of());

        assertEquals(1, result.getDependencies().size());

        DependencyEdge edge =
                result.getDependencies().get(0);

        assertEquals("", edge.getSourcePackage());

        assertEquals("java.time", edge.getTargetPackage());
    }
}