package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.codemetrics.model.*;
import org.codemetrics.api.HtmlReporter;
import org.codemetrics.reporting.HtmlReportGenerator;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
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
        AnalysisResult result = createAnalysisResult();

        Path destination = projectDir.resolve("report.html");
        AtomicBoolean called = new AtomicBoolean(false);

        HtmlReporter reporter = (analysis, path) -> {
            assertSame(result, analysis);
            assertEquals(destination, path);
            called.set(true);
        };

        CliRunner runner = new CliRunner(
                path -> new CliResult(
                        Optional.of(result), ExitCode.SUCCESS),
                System.out, reporter);

        assertEquals(0, runner.run(
                new String[]{projectDir.toString()}, destination));

        assertTrue(called.get());
    }

    @Test
    void returnsInternalErrorWhenReportingFails() {
        AnalysisResult result = createAnalysisResult();

        HtmlReporter reporter = (analysis, path) -> {
            throw new IOException("Cannot write report");
        };

        CliRunner runner = new CliRunner(
                path -> new CliResult(
                        Optional.of(result), ExitCode.SUCCESS),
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
                        Optional.empty(),
                        ExitCode.INCOMPLETE_ANALYSIS),
                System.out, reporter);

        assertEquals(4, runner.run(
                new String[]{projectDir.toString()},
                projectDir.resolve("report.html")));
    }

    @Test
    void rejectsReportRequestWithoutReporter() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        CliRunner runner = new CliRunner(
                path -> fail("Analysis should not be executed"),
                new PrintStream(output));

        assertEquals(3, runner.run(
                new String[]{projectDir.toString()},
                projectDir.resolve("report.html")));

        assertTrue(output.toString().contains(
                "No HTML reporter configured"));
    }

    @Test
    void generatesReportFromCommandLineOption() {
        AnalysisResult result = createAnalysisResult();

        Path destination = projectDir.resolve("report.html");
        AtomicBoolean called = new AtomicBoolean(false);

        HtmlReporter reporter = (analysis, path) -> {
            assertSame(result, analysis);
            assertEquals(destination, path);
            called.set(true);
        };

        CliRunner runner = new CliRunner(
                path -> new CliResult(
                        Optional.of(result), ExitCode.SUCCESS),
                System.out, reporter);

        int code = runner.run(new String[]{
                projectDir.toString(),
                "--html",
                destination.toString()
        });

        assertEquals(0, code);
        assertTrue(called.get());
    }

    @Test
    void rejectsHtmlOptionWithoutDestination() {
        CliRunner runner = new CliRunner(
                path -> fail("Analysis should not execute"));

        assertEquals(3, runner.run(new String[]{
                projectDir.toString(),
                "--html"
        }));
    }

    @Test
    void rejectsHtmlOptionWithoutReporter() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        CliRunner runner = new CliRunner(
                path -> fail("Analysis should not execute"),
                new PrintStream(output));

        assertEquals(3, runner.run(new String[]{
                projectDir.toString(),
                "--html",
                projectDir.resolve("report.html").toString()
        }));

        assertTrue(output.toString().contains(
                "No HTML reporter configured"));
    }

    @Test
    void generatesRealHtmlReport() throws IOException {
        AnalysisResult result = createAnalysisResult();

        Path destination = projectDir.resolve("report.html");

        CliRunner runner = new CliRunner(
                path -> new CliResult(
                        Optional.of(result), ExitCode.SUCCESS),
                System.out,
                new HtmlReportGenerator());

        int code = runner.run(new String[]{
                projectDir.toString(),
                "--html",
                destination.toString()
        });

        assertEquals(0, code);
        assertTrue(Files.isRegularFile(destination));

        String html = Files.readString(destination);

        assertTrue(html.contains(
        "<h1>Code Metrics &amp; UML Analyzer</h1>"));
        assertTrue(html.contains("<h2>Metrics</h2>"));
        assertTrue(html.contains("<h2>Package Cycles</h2>"));
    }

    private AnalysisResult createAnalysisResult() {
        ProjectModel project = new ProjectModel(
                projectDir, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());

        return new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(List.of(), List.of(), List.of()));
    }
}