package org.codemetrics.cli;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CliSkippedChecksTest {

    @TempDir
    Path projectDir;

    private AnalysisResult createResult(List<String> skipped) {

        ProjectModel project = new ProjectModel(
                projectDir,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of());

        MetricsReport metrics =
                new MetricsReport(List.of());

        QualityReport quality = new QualityReport(
                List.of(),
                List.of(),
                List.of(),
                skipped);

        return new AnalysisResult(
                project, metrics, quality);
    }

    @Test
    void displaysSkippedChecks() {

        AnalysisResult result = createResult(List.of(
                "LONG_METHOD",
                "LONG_PARAMETER_LIST"));

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        CliRunner runner = new CliRunner(
                path -> new CliResult(
                        Optional.of(result),
                        ExitCode.SUCCESS),
                new PrintStream(output));

        runner.run(new String[]{projectDir.toString()});

        String text = output.toString();

        assertTrue(text.contains("Skipped checks: 2"));
        assertTrue(text.contains("LONG_METHOD"));
        assertTrue(text.contains("LONG_PARAMETER_LIST"));
    }

    @Test
    void displaysZeroSkippedChecks() {

        AnalysisResult result = createResult(List.of());

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        CliRunner runner = new CliRunner(
                path -> new CliResult(
                        Optional.of(result),
                        ExitCode.SUCCESS),
                new PrintStream(output));

        runner.run(new String[]{projectDir.toString()});

        assertTrue(output.toString()
                .contains("Skipped checks: 0"));
    }

    @Test
    void preservesExitCodeWithOptionalSkippedChecks() {

        AnalysisResult result = createResult(
                List.of("LONG_METHOD"));

        CliRunner runner = new CliRunner(
                path -> new CliResult(
                        Optional.of(result),
                        ExitCode.SUCCESS));

        assertEquals(0,
                runner.run(new String[]{
                        projectDir.toString()
                }));
    }
}