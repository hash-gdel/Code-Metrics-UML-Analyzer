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
        "SUCCESS, 0",
        "ARCHITECTURE_VIOLATION, 1",
        "QUALITY_LIMIT_EXCEEDED, 2",
        "INVALID_CONFIGURATION, 3",
        "INCOMPLETE_ANALYSIS, 4",
        "INTERNAL_ERROR, 5"
    })
    void returnsExpectedExitCode(ExitCode outcome, int expected) {
        ProjectModel project = new ProjectModel(
                projectDir, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());
        AnalysisResult result = new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(List.of(), List.of(), List.of()));
        CliRunner runner = new CliRunner(
                path -> new CliResult(Optional.of(result), outcome));
        assertEquals(expected,
                runner.run(new String[]{projectDir.toString()}));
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
