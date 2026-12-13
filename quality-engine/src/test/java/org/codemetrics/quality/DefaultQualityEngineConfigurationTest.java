package org.codemetrics.quality;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DefaultQualityEngineConfigurationTest {

    private final DefaultQualityEngine engine =
            new DefaultQualityEngine();

    private final ProjectModel project =
            CodeSmellTestFixtures.projectWithClasses();

    private final MetricsReport metrics =
            new MetricsReport(List.of());

    @Test
    void rejectsUnknownThresholdKey() {

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of("LONG_METHD", 50.0),
                        Map.of()
                )
        );
    }

    @Test
    void rejectsUnknownSeverityKey() {

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of(),
                        Map.of("LONG_METHD", FindingSeverity.ERROR)
                )
        );
    }

    @Test
    void rejectsMissingThresholdForMandatoryLongMethod() {

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of(),
                        Map.of("LONG_METHOD", FindingSeverity.ERROR)
                )
        );
    }

    @Test
    void rejectsMissingThresholdForMandatoryLongParameterList() {

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of(),
                        Map.of(
                                "LONG_PARAMETER_LIST",
                                FindingSeverity.ERROR
                        )
                )
        );
    }

    @Test
    void rejectsNullSeverityForEnabledDetector() {

        Map<String, FindingSeverity> severities = new HashMap<>();
        severities.put("LONG_METHOD", null);

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of("LONG_METHOD", 50.0),
                        severities
                )
        );
    }

    @Test
    void rejectsNullSeverityForSkippedDetector() {

        Map<String, FindingSeverity> severities = new HashMap<>();
        severities.put("LONG_PARAMETER_LIST", null);

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of(),
                        severities
                )
        );
    }

    @Test
    void allowsMissingThresholdForOptionalCheck() {

        QualityReport report = engine.evaluate(
                project,
                metrics,
                List.of(),
                Map.of(),
                Map.of("LONG_METHOD", FindingSeverity.WARNING)
        );

        assertTrue(
                report.getSkippedChecks().contains("LONG_METHOD")
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());
    }

    @Test
    void acceptsMandatoryChecksWithValidThresholds() {

        QualityReport report = engine.evaluate(
                project,
                metrics,
                List.of(),
                Map.of(
                        "LONG_METHOD", 50.0,
                        "LONG_PARAMETER_LIST", 5.0,
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0
                ),
                Map.of(
                        "LONG_METHOD", FindingSeverity.ERROR,
                        "LONG_PARAMETER_LIST", FindingSeverity.ERROR,
                        "GOD_CLASS", FindingSeverity.ERROR
                )
        );

        assertEquals(List.of("FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"), report.getSkippedChecks());
        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());
    }

    @Test
    void rejectsNullThresholdMap() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        null,
                        Map.of()
                )
        );

        assertEquals(
                "Threshold configuration must not be null",
                exception.getMessage()
        );
    }

    @Test
    void rejectsNullSeverityMap() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of(),
                        null
                )
        );

        assertEquals(
                "Severity configuration must not be null",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @CsvSource({
            "false, false, false",
            "true, false, false",
            "false, true, false",
            "false, false, true",
            "true, true, false",
            "true, false, true",
            "false, true, true"
    })
    void skipsOptionalGodClassWithMissingThresholds(
            boolean loc,
            boolean cc,
            boolean cbo) {

        Map<String, Double> thresholds =
                godClassThresholds(loc, cc, cbo);

        for (Map<String, FindingSeverity> severities :
                List.of(
                        Map.<String, FindingSeverity>of(),
                        Map.of("GOD_CLASS", FindingSeverity.INFO),
                        Map.of("GOD_CLASS", FindingSeverity.WARNING)
                )) {

            QualityReport report = engine.evaluate(
                    project,
                    metrics,
                    List.of(),
                    thresholds,
                    severities
            );

            assertEquals(
                    List.of(
                            "LONG_METHOD",
                            "LONG_PARAMETER_LIST",
                            "GOD_CLASS", "FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"
                    ),
                    report.getSkippedChecks()
            );

            assertTrue(report.getFindings().isEmpty());
            assertTrue(report.getDiagnostics().isEmpty());
        }
    }

    @ParameterizedTest
    @CsvSource({
            "false, false, false",
            "true, false, false",
            "false, true, false",
            "false, false, true",
            "true, true, false",
            "true, false, true",
            "false, true, true"
    })
    void rejectsMandatoryGodClassWithMissingThresholds(
            boolean loc,
            boolean cc,
            boolean cbo) {

        Map<String, Double> thresholds =
                godClassThresholds(loc, cc, cbo);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        thresholds,
                        Map.of("GOD_CLASS", FindingSeverity.ERROR)
                )
        );

        assertTrue(exception.getMessage().contains("GOD_CLASS"));
    }

    @ParameterizedTest
    @EnumSource(FindingSeverity.class)
    void acceptsCompleteGodClassConfiguration(
            FindingSeverity severity) {

        QualityReport report = engine.evaluate(
                project,
                metrics,
                List.of(),
                godClassThresholds(true, true, true),
                Map.of("GOD_CLASS", severity)
        );

        assertEquals(
                List.of("LONG_METHOD", "LONG_PARAMETER_LIST", "FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"),
                report.getSkippedChecks()
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "GOD_CLASS_LOC",
            "GOD_CLASS_CC",
            "GOD_CLASS_CBO"
    })
    void rejectsNullGodClassThresholdValues(String key) {

        Map<String, Double> thresholds =
                godClassThresholds(true, true, true);

        thresholds.put(key, null);

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        thresholds,
                        Map.of()
                )
        );
    }

    @Test
    void rejectsGodClassAsThresholdKey() {

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of("GOD_CLASS", 100.0),
                        Map.of()
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "GOD_CLASS_LOC",
            "GOD_CLASS_CC",
            "GOD_CLASS_CBO"
    })
    void rejectsGodClassThresholdKeysAsSeverityKeys(String key) {

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        godClassThresholds(true, true, true),
                        Map.of(key, FindingSeverity.WARNING)
                )
        );
    }

    @Test
    void rejectsNullGodClassSeverity() {

        Map<String, FindingSeverity> severities =
                new HashMap<>();

        severities.put("GOD_CLASS", null);

        for (Map<String, Double> thresholds :
                List.of(
                        godClassThresholds(true, true, true),
                        godClassThresholds(false, false, false)
                )) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> engine.evaluate(
                            project,
                            metrics,
                            List.of(),
                            thresholds,
                            severities
                    )
            );
        }
    }

    @Test
    void rejectsNullThresholdKey() {

        Map<String, Double> thresholds = new HashMap<>();
        thresholds.put(null, 100.0);

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        thresholds,
                        Map.of()
                )
        );
    }

    @Test
    void rejectsNullSeverityKey() {

        Map<String, FindingSeverity> severities = new HashMap<>();
        severities.put(null, FindingSeverity.WARNING);

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of(),
                        severities
                )
        );
    }

    private Map<String, Double> godClassThresholds(
            boolean loc,
            boolean cc,
            boolean cbo) {

        Map<String, Double> thresholds = new HashMap<>();

        if (loc) {
            thresholds.put("GOD_CLASS_LOC", 100.0);
        }

        if (cc) {
            thresholds.put("GOD_CLASS_CC", 20.0);
        }

        if (cbo) {
            thresholds.put("GOD_CLASS_CBO", 5.0);
        }

        return thresholds;
    }

    @Test
    void rejectsMissingMandatoryFeatureEnvyThreshold() {

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of(),
                        Map.of("FEATURE_ENVY", FindingSeverity.ERROR)
                )
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {
            -1.0, 1.5, Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY,
            2147483648.0
    })
    void rejectsInvalidFeatureEnvyThreshold(double threshold) {

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of("FEATURE_ENVY", threshold),
                        Map.of()
                )
        );
    }

    @ParameterizedTest
    @EnumSource(FindingSeverity.class)
    void enablesUnusedPrivateMembersWithoutThreshold(
            FindingSeverity severity) {

        QualityReport report = engine.evaluate(
                project,
                metrics,
                List.of(),
                Map.of(),
                Map.of("UNUSED_PRIVATE_MEMBERS", severity)
        );

        assertFalse(report.getSkippedChecks()
                .contains("UNUSED_PRIVATE_MEMBERS"));

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());
    }

    @Test
    void rejectsNumericalThresholdForUnusedPrivateMembers() {

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project,
                        metrics,
                        List.of(),
                        Map.of("UNUSED_PRIVATE_MEMBERS", 0.0),
                        Map.of()
                )
        );
    }

    @Test
    void skipsOptionalFeatureEnvyWithoutThreshold() {

        QualityReport report = engine.evaluate(
                project,
                metrics,
                List.of(),
                Map.of(),
                Map.of("FEATURE_ENVY", FindingSeverity.WARNING)
        );

        assertTrue(report.getSkippedChecks()
                .contains("FEATURE_ENVY"));
    }

    @Test
    void acceptsFeatureEnvyThresholdWithoutExplicitSeverity() {

        QualityReport report = engine.evaluate(
                project,
                metrics,
                List.of(),
                Map.of("FEATURE_ENVY", 0.0),
                Map.of()
        );

        assertFalse(report.getSkippedChecks()
                .contains("FEATURE_ENVY"));
    }

    @Test
    void rejectsNullFeatureEnvyThreshold() {

        Map<String, Double> thresholds = new HashMap<>();
        thresholds.put("FEATURE_ENVY", null);

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project, metrics, List.of(),
                        thresholds, Map.of()
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS"
    })
    void rejectsNullReferenceSmellSeverity(String key) {

        Map<String, FindingSeverity> severities = new HashMap<>();
        severities.put(key, null);

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.evaluate(
                        project, metrics, List.of(),
                        Map.of(), severities
                )
        );
    }

}
