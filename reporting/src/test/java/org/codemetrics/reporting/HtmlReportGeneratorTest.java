package org.codemetrics.reporting;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HtmlReportGeneratorTest {

    private AnalysisResult fixture() {
        Path root = Path.of("sample-project");

        ClassInfo student = new ClassInfo(
                "model.Student", "model", TypeKind.CLASS,
                Set.of(Modifier.PUBLIC), Optional.empty(),
                List.of(), List.of(), List.of(),
                new SourceLocation(
                        root.resolve("Student.java"), 1, 1, 10, 1));

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "UNRESOLVED_TYPE",
                DiagnosticSeverity.WARNING,
                "Unknown type <Student>",
                Optional.empty(), Optional.empty());

        ProjectModel project = new ProjectModel(
                root, List.of(), List.of(student),
                List.of(), List.of(), List.of(),
                List.of(diagnostic));

        MetricsReport metrics = new MetricsReport(List.of(
                new MetricValue(MetricKind.LOC,
                        "model.Student", 10, true),
                new MetricValue(MetricKind.CBO,
                        "model.Student", null, false),
                new MetricValue(MetricKind.LCOM4,
                        "model.Student", 2, false)));

        QualityFinding finding = new QualityFinding(
                "FORBIDDEN_DEPENDENCY",
                FindingSeverity.ERROR,
                "Forbidden dependency detected",
                Optional.of("model.Student"),
                Optional.empty());

        QualityReport quality = new QualityReport(
                List.of(finding),
                List.of(List.of("model", "service")),
                List.of());

        return new AnalysisResult(project, metrics, quality);
    }

    private AnalysisResult withSkippedChecks(List<String> skipped) {
        AnalysisResult original = fixture();

        QualityReport quality = new QualityReport(
                original.getQuality().getFindings(),
                original.getQuality().getPackageCycles(),
                original.getQuality().getDiagnostics(),
                skipped);

        return new AnalysisResult(
                original.getProject(),
                original.getMetrics(),
                quality);
    }

    @Test
    void generatesHtmlReport() {
        String html = new HtmlReportGenerator().generate(fixture());

        assertTrue(html.contains("<html"));
        assertTrue(html.contains("sample-project"));
        assertTrue(html.contains("Classes"));
        assertTrue(html.contains("Metrics"));
        assertTrue(html.contains("Diagnostics"));
    }

    @Test
    void displaysClassNames() {
        String html = new HtmlReportGenerator().generate(fixture());

        assertTrue(html.contains("model.Student"));
    }

    @Test
    void displaysMetricValues() {
        String html = new HtmlReportGenerator().generate(fixture());

        assertTrue(html.contains("LOC"));
        assertTrue(html.contains(">10<"));
    }

    @Test
    void displaysUnavailableMetrics() {
        String html = new HtmlReportGenerator().generate(fixture());

        assertTrue(html.contains("CBO"));
        assertTrue(html.contains("Unavailable"));
    }

    @Test
    void displaysPartialMetrics() {
        String html = new HtmlReportGenerator().generate(fixture());

        assertTrue(html.contains("LCOM4"));
        assertTrue(html.contains("Partial"));
    }

    @Test
    void displaysPackageCycles() {
        String html = new HtmlReportGenerator().generate(fixture());

        assertTrue(html.contains("Package Cycles"));
        assertTrue(html.contains("service"));
    }

    @Test
    void displaysQualityFindings() {
        String html = new HtmlReportGenerator().generate(fixture());

        assertTrue(html.contains("FORBIDDEN_DEPENDENCY"));
        assertTrue(html.contains("Forbidden dependency detected"));
        assertTrue(html.contains("ERROR"));
    }

    @Test
    void displaysAndEscapesDiagnostics() {
        String html = new HtmlReportGenerator().generate(fixture());

        assertTrue(html.contains("UNRESOLVED_TYPE"));
        assertTrue(html.contains("WARNING"));
        assertTrue(html.contains("Unknown type &lt;Student&gt;"));
        assertFalse(html.contains("Unknown type <Student>"));
    }

    @Test
    void displaysSkippedChecks() {
        String html = new HtmlReportGenerator().generate(
                withSkippedChecks(List.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST")));

        assertTrue(html.contains("Skipped Checks"));
        assertTrue(html.contains("LONG_METHOD"));
        assertTrue(html.contains("LONG_PARAMETER_LIST"));
    }

    @Test
    void displaysEmptySkippedChecks() {
        String html = new HtmlReportGenerator().generate(
                withSkippedChecks(List.of()));

        assertTrue(html.contains("Skipped Checks"));
        assertTrue(html.contains("No skipped checks reported."));
    }

    @Test
    void escapesSkippedCheckNames() {
        String html = new HtmlReportGenerator().generate(
                withSkippedChecks(List.of("<test>")));

        assertTrue(html.contains("&lt;test&gt;"));
        assertFalse(html.contains("<test>"));
    }
}