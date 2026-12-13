package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.*;

class StandaloneJarIT {

    @TempDir
    Path tempDir;

    private final Path jar = Path.of(
            "target/cli-1.0-SNAPSHOT-standalone.jar"
    ).toAbsolutePath();

    @Test
    void containsExecutableEntryPoint() throws IOException {
        assertTrue(Files.isRegularFile(jar));

        try (JarFile archive = new JarFile(jar.toFile())) {
            assertEquals(
                    "org.codemetrics.cli.Main",
                    archive.getManifest()
                            .getMainAttributes()
                            .getValue("Main-Class")
            );
        }
    }

    @Test
    void containsRequiredRuntimeDependencies() throws IOException {
        try (JarFile archive = new JarFile(jar.toFile())) {

            assertNotNull(archive.getEntry(
                    "org/codemetrics/analysis/JavaProjectAnalyzer.class"));

            assertNotNull(archive.getEntry(
                    "org/codemetrics/application/AnalysisService.class"));

            assertNotNull(archive.getEntry(
                    "org/codemetrics/quality/DefaultQualityEngine.class"));

            assertNotNull(archive.getEntry(
                    "org/codemetrics/model/ProjectModel.class"));
        }
    }

    @Test
    void excludesJavaFxDependencies() throws IOException {
        try (JarFile archive = new JarFile(jar.toFile())) {
            assertFalse(archive.stream().anyMatch(entry ->
                    entry.getName().startsWith("javafx/")
                    || entry.getName().startsWith("com/sun/javafx/")));
        }
    }

    @Test
    void executesOutsideMavenWithInvalidArguments()
            throws IOException, InterruptedException {

        Path java = Path.of(
                System.getProperty("java.home"),
                "bin",
                System.getProperty("os.name").startsWith("Windows")
                        ? "java.exe" : "java"
        );

        Path output = tempDir.resolve("output.txt");

        ProcessBuilder builder = new ProcessBuilder(
                java.toString(), "-jar", jar.toString()
        );

        builder.directory(tempDir.toFile());
        builder.environment().remove("CLASSPATH");
        builder.redirectErrorStream(true);
        builder.redirectOutput(output.toFile());

        Process process = builder.start();

        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS),
                    "Standalone CLI did not terminate");

            assertEquals(3, process.exitValue(),
                    Files.readString(output));
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }
}
