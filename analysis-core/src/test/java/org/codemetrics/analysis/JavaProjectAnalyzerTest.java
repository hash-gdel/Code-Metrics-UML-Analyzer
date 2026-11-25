package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.codemetrics.api.ProjectAnalyzer;
import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.FieldInfo;
import org.codemetrics.model.MemberKind;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.ParameterInfo;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.SourceLocation;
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
    @Test
    void extractsDeclaredFields() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                public class Student {
                    private int grade;
                    public static final int MAX_GRADE = 20;

                    public void study() {
                        int hours = 2;
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo student = result.getClasses().get(0);

        assertEquals(2, student.getFields().size());

        FieldInfo grade = student.getFields().get(0);

        assertEquals("school.Student#grade", grade.getId());
        assertEquals("school.Student", grade.getDeclaringClassName());
        assertEquals("grade", grade.getName());
        assertEquals("int", grade.getTypeName());
        assertTrue(grade.getModifiers().contains(Modifier.PRIVATE));

        FieldInfo maxGrade = student.getFields().get(1);

        assertEquals("MAX_GRADE", maxGrade.getName());
        assertTrue(maxGrade.getModifiers().contains(Modifier.STATIC));
        assertTrue(maxGrade.getModifiers().contains(Modifier.FINAL));
    }
    @Test
    void extractsMethodsAndParameters() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                public class Student {
                    public double average(int grade1, int grade2) {
                        return (grade1 + grade2) / 2.0;
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo student = result.getClasses().get(0);

        assertEquals(1, student.getMethods().size());

        MethodInfo method = student.getMethods().get(0);

        assertEquals("school.Student#average(int,int)", method.getId());
        assertEquals("school.Student", method.getDeclaringClassName());
        assertEquals("average", method.getName());
        assertEquals(MemberKind.METHOD, method.getKind());
        assertEquals(Optional.of("double"), method.getReturnTypeName());
        assertTrue(method.getModifiers().contains(Modifier.PUBLIC));

        assertEquals(2, method.getParameters().size());

        ParameterInfo first = method.getParameters().get(0);

        assertEquals("grade1", first.getName());
        assertEquals("int", first.getTypeName());

        ParameterInfo second = method.getParameters().get(1);

        assertEquals("grade2", second.getName());
        assertEquals("int", second.getTypeName());
    }
    @Test
    void extractsConstructors() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                public class Student {
                    private int grade;

                    public Student() {
                    }

                    public Student(int grade) {
                        this.grade = grade;
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo student = result.getClasses().get(0);

        assertEquals(2, student.getMethods().size());

        MethodInfo constructor = student.getMethods().get(1);

        assertEquals(
                "school.Student#<init>(int)",
                constructor.getId()
        );

        assertEquals("Student", constructor.getName());
        assertEquals(MemberKind.CONSTRUCTOR, constructor.getKind());
        assertTrue(constructor.getReturnTypeName().isEmpty());
        assertEquals(1, constructor.getParameters().size());
    }
    @Test
    void distinguishesOverloadedMethods() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                public class Student {
                    public void setGrade(int grade) {
                    }

                    public void setGrade(double grade) {
                    }

                    public void setGrades(int... grades) {
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo student = result.getClasses().get(0);

        List<String> ids = student.getMethods().stream()
                .map(MethodInfo::getId)
                .toList();

        assertEquals(3, ids.size());

        assertTrue(ids.contains("school.Student#setGrade(int)"));
        assertTrue(ids.contains("school.Student#setGrade(double)"));
        assertTrue(ids.contains("school.Student#setGrades(int[])"));
    }
    @Test
    void extractsInheritanceDeclarations() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                interface Learner {
                }

                interface AdvancedLearner extends Learner {
                }

                class Person {
                }

                public class Student extends Person
                        implements AdvancedLearner {
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo student = result.getClasses().stream()
                .filter(c -> c.getQualifiedName()
                        .equals("school.Student"))
                .findFirst()
                .orElseThrow();

        assertEquals(
                Optional.of("Person"),
                student.getSuperclassName()
        );

        assertEquals(
                List.of("AdvancedLearner"),
                student.getInterfaceNames()
        );

        ClassInfo advancedLearner = result.getClasses().stream()
                .filter(c -> c.getQualifiedName()
                        .equals("school.AdvancedLearner"))
                .findFirst()
                .orElseThrow();

        assertTrue(advancedLearner.getSuperclassName().isEmpty());

        assertEquals(
                List.of("Learner"),
                advancedLearner.getInterfaceNames()
        );
    }
    @Test
    void extractsExactDeclarationLocations() throws IOException {
        Path file = projectDir.resolve("Student.java");

        Files.writeString(
                file,
                """
                package school;

                public class Student {
                    private int grade;
                    public Student() {}
                    public int getGrade() {
                        return grade;
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo student = result.getClasses().get(0);

        assertLocation(student.getLocation(), file, 3, 1, 9, 2);

        FieldInfo grade = student.getFields().get(0);

        assertLocation(grade.getLocation(), file, 4, 5, 4, 23);

        MethodInfo constructor = student.getMethods().get(0);

        assertLocation(constructor.getLocation(), file, 5, 5, 5, 24);

        MethodInfo method = student.getMethods().get(1);

        assertLocation(method.getLocation(), file, 6, 5, 8, 6);
    
    }
    @Test
    void handlesSourceWithoutTrailingNewline() throws IOException {
        Path file = projectDir.resolve("Single.java");

        Files.writeString(file, "class Single {}");

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        ClassInfo single = result.getClasses().get(0);

        assertLocation(single.getLocation(), file, 1, 1, 1, 16);
    }
    @Test
    void extractsParseErrorLocation() throws IOException {
        Path file = projectDir.resolve("Broken.java");

        Files.writeString(
                file,
                """
                class Broken {
                    int value = ;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        AnalysisDiagnostic diagnostic = result.getDiagnostics()
                .stream()
                .filter(d -> d.getCode().equals("PARSE_ERROR"))
                .findFirst()
                .orElseThrow();

        assertEquals(
                DiagnosticSeverity.ERROR,
                diagnostic.getSeverity()
        );

        assertTrue(diagnostic.getLocation().isPresent());

        SourceLocation location =
                diagnostic.getLocation().orElseThrow();

        assertEquals(file, location.getFilePath());
        assertEquals(2, location.getStartLine());
        assertEquals(17, location.getStartColumn());
    }
    private void assertLocation(
        SourceLocation location,
        Path expectedFile,
        int startLine,
        int startColumn,
        int endLine,
        int endColumn
    ) {
        assertEquals(expectedFile, location.getFilePath());
        assertEquals(startLine, location.getStartLine());
        assertEquals(startColumn, location.getStartColumn());
        assertEquals(endLine, location.getEndLine());
        assertEquals(endColumn, location.getEndColumn());
    }

}