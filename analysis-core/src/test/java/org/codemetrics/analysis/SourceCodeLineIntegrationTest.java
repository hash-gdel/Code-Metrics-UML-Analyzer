package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.SourceFileInfo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SourceCodeLineIntegrationTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsCodeLinesFromJavaSource() throws IOException {
        Path file = projectDir.resolve("Student.java");

        Files.writeString(file, """
                package school;

                // Student class
                class Student {
                    /* Student grade */
                    int grade; // Current grade

                    int getGrade() {
                        return grade;
                    }
                }
                """);

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getSourceFiles().size());

        SourceFileInfo sourceFile = result.getSourceFiles().get(0);

        assertEquals(file, sourceFile.getPath());
        assertEquals("school", sourceFile.getPackageName());

        assertEquals(
                Set.of(1, 4, 6, 8, 9, 10, 11),
                sourceFile.getCodeLines()
        );
    }

    @Test
    void extractsCodeLinesSeparatelyForEachFile() throws IOException {
        Path student = projectDir.resolve("Student.java");
        Path teacher = projectDir.resolve("Teacher.java");

        Files.writeString(student, """
                class Student {

                    int grade;
                }
                """);

        Files.writeString(teacher, """
                // Teacher
                class Teacher {}
                """);

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(2, result.getSourceFiles().size());

        SourceFileInfo studentFile = result.getSourceFiles().stream()
                .filter(file -> file.getPath().equals(student))
                .findFirst()
                .orElseThrow();

        SourceFileInfo teacherFile = result.getSourceFiles().stream()
                .filter(file -> file.getPath().equals(teacher))
                .findFirst()
                .orElseThrow();

        assertEquals(
                Set.of(1, 3, 4),
                studentFile.getCodeLines()
        );

        assertEquals(
                Set.of(2),
                teacherFile.getCodeLines()
        );
    }

    @Test
    void handlesCommentOnlyFile() throws IOException {
        Files.writeString(
                projectDir.resolve("Empty.java"),
                "// No declarations\n/* Comment */\n"
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getSourceFiles().size());

        assertEquals(
                Set.of(),
                result.getSourceFiles().get(0).getCodeLines()
        );

        assertEquals(0, result.getClasses().size());
    }

    @Test
    void handlesWindowsLineEndings() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                "class Student {\r\n"
                + "    // Comment\r\n"
                + "    int grade;\r\n"
                + "}\r\n"
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(
                Set.of(1, 3, 4),
                result.getSourceFiles().get(0).getCodeLines()
        );
    }
}