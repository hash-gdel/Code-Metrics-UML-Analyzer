package org.codemetrics.quality;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;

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
                        "LONG_PARAMETER_LIST", 5.0
                ),
                Map.of(
                        "LONG_METHOD", FindingSeverity.ERROR,
                        "LONG_PARAMETER_LIST", FindingSeverity.ERROR
                )
        );

        assertTrue(report.getSkippedChecks().isEmpty());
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
}