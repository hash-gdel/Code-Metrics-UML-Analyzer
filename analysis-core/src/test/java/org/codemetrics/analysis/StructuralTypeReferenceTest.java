package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StructuralTypeReferenceTest {

    @TempDir
    Path projectDir;

    @Test
    void extractsFieldTypeReference()
            throws IOException {

        Path peopleDirectory = Files.createDirectories(
                projectDir.resolve("people")
        );

        Path schoolDirectory = Files.createDirectories(
                projectDir.resolve("school")
        );

        Files.writeString(
                peopleDirectory.resolve("Person.java"),
                """
                package people;

                public class Person {}
                """
        );

        Files.writeString(
                schoolDirectory.resolve("Student.java"),
                """
                package school;

                import people.Person;

                public class Student {
                    private Person person;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getTypeReferences().size());

        TypeReference reference = findReference(
                result,
                "school.Student",
                TypeReferenceKind.FIELD_TYPE
        );

        assertEquals(
                "Person",
                reference.getReferencedTypeName()
        );

        assertEquals(
                Optional.of("people.Person"),
                reference.getResolvedTargetName()
        );

        assertEquals(
                6,
                reference.getLocation().getStartLine()
        );

        assertEquals(
                13,
                reference.getLocation().getStartColumn()
        );

        assertEquals(
                19,
                reference.getLocation().getEndColumn()
        );
    }

    @Test
    void extractsMethodParameterTypeReference()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Teacher {}

                class Student {
                    public void study(Teacher teacher) {}
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getTypeReferences().size());

        TypeReference reference = findReference(
                result,
                "school.Student",
                TypeReferenceKind.PARAMETER_TYPE
        );

        assertEquals(
                "Teacher",
                reference.getReferencedTypeName()
        );

        assertEquals(
                Optional.of("school.Teacher"),
                reference.getResolvedTargetName()
        );
    }

    @Test
    void extractsMethodReturnTypeReference()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Course {}

                class Student {
                    public Course getCourse() {
                        return null;
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getTypeReferences().size());

        TypeReference reference = findReference(
                result,
                "school.Student",
                TypeReferenceKind.RETURN_TYPE
        );

        assertEquals(
                "Course",
                reference.getReferencedTypeName()
        );

        assertEquals(
                Optional.of("school.Course"),
                reference.getResolvedTargetName()
        );
    }

    @Test
    void extractsConstructorParameterTypeReference()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Address {}

                class Student {
                    public Student(Address address) {}
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(1, result.getTypeReferences().size());

        TypeReference reference = findReference(
                result,
                "school.Student",
                TypeReferenceKind.PARAMETER_TYPE
        );

        assertEquals(
                Optional.of("school.Address"),
                reference.getResolvedTargetName()
        );
    }

    @Test
    void excludesPrimitiveAndVoidTypes()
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

                    public int getGrade() {
                        return grade;
                    }

                    public boolean isPassing() {
                        return grade >= 10;
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(result.getTypeReferences().isEmpty());

        assertTrue(result.getDiagnostics().stream()
                .noneMatch(d ->
                        d.getCode().equals("UNRESOLVED_TYPE")
                ));
    }

    @Test
    void excludesLocalVariableAndImportReferences()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import java.util.List;

                class Course {}

                class Student {
                    public void study() {
                        Course course = new Course();
                    }
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertTrue(result.getTypeReferences().isEmpty());
    }

    @Test
    void preservesUnresolvedFieldType()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student {
                    private MissingAddress address;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        TypeReference reference = findReference(
                result,
                "school.Student",
                TypeReferenceKind.FIELD_TYPE
        );

        assertEquals(
                "MissingAddress",
                reference.getReferencedTypeName()
        );

        assertTrue(
                reference.getResolvedTargetName().isEmpty()
        );

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals("UNRESOLVED_TYPE")
                        && d.getAffectedElementId().equals(
                                Optional.of("school.Student")
                        )
                ));
    }

    private TypeReference findReference(
            ProjectModel project,
            String sourceClassName,
            TypeReferenceKind kind
    ) {
        return project.getTypeReferences().stream()
                .filter(reference ->
                        reference.getSourceClassName()
                                .equals(sourceClassName)
                        && reference.getKind() == kind
                )
                .findFirst()
                .orElseThrow();
    }
}