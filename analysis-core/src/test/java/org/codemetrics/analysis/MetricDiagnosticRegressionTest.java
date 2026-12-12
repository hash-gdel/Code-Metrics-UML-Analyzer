package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.ProjectModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class MetricDiagnosticRegressionTest {

    @TempDir
    Path projectDir;

    @Test
    void handlesInterruptedSemanticAnalysis()
            throws IOException {

        MetricsReport report = calculate(
                "INCOMPLETE_ARCHITECTURE_CHECK",
                DiagnosticSeverity.ERROR
        );

        assertFalse(findMetric(report, MetricKind.CBO).isComplete());
        assertFalse(findMetric(report, MetricKind.DIT).isComplete());
        assertFalse(findMetric(report, MetricKind.NOC).isComplete());
    }

    @Test
    void preservesMetricsForArchitectureWarning()
            throws IOException {

        MetricsReport report = calculate(
                "INCOMPLETE_ARCHITECTURE_CHECK",
                DiagnosticSeverity.WARNING
        );

        assertTrue(findMetric(report, MetricKind.CBO).isComplete());
        assertTrue(findMetric(report, MetricKind.DIT).isComplete());
        assertTrue(findMetric(report, MetricKind.NOC).isComplete());
        assertTrue(findMetric(report, MetricKind.CC).isComplete());
    }

    @Test
    void marksClassComplexityIncompleteForMissingPositions()
            throws IOException {

        MetricsReport report = calculate(
                "MISSING_SOURCE_POSITION",
                DiagnosticSeverity.WARNING
        );

        MetricValue cc = findMetric(report, MetricKind.CC);

        assertEquals(1, cc.getValue().orElseThrow());
        assertFalse(cc.isComplete());
    }

    @Test
    void marksClassComplexityIncompleteForUnsupportedDeclarations()
            throws IOException {

        MetricsReport report = calculate(
                "UNSUPPORTED_CONSTRUCT",
                DiagnosticSeverity.WARNING
        );

        MetricValue cc = findMetric(report, MetricKind.CC);

        assertEquals(1, cc.getValue().orElseThrow());
        assertFalse(cc.isComplete());
    }

    private MetricsReport calculate(
            String code,
            DiagnosticSeverity severity
    ) throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                "class Example { void run() {} }"
        );

        ProjectModel original = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        List<AnalysisDiagnostic> diagnostics =
                new ArrayList<>(original.getDiagnostics());

        diagnostics.add(new AnalysisDiagnostic(
                code,
                severity,
                "Simulated extraction diagnostic",
                Optional.empty(),
                Optional.of("Example")
        ));

        ProjectModel project = new ProjectModel(
                original.getRootPath(),
                original.getSourceFiles(),
                original.getClasses(),
                original.getTypeReferences(),
                original.getMemberReferences(),
                original.getDependencies(),
                diagnostics
        );

        return new JavaMetricsEngine().calculate(project);
    }

    private MetricValue findMetric(
            MetricsReport report,
            MetricKind kind
    ) {
        return report.getValues().stream()
                .filter(metric -> metric.getKind() == kind)
                .filter(metric ->
                        metric.getElementId().equals("Example"))
                .findFirst()
                .orElseThrow();
    }
}
