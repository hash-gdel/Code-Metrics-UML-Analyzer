package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.ProjectModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class StructuralMetricsCompletenessTest {

    @TempDir
    Path projectDir;

    @Test
    void separatesNestedClassComplexity()
            throws IOException {

        MetricsReport report = calculate("""
                class Outer {

                    void run() {}

                    class Inner {
                        void study(int n) {
                            if (n > 0) {
                                n--;
                            }
                        }
                    }
                }
                """);

        assertMetric(report, MetricKind.CC, "Outer", 1);
        assertMetric(report, MetricKind.CC, "Outer.Inner", 2);
    }

    @Test
    void marksStructuralMetricsIncompleteAfterParseError()
            throws IOException {

        MetricsReport report = calculate("""
                class Broken {
                    void run() {
                        int x = ;
                    }
                }
                """);

        assertIncomplete(report, MetricKind.CBO, "Broken");
        assertIncomplete(report, MetricKind.DIT, "Broken");
        assertIncomplete(report, MetricKind.NOC, "Broken");
        assertIncomplete(report, MetricKind.CC, "Broken");
    }

    @Test
    void marksStructuralMetricsIncompleteAfterSemanticError()
            throws IOException {

        MetricsReport report = calculate("""
                class Broken {
                    int number = "text";
                }
                """);

        assertIncomplete(report, MetricKind.CBO, "Broken");
        assertIncomplete(report, MetricKind.DIT, "Broken");
        assertIncomplete(report, MetricKind.NOC, "Broken");
    }

    @Test
    void handlesInvalidCyclicInheritance()
            throws IOException {

        MetricsReport report = calculate("""
                class A extends B {}
                class B extends A {}
                """);

        assertIncomplete(report, MetricKind.DIT, "A");
        assertIncomplete(report, MetricKind.DIT, "B");
        assertIncomplete(report, MetricKind.NOC, "A");
        assertIncomplete(report, MetricKind.NOC, "B");
    }

    @Test
    void handlesUnresolvedAnonymousInheritance()
            throws IOException {

        MetricsReport report = calculate("""
                class Base {}

                class Example {
                    Base value = new Base() {};
                }
                """);

        assertIncomplete(report, MetricKind.NOC, "Base");

        MetricValue anonymousDit = report.getValues()
                .stream()
                .filter(metric ->
                        metric.getKind() == MetricKind.DIT)
                .filter(metric ->
                        metric.getElementId()
                                .contains("$anonymous@"))
                .findFirst()
                .orElseThrow();

        assertFalse(anonymousDit.isComplete());
    }

    private MetricsReport calculate(String source)
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                source
        );

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        return new JavaMetricsEngine().calculate(project);
    }

    private void assertMetric(
            MetricsReport report,
            MetricKind kind,
            String elementId,
            int expected
    ) {
        MetricValue metric = findMetric(
                report, kind, elementId
        );

        assertTrue(metric.isComplete());
        assertEquals(expected, metric.getValue().orElseThrow());
    }

    private void assertIncomplete(
            MetricsReport report,
            MetricKind kind,
            String elementId
    ) {
        assertFalse(
                findMetric(report, kind, elementId).isComplete()
        );
    }

    private MetricValue findMetric(
            MetricsReport report,
            MetricKind kind,
            String elementId
    ) {
        return report.getValues().stream()
                .filter(metric -> metric.getKind() == kind)
                .filter(metric -> metric.getElementId()
                        .equals(elementId))
                .findFirst()
                .orElseThrow();
    }
}
