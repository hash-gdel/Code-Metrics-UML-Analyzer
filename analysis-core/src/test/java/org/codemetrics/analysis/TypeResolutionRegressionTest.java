package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeResolutionRegressionTest {

    @TempDir
    Path tempDir;

    @Test
    void resolvesSuperclassFromExternalJar()
            throws IOException {

        Path projectDir = Files.createDirectories(
                tempDir.resolve("project")
        );

        Path libraryJar = createExternalLibrary();

        Files.writeString(
                projectDir.resolve("Student.java"),
                """
                package school;

                import external.Person;

                public class Student extends Person {}
                """
        );

        ProjectModel resolvedResult =
                new JavaProjectAnalyzer().analyze(
                        projectDir,
                        List.of(libraryJar)
                );

        TypeReference resolved = findInheritance(
                resolvedResult,
                "school.Student"
        );

        assertEquals(
                Optional.of("external.Person"),
                resolved.getResolvedTargetName()
        );

        assertEquals(
                1,
                resolvedResult.getClasses().size()
        );

        ProjectModel unresolvedResult =
                new JavaProjectAnalyzer().analyze(
                        projectDir,
                        List.of()
                );

        TypeReference unresolved = findInheritance(
                unresolvedResult,
                "school.Student"
        );

        assertTrue(
                unresolved.getResolvedTargetName().isEmpty()
        );

        assertTrue(unresolvedResult.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals("UNRESOLVED_TYPE")
                ));
    }

    @Test
    void resolvesGenericSuperclassIdentity()
            throws IOException {

        Files.writeString(
                tempDir.resolve("Student.java"),
                """
                package school;

                class Person<T> {}

                class Student extends Person<String> {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(tempDir, List.of());

        TypeReference reference = findInheritance(
                result,
                "school.Student"
        );

        assertEquals(
                "Person<String>",
                reference.getReferencedTypeName()
        );

        assertEquals(
                Optional.of("school.Person"),
                reference.getResolvedTargetName()
        );
    }

    @Test
    void doesNotResolveExcludedDuplicateSuperclass()
            throws IOException {

        Files.writeString(
                tempDir.resolve("First.java"),
                """
                package school;

                class Person {}
                """
        );

        Files.writeString(
                tempDir.resolve("Second.java"),
                """
                package school;

                class Person {}
                """
        );

        Files.writeString(
                tempDir.resolve("Student.java"),
                """
                package school;

                class Student extends Person {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(tempDir, List.of());

        TypeReference reference = findInheritance(
                result,
                "school.Student"
        );

        assertTrue(
                reference.getResolvedTargetName().isEmpty()
        );

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals(
                                "DUPLICATE_CLASS_IDENTIFIER"
                        )
                ));

        assertTrue(result.getDiagnostics().stream()
                .anyMatch(d ->
                        d.getCode().equals("UNRESOLVED_TYPE")
                ));
    }

    @Test
    void semanticAnalysisPreservesDeclaredMembers()
            throws IOException {

        Files.writeString(
                tempDir.resolve("Student.java"),
                """
                package school;

                class Person {}

                class Student extends Person {
                    private int grade;
                }
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(tempDir, List.of());

        ClassInfo student = result.getClasses().stream()
                .filter(c -> c.getQualifiedName()
                        .equals("school.Student"))
                .findFirst()
                .orElseThrow();

        assertEquals(1, student.getFields().size());

        assertEquals(
                "grade",
                student.getFields().get(0).getName()
        );

        assertTrue(student.getMethods().isEmpty());

        TypeReference reference = findInheritance(
                result,
                "school.Student"
        );

        assertEquals(
                Optional.of("school.Person"),
                reference.getResolvedTargetName()
        );
    }

    private TypeReference findInheritance(
            ProjectModel project,
            String sourceClassName
    ) {
        return project.getTypeReferences().stream()
                .filter(reference ->
                        reference.getSourceClassName()
                                .equals(sourceClassName)
                        && reference.getKind()
                                == TypeReferenceKind.EXTENDS
                )
                .findFirst()
                .orElseThrow();
    }

    private Path createExternalLibrary()
            throws IOException {

        Path sourceDirectory = Files.createDirectories(
                tempDir.resolve("library-source/external")
        );

        Path classesDirectory = Files.createDirectories(
                tempDir.resolve("library-classes")
        );

        Path sourceFile = sourceDirectory.resolve(
                "Person.java"
        );

        Files.writeString(
                sourceFile,
                """
                package external;

                public class Person {}
                """
        );

        JavaCompiler compiler =
                ToolProvider.getSystemJavaCompiler();

        assertNotNull(compiler);

        int compilationResult = compiler.run(
                null,
                null,
                null,
                "--release",
                "17",
                "-proc:none",
                "-d",
                classesDirectory.toString(),
                sourceFile.toString()
        );

        assertEquals(0, compilationResult);

        Path jarFile = tempDir.resolve("external.jar");

        try (JarOutputStream jar = new JarOutputStream(
                Files.newOutputStream(jarFile)
        )) {
            jar.putNextEntry(
                    new JarEntry("external/Person.class")
            );

            Files.copy(
                    classesDirectory.resolve(
                            "external/Person.class"
                    ),
                    jar
            );

            jar.closeEntry();
        }

        return jarFile;
    }
}