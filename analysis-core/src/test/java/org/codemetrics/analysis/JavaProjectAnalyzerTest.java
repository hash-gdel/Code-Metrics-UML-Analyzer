package org.codemetrics.analysis;

import org.codemetrics.api.ProjectAnalyzer;
import org.codemetrics.model.ProjectModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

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
}