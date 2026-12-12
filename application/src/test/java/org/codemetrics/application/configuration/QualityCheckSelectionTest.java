package org.codemetrics.application.configuration;

import org.codemetrics.model.FindingSeverity;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class QualityCheckSelectionTest {

    @Test
    void acceptsCompleteConfiguration() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of(
                                "LONG_METHOD", 50.0,
                                "LONG_PARAMETER_LIST", 5.0),
                        Map.of());

        assertTrue(
                selection.getMissingOptionalChecks().isEmpty());

        assertEquals(50.0,
                selection.getThresholds().get("LONG_METHOD"));

        assertEquals(5.0,
                selection.getThresholds()
                        .get("LONG_PARAMETER_LIST"));
    }

    @Test
    void identifiesMissingOptionalChecks() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of("LONG_METHOD", 50.0),
                        Map.of());

        assertEquals(
                List.of("LONG_PARAMETER_LIST"),
                selection.getMissingOptionalChecks());
    }

    @Test
    void acceptsAllOptionalChecksBeingSkipped() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of(),
                        Map.of());

        assertEquals(
                List.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST"),
                selection.getMissingOptionalChecks());
    }

    @Test
    void usesWarningAsDefaultSeverity() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of("LONG_METHOD", 50.0),
                        Map.of());

        assertEquals(
                FindingSeverity.WARNING,
                selection.getSeverities().get("LONG_METHOD"));
    }

    @Test
    void preservesConfiguredSeverity() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of("LONG_METHOD", 50.0),
                        Map.of("LONG_METHOD",
                                FindingSeverity.ERROR));

        assertEquals(
                FindingSeverity.ERROR,
                selection.getSeverities().get("LONG_METHOD"));
    }

    @Test
    void rejectsMissingMandatoryThreshold() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new QualityCheckSelection(
                        Map.of(),
                        Map.of("LONG_METHOD",
                                FindingSeverity.ERROR)));
    }

    @Test
    void rejectsInvalidThresholds() {

        for (double value : List.of(
                -1.0,
                2.5,
                Double.NaN,
                Double.POSITIVE_INFINITY,
                (double) Integer.MAX_VALUE + 1)) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> new QualityCheckSelection(
                            Map.of("LONG_METHOD", value),
                            Map.of()));
        }
    }

    @Test
    void rejectsUnknownChecks() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new QualityCheckSelection(
                        Map.of("UNKNOWN_CHECK", 10.0),
                        Map.of()));

        assertThrows(
                IllegalArgumentException.class,
                () -> new QualityCheckSelection(
                        Map.of(),
                        Map.of("UNKNOWN_CHECK",
                                FindingSeverity.WARNING)));
    }

    @Test
    void protectsConfigurationFromModification() {

        Map<String, Double> thresholds = new HashMap<>();

        thresholds.put("LONG_METHOD", 50.0);

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        thresholds,
                        Map.of());

        thresholds.clear();

        assertEquals(50.0,
                selection.getThresholds().get("LONG_METHOD"));

        assertThrows(
                UnsupportedOperationException.class,
                () -> selection.getThresholds()
                        .put("LONG_METHOD", 100.0));

        assertThrows(
                UnsupportedOperationException.class,
                () -> selection.getSeverities()
                        .put("LONG_METHOD",
                                FindingSeverity.ERROR));
    }
}