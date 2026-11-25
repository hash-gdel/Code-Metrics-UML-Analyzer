package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.codemetrics.model.*;
import static org.junit.jupiter.api.Assertions.*;

class CliRunnerTest {
    @TempDir
    Path projectDir;

    @ParameterizedTest
    @CsvSource({
            "SUCCESS, 0, Analysis completed successfully.",
            "ARCHITECTURE_VIOLATION, 1, Architecture rules violated.",
            "QUALITY_LIMIT_EXCEEDED, 2, Quality thresholds exceeded.",
            "INVALID_CONFIGURATION, 3, Invalid arguments or configuration.",
            "INCOMPLETE_ANALYSIS, 4, Analysis incomplete or unavailable.",
            "INTERNAL_ERROR, 5, Internal error."
    })
    void returnsExpectedExitCode(ExitCode outcome, int expected,
                                 String expectedMessage) {
        ProjectModel project = new ProjectModel(
                projectDir, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());
        AnalysisResult result = new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(List.of(), List.of(), List.of()));
        java.io.ByteArrayOutputStream output =
                new java.io.ByteArrayOutputStream();
        CliRunner runner = new CliRunner(
                path -> new CliResult(Optional.of(result), outcome),
                new java.io.PrintStream(output));
        assertEquals(expected,
                runner.run(new String[]{projectDir.toString()}));
        assertTrue(output.toString().contains(expectedMessage));
    }

    @Test
    void returnsConfigurationErrorForMissingPath() {
        CliRunner runner = new CliRunner(path -> fail());
        assertEquals(3, runner.run(new String[]{}));
    }

    @Test
    void returnsInternalErrorWhenAnalysisThrows() {
        CliRunner runner = new CliRunner(path -> {
            throw new IllegalStateException();
        });
        assertEquals(5,
                runner.run(new String[]{projectDir.toString()}));
    }
}
