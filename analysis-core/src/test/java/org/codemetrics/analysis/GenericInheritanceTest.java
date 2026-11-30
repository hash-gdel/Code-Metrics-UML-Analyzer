package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GenericInheritanceTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsGenericSuperclassArgument()
            throws IOException {

        writeSource("base/Base.java", """
                package base;
                public class Base<T> {}
                """);

        writeSource("people/Person.java", """
                package people;
                public class Person {}
                """);

        writeSource("school/Student.java", """
                package school;

                import base.Base;
                import people.Person;

                class Student extends Base<Person> {}
                """);

        ProjectModel result = analyze();

        assertInheritance(
                result,
                "school.Student",
                "base.Base",
                TypeReferenceKind.EXTENDS
        );

        assertGenericArgument(
                result,
                "school.Student",
                "people.Person"
        );

        assertEquals(1, result.getTypeReferences().stream()
                .filter(r -> r.getSourceClassName()
                        .equals("school.Student"))
                .filter(this::isInheritance)
                .count());

        assertTrue(result.getDependencies().stream()
                .anyMatch(edge ->
                        edge.getSourcePackage().equals("school")
                        && edge.getTargetPackage().equals("people")
                ));
    }

    @Test
    void extractsImplementedInterfaceArgument()
            throws IOException {

        writeSource("school/Student.java", """
                package school;

                interface Repository<T> {}

                class Person {}

                class Student implements Repository<Person> {}
                """);

        ProjectModel result = analyze();

        assertInheritance(
                result,
                "school.Student",
                "school.Repository",
                TypeReferenceKind.IMPLEMENTS
        );

        assertGenericArgument(
                result,
                "school.Student",
                "school.Person"
        );
    }

    @Test
    void extractsExtendedInterfaceArgument()
            throws IOException {

        writeSource("school/Student.java", """
                package school;

                interface Repository<T> {}

                class Person {}

                interface StudentRepository
                        extends Repository<Person> {}
                """);

        ProjectModel result = analyze();

        assertInheritance(
                result,
                "school.StudentRepository",
                "school.Repository",
                TypeReferenceKind.INTERFACE_EXTENDS
        );

        assertGenericArgument(
                result,
                "school.StudentRepository",
                "school.Person"
        );
    }

    @Test
    void extractsNestedGenericInheritanceArguments()
            throws IOException {

        writeSource("school/Student.java", """
                package school;

                import java.util.List;

                class Base<T> {}

                class Person {}

                class Student
                        extends Base<List<? extends Person>> {}
                """);

        ProjectModel result = analyze();

        assertInheritance(
                result,
                "school.Student",
                "school.Base",
                TypeReferenceKind.EXTENDS
        );

        assertGenericArgument(
                result,
                "school.Student",
                "java.util.List"
        );

        assertGenericArgument(
                result,
                "school.Student",
                "school.Person"
        );
    }

    @Test
    void preservesUnresolvedInheritanceArgument()
            throws IOException {

        writeSource("school/Student.java", """
                package school;

                class Base<T> {}

                class Student extends Base<MissingPerson> {}
                """);

        ProjectModel result = analyze();

        assertTrue(result.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getSourceClassName()
                                .equals("school.Student")
                        && reference.getReferencedTypeName()
                                .equals("MissingPerson")
                        && reference.getResolvedTargetName()
                                .isEmpty()
                        && !isInheritance(reference)
                ));

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("UNRESOLVED_TYPE")
                ));
    }

    private void writeSource(
            String relativePath,
            String source
    ) throws IOException {

        Path file = projectDir.resolve(relativePath);

        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
    }

    private ProjectModel analyze() {
        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private boolean isInheritance(
            TypeReference reference
    ) {
        return reference.getKind()
                        == TypeReferenceKind.EXTENDS
                || reference.getKind()
                        == TypeReferenceKind.IMPLEMENTS
                || reference.getKind()
                        == TypeReferenceKind.INTERFACE_EXTENDS;
    }

    private void assertInheritance(
            ProjectModel project,
            String source,
            String target,
            TypeReferenceKind kind
    ) {
        assertTrue(project.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getSourceClassName()
                                .equals(source)
                        && reference.getResolvedTargetName()
                                .orElse("")
                                .equals(target)
                        && reference.getKind() == kind
                ));
    }

    private void assertGenericArgument(
            ProjectModel project,
            String source,
            String target
    ) {
        assertTrue(project.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getSourceClassName()
                                .equals(source)
                        && reference.getResolvedTargetName()
                                .orElse("")
                                .equals(target)
                        && !isInheritance(reference)
                ));
    }
}