package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.codemetrics.model.*;
import org.codemetrics.api.HtmlReporter;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.jupiter.api.Assertions.*;

class CliReportingTest {
    @TempDir
    Path projectDir;

    @Test
    void delegatesReportGeneration() {
        ProjectModel project = new ProjectModel(
                projectDir, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());
        AnalysisResult result = new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(List.of(), List.of(), List.of()));
        Path destination = projectDir.resolve("report.html");
        AtomicBoolean called = new AtomicBoolean(false);
        HtmlReporter reporter = (analysis, path) -> {
            assertSame(result, analysis);
            assertEquals(destination, path);
            called.set(true);
        };
        CliRunner runner = new CliRunner(
                path -> new CliResult(Optional.of(result), ExitCode.SUCCESS),
                System.out, reporter);
        assertEquals(0, runner.run(
                new String[]{projectDir.toString()}, destination));
        assertTrue(called.get());
    }
    @Test
    void returnsInternalErrorWhenReportingFails() {
        ProjectModel project = new ProjectModel(
                projectDir, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());
        AnalysisResult result = new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(List.of(), List.of(), List.of()));
        HtmlReporter reporter = (analysis, path) -> {
            throw new java.io.IOException("Cannot write report");
        };
        CliRunner runner = new CliRunner(
                path -> new CliResult(Optional.of(result), ExitCode.SUCCESS),
                System.out, reporter);
        assertEquals(5, runner.run(
                new String[]{projectDir.toString()},
                projectDir.resolve("report.html")));
    }

    @Test
    void skipsReportingWhenNoAnalysisResultExists() {
        HtmlReporter reporter = (analysis, path) -> fail();
        CliRunner runner = new CliRunner(
                path -> new CliResult(
                        Optional.empty(), ExitCode.INCOMPLETE_ANALYSIS),
                System.out, reporter);
        assertEquals(4, runner.run(
                new String[]{projectDir.toString()},
                projectDir.resolve("report.html")));
    }
    @Test
    void rejectsReportRequestWithoutReporter() {
        java.io.ByteArrayOutputStream output =
                new java.io.ByteArrayOutputStream();
        CliRunner runner = new CliRunner(
                path -> fail("Analysis should not be executed"),
                new java.io.PrintStream(output));
        assertEquals(3, runner.run(
                new String[]{projectDir.toString()},
                projectDir.resolve("report.html")));
        assertTrue(output.toString().contains("No HTML reporter configured"));
    }
}
