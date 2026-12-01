package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.ProjectModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetricCompletenessTest {

    @TempDir
    Path projectDir;

    @Test
    void removesPendingMetricWarningForValidSource()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                "class Example { void run() {} }"
        );

        ProjectModel project = analyze();

        assertFalse(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("INCOMPLETE_METRIC")
                ));
    }

    @Test
    void marksUnsupportedUnicodeLocAsProvisional()
            throws IOException {

        Path file = projectDir.resolve("Escaped.java");

        String slash = "\\" + "u002f";

        Files.writeString(
                file,
                "class Escaped {\n"
                + slash + slash + " Comment\n"
                + "    void run() {}\n"
                + "}\n"
        );

        Path normalFile = projectDir.resolve("Normal.java");

        Files.writeString(
                normalFile,
                "class Normal { void run() {} }"
        );

        ProjectModel project = analyze();

        assertTrue(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("INCOMPLETE_METRIC")
                        && diagnostic.getAffectedElementId()
                                .filter(file.toString()::equals)
                                .isPresent()
                ));

        MetricsReport report =
                new JavaMetricsEngine().calculate(project);

        MetricValue loc = findMetric(
                report, MetricKind.LOC, file.toString()
        );

        assertFalse(loc.isComplete());
        assertTrue(loc.getValue().isPresent());

        assertFalse(findMetric(
                report, MetricKind.LOC, "Escaped"
        ).isComplete());

        assertTrue(findMetric(
                report, MetricKind.CC, "Escaped#run()"
        ).isComplete());

        assertTrue(findMetric(
                report, MetricKind.LOC, normalFile.toString()
        ).isComplete());
    }

    @Test
    void reportsUnknownCcForInvalidBodylessMethod()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Broken.java"),
                "class Broken { void run(); }"
        );

        ProjectModel project = analyze();

        assertTrue(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("INCOMPLETE_METRIC")
                        && diagnostic.getAffectedElementId()
                                .filter("Broken#run()"::equals)
                                .isPresent()
                ));

        MetricsReport report =
                new JavaMetricsEngine().calculate(project);

        MetricValue cc = findMetric(
                report, MetricKind.CC, "Broken#run()"
        );

        assertFalse(cc.isComplete());
        assertTrue(cc.getValue().isEmpty());
    }

    private ProjectModel analyze() {
        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private MetricValue findMetric(
            MetricsReport report,
            MetricKind kind,
            String elementId
    ) {
        return report.getValues().stream()
                .filter(metric -> metric.getKind() == kind)
                .filter(metric ->
                        metric.getElementId().equals(elementId)
                )
                .findFirst()
                .orElseThrow();
    }
}