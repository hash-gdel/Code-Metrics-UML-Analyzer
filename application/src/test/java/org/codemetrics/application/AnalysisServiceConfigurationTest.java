package org.codemetrics.application;

import org.codemetrics.api.ProjectAnalyzer;
import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.quality.DefaultQualityEngine;
import org.codemetrics.model.FindingSeverity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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

    @Test
    void rejectsMissingGodClassThresholdsBeforeParsing() {

        assertInvalidConfiguration(
                Map.of(),
                Map.of("GOD_CLASS", FindingSeverity.ERROR)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "GOD_CLASS_LOC",
            "GOD_CLASS_CC",
            "GOD_CLASS_CBO"
    })
    void rejectsPartialMandatoryGodClassBeforeParsing(
            String missingKey) {

        Map<String, Double> thresholds =
                completeGodClassThresholds();

        thresholds.remove(missingKey);

        assertInvalidConfiguration(
                thresholds,
                Map.of("GOD_CLASS", FindingSeverity.ERROR)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "GOD_CLASS_LOC",
            "GOD_CLASS_CC",
            "GOD_CLASS_CBO"
    })
    void rejectsInvalidGodClassThresholdBeforeParsing(
            String invalidKey) {

        Map<String, Double> thresholds =
                completeGodClassThresholds();

        thresholds.put(invalidKey, -1.0);

        assertInvalidConfiguration(
                thresholds,
                Map.of()
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "GOD_CLASS_LOC",
            "GOD_CLASS_CC",
            "GOD_CLASS_CBO"
    })
    void rejectsNullGodClassThresholdBeforeParsing(
            String invalidKey) {

        Map<String, Double> thresholds =
                completeGodClassThresholds();

        thresholds.put(invalidKey, null);

        assertInvalidConfiguration(
                thresholds,
                Map.of()
        );
    }

    @Test
    void rejectsNullGodClassSeverityBeforeParsing() {

        Map<String, FindingSeverity> severities =
                new HashMap<>();

        severities.put("GOD_CLASS", null);

        assertInvalidConfiguration(
                completeGodClassThresholds(),
                severities
        );
    }

    @Test
    void rejectsGodClassAsThresholdKeyBeforeParsing() {

        assertInvalidConfiguration(
                Map.of("GOD_CLASS", 100.0),
                Map.of()
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "GOD_CLASS_LOC",
            "GOD_CLASS_CC",
            "GOD_CLASS_CBO"
    })
    void rejectsGodClassThresholdKeysAsSeverityKeysBeforeParsing(
            String invalidKey) {

        assertInvalidConfiguration(
                completeGodClassThresholds(),
                Map.of(invalidKey, FindingSeverity.WARNING)
        );
    }

    private Map<String, Double> completeGodClassThresholds() {

        return new HashMap<>(
                Map.of(
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0
                )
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

    @Test
    void rejectsMissingMandatoryFeatureEnvyBeforeParsing() {

        assertInvalidConfiguration(
                Map.of(),
                Map.of("FEATURE_ENVY", FindingSeverity.ERROR)
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {
            -1.0, 1.5, Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY,
            2147483648.0
    })
    void rejectsInvalidFeatureEnvyBeforeParsing(double threshold) {

        assertInvalidConfiguration(
                Map.of("FEATURE_ENVY", threshold),
                Map.of()
        );
    }

    @Test
    void rejectsUnusedPrivateMembersThresholdBeforeParsing() {

        assertInvalidConfiguration(
                Map.of("UNUSED_PRIVATE_MEMBERS", 0.0),
                Map.of()
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS"
    })
    void rejectsNullReferenceSmellSeverityBeforeParsing(String key) {

        Map<String, FindingSeverity> severities = new HashMap<>();
        severities.put(key, null);

        assertInvalidConfiguration(Map.of(), severities);
    }

}
