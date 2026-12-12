package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {

    @TempDir
    Path projectDir;

    @Test
    void returnsIncompleteAnalysisWhenAnalyzerIsNotConnected() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        int code = Main.run(
                new String[]{projectDir.toString()},
                new PrintStream(output));

        assertEquals(4, code);
        assertTrue(output.toString().contains(
                "Analysis service is not connected"));
        assertFalse(output.toString().contains(
                "Analysis summary"));
    }

    @Test
    void returnsInvalidConfigurationForMissingPath() {
        assertEquals(3, Main.run(new String[]{}, System.out));
    }

    @Test
    void returnsInvalidConfigurationForWrongPath() {
        assertEquals(3, Main.run(
                new String[]{projectDir.resolve("missing").toString()},
                System.out));
    }

    @Test
    void acceptsHtmlOptionWithConfiguredReporter() {
        Path destination = projectDir.resolve("report.html");
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        int code = Main.run(
                new String[]{
                        projectDir.toString(),
                        "--html",
                        destination.toString()
                },
                new PrintStream(output));

        assertEquals(4, code);
        assertFalse(output.toString().contains(
                "No HTML reporter configured"));
        assertFalse(java.nio.file.Files.exists(destination));
    }
}
