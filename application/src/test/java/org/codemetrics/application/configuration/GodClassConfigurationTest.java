
package org.codemetrics.application.configuration;

import org.codemetrics.model.FindingSeverity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GodClassConfigurationTest {

    @Test
    void reportsAllUnconfiguredChecks() {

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
    void acceptsCompleteGodClassConfiguration() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of(
                                "GOD_CLASS_LOC", 100.0,
                                "GOD_CLASS_CC", 20.0,
                                "GOD_CLASS_CBO", 5.0),
                        Map.of(
                                "GOD_CLASS",
                                FindingSeverity.ERROR));

        assertFalse(
                selection.getMissingOptionalChecks()
                        .contains("GOD_CLASS"));

        assertEquals(
                FindingSeverity.ERROR,
                selection.getSeverities()
                        .get("GOD_CLASS"));
    }

    @Test
    void skipsPartiallyConfiguredOptionalGodClass() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of("GOD_CLASS_LOC", 100.0),
                        Map.of());

        assertTrue(
                selection.getMissingOptionalChecks()
                        .contains("GOD_CLASS"));
    }

    @Test
    void rejectsIncompleteMandatoryGodClass() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new QualityCheckSelection(
                        Map.of("GOD_CLASS_LOC", 100.0),
                        Map.of(
                                "GOD_CLASS",
                                FindingSeverity.ERROR)));
    }

    @Test
    void usesWarningAsDefaultSeverity() {

        QualityCheckSelection selection =
                new QualityCheckSelection(
                        Map.of(), Map.of());

        assertEquals(
                FindingSeverity.WARNING,
                selection.getSeverities()
                        .get("GOD_CLASS"));
    }
}
