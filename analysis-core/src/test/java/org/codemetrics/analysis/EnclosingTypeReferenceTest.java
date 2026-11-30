package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeReferenceKind;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EnclosingTypeReferenceTest {

    @TempDir
    Path projectDir;

    @Test
    void resolvesParameterizedEnclosingType()
            throws IOException {

        writeSource("base/Outer.java", """
                package base;

                public class Outer<T> {
                    public class Inner {}
                }
                """);

        writeSource("people/Person.java", """
                package people;

                public class Person {}
                """);

        writeSource("school/Student.java", """
                package school;

                import base.Outer;
                import people.Person;

                class Student {
                    private Outer<Person>.Inner value;
                }
                """);

        ProjectModel result = analyze();

        assertEquals(
                Set.of(
                        "base.Outer.Inner",
                        "base.Outer",
                        "people.Person"
                ),
                targets(result, TypeReferenceKind.FIELD_TYPE)
        );

        assertTrue(result.getDependencies().stream()
                .anyMatch(edge ->
                        edge.getSourcePackage().equals("school")
                        && edge.getTargetPackage().equals("people")
                ));
    }

    @Test
    void resolvesArgumentsAcrossMultipleEnclosingTypes()
            throws IOException {

        writeSource("school/Student.java", """
                package school;

                class Person {}

                class Outer<T> {
                    class Middle {
                        class Inner<U> {}
                    }
                }

                class Student {
                    Outer<Person>.Middle.Inner<String> value;
                }
                """);

        ProjectModel result = analyze();

        assertEquals(
                Set.of(
                        "school.Outer.Middle.Inner",
                        "school.Outer",
                        "school.Person",
                        "java.lang.String"
                ),
                targets(result, TypeReferenceKind.FIELD_TYPE)
        );
    }

    @Test
    void doesNotCreateFalseInheritanceRelationships()
            throws IOException {

        writeSource("school/Student.java", """
                package school;

                class Person {}

                class Outer<T> {
                    class Inner {}
                }

                class Student extends Outer<Person>.Inner {

                    Student(Outer<Person> outer) {
                        outer.super();
                    }
                }
                """);

        ProjectModel result = analyze();

        assertEquals(
                Set.of("school.Outer.Inner"),
                targets(result, TypeReferenceKind.EXTENDS)
        );

        assertEquals(
                Set.of("school.Outer", "school.Person"),
                targets(
                        result,
                        TypeReferenceKind.GENERIC_ARGUMENT
                )
        );
    }

    @Test
    void reportsUnresolvedEnclosingArgument()
            throws IOException {

        writeSource("school/Student.java", """
                package school;

                class Outer<T> {
                    class Inner {}
                }

                class Student {
                    Outer<MissingPerson>.Inner value;
                }
                """);

        ProjectModel result = analyze();

        assertTrue(result.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getReferencedTypeName()
                                .equals("MissingPerson")
                        && reference.getResolvedTargetName()
                                .isEmpty()
                ));

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals("UNRESOLVED_TYPE")
                ));

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals(
                                "INCOMPLETE_ARCHITECTURE_CHECK"
                        )
                ));
    }

    private void writeSource(String path, String source)
            throws IOException {

        Path file = projectDir.resolve(path);

        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
    }

    private ProjectModel analyze() {
        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private Set<String> targets(
            ProjectModel project,
            TypeReferenceKind kind
    ) {
        return project.getTypeReferences().stream()
                .filter(reference ->
                        reference.getSourceClassName()
                                .equals("school.Student")
                        && reference.getKind() == kind
                )
                .flatMap(reference ->
                        reference.getResolvedTargetName().stream()
                )
                .collect(Collectors.toSet());
    }
}