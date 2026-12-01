package org.codemetrics.application;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.QualityFinding;
import org.codemetrics.model.QualityReport;
import org.codemetrics.quality.LongMethodDetector;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetricAnalysisIntegrationTest {

    @TempDir
    Path projectDir;

    @Test
    void detectsLongMethodUsingExtractedLoc()
            throws IOException {

        Path file = projectDir.resolve("Example.java");

        Files.writeString(file, """
                class Example {
                    void longMethod() {
                        int x = 0;

                        // Increment value
                        x++;
                        x++;
                        x++;
                    }

                    void shortMethod() {
                        int y = 0;
                    }
                }
                """);

        ProjectModel project = analyze();

        MetricsReport metrics =
                new JavaMetricsEngine().calculate(project);

        assertMetric(
                metrics, MetricKind.LOC,
                "Example#longMethod()", 6
        );

        assertMetric(
                metrics, MetricKind.LOC,
                "Example#shortMethod()", 3
        );

        assertMetric(
                metrics, MetricKind.CC,
                "Example#longMethod()", 1
        );

        QualityReport report = new LongMethodDetector()
                .detect(
                        project,
                        metrics,
                        5,
                        FindingSeverity.WARNING
                );

        assertEquals(1, report.getFindings().size());

        QualityFinding finding =
                report.getFindings().get(0);

        assertEquals(
                "LONG_METHOD",
                finding.getFindingId()
        );

        assertEquals(
                "Example#longMethod()",
                finding.getElementId().orElseThrow()
        );

        assertEquals(
                file,
                finding.getLocation()
                        .orElseThrow()
                        .getFilePath()
        );

        assertTrue(report.getDiagnostics().isEmpty());
    }

    @Test
    void doesNotReportMethodExactlyAtThreshold()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                """
                class Example {
                    void run() {
                        int x = 0;
                        x++;
                    }
                }
                """
        );

        ProjectModel project = analyze();

        MetricsReport metrics =
                new JavaMetricsEngine().calculate(project);

        assertMetric(
                metrics, MetricKind.LOC,
                "Example#run()", 4
        );

        QualityReport report = new LongMethodDetector()
                .detect(
                        project,
                        metrics,
                        4,
                        FindingSeverity.WARNING
                );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());
    }

    @Test
    void detectsLongConstructors()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                """
                class Example {
                    Example(int n) {
                        if (n > 0) {
                            n--;
                        }
                    }
                }
                """
        );

        ProjectModel project = analyze();

        MetricsReport metrics =
                new JavaMetricsEngine().calculate(project);

        assertMetric(
                metrics, MetricKind.LOC,
                "Example#<init>(int)", 5
        );

        assertMetric(
                metrics, MetricKind.CC,
                "Example#<init>(int)", 2
        );

        QualityReport report = new LongMethodDetector()
                .detect(
                        project,
                        metrics,
                        4,
                        FindingSeverity.WARNING
                );

        assertEquals(1, report.getFindings().size());

        assertEquals(
                "Example#<init>(int)",
                report.getFindings().get(0)
                        .getElementId().orElseThrow()
        );
    }

    @Test
    void distinguishesOverloadedMethodMetrics()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                """
                class Example {
                    void run(int n) {
                        if (n > 0) {
                            n--;
                        }
                    }

                    void run(String text) {}
                }
                """
        );

        ProjectModel project = analyze();

        MetricsReport metrics =
                new JavaMetricsEngine().calculate(project);

        assertMetric(
                metrics, MetricKind.LOC,
                "Example#run(int)", 5
        );

        assertMetric(
                metrics, MetricKind.CC,
                "Example#run(int)", 2
        );

        assertMetric(
                metrics, MetricKind.LOC,
                "Example#run(java.lang.String)", 1
        );

        assertMetric(
                metrics, MetricKind.CC,
                "Example#run(java.lang.String)", 1
        );

        QualityReport report = new LongMethodDetector()
                .detect(
                        project,
                        metrics,
                        3,
                        FindingSeverity.WARNING
                );

        Set<String> affectedMethods =
                report.getFindings().stream()
                        .map(finding ->
                                finding.getElementId()
                                        .orElseThrow()
                        )
                        .collect(Collectors.toSet());

        assertEquals(
                Set.of("Example#run(int)"),
                affectedMethods
        );
    }

    @Test
    void rejectsIncompleteLocDuringQualityAnalysis()
            throws IOException {

        String slash = "\\" + "u002f";

        Files.writeString(
                projectDir.resolve("Example.java"),
                "class Example {\n"
                + "    void run() {\n"
                + "        " + slash + slash + " Comment\n"
                + "        int x = 0;\n"
                + "    }\n"
                + "}\n"
        );

        ProjectModel project = analyze();

        MetricsReport metrics =
                new JavaMetricsEngine().calculate(project);

        MetricValue loc = metrics.getValues().stream()
                .filter(metric ->
                        metric.getKind() == MetricKind.LOC
                )
                .filter(metric ->
                        metric.getElementId()
                                .equals("Example#run()")
                )
                .findFirst()
                .orElseThrow();

        assertFalse(loc.isComplete());

        QualityReport report = new LongMethodDetector()
                .detect(
                        project,
                        metrics,
                        2,
                        FindingSeverity.WARNING
                );

        assertTrue(report.getFindings().isEmpty());

        assertTrue(report.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("INCOMPLETE_METRIC")
                        && diagnostic.getSeverity()
                                == DiagnosticSeverity.ERROR
                        && diagnostic.getAffectedElementId()
                                .filter("Example#run()"::equals)
                                .isPresent()
                ));
    }

    private ProjectModel analyze() {
        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private void assertMetric(
            MetricsReport report,
            MetricKind kind,
            String elementId,
            int expected
    ) {
        List<MetricValue> matching =
                report.getValues().stream()
                        .filter(metric ->
                                metric.getKind() == kind
                        )
                        .filter(metric ->
                                metric.getElementId()
                                        .equals(elementId)
                        )
                        .toList();

        assertEquals(1, matching.size());

        MetricValue metric = matching.get(0);

        assertTrue(metric.isComplete());

        assertEquals(
                expected,
                metric.getValue().orElseThrow()
        );
    }
}
