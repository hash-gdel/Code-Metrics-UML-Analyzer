package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.api.ProjectAnalyzer;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeKind;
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
    @Test
    void extractsClassDeclaration() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                public class Student {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getClasses().size());

        ClassInfo student = result.getClasses().get(0);

        assertEquals("school.Student", student.getQualifiedName());
        assertEquals("school", student.getPackageName());
        assertEquals(TypeKind.CLASS, student.getKind());
        assertTrue(student.getModifiers().contains(Modifier.PUBLIC));
    }
    @Test
    void extractsInterfacesAndEnums() throws IOException {
        Files.writeString(
                projectDir.resolve("Learner.java"),
                """
                package school;

                interface Learner {
                }

                enum Grade {
                    PASS, FAIL
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(2, result.getClasses().size());

        ClassInfo learner = result.getClasses().stream()
                .filter(c -> c.getQualifiedName().equals("school.Learner"))
                .findFirst()
                .orElseThrow();

        ClassInfo grade = result.getClasses().stream()
                .filter(c -> c.getQualifiedName().equals("school.Grade"))
                .findFirst()
                .orElseThrow();

        assertEquals(TypeKind.INTERFACE, learner.getKind());
        assertEquals(TypeKind.ENUM, grade.getKind());
    }
    @Test
    void extractsClassModifiers() throws IOException {
        Files.writeString(
                projectDir.resolve("Person.java"),
                """
                package school;

                public abstract class Person {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo person = result.getClasses().get(0);

        assertTrue(person.getModifiers().contains(Modifier.PUBLIC));
        assertTrue(person.getModifiers().contains(Modifier.ABSTRACT));
    }
    @Test
    void extractsNestedClasses() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                public class Student {
                    public static class Address {
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(2, result.getClasses().size());

        assertTrue(result.getClasses().stream()
                .anyMatch(c -> c.getQualifiedName()
                        .equals("school.Student")));

        assertTrue(result.getClasses().stream()
                .anyMatch(c -> c.getQualifiedName()
                        .equals("school.Student.Address")));
    }
    @Test
    void extractsClassInDefaultPackage() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                "public class Student {}"
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo student = result.getClasses().get(0);

        assertEquals("Student", student.getQualifiedName());
        assertEquals("", student.getPackageName());
    }
}