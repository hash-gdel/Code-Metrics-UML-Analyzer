package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.MemberReferenceKind;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MemberIdentifierTest {

    @TempDir
    Path projectDir;

    @Test
    void normalizesOverloadedMethodIdentifiers()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {

                    void register(int grade) {}

                    void register(String name) {}

                    void study() {
                        register(15);
                        register("Alice");
                    }
                }
                """
        );

        assertEquals(
                Set.of(
                        "school.Student#register(int)",
                        "school.Student#register(java.lang.String)",
                        "school.Student#study()"
                ),
                methodIds(result)
        );

        assertCall(
                result,
                "school.Student#study()",
                "school.Student#register(int)"
        );

        assertCall(
                result,
                "school.Student#study()",
                "school.Student#register(java.lang.String)"
        );
    }

    @Test
    void usesErasedGenericParameterType()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                import java.util.List;

                class Person {}

                class Student {
                    void register(List<Person> people) {}
                }
                """
        );

        assertTrue(methodIds(result).contains(
                "school.Student#register(java.util.List)"
        ));
    }

    @Test
    void normalizesReferenceVarargs()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Person {}

                class Student {
                    void register(Person... people) {}
                }
                """
        );

        assertTrue(methodIds(result).contains(
                "school.Student#register(school.Person[])"
        ));
    }

    @Test
    void normalizesConstructorIdentifier()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {

                    private String name;

                    Student(String name) {
                        this.name = name;
                    }
                }
                """
        );

        String constructorId =
                "school.Student#<init>(java.lang.String)";

        assertTrue(
                methodIds(result).contains(constructorId)
        );

        assertTrue(result.getMemberReferences().stream()
                .anyMatch(reference ->
                        reference.getSourceElementId()
                                .equals(constructorId)
                        && reference.getTargetMemberId().equals(
                                Optional.of("school.Student#name")
                        )
                ));
    }

    @Test
    void usesErasureOfBoundedTypeVariable()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student<T extends Number> {
                    void register(T value) {}
                }
                """
        );

        assertTrue(methodIds(result).contains(
                "school.Student#register(java.lang.Number)"
        ));
    }

    @Test
    void preservesUnresolvedParameterRepresentation()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {
                    void register(MissingPerson person) {}
                }
                """
        );

        assertTrue(methodIds(result).contains(
                "school.Student#register(MissingPerson)"
        ));

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals("UNRESOLVED_TYPE")
                ));
    }

    @Test
    void preservesPrimitiveOverloadResolution()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {

                    void register(int value) {}

                    void register(double value) {}

                    void study() {
                        register(1);
                        register(1.5);
                    }
                }
                """
        );

        assertCall(
                result,
                "school.Student#study()",
                "school.Student#register(int)"
        );

        assertCall(
                result,
                "school.Student#study()",
                "school.Student#register(double)"
        );
    }

    @Test
    void normalizesEnclosingMethodOfLocalClass()
            throws IOException {

        ProjectModel result = analyze(
                """
                package school;

                class Student {

                    void study(String subject) {
                        class Notes {
                            int count;

                            int getCount() {
                                return count;
                            }
                        }
                    }
                }
                """
        );

        String prefix =
                "school.Student#study(java.lang.String)"
                + ".$local.Notes@";

        ClassInfo localClass = result.getClasses().stream()
                .filter(c ->
                        c.getQualifiedName().startsWith(prefix)
                )
                .findFirst()
                .orElse(null);

        assertTrue(localClass != null);

        String className = localClass.getQualifiedName();

        assertTrue(result.getMemberReferences().stream()
                .anyMatch(reference ->
                        reference.getSourceClassName()
                                .equals(className)
                        && reference.getSourceElementId()
                                .equals(className + "#getCount()")
                        && reference.getTargetMemberId().equals(
                                Optional.of(className + "#count")
                        )
                ));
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

    private Set<String> methodIds(ProjectModel project) {
        return project.getClasses().stream()
                .flatMap(c -> c.getMethods().stream())
                .map(MethodInfo::getId)
                .collect(Collectors.toSet());
    }

    private void assertCall(
            ProjectModel project,
            String sourceId,
            String targetId
    ) {
        assertTrue(project.getMemberReferences().stream()
                .anyMatch(reference ->
                        reference.getKind()
                                == MemberReferenceKind.METHOD_CALL
                        && reference.getSourceElementId()
                                .equals(sourceId)
                        && reference.getTargetMemberId().equals(
                                Optional.of(targetId)
                        )
                ));
    }
}