package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExternalJarResourceTest {

    @TempDir
    Path tempDir;

    @Test
    void releasesExternalJarAfterAnalysis() throws IOException {

        Path source = tempDir.resolve("Person.java");
        Path classes = Files.createDirectory(
                tempDir.resolve("classes")
        );

        Files.writeString(source, """
                package external;

                public class Person {}
                """);

        JavaCompiler compiler =
                ToolProvider.getSystemJavaCompiler();

        assertNotNull(compiler);

        assertEquals(0, compiler.run(
                null,
                null,
                null,
                "--release", "17",
                "-proc:none",
                "-d", classes.toString(),
                source.toString()
        ));

        Path jarFile = tempDir.resolve("external.jar");

        try (JarOutputStream jar = new JarOutputStream(
                Files.newOutputStream(jarFile)
        )) {
            jar.putNextEntry(
                    new JarEntry("external/Person.class")
            );

            Files.copy(
                    classes.resolve("external/Person.class"),
                    jar
            );

            jar.closeEntry();
        }

        Path renamedJar = tempDir.resolve("library.jar");

        Files.move(jarFile, renamedJar);

        Path project = Files.createDirectory(
                tempDir.resolve("project")
        );

        Files.writeString(
                project.resolve("Student.java"),
                """
                package school;

                import external.Person;

                class Student extends Person {}
                """
        );

        ProjectModel result = new JavaProjectAnalyzer()
                .analyze(project, List.of(renamedJar));

        assertTrue(result.getTypeReferences().stream()
                .anyMatch(reference ->
                        reference.getResolvedTargetName()
                                .filter("external.Person"::equals)
                                .isPresent()
                ));

        assertDoesNotThrow(
                () -> Files.delete(renamedJar),
                "External JAR must be released after analysis"
        );

        assertFalse(Files.exists(renamedJar));
    }
}