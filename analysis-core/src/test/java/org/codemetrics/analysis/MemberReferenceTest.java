package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.codemetrics.model.MemberReference;
import org.codemetrics.model.MemberReferenceKind;
import org.codemetrics.model.MemberReferenceOrigin;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MemberReferenceTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsImplicitFieldAccess()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private int grade;

                    public int getGrade() {
                        return grade;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                "school.Student",
                reference.getSourceClassName()
        );

        assertEquals(
                "school.Student#getGrade()",
                reference.getSourceElementId()
        );

        assertEquals(
                Optional.of("school.Student#grade"),
                reference.getTargetMemberId()
        );

        assertEquals(
                Optional.of("school.Student"),
                reference.getTargetOwnerClassName()
        );

        assertEquals(
                MemberReferenceKind.FIELD_ACCESS,
                reference.getKind()
        );

        assertEquals(
                MemberReferenceOrigin.METHOD,
                reference.getOrigin()
        );
    }

    @Test
    void extractsExplicitFieldAccess()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private int grade;

                    public int getGrade() {
                        return this.grade;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                Optional.of("school.Student#grade"),
                reference.getTargetMemberId()
        );

        assertEquals(
                MemberReferenceKind.FIELD_ACCESS,
                reference.getKind()
        );
    }

    @Test
    void extractsFieldWriteAccess()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private int grade;

                    public void setGrade(int grade) {
                        this.grade = grade;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                "school.Student#setGrade(int)",
                reference.getSourceElementId()
        );

        assertEquals(
                Optional.of("school.Student#grade"),
                reference.getTargetMemberId()
        );

        assertEquals(
                MemberReferenceKind.FIELD_ACCESS,
                reference.getKind()
        );
    }

    @Test
    void extractsMethodCallWithinSameClass()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    public int getGrade() {
                        return 15;
                    }

                    public boolean isPassing() {
                        return getGrade() >= 10;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                "school.Student#isPassing()",
                reference.getSourceElementId()
        );

        assertEquals(
                Optional.of("school.Student#getGrade()"),
                reference.getTargetMemberId()
        );

        assertEquals(
                Optional.of("school.Student"),
                reference.getTargetOwnerClassName()
        );

        assertEquals(
                MemberReferenceKind.METHOD_CALL,
                reference.getKind()
        );
    }

    @Test
    void extractsMethodCallToAnotherClass()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Teacher {
                    public int evaluate() {
                        return 15;
                    }
                }

                class Student {
                    public int getGrade() {
                        Teacher teacher = new Teacher();
                        return teacher.evaluate();
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertTrue(result.getMemberReferences().stream()
                .anyMatch(reference ->
                        reference.getSourceElementId()
                                .equals("school.Student#getGrade()")
                        && reference.getTargetMemberId().equals(
                                Optional.of(
                                        "school.Teacher#evaluate()"
                                )
                        )
                        && reference.getTargetOwnerClassName().equals(
                                Optional.of("school.Teacher")
                        )
                        && reference.getKind()
                                == MemberReferenceKind.METHOD_CALL
                ));
    }

    @Test
    void excludesLocalVariablesAndParameters()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    public int calculate(int grade) {
                        int bonus = 2;
                        return grade + bonus;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertTrue(result.getMemberReferences().isEmpty());
    }

    @Test
    void distinguishesFieldFromShadowingParameter()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private int grade;

                    public int calculate(int grade) {
                        return grade + 2;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertTrue(result.getMemberReferences().isEmpty());
    }

    @Test
    void preservesFieldAccessSourceLocation()
            throws IOException {

        Path sourceFile =
                projectDir.resolve("Student.java");

        Files.writeString(
                sourceFile,
                """
                class Student {
                    private int grade;
                    int getGrade() {
                        return grade;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                sourceFile,
                reference.getLocation().getFilePath()
        );

        assertEquals(
                4,
                reference.getLocation().getStartLine()
        );

        assertEquals(
                16,
                reference.getLocation().getStartColumn()
        );

        assertEquals(
                21,
                reference.getLocation().getEndColumn()
        );
    }

    private ProjectModel analyze() {
        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }
}