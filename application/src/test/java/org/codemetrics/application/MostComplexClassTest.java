
package org.codemetrics.application;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MostComplexClassTest {

    @Test
    void selectsClassWithHighestComplexity() {

        MetricsReport report = new MetricsReport(List.of(
                new MetricValue(MetricKind.CC, "A", 5, true),
                new MetricValue(MetricKind.CC, "B", 12, true),
                new MetricValue(MetricKind.CC, "C", 8, true)
        ));

        var result = MostComplexClass.find(
                report, List.of("A", "B", "C"))
                .orElseThrow();

        assertEquals("B", result.getElementId());
        assertEquals(12, result.getValue().orElseThrow());
    }

    @Test
    void ignoresMethodMetricsAndOtherMetricKinds() {

        MetricsReport report = new MetricsReport(List.of(
                new MetricValue(MetricKind.CC, "A", 5, true),
                new MetricValue(MetricKind.CC, "B", 8, true),
                new MetricValue(MetricKind.CC, "A#run()", 50, true),
                new MetricValue(MetricKind.LOC, "A", 200, true)
        ));

        var result = MostComplexClass.find(
                report, List.of("A", "B"))
                .orElseThrow();

        assertEquals("B", result.getElementId());
    }

    @Test
    void ignoresIncompleteAndUnavailableMetrics() {

        MetricsReport report = new MetricsReport(List.of(
                new MetricValue(MetricKind.CC, "A", 100, false),
                new MetricValue(MetricKind.CC, "B", null, false),
                new MetricValue(MetricKind.CC, "C", 7, true)
        ));

        var result = MostComplexClass.find(
                report, List.of("A", "B", "C"))
                .orElseThrow();

        assertEquals("C", result.getElementId());
    }

    @Test
    void resolvesTiesDeterministically() {

        MetricsReport report = new MetricsReport(List.of(
                new MetricValue(MetricKind.CC, "B", 10, true),
                new MetricValue(MetricKind.CC, "A", 10, true)
        ));

        var result = MostComplexClass.find(
                report, List.of("A", "B"))
                .orElseThrow();

        assertEquals("A", result.getElementId());
    }

    @Test
    void returnsEmptyForMissingReliableMetrics() {

        MetricsReport report = new MetricsReport(List.of(
                new MetricValue(MetricKind.CC, "A", null, false),
                new MetricValue(MetricKind.CC, "B", 20, false)
        ));

        assertTrue(MostComplexClass.find(
                report, List.of("A", "B")).isEmpty());
    }

    @Test
    void handlesEmptyProject() {

        assertTrue(MostComplexClass.find(
                new MetricsReport(List.of()),
                List.of()).isEmpty());
    }

    @Test
    void acceptsZeroComplexity() {

        MetricsReport report = new MetricsReport(List.of(
                new MetricValue(MetricKind.CC, "A", 0, true)
        ));

        var result = MostComplexClass.find(
                report, List.of("A"))
                .orElseThrow();

        assertEquals(0, result.getValue().orElseThrow());
    }
}
