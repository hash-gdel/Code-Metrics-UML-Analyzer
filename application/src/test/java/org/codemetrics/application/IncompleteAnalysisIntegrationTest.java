package org.codemetrics.application;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.analysis.JavaPlantUmlExporter;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.ProjectModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class IncompleteAnalysisIntegrationTest {

    @TempDir
    Path projectDir;

    @Test
    void preservesKnownResultsWithUnresolvedTypes()
            throws IOException {

        writeSource("core/Base.java", """
                package core;

                public class Base {}
                """);

        writeSource("ui/Dashboard.java", """
                package ui;

                import core.Base;

                public class Dashboard extends Base {
                    private MissingType value;

                    public void refresh() {}
                }
                """);

        ProjectModel project = analyze();

        MetricsReport report =
                new JavaMetricsEngine().calculate(project);

        MetricValue cbo = findMetric(
                report, MetricKind.CBO, "ui.Dashboard"
        );

        assertEquals(1, cbo.getValue().orElseThrow());
        assertFalse(cbo.isComplete());

        MetricValue dit = findMetric(
                report, MetricKind.DIT, "ui.Dashboard"
        );

        assertEquals(1, dit.getValue().orElseThrow());
        assertFalse(dit.isComplete());

        MetricValue cc = findMetric(
                report, MetricKind.CC,
                "ui.Dashboard#refresh()"
        );

        assertEquals(1, cc.getValue().orElseThrow());
        assertTrue(cc.isComplete());

        MetricValue lcom4 = findMetric(
                report, MetricKind.LCOM4, "ui.Dashboard"
        );

        assertEquals(1, lcom4.getValue().orElseThrow());
        assertFalse(lcom4.isComplete());

        assertTrue(hasDiagnostic(project, "UNRESOLVED_TYPE"));

        assertTrue(hasDiagnostic(
                project, "INCOMPLETE_ARCHITECTURE_CHECK"
        ));

        assertEquals(1, project.getDependencies().size());

        assertEquals(
                "ui",
                project.getDependencies().get(0)
                        .getSourcePackage()
        );

        assertEquals(
                "core",
                project.getDependencies().get(0)
                        .getTargetPackage()
        );

        String uml = new JavaPlantUmlExporter()
                .export(project, null);

        assertTrue(uml.contains("C0 <|-- C1"));

        assertFalse(uml.contains("class \"MissingType\""));
        assertFalse(uml.contains(" --> "));
    }

    @Test
    void handlesExternalInheritanceConsistently()
            throws IOException {

        writeSource("Example.java", """
                class Example
                        extends java.util.ArrayList<String> {}
                """);

        ProjectModel project = analyze();

        MetricsReport report =
                new JavaMetricsEngine().calculate(project);

        MetricValue dit = findMetric(
                report, MetricKind.DIT, "Example"
        );

        assertEquals(1, dit.getValue().orElseThrow());
        assertFalse(dit.isComplete());

        MetricValue cbo = findMetric(
                report, MetricKind.CBO, "Example"
        );

        assertEquals(2, cbo.getValue().orElseThrow());
        assertTrue(cbo.isComplete());

        String uml = new JavaPlantUmlExporter()
                .export(project, null);

        assertTrue(uml.contains("class \"Example\""));
        assertFalse(uml.contains("<|--"));
    }

    @Test
    void reportsIncompleteMetricsAfterParsingFailure()
            throws IOException {

        writeSource("Broken.java", """
                class Broken {

                    void run() {
                        int x = ;
                    }
                }
                """);

        ProjectModel project = analyze();

        MetricsReport report =
                new JavaMetricsEngine().calculate(project);

        assertTrue(hasDiagnostic(project, "PARSE_ERROR"));

        assertTrue(hasDiagnostic(
                project, "INCOMPLETE_ARCHITECTURE_CHECK"
        ));

        for (MetricKind kind : List.of(
                MetricKind.LOC,
                MetricKind.CC,
                MetricKind.CBO,
                MetricKind.DIT,
                MetricKind.NOC,
                MetricKind.LCOM4
        )) {
            assertFalse(
                    findMetric(report, kind, "Broken")
                            .isComplete()
            );
        }
    }

    private ProjectModel analyze() {
        return new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());
    }

    private boolean hasDiagnostic(
            ProjectModel project,
            String code
    ) {
        return project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode().equals(code));
    }

    private MetricValue findMetric(
            MetricsReport report,
            MetricKind kind,
            String elementId
    ) {
        List<MetricValue> matching = report.getValues()
                .stream()
                .filter(metric -> metric.getKind() == kind)
                .filter(metric -> metric.getElementId()
                        .equals(elementId))
                .toList();

        assertEquals(1, matching.size());

        return matching.get(0);
    }

    private void writeSource(
            String relativePath,
            String source
    ) throws IOException {

        Path file = projectDir.resolve(relativePath);

        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
    }
}
