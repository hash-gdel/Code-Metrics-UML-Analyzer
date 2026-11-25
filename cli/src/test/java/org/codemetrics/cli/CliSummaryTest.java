package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.codemetrics.model.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class CliSummaryTest {
    @TempDir
    Path projectDir;

    @Test
    void displaysAnalysisSummary() {
        ProjectModel project = new ProjectModel(
                projectDir, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());
        AnalysisResult result = new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(List.of(), List.of(), List.of()));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        CliRunner runner = new CliRunner(
                path -> new CliResult(Optional.of(result), ExitCode.SUCCESS),
                new PrintStream(output));
        assertEquals(0, runner.run(new String[]{projectDir.toString()}));
        assertTrue(output.toString().contains("Source files: 0"));
        assertTrue(output.toString().contains("Classes: 0"));
        assertTrue(output.toString().contains("Metrics: 0"));
        assertTrue(output.toString().contains("Quality findings: 0"));
        assertTrue(output.toString().contains("Package cycles: 0"));
    }

    @Test
    void displaysNonEmptyAnalysisSummary() {
        ProjectModel project = new ProjectModel(
                projectDir, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());
        MetricValue metric = new MetricValue(
                MetricKind.LOC, "Student", 20, true);
        QualityFinding finding = new QualityFinding(
                "LONG_METHOD",
                FindingSeverity.WARNING,
                "Method is too long",
                Optional.empty(),
                Optional.empty());
        AnalysisResult result = new AnalysisResult(
                project,
                new MetricsReport(List.of(metric)),
                new QualityReport(
                        List.of(finding),
                        List.of(List.of("model", "service")),
                        List.of()));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        CliRunner runner = new CliRunner(
                path -> new CliResult(
                        Optional.of(result),
                        ExitCode.QUALITY_LIMIT_EXCEEDED),
                new PrintStream(output));
        assertEquals(2, runner.run(new String[]{projectDir.toString()}));
        assertTrue(output.toString().contains("Metrics: 1"));
        assertTrue(output.toString().contains("Quality findings: 1"));
        assertTrue(output.toString().contains("Package cycles: 1"));
    }
}