package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.SourceFileInfo;
import org.codemetrics.model.SourceLocation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocCalculatorTest {

    @TempDir
    Path projectDir;

    @Test
    void calculatesFileLoc() {
        SourceFileInfo file = new SourceFileInfo(
                Path.of("Student.java"),
                "school",
                Set.of(1, 3, 5, 6, 7, 8, 9)
        );

        assertEquals(7, LocCalculator.count(file));
    }

    @Test
    void calculatesLocWithinSourceRange() {
        Path path = Path.of("Student.java");

        SourceFileInfo file = new SourceFileInfo(
                path,
                "school",
                Set.of(1, 3, 5, 6, 7, 8, 9)
        );

        SourceLocation location = new SourceLocation(
                path, 3, 1, 9, 2
        );

        assertEquals(6, LocCalculator.count(file, location));
    }

    @Test
    void excludesEndLineWhenEndColumnIsOne() {
        Path path = Path.of("Student.java");

        SourceFileInfo file = new SourceFileInfo(
                path,
                "school",
                Set.of(1, 2, 3, 4, 5)
        );

        SourceLocation location = new SourceLocation(
                path, 2, 1, 5, 1
        );

        assertEquals(3, LocCalculator.count(file, location));
    }

    @Test
    void countsSingleLineDeclaration() {
        Path path = Path.of("Student.java");

        SourceFileInfo file = new SourceFileInfo(
                path,
                "",
                Set.of(1, 2, 3)
        );

        SourceLocation location = new SourceLocation(
                path, 2, 5, 2, 20
        );

        assertEquals(1, LocCalculator.count(file, location));
    }

    @Test
    void returnsZeroForEmptyFile() {
        SourceFileInfo file = new SourceFileInfo(
                Path.of("Empty.java"),
                "",
                Set.of()
        );

        assertEquals(0, LocCalculator.count(file));
    }

    @Test
    void returnsZeroForEmptySourceRange() {
        Path path = Path.of("Student.java");

        SourceFileInfo file = new SourceFileInfo(
                path,
                "",
                Set.of(1, 2, 3)
        );

        SourceLocation location = new SourceLocation(
                path, 2, 5, 2, 5
        );

        assertEquals(0, LocCalculator.count(file, location));
    }

    @Test
    void rejectsLocationFromDifferentFile() {
        SourceFileInfo file = new SourceFileInfo(
                Path.of("Student.java"),
                "",
                Set.of(1, 2, 3)
        );

        SourceLocation location = new SourceLocation(
                Path.of("Teacher.java"), 1, 1, 3, 2
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> LocCalculator.count(file, location)
        );
    }

    @Test
    void calculatesLocForNestedClassesAndMultilineMethods()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Outer.java"),
                """
                package school;

                class Outer {
                    // Calculate value
                    int value(
                            int x,
                            int y) {
                        return x + y;
                    }

                    class Inner {
                        void run() {}
                    }
                }
                """
        );

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        SourceFileInfo file = project.getSourceFiles().get(0);

        ClassInfo outer = project.getClasses().stream()
                .filter(c -> c.getQualifiedName().equals("school.Outer"))
                .findFirst()
                .orElseThrow();

        ClassInfo inner = project.getClasses().stream()
                .filter(c -> c.getQualifiedName().equals("school.Outer.Inner"))
                .findFirst()
                .orElseThrow();

        MethodInfo value = outer.getMethods().stream()
                .filter(m -> m.getName().equals("value"))
                .findFirst()
                .orElseThrow();

        MethodInfo run = inner.getMethods().stream()
                .filter(m -> m.getName().equals("run"))
                .findFirst()
                .orElseThrow();

        assertEquals(11, LocCalculator.count(file));

        assertEquals(
                10,
                LocCalculator.count(file, outer.getLocation())
        );

        assertEquals(
                3,
                LocCalculator.count(file, inner.getLocation())
        );

        assertEquals(
                5,
                LocCalculator.count(file, value.getLocation())
        );

        assertEquals(
                1,
                LocCalculator.count(file, run.getLocation())
        );
    }
}