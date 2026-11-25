package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.api.ProjectAnalyzer;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaProjectAnalyzerTest {

    @TempDir
    Path projectDir;

    @Test
    void handlesEmptyProject() {
        ProjectAnalyzer analyzer = new JavaProjectAnalyzer();

        ProjectModel result = analyzer.analyze(
                projectDir, List.of()
        );

        assertTrue(result.getSourceFiles().isEmpty());
        assertTrue(result.getClasses().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    @Test
    void discoversJavaSourceFile() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                "public class Student {}"
        );

        ProjectAnalyzer analyzer = new JavaProjectAnalyzer();

        ProjectModel result = analyzer.analyze(
                projectDir, List.of()
        );

        assertEquals(1, result.getSourceFiles().size());
    }

    @Test
    void discoversNestedJavaSourceFiles() throws IOException {
        Path packageDir = Files.createDirectories(
                projectDir.resolve("src/main/java/school")
        );

        Files.writeString(
                packageDir.resolve("Student.java"),
                "package school; public class Student {}"
        );

        Files.writeString(
                packageDir.resolve("Teacher.java"),
                "package school; public class Teacher {}"
        );

        Files.writeString(
                projectDir.resolve("README.md"),
                "Sample Java project"
        );

        ProjectAnalyzer analyzer = new JavaProjectAnalyzer();

        ProjectModel result = analyzer.analyze(
                projectDir, List.of()
        );

        assertEquals(2, result.getSourceFiles().size());
    }
    @Test
    void extractsPackageName() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school.students;

                public class Student {
                }
                """
        );

        ProjectAnalyzer analyzer = new JavaProjectAnalyzer();

        ProjectModel result = analyzer.analyze(
                projectDir, List.of()
        );

        assertEquals(1, result.getSourceFiles().size());

        assertEquals(
                "school.students",
                result.getSourceFiles().get(0).getPackageName()
        );
    }
    @Test
    void handlesDefaultPackage() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                public class Student {
                }
                """
        );

        ProjectAnalyzer analyzer = new JavaProjectAnalyzer();

        ProjectModel result = analyzer.analyze(
                projectDir, List.of()
        );

        assertEquals(1, result.getSourceFiles().size());

        assertEquals(
                "",
                result.getSourceFiles().get(0).getPackageName()
        );
    }
    @Test
    void reportsInvalidJavaSyntax() throws IOException {
        Files.writeString(
                projectDir.resolve("Broken.java"),
                "public class Broken {"
        );

        ProjectAnalyzer analyzer = new JavaProjectAnalyzer();

        ProjectModel result = analyzer.analyze(
                projectDir, List.of()
        );

        assertTrue(
                result.getDiagnostics().stream()
                        .anyMatch(d -> d.getCode().equals("PARSE_ERROR"))
        );
    }
}