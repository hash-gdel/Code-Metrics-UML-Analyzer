package org.codemetrics.analysis;

import org.codemetrics.model.MemberReference;
import org.codemetrics.model.MemberReferenceKind;
import org.codemetrics.model.MemberReferenceOrigin;
import org.codemetrics.model.ProjectModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MethodReferenceRegressionTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsInstanceMethodReference() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private void study() {}

                    Runnable task() {
                        return this::study;
                    }
                }
                """
        );

        MemberReference reference =
                referenceFrom("school.Student#task()");

        assertEquals(
                Optional.of("school.Student#study()"),
                reference.getTargetMemberId()
        );

        assertEquals(
                Optional.of("school.Student"),
                reference.getTargetOwnerClassName()
        );

        assertEquals(MemberReferenceKind.METHOD_REFERENCE, reference.getKind());
        assertEquals(MemberReferenceOrigin.METHOD, reference.getOrigin());
        assertEquals(7, reference.getLocation().getStartLine());
    }

    @Test
    void extractsPrivateConstructorReference() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import java.util.function.Supplier;

                class Student {
                    private Student() {}

                    static Supplier<Student> factory() {
                        return Student::new;
                    }
                }
                """
        );

        MemberReference reference =
                referenceFrom("school.Student#factory()");

        assertEquals(
                Optional.of("school.Student#<init>()"),
                reference.getTargetMemberId()
        );

        assertEquals(
                Optional.of("school.Student"),
                reference.getTargetOwnerClassName()
        );

        assertEquals(MemberReferenceKind.METHOD_REFERENCE, reference.getKind());
    }

    @Test
    void resolvesOverloadedMethodReference() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import java.util.function.IntConsumer;

                class Student {
                    private void study() {}
                    private void study(int hours) {}

                    IntConsumer task() {
                        return this::study;
                    }
                }
                """
        );

        MemberReference reference =
                referenceFrom("school.Student#task()");

        assertEquals(
                Optional.of("school.Student#study(int)"),
                reference.getTargetMemberId()
        );

        assertEquals(MemberReferenceKind.METHOD_REFERENCE, reference.getKind());
    }


    @Test
    void extractsStaticMethodReference() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private static void study() {}

                    Runnable task() {
                        return Student::study;
                    }
                }
                """
        );

        MemberReference reference =
                referenceFrom("school.Student#task()");

        assertEquals(
                Optional.of("school.Student#study()"),
                reference.getTargetMemberId()
        );

        assertEquals(MemberReferenceKind.METHOD_REFERENCE,
                reference.getKind());
    }

    @Test
    void resolvesExternalMethodReference() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import java.util.function.ToIntFunction;

                class Student {
                    ToIntFunction<String> task() {
                        return String::length;
                    }
                }
                """
        );

        MemberReference reference =
                referenceFrom("school.Student#task()");

        assertEquals(
                Optional.of("java.lang.String#length()"),
                reference.getTargetMemberId()
        );

        assertEquals(
                Optional.of("java.lang.String"),
                reference.getTargetOwnerClassName()
        );

        assertEquals(MemberReferenceKind.METHOD_REFERENCE,
                reference.getKind());
    }

    @Test
    void extractsReferenceFromFieldInitializer() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private void study() {}

                    private Runnable task = this::study;
                }
                """
        );

        MemberReference reference =
                referenceFrom("school.Student#task");

        assertEquals(
                Optional.of("school.Student#study()"),
                reference.getTargetMemberId()
        );

        assertEquals(MemberReferenceOrigin.FIELD_INITIALIZER,
                reference.getOrigin());

        assertEquals(MemberReferenceKind.METHOD_REFERENCE,
                reference.getKind());
    }

    @Test
    void reportsUnresolvedMethodReference() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    Runnable task() {
                        return this::missing;
                    }
                }
                """
        );

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(project.getMemberReferences().stream()
                .anyMatch(reference ->
                        reference.getKind()
                                == MemberReferenceKind.METHOD_REFERENCE
                        && reference.getTargetMemberId().isEmpty()));

        assertTrue(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode().equals("UNRESOLVED_MEMBER")));
    }

    @Test
    void ignoresArrayConstructorReference() throws IOException {
        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import java.util.function.IntFunction;

                class Student {
                    IntFunction<String[]> factory() {
                        return String[]::new;
                    }
                }
                """
        );

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(project.getMemberReferences().isEmpty());

        assertTrue(project.getDiagnostics().stream()
                .noneMatch(diagnostic ->
                        diagnostic.getCode().equals("UNRESOLVED_MEMBER")));
    }

    private MemberReference referenceFrom(String sourceId) {
        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        List<MemberReference> references = project.getMemberReferences()
                .stream()
                .filter(reference ->
                        reference.getSourceElementId().equals(sourceId))
                .toList();

        assertEquals(1, references.size());

        return references.get(0);
    }
}
