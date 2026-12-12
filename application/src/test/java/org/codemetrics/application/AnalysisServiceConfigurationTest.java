package org.codemetrics.application;

import org.codemetrics.api.ProjectAnalyzer;
import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.quality.DefaultQualityEngine;
import org.codemetrics.model.FindingSeverity;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AnalysisServiceConfigurationTest {

    private final ProjectAnalyzer projectAnalyzer =
            (projectPath, classpathEntries) -> {
                fail("Parser must not run with invalid configuration");
                return null;
            };

    private final AnalysisService service = new AnalysisService(
            projectAnalyzer,
            new JavaMetricsEngine(),
            new DefaultQualityEngine()
    );

    @Test
    void rejectsUnknownThresholdBeforeParsing() {

        assertInvalidConfiguration(
                Map.of("LONG_METHD", 50.0),
                Map.of()
        );
    }

    @Test
    void rejectsUnknownSeverityBeforeParsing() {

        assertInvalidConfiguration(
                Map.of(),
                Map.of("LONG_METHD", FindingSeverity.ERROR)
        );
    }

    @Test
    void rejectsMissingMandatoryThresholdBeforeParsing() {

        assertInvalidConfiguration(
                Map.of(),
                Map.of("LONG_METHOD", FindingSeverity.ERROR)
        );
    }

    @Test
    void rejectsInvalidThresholdBeforeParsing() {

        assertInvalidConfiguration(
                Map.of("LONG_METHOD", -1.0),
                Map.of()
        );
    }

    @Test
    void rejectsNullThresholdValueBeforeParsing() {

        Map<String, Double> thresholds = new HashMap<>();

        thresholds.put("LONG_METHOD", null);

        assertInvalidConfiguration(
                thresholds,
                Map.of()
        );
    }

    @Test
    void rejectsNullSeverityValueBeforeParsing() {

        Map<String, FindingSeverity> severities =
                new HashMap<>();

        severities.put("LONG_METHOD", null);

        assertInvalidConfiguration(
                Map.of("LONG_METHOD", 50.0),
                severities
        );
    }

    @Test
    void rejectsNullThresholdMapBeforeParsing() {

        assertInvalidConfiguration(
                null,
                Map.of()
        );
    }

    @Test
    void rejectsNullSeverityMapBeforeParsing() {

        assertInvalidConfiguration(
                Map.of(),
                null
        );
    }

    private void assertInvalidConfiguration(
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.analyze(
                        Path.of("."),
                        List.of(),
                        List.of(),
                        thresholds,
                        severities
                )
        );
    }
}