package org.codemetrics.analysis;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.codemetrics.api.MetricsEngine;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.ProjectModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JavaMetricsEngineTest {

    @TempDir
    Path projectDir;

    @Test
    void calculatesFileClassAndMethodMetrics()
            throws IOException {

        Path file = projectDir.resolve("Example.java");

        Files.writeString(file, """
                package school;

                class Example {
                    // Constructor
                    Example(int n) {
                        if (n > 0) {
                            n--;
                        }
                    }

                    int run(int n) {
                        return n > 0 ? 1 : 0;
                    }
                }
                """);

        MetricsReport report = calculate();

        assertMetric(
                report, MetricKind.LOC,
                file.toString(), 11
        );

        assertMetric(
                report, MetricKind.LOC,
                "school.Example", 10
        );

        assertMetric(
                report, MetricKind.LOC,
                "school.Example#<init>(int)", 5
        );

        assertMetric(
                report, MetricKind.CC,
                "school.Example#<init>(int)", 2
        );

        assertMetric(
                report, MetricKind.LOC,
                "school.Example#run(int)", 3
        );

        assertMetric(
                report, MetricKind.CC,
                "school.Example#run(int)", 2
        );

        assertMetric(
                report, MetricKind.LCOM4,
                "school.Example", 1
        );

        assertEquals(11, report.getValues().size());
    }

    @Test
    void excludesCcForMethodsWithoutBodies()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                """
                abstract class Example {
                    abstract void study();

                    native void execute();

                    void run() {}
                }
                """
        );

        MetricsReport report = calculate();

        assertFalse(report.getValues().stream()
                .anyMatch(metric ->
                        metric.getKind() == MetricKind.CC
                        && metric.getElementId()
                                .equals("Example#study()")
                ));

        assertFalse(report.getValues().stream()
                .anyMatch(metric ->
                        metric.getKind() == MetricKind.CC
                        && metric.getElementId()
                                .equals("Example#execute()")
                ));

        assertMetric(
                report, MetricKind.CC,
                "Example#run()", 1
        );

        assertMetric(
                report, MetricKind.LOC,
                "Example#study()", 1
        );
    }

    @Test
    void handlesEmptyProject() {
        MetricsReport report = calculate();

        assertTrue(report.getValues().isEmpty());
    }

    @Test
    void doesNotInvalidateMetricsForUnresolvedTypes()
            throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                """
                class Example {
                    MissingType value;

                    void run(int n) {
                        if (n > 0) {
                            n++;
                        }
                    }
                }
                """
        );

        MetricsReport report = calculate();

        assertMetric(
                report, MetricKind.CC,
                "Example#run(int)", 2
        );

        assertMetric(
                report, MetricKind.LOC,
                "Example#run(int)", 5
        );
    }

    @Test
    void marksMetricsProvisionalAfterParsingErrors()
            throws IOException {

        Path file = projectDir.resolve("Broken.java");

        Files.writeString(file, """
                class Broken {
                    void run() {
                        int x = ;
                    }
                }
                """);

        MetricsReport report = calculate();

        MetricValue loc = findMetric(
                report, MetricKind.LOC, file.toString()
        );

        assertFalse(loc.isComplete());
        assertTrue(loc.getValue().isPresent());
    }

    private MetricsReport calculate() {
        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        MetricsEngine engine = new JavaMetricsEngine();

        return engine.calculate(project);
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

        assertEquals(
                expected,
                metric.getValue().orElseThrow()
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