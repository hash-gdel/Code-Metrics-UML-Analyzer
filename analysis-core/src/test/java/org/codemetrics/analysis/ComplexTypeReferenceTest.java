package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ComplexTypeReferenceTest {

    @TempDir
    Path projectDir;

    @Test
    void resolvesArrayComponentType()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Person {}

                class Student {
                    private Person[][] people;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(
                Set.of("school.Person"),
                resolvedTargets(
                        result,
                        TypeReferenceKind.FIELD_TYPE
                )
        );

        assertEquals(1, result.getTypeReferences().size());
    }

    @Test
    void excludesPrimitiveArrayTypes()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private int[] grades;

                    public int[] getGrades() {
                        return grades;
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(result.getTypeReferences().isEmpty());

        assertNoUnresolvedTypes(result);
    }

    @Test
    void resolvesGenericRawTypeAndArgument()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import java.util.List;

                class Person {}

                class Student {
                    private List<Person> people;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(
                Set.of(
                        "java.util.List",
                        "school.Person"
                ),
                resolvedTargets(
                        result,
                        TypeReferenceKind.FIELD_TYPE
                )
        );

        assertEquals(2, result.getTypeReferences().size());

        assertNoUnresolvedTypes(result);
    }

    @Test
    void resolvesNestedGenericTypesAndWildcardBounds()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import java.util.List;
                import java.util.Map;

                class Person {}

                class Student {
                    private Map<String, List<? extends Person>> people;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(
                Set.of(
                        "java.util.Map",
                        "java.lang.String",
                        "java.util.List",
                        "school.Person"
                ),
                resolvedTargets(
                        result,
                        TypeReferenceKind.FIELD_TYPE
                )
        );

        assertEquals(4, result.getTypeReferences().size());

        assertNoUnresolvedTypes(result);
    }

    @Test
    void excludesGenericTypeVariables()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student<T> {
                    private T value;

                    public T getValue() {
                        return value;
                    }

                    public void setValue(T value) {
                        this.value = value;
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(result.getTypeReferences().isEmpty());

        assertNoUnresolvedTypes(result);
    }

    @Test
    void resolvesVarargsComponentType()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Person {}

                class Student {
                    public void register(Person... people) {}
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(
                Set.of("school.Person"),
                resolvedTargets(
                        result,
                        TypeReferenceKind.PARAMETER_TYPE
                )
        );

        assertEquals(1, result.getTypeReferences().size());

        assertNoUnresolvedTypes(result);
    }

    @Test
    void resolvesGenericParameterAndReturnTypes()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import java.util.List;
                import java.util.Set;

                class Person {}

                class Student {
                    public Set<Person> register(
                            List<Person> people
                    ) {
                        return null;
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(
                Set.of(
                        "java.util.List",
                        "school.Person"
                ),
                resolvedTargets(
                        result,
                        TypeReferenceKind.PARAMETER_TYPE
                )
        );

        assertEquals(
                Set.of(
                        "java.util.Set",
                        "school.Person"
                ),
                resolvedTargets(
                        result,
                        TypeReferenceKind.RETURN_TYPE
                )
        );

        assertEquals(4, result.getTypeReferences().size());

        assertNoUnresolvedTypes(result);
    }

    @Test
    void preservesUnresolvedGenericArgument()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import java.util.List;

                class Student {
                    private List<MissingPerson> people;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(
                Set.of("java.util.List"),
                resolvedTargets(
                        result,
                        TypeReferenceKind.FIELD_TYPE
                )
        );

        assertTrue(result.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getReferencedTypeName()
                                .equals("MissingPerson")
                        && reference.getKind()
                                == TypeReferenceKind.FIELD_TYPE
                        && reference.getResolvedTargetName()
                                .isEmpty()
                ));

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals("UNRESOLVED_TYPE")
                ));
    }

    private Set<String> resolvedTargets(
            ProjectModel project,
            TypeReferenceKind kind
    ) {
        return project.getTypeReferences().stream()
                .filter(reference ->
                        reference.getKind() == kind
                )
                .map(TypeReference::getResolvedTargetName)
                .filter(name -> name.isPresent())
                .map(name -> name.get())
                .collect(Collectors.toSet());
    }

    private void assertNoUnresolvedTypes(ProjectModel project) {
        assertTrue(project.getDiagnostics().stream()
                .noneMatch(d ->
                        d.getCode().equals("UNRESOLVED_TYPE")
                ));
    }
}