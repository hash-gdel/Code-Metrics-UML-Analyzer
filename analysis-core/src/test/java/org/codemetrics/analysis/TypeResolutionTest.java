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

class TypeResolutionTest {

    @TempDir
    Path projectDir;

    @Test
    void resolvesSuperclassInSamePackage()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Person {}

                class Student extends Person {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        TypeReference reference = findReference(
                result,
                "school.Student",
                TypeReferenceKind.EXTENDS
        );

        assertEquals(
                "Person",
                reference.getReferencedTypeName()
        );

        assertEquals(
                Optional.of("school.Person"),
                reference.getResolvedTargetName()
        );
    }

    @Test
    void resolvesImportedSuperclassFromAnotherPackage()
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

                public class Student extends Person {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        TypeReference reference = findReference(
                result,
                "school.Student",
                TypeReferenceKind.EXTENDS
        );

        assertEquals(
                "Person",
                reference.getReferencedTypeName()
        );

        assertEquals(
                Optional.of("people.Person"),
                reference.getResolvedTargetName()
        );
    }

    @Test
    void resolvesInterfaceInheritanceAcrossPackages()
            throws IOException {

        Path peopleDirectory = Files.createDirectories(
                projectDir.resolve("people")
        );

        Path schoolDirectory = Files.createDirectories(
                projectDir.resolve("school")
        );

        Files.writeString(
                peopleDirectory.resolve("Learner.java"),
                """
                package people;

                public interface Learner {}
                """
        );

        Files.writeString(
                schoolDirectory.resolve("AdvancedLearner.java"),
                """
                package school;

                public interface AdvancedLearner
                        extends people.Learner {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        TypeReference reference = findReference(
                result,
                "school.AdvancedLearner",
                TypeReferenceKind.INTERFACE_EXTENDS
        );

        assertEquals(
                Optional.of("people.Learner"),
                reference.getResolvedTargetName()
        );
    }

    @Test
    void resolvesStandardLibraryInterface()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import java.io.Serializable;

                class Student implements Serializable {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        TypeReference reference = findReference(
                result,
                "school.Student",
                TypeReferenceKind.IMPLEMENTS
        );

        assertEquals(
                Optional.of("java.io.Serializable"),
                reference.getResolvedTargetName()
        );
    }

    @Test
    void preservesUnresolvedSuperclassAndReportsDiagnostic()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                class Student extends MissingPerson {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        TypeReference reference = findReference(
                result,
                "school.Student",
                TypeReferenceKind.EXTENDS
        );

        assertEquals(
                "MissingPerson",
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