package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.MemberReference;
import org.codemetrics.model.MemberReferenceKind;
import org.codemetrics.model.MemberReferenceOrigin;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MemberResolutionTest {

    @TempDir
    Path projectDir;

    @Test
    void resolvesExternalMethodIdentifiers()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {

                    String clean(String name) {
                        return name.trim();
                    }

                    int maximum() {
                        return Math.max(1, 2);
                    }
                }
                """
        );

        assertEquals(2, result.getMemberReferences().size());

        assertReference(
                result,
                "school.Student#clean(java.lang.String)",
                "java.lang.String#trim()",
                "java.lang.String",
                MemberReferenceKind.METHOD_CALL
        );

        assertReference(
                result,
                "school.Student#maximum()",
                "java.lang.Math#max(int,int)",
                "java.lang.Math",
                MemberReferenceKind.METHOD_CALL
        );

        assertNoUnresolvedMembers(result);
    }

    @Test
    void resolvesExternalFieldIdentifier()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {
                    int maximum() {
                        return Integer.MAX_VALUE;
                    }
                }
                """
        );

        assertEquals(1, result.getMemberReferences().size());

        assertReference(
                result,
                "school.Student#maximum()",
                "java.lang.Integer#MAX_VALUE",
                "java.lang.Integer",
                MemberReferenceKind.FIELD_ACCESS
        );

        assertNoUnresolvedMembers(result);
    }

    @Test
    void resolvesExplicitConstructorInvocation()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Person {
                    Person(int age) {}
                }

                class Student {
                    Person createPerson() {
                        return new Person(15);
                    }
                }
                """
        );

        assertEquals(1, result.getMemberReferences().size());

        assertReference(
                result,
                "school.Student#createPerson()",
                "school.Person#<init>(int)",
                "school.Person",
                MemberReferenceKind.METHOD_CALL
        );
    }

    @Test
    void resolvesConstructorDelegation()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Person {
                    Person(int age) {}
                }

                class Student extends Person {

                    Student() {
                        this(15);
                    }

                    Student(int age) {
                        super(age);
                    }
                }
                """
        );

        assertEquals(2, result.getMemberReferences().size());

        assertReference(
                result,
                "school.Student#<init>()",
                "school.Student#<init>(int)",
                "school.Student",
                MemberReferenceKind.METHOD_CALL
        );

        assertReference(
                result,
                "school.Student#<init>(int)",
                "school.Person#<init>(int)",
                "school.Person",
                MemberReferenceKind.METHOD_CALL
        );

        assertTrue(result.getMemberReferences().stream()
                .allMatch(reference ->
                        reference.getOrigin()
                                == MemberReferenceOrigin.CONSTRUCTOR
                ));
    }

    @Test
    void resolvesLocalClassMemberOwner()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {

                    void study() {
                        class Notes {
                            private int count;

                            int getCount() {
                                return count;
                            }
                        }
                    }
                }
                """
        );

        ClassInfo localClass = result.getClasses().stream()
                .filter(c ->
                        c.getQualifiedName().contains("$local.Notes@")
                )
                .findFirst()
                .orElseThrow();

        String className =
                localClass.getQualifiedName();

        assertReference(
                result,
                className + "#getCount()",
                className + "#count",
                className,
                MemberReferenceKind.FIELD_ACCESS
        );

        assertNoUnresolvedMembers(result);
    }

    @Test
    void preservesUnresolvedMethodCall()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {
                    void study() {
                        missingMethod();
                    }
                }
                """
        );

        assertEquals(1, result.getMemberReferences().size());

        MemberReference reference =
                result.getMemberReferences().get(0);

        assertEquals(
                MemberReferenceKind.METHOD_CALL,
                reference.getKind()
        );

        assertTrue(
                reference.getTargetMemberId().isEmpty()
        );

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals("UNRESOLVED_MEMBER")
                ));
    }

    @Test
    void preservesUnresolvedQualifiedFieldAccess()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {
                    int getGrade() {
                        return this.missingGrade;
                    }
                }
                """
        );

        assertTrue(result.getMemberReferences().stream()
                .anyMatch(reference ->
                        reference.getKind()
                                == MemberReferenceKind.FIELD_ACCESS
                        && reference.getSourceElementId().equals(
                                "school.Student#getGrade()"
                        )
                        && reference.getTargetMemberId().isEmpty()
                ));

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals("UNRESOLVED_MEMBER")
                ));
    }

    @Test
    void excludesImplicitSuperConstructorCall()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {
                    Student() {}
                }
                """
        );

        assertTrue(result.getMemberReferences().isEmpty());

        assertNoUnresolvedMembers(result);
    }

    private ProjectModel analyze(String source)
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                source
        );

        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private void assertReference(
            ProjectModel project,
            String sourceId,
            String targetId,
            String targetOwner,
            MemberReferenceKind kind
    ) {
        assertTrue(project.getMemberReferences().stream()
                .anyMatch(reference ->
                        reference.getSourceElementId()
                                .equals(sourceId)
                        && reference.getTargetMemberId().equals(
                                Optional.of(targetId)
                        )
                        && reference.getTargetOwnerClassName().equals(
                                Optional.of(targetOwner)
                        )
                        && reference.getKind() == kind
                ));
    }

    private void assertNoUnresolvedMembers(
            ProjectModel project
    ) {
        assertTrue(project.getDiagnostics().stream()
                .noneMatch(d ->
                        d.getCode().equals("UNRESOLVED_MEMBER")
                ));
    }
}