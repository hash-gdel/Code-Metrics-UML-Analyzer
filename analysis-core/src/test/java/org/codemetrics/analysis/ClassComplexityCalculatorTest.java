package org.codemetrics.analysis;

import java.util.List;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ClassComplexityCalculatorTest {

    @Test
    void sumsMethodAndConstructorComplexities() {

        MetricValue result = ClassComplexityCalculator.calculate(
                "Student",
                List.of(
                        new MetricValue(
                                MetricKind.CC,
                                "Student#<init>()", 1, true),
                        new MetricValue(
                                MetricKind.CC,
                                "Student#study()", 2, true),
                        new MetricValue(
                                MetricKind.CC,
                                "Student#register()", 3, true)
                )
        );

        assertEquals(MetricKind.CC, result.getKind());
        assertEquals("Student", result.getElementId());
        assertEquals(6, result.getValue().orElseThrow());
        assertTrue(result.isComplete());
    }

    @Test
    void handlesClassWithoutExecutableMethods() {

        MetricValue result = ClassComplexityCalculator.calculate(
                "Student", List.of()
        );

        assertEquals(0, result.getValue().orElseThrow());
        assertTrue(result.isComplete());
    }

    @Test
    void handlesMissingMethodComplexity() {

        MetricValue result = ClassComplexityCalculator.calculate(
                "Student",
                List.of(
                        new MetricValue(
                                MetricKind.CC,
                                "Student#study()", 2, true),
                        new MetricValue(
                                MetricKind.CC,
                                "Student#register()", null, false)
                )
        );

        assertEquals(2, result.getValue().orElseThrow());
        assertFalse(result.isComplete());
    }

    @Test
    void handlesProvisionalMethodComplexity() {

        MetricValue result = ClassComplexityCalculator.calculate(
                "Student",
                List.of(
                        new MetricValue(
                                MetricKind.CC,
                                "Student#study()", 2, true),
                        new MetricValue(
                                MetricKind.CC,
                                "Student#register()", 3, false)
                )
        );

        assertEquals(5, result.getValue().orElseThrow());
        assertFalse(result.isComplete());
    }

    @Test
    void handlesUnavailableComplexities() {

        MetricValue result = ClassComplexityCalculator.calculate(
                "Student",
                List.of(
                        new MetricValue(
                                MetricKind.CC,
                                "Student#study()", null, false)
                )
        );

        assertTrue(result.getValue().isEmpty());
        assertFalse(result.isComplete());
    }
}
