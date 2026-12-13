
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
                                "LONG_PARAMETER_LIST", 5.0,
                                "GOD_CLASS_LOC", 100.0,
                                "GOD_CLASS_CC", 20.0,
                                "GOD_CLASS_CBO", 5.0,
                                "FEATURE_ENVY", 3.0,
                                "MAX_CLASS_CC", 30.0),
                        Map.of(
                                "LONG_METHOD", FindingSeverity.ERROR,
                                "UNUSED_PRIVATE_MEMBERS",
                                FindingSeverity.WARNING));

        assertTrue(selection.getMissingOptionalChecks().isEmpty());

        assertEquals(50.0,
                selection.getThresholds().get("LONG_METHOD"));

        assertEquals(FindingSeverity.ERROR,
                selection.getSeverities().get("LONG_METHOD"));
    }

    @Test
    void identifiesMissingOptionalChecks() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of("LONG_METHOD", 50.0),
                        Map.of());

        assertEquals(
                List.of(
                        "LONG_PARAMETER_LIST",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS",
                        "MAX_CLASS_CC"),
                selection.getMissingOptionalChecks());
    }

    @Test
    void acceptsAllOptionalChecksBeingSkipped() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of(), Map.of());

        assertEquals(
                List.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS",
                        "MAX_CLASS_CC"),
                selection.getMissingOptionalChecks());
    }

    @Test
    void usesWarningAsDefaultSeverity() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of(), Map.of());

        for (QualityCheckSelection.CheckDefinition check :
                QualityCheckSelection.supportedChecks()) {

            if (!check.thresholdKeys().isEmpty()) {
                assertEquals(
                        FindingSeverity.WARNING,
                        selection.getSeverities().get(check.id()));
            }
        }
    }

    @Test
    void preservesConfiguredSeverity() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of("LONG_METHOD", 50.0),
                        Map.of("LONG_METHOD", FindingSeverity.INFO));

        assertEquals(FindingSeverity.INFO,
                selection.getSeverities().get("LONG_METHOD"));
    }

    @Test
    void rejectsMissingMandatoryThreshold() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new QualityCheckSelection(
                        Map.of(),
                        Map.of("LONG_METHOD", FindingSeverity.ERROR)));
    }

    @Test
    void rejectsMissingMandatoryComplexityThreshold() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new QualityCheckSelection(
                        Map.of(),
                        Map.of("MAX_CLASS_CC", FindingSeverity.ERROR)));
    }

    @Test
    void rejectsInvalidThresholds() {

        for (double value : new double[]{
                -1.0,
                2.5,
                Double.NaN,
                Double.POSITIVE_INFINITY,
                (double) Integer.MAX_VALUE + 1
        }) {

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
                        Map.of("UNKNOWN_CHECK", FindingSeverity.WARNING)));
    }

    @Test
    void preservesImmutability() {

        Map<String, Double> thresholds = new HashMap<>();
        thresholds.put("LONG_METHOD", 50.0);

        Map<String, FindingSeverity> severities = new HashMap<>();
        severities.put("LONG_METHOD", FindingSeverity.ERROR);

        QualityCheckSelection selection =
                new QualityCheckSelection(thresholds, severities);

        thresholds.clear();
        severities.clear();

        assertEquals(50.0,
                selection.getThresholds().get("LONG_METHOD"));

        assertEquals(FindingSeverity.ERROR,
                selection.getSeverities().get("LONG_METHOD"));

        assertThrows(
                UnsupportedOperationException.class,
                () -> selection.getThresholds().clear());

        assertThrows(
                UnsupportedOperationException.class,
                () -> selection.getSeverities().clear());
    }

    @Test
    void supportsNewQualityChecks() {

        var ids = QualityCheckSelection.supportedChecks()
                .stream()
                .map(QualityCheckSelection.CheckDefinition::id)
                .toList();

        assertTrue(ids.contains("FEATURE_ENVY"));
        assertTrue(ids.contains("UNUSED_PRIVATE_MEMBERS"));
        assertTrue(ids.contains("MAX_CLASS_CC"));
    }

    @Test
    void doesNotAutomaticallyEnableUnusedPrivateMembers() {

        var selection = new QualityCheckSelection(
                Map.of(), Map.of());

        assertFalse(selection.getSeverities()
                .containsKey("UNUSED_PRIVATE_MEMBERS"));

        assertTrue(selection.getMissingOptionalChecks()
                .contains("UNUSED_PRIVATE_MEMBERS"));
    }

    @Test
    void enablesUnusedPrivateMembersWithoutThreshold() {

        var selection = new QualityCheckSelection(
                Map.of(),
                Map.of("UNUSED_PRIVATE_MEMBERS",
                        FindingSeverity.WARNING));

        assertEquals(FindingSeverity.WARNING,
                selection.getSeverities()
                        .get("UNUSED_PRIVATE_MEMBERS"));

        assertFalse(selection.getMissingOptionalChecks()
                .contains("UNUSED_PRIVATE_MEMBERS"));
    }
}
