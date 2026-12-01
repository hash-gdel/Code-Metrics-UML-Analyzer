package org.codemetrics.reporting;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HtmlReportWriterTest {

    @TempDir
    Path tempDir;

    private AnalysisResult fixture() {
        ProjectModel project = new ProjectModel(
                Path.of("sample-project"),
                List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of());

        return new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(
                        List.of(), List.of(), List.of()));
    }

    @Test
    void writesReportToSpecifiedPath() throws IOException {
        Path output = tempDir.resolve("report.html");

        new HtmlReportGenerator().write(fixture(), output);

        assertTrue(Files.exists(output));
        assertTrue(Files.readString(output).contains("Design Report"));
        assertTrue(Files.readString(output).contains("sample-project"));
    }

    @Test
    void handlesInvalidOutputPath() {
        assertThrows(IOException.class,
                () -> new HtmlReportGenerator().write(fixture(), tempDir));
    }
}