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

class ExtendedMetricsIntegrationTest {

    @TempDir
    Path projectDir;

    @Test
    void calculatesCombinedClassMetrics() throws IOException {

        MetricsReport report = calculate("""
                class Person {}
                class Course {}

                class Student extends Person {

                    Course course;

                    Student() {}

                    void study(int n) {
                        if (n > 0) {
                            n--;
                        }
                    }
                }

                class GraduateStudent extends Student {}
                """);

        assertMetric(report, MetricKind.CBO, "Student", 2);
        assertMetric(report, MetricKind.CC, "Student", 3);
        assertMetric(report, MetricKind.DIT, "Student", 1);
        assertMetric(report, MetricKind.NOC, "Student", 1);

        assertMetric(report, MetricKind.NOC, "Person", 1);
        assertMetric(report, MetricKind.DIT, "GraduateStudent", 2);
        assertMetric(report, MetricKind.NOC, "GraduateStudent", 0);

        assertMetric(report, MetricKind.CC, "Student#<init>()", 1);
        assertMetric(report, MetricKind.CC, "Student#study(int)", 2);
    }

    @Test
    void excludesBodylessMethodsFromClassComplexity()
            throws IOException {

        MetricsReport report = calculate("""
                abstract class Example {
                    abstract void study();
                    native void execute();
                    void run() {}
                }
                """);

        assertMetric(report, MetricKind.CC, "Example", 1);
    }

    @Test
    void handlesClassWithoutExecutableMethods()
            throws IOException {

        MetricsReport report = calculate("""
                class Example {}
                """);

        assertMetric(report, MetricKind.CC, "Example", 0);
        assertMetric(report, MetricKind.CBO, "Example", 0);
        assertMetric(report, MetricKind.DIT, "Example", 0);
        assertMetric(report, MetricKind.NOC, "Example", 0);
    }

    @Test
    void preservesIncompleteCoupling() throws IOException {

        MetricsReport report = calculate("""
                class Course {}

                class Student {
                    Course course;
                    MissingType value;
                }
                """);

        MetricValue cbo = findMetric(
                report, MetricKind.CBO, "Student"
        );

        assertEquals(1, cbo.getValue().orElseThrow());
        assertFalse(cbo.isComplete());
    }

    @Test
    void excludesInheritanceMetricsForInterfaces()
            throws IOException {

        MetricsReport report = calculate("""
                interface Learner {}
                interface AdvancedLearner extends Learner {}
                class Student implements Learner {}
                """);

        assertFalse(report.getValues().stream()
                .anyMatch(metric ->
                        (metric.getKind() == MetricKind.DIT
                        || metric.getKind() == MetricKind.NOC)
                        && metric.getElementId().equals("Learner")
                ));

        assertMetric(report, MetricKind.DIT, "Student", 0);
        assertMetric(report, MetricKind.NOC, "Student", 0);
    }

    @Test
    void preservesUnknownClassComplexity()
            throws IOException {

        MetricsReport report = calculate("""
                class Broken {
                    void run();
                }
                """);

        MetricValue cc = findMetric(
                report, MetricKind.CC, "Broken"
        );

        assertFalse(cc.isComplete());
        assertTrue(cc.getValue().isEmpty());
    }

    @Test
    void includesLcom4InMetricsReport() throws IOException {
        MetricsReport report = calculate("""
                class Example {
                    int value;

                    void first() {
                        value++;
                    }

                    int second() {
                        return value;
                    }

                    void third() {}
                }
                """);

        assertMetric(report, MetricKind.LCOM4, "Example", 2);
    }

    @Test
    void returnsZeroLcom4WithoutEligibleMethods()
            throws IOException {

        MetricsReport report = calculate("""
                class Example {
                    Example() {}
                    static void work() {}
                }
                """);

        assertMetric(report, MetricKind.LCOM4, "Example", 0);
    }

    @Test
    void preservesIncompleteLcom4() throws IOException {

        MetricsReport report = calculate("""
                class Example {
                    void first() {
                        missingMethod();
                    }

                    void second() {}
                }
                """);

        MetricValue lcom4 = findMetric(
                report, MetricKind.LCOM4, "Example"
        );

        assertFalse(lcom4.isComplete());
        assertEquals(2, lcom4.getValue().orElseThrow());
    }

    @Test
    void marksLcom4IncompleteForInvalidBodylessMethod()
            throws IOException {

        MetricsReport report = calculate("""
                class Broken {
                    void run();
                }
                """);

        MetricValue lcom4 = findMetric(
                report, MetricKind.LCOM4, "Broken"
        );

        assertFalse(lcom4.isComplete());
    }

    @Test
    void marksLcom4IncompleteAfterParsingError()
            throws IOException {

        MetricsReport report = calculate("""
                class Broken {
                    void first() {
                        int value = ;
                    }

                    void second() {}
                }
                """);

        MetricValue lcom4 = findMetric(
                report, MetricKind.LCOM4, "Broken"
        );

        assertFalse(lcom4.isComplete());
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
        MetricValue metric = findMetric(report, kind, elementId);

        assertTrue(metric.isComplete());
        assertEquals(expected, metric.getValue().orElseThrow());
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
