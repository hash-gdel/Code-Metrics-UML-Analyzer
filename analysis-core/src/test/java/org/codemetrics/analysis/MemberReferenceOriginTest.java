package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.codemetrics.model.MemberReference;
import org.codemetrics.model.MemberReferenceKind;
import org.codemetrics.model.MemberReferenceOrigin;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MemberReferenceOriginTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsFieldAccessFromConstructor()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private int grade;

                    public Student(int grade) {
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
                "school.Student#<init>(int)",
                reference.getSourceElementId()
        );

        assertEquals(
                MemberReferenceOrigin.CONSTRUCTOR,
                reference.getOrigin()
        );

        assertEquals(
                MemberReferenceKind.FIELD_ACCESS,
                reference.getKind()
        );

        assertEquals(
                Optional.of("school.Student#grade"),
                reference.getTargetMemberId()
        );
    }

    @Test
    void extractsMethodCallFromConstructor()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    public Student() {
                        initialize();
                    }

                    private void initialize() {}
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                "school.Student#<init>()",
                reference.getSourceElementId()
        );

        assertEquals(
                MemberReferenceOrigin.CONSTRUCTOR,
                reference.getOrigin()
        );

        assertEquals(
                MemberReferenceKind.METHOD_CALL,
                reference.getKind()
        );

        assertEquals(
                Optional.of("school.Student#initialize()"),
                reference.getTargetMemberId()
        );
    }

    @Test
    void extractsMethodCallFromFieldInitializer()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private int grade = defaultGrade();

                    private int defaultGrade() {
                        return 15;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                "school.Student#grade",
                reference.getSourceElementId()
        );

        assertEquals(
                MemberReferenceOrigin.FIELD_INITIALIZER,
                reference.getOrigin()
        );

        assertEquals(
                Optional.of("school.Student#defaultGrade()"),
                reference.getTargetMemberId()
        );

        assertEquals(
                MemberReferenceKind.METHOD_CALL,
                reference.getKind()
        );
    }

    @Test
    void extractsFieldAccessFromFieldInitializer()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private int grade = 15;
                    private int initialGrade = grade;
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                "school.Student#initialGrade",
                reference.getSourceElementId()
        );

        assertEquals(
                MemberReferenceOrigin.FIELD_INITIALIZER,
                reference.getOrigin()
        );

        assertEquals(
                Optional.of("school.Student#grade"),
                reference.getTargetMemberId()
        );
    }

    @Test
    void extractsStaticInitializerReference()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private static int count;

                    static {
                        count = 10;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                "school.Student#<clinit>:0",
                reference.getSourceElementId()
        );

        assertEquals(
                MemberReferenceOrigin.STATIC_INITIALIZER,
                reference.getOrigin()
        );

        assertEquals(
                Optional.of("school.Student#count"),
                reference.getTargetMemberId()
        );

        assertEquals(
                MemberReferenceKind.FIELD_ACCESS,
                reference.getKind()
        );
    }

    @Test
    void extractsInstanceInitializerReference()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private int grade;

                    {
                        grade = 15;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                "school.Student#<instance-init>:0",
                reference.getSourceElementId()
        );

        assertEquals(
                MemberReferenceOrigin.INSTANCE_INITIALIZER,
                reference.getOrigin()
        );

        assertEquals(
                Optional.of("school.Student#grade"),
                reference.getTargetMemberId()
        );
    }

    @Test
    void assignsIndependentInitializerIndices()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {

                    private static int count;
                    private int grade;

                    static {
                        count = 1;
                    }

                    {
                        grade = 10;
                    }

                    static {
                        count = 2;
                    }

                    {
                        grade = 15;
                    }
                }
                """
        );

        ProjectModel result = analyze();

        assertEquals(4, result.getMemberReferences().size());

        Set<String> sourceIds = result.getMemberReferences()
                .stream()
                .map(MemberReference::getSourceElementId)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of(
                        "school.Student#<clinit>:0",
                        "school.Student#<clinit>:1",
                        "school.Student#<instance-init>:0",
                        "school.Student#<instance-init>:1"
                ),
                sourceIds
        );
    }

    @Test
    void ignoresCompilerGeneratedConstructorReferences()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {}
                """
        );

        ProjectModel result = analyze();

        assertTrue(result.getMemberReferences().isEmpty());

        assertTrue(
                result.getClasses().get(0)
                        .getMethods().isEmpty()
        );
    }

    private ProjectModel analyze() {
        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }
}