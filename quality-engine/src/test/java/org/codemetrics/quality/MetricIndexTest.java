package org.codemetrics.quality;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.MetricsReport;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MetricIndexTest {

    private static final String ELEMENT = "example.Example";

    @ParameterizedTest
    @EnumSource(MetricKind.class)
    void retrievesCompleteMetric(MetricKind kind) {

        MetricIndex index = indexOf(
                metric(kind, ELEMENT, 10, true)
        );

        assertEquals(
                10,
                index.findCompleteValue(ELEMENT, kind).orElseThrow()
        );

        assertEquals(
                10,
                index.findValidValue(ELEMENT, kind).orElseThrow()
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, Integer.MAX_VALUE})
    void acceptsValidBoundaries(int value) {

        MetricIndex index = indexOf(
                metric(MetricKind.CC, ELEMENT, value, true)
        );

        assertEquals(
                value,
                index.findValidValue(
                        ELEMENT, MetricKind.CC
                ).orElseThrow()
        );
    }

    @Test
    void distinguishesMetricKinds() {

        MetricIndex index = indexOf(
                metric(MetricKind.LOC, ELEMENT, 100, true),
                metric(MetricKind.CC, ELEMENT, 20, true),
                metric(MetricKind.CBO, ELEMENT, 5, true)
        );

        assertEquals(
                100,
                index.findValidValue(ELEMENT, MetricKind.LOC).orElseThrow()
        );

        assertEquals(
                20,
                index.findValidValue(ELEMENT, MetricKind.CC).orElseThrow()
        );

        assertEquals(
                5,
                index.findValidValue(ELEMENT, MetricKind.CBO).orElseThrow()
        );
    }

    @Test
    void distinguishesElementIdentifiers() {

        String methodId = ELEMENT + "#execute()";

        MetricIndex index = indexOf(
                metric(MetricKind.CC, ELEMENT, 50, true),
                metric(MetricKind.CC, methodId, 5, true)
        );

        assertEquals(
                50,
                index.findValidValue(ELEMENT, MetricKind.CC).orElseThrow()
        );

        assertEquals(
                5,
                index.findValidValue(methodId, MetricKind.CC).orElseThrow()
        );
    }

    @Test
    void rejectsMissingMetric() {

        MetricIndex index = indexOf();

        assertMissing(index, ELEMENT, MetricKind.LOC);
    }

    @Test
    void rejectsMissingMetricKind() {

        MetricIndex index = indexOf(
                metric(MetricKind.LOC, ELEMENT, 20, true)
        );

        assertMissing(index, ELEMENT, MetricKind.CC);
    }

    @Test
    void rejectsMissingElement() {

        MetricIndex index = indexOf(
                metric(MetricKind.LOC, "example.Other", 20, true)
        );

        assertMissing(index, ELEMENT, MetricKind.LOC);
    }

    @Test
    void rejectsIdenticalDuplicates() {

        MetricIndex index = indexOf(
                metric(MetricKind.CC, ELEMENT, 10, true),
                metric(MetricKind.CC, ELEMENT, 10, true)
        );

        assertMissing(index, ELEMENT, MetricKind.CC);
    }

    @Test
    void rejectsConflictingDuplicates() {

        MetricIndex index = indexOf(
                metric(MetricKind.CC, ELEMENT, 10, true),
                metric(MetricKind.CC, ELEMENT, 20, true)
        );

        assertMissing(index, ELEMENT, MetricKind.CC);
    }

    @Test
    void rejectsCompleteAndIncompleteDuplicates() {

        MetricIndex index = indexOf(
                metric(MetricKind.CC, ELEMENT, 10, true),
                metric(MetricKind.CC, ELEMENT, null, false)
        );

        assertMissing(index, ELEMENT, MetricKind.CC);
    }

    @Test
    void rejectsIncompleteKnownValue() {

        MetricIndex index = indexOf(
                metric(MetricKind.CC, ELEMENT, 20, false)
        );

        assertMissing(index, ELEMENT, MetricKind.CC);
    }

    @Test
    void rejectsIncompleteUnknownValue() {

        MetricIndex index = indexOf(
                metric(MetricKind.CC, ELEMENT, null, false)
        );

        assertMissing(index, ELEMENT, MetricKind.CC);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    void distinguishesCompleteAndValidNegativeValues(int value) {

        MetricIndex index = indexOf(
                metric(MetricKind.LOC, ELEMENT, value, true)
        );

        assertEquals(
                value,
                index.findCompleteValue(
                        ELEMENT, MetricKind.LOC
                ).orElseThrow()
        );

        assertTrue(
                index.findValidValue(
                        ELEMENT, MetricKind.LOC
                ).isEmpty()
        );
    }

    @Test
    void invalidMetricDoesNotAffectIndependentMetric() {

        MetricIndex index = indexOf(
                metric(MetricKind.CC, ELEMENT, null, false),
                metric(MetricKind.LOC, ELEMENT, 100, true)
        );

        assertMissing(index, ELEMENT, MetricKind.CC);

        assertEquals(
                100,
                index.findValidValue(
                        ELEMENT, MetricKind.LOC
                ).orElseThrow()
        );
    }

    @Test
    void rejectsNullReport() {

        assertThrows(
                NullPointerException.class,
                () -> new MetricIndex(null)
        );
    }

    private MetricIndex indexOf(MetricValue... metrics) {

        return new MetricIndex(
                new MetricsReport(List.of(metrics))
        );
    }

    private MetricValue metric(
            MetricKind kind,
            String elementId,
            Integer value,
            boolean complete) {

        return new MetricValue(
                kind, elementId, value, complete
        );
    }

    private void assertMissing(
            MetricIndex index,
            String elementId,
            MetricKind kind) {

        assertTrue(
                index.findCompleteValue(elementId, kind).isEmpty()
        );

        assertTrue(
                index.findValidValue(elementId, kind).isEmpty()
        );
    }
}