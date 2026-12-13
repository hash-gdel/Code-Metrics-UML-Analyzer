package org.codemetrics.analysis;

import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeReferenceKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnonymousClassCompletenessTest {

    @TempDir
    Path projectDir;

    @Test
    void resolvesAnonymousInterfaceImplementation()
            throws IOException {

        Files.writeString(projectDir.resolve("Example.java"), """
                class Example {
                    Runnable task() {
                        return new Runnable() {
                            @Override
                            public void run() {}
                        };
                    }
                }
                """);

        ProjectModel project = analyze();

        assertTrue(project.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getSourceClassName()
                                .contains("$anonymous@")
                        && reference.getKind()
                                == TypeReferenceKind.IMPLEMENTS
                        && reference.getResolvedTargetName()
                                .filter("java.lang.Runnable"::equals)
                                .isPresent()));

        var anonymous = project.getClasses().stream()
                .filter(c -> c.getQualifiedName().contains("$anonymous@"))
                .findFirst()
                .orElseThrow();

        assertTrue(anonymous.getSuperclassName().isEmpty());
        assertEquals(List.of("Runnable"), anonymous.getInterfaceNames());

        assertComplete(project);
    }

    @Test
    void resolvesAnonymousSuperclass()
            throws IOException {

        Files.writeString(projectDir.resolve("Example.java"), """
                class Base {}

                class Example {
                    Base create() {
                        return new Base() {};
                    }
                }
                """);

        ProjectModel project = analyze();

        assertTrue(project.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getSourceClassName()
                                .contains("$anonymous@")
                        && reference.getKind()
                                == TypeReferenceKind.EXTENDS
                        && reference.getResolvedTargetName()
                                .filter("Base"::equals)
                                .isPresent()));

        var anonymous = project.getClasses().stream()
                .filter(c -> c.getQualifiedName().contains("$anonymous@"))
                .findFirst()
                .orElseThrow();

        assertEquals("Base",
                anonymous.getSuperclassName().orElseThrow());
        assertTrue(anonymous.getInterfaceNames().isEmpty());

        assertComplete(project);
    }

    @Test
    void resolvesAnonymousGenericSuperclass()
            throws IOException {

        Files.writeString(projectDir.resolve("Example.java"), """
                import java.util.ArrayList;
                import java.util.List;

                class Example {
                    List<String> create() {
                        return new ArrayList<>() {};
                    }
                }
                """);

        ProjectModel project = analyze();

        assertTrue(project.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getSourceClassName()
                                .contains("$anonymous@")
                        && reference.getKind()
                                == TypeReferenceKind.EXTENDS
                        && reference.getResolvedTargetName()
                                .filter("java.util.ArrayList"::equals)
                                .isPresent()));

        var anonymous = project.getClasses().stream()
                .filter(c -> c.getQualifiedName().contains("$anonymous@"))
                .findFirst()
                .orElseThrow();

        assertTrue(anonymous.getSuperclassName().isPresent());

        assertComplete(project);
    }

    @Test
    void preservesDiagnosticsForUnknownAnonymousBaseType()
            throws IOException {

        Files.writeString(projectDir.resolve("Example.java"), """
                class Example {
                    Object create() {
                        return new MissingType() {};
                    }
                }
                """);

        ProjectModel project = analyze();

        assertTrue(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("UNRESOLVED_TYPE")));

        assertTrue(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("INCOMPLETE_ARCHITECTURE_CHECK")));
    }

    private ProjectModel analyze() {
        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private void assertComplete(ProjectModel project) {
        assertTrue(project.getDiagnostics().stream()
                .noneMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("UNRESOLVED_TYPE")
                        || diagnostic.getCode()
                                .equals("INCOMPLETE_ARCHITECTURE_CHECK")));
    }
}
