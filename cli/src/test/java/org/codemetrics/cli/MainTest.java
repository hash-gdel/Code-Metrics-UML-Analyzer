package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {

    @TempDir
    Path projectDir;

    private final ByteArrayOutputStream output =
            new ByteArrayOutputStream();

    @Test
    void analyzesRealProjectSuccessfully()
            throws IOException {

        writeSource("Example.java", """
                class Example {
                    void work() {}
                }
                """);

        assertEquals(0, run("--allow-skipped"));
        assertTrue(output.toString()
                .contains("Analysis summary"));
    }

    @Test
    void returnsArchitectureViolation()
            throws IOException {

        writeSource("ui/Dashboard.java", """
                package ui;
                import database.Repository;

                public class Dashboard {
                    private Repository repository;
                }
                """);

        writeSource("database/Repository.java", """
                package database;
                public class Repository {}
                """);

        Path rules = writeSource(
                "rules.txt",
                "forbid ui -> database");

        assertEquals(1, run(
                "--rules", rules.toString(),
                "--allow-skipped"));
    }

    @Test
    void returnsMandatoryQualityViolation()
            throws IOException {

        writeSource("Example.java", """
                class Example {
                    void work(int a, int b) {}
                }
                """);

        assertEquals(2, run(
                "--threshold", "LONG_PARAMETER_LIST=1",
                "--severity", "LONG_PARAMETER_LIST=ERROR",
                "--allow-skipped"));
    }

    @Test
    void warningDoesNotFailAnalysis()
            throws IOException {

        writeSource("Example.java", """
                class Example {
                    void work(int a, int b) {}
                }
                """);

        assertEquals(0, run(
                "--threshold", "LONG_PARAMETER_LIST=1",
                "--severity", "LONG_PARAMETER_LIST=WARNING",
                "--allow-skipped"));
    }

    @Test
    void rejectsInvalidRules()
            throws IOException {

        Path rules = writeSource(
                "rules.txt", "invalid rule");

        assertEquals(3, run(
                "--rules", rules.toString(),
                "--allow-skipped"));
    }

    @Test
    void rejectsMissingMandatoryThreshold() {

        assertEquals(3, run(
                "--severity", "LONG_METHOD=ERROR",
                "--allow-skipped"));
    }

    @Test
    void refusesUnconfirmedSkippedChecks() {
        assertEquals(3, run());
    }

    @Test
    void returnsIncompleteAnalysisForUnresolvedType()
            throws IOException {

        writeSource("Example.java", """
                class Example {
                    MissingType dependency;
                }
                """);

        assertEquals(4, run("--allow-skipped"));
    }

    @Test
    void generatesRealHtmlReport()
            throws IOException {

        writeSource("Example.java", """
                class Example {}
                """);

        Path report = projectDir.resolve("report.html");

        assertEquals(0, run(
                "--html", report.toString(),
                "--allow-skipped"));

        assertTrue(Files.exists(report));
        assertTrue(Files.readString(report)
                .contains("Example"));
    }

    @Test
    void returnsInvalidConfigurationForMissingPath() {

        assertEquals(3, Main.run(
                new String[]{},
                new PrintStream(output)));
    }

    @Test
    void returnsInvalidConfigurationForWrongPath() {

        assertEquals(3, Main.run(
                new String[]{
                        projectDir.resolve("missing")
                                .toString()
                },
                new PrintStream(output)));
    }

    private int run(String... options) {

        String[] args = new String[options.length + 1];

        args[0] = projectDir.toString();

        System.arraycopy(
                options, 0,
                args, 1,
                options.length);

        return Main.run(args, new PrintStream(output));
    }

    private Path writeSource(String name, String content)
            throws IOException {

        Path file = projectDir.resolve(name);

        Files.createDirectories(file.getParent());
        Files.writeString(file, content);

        return file;
    }
}