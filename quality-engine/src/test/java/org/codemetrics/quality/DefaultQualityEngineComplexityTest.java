package org.codemetrics.quality;

import org.codemetrics.model.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.codemetrics.quality.CodeSmellTestFixtures.*;

class DefaultQualityEngineComplexityTest {

    private static final String CHECK = "MAX_CLASS_CC";

    private static final String CLASS_ID = "example.Example";

    private final DefaultQualityEngine engine =
            new DefaultQualityEngine();

    private final SourceLocation location =
            new SourceLocation(
                    Path.of("Example.java"),
                    1, 1, 100, 2
            );

    private final ProjectModel project =
            projectWithClasses(
                    createClass(CLASS_ID, location)
            );

    @ParameterizedTest
    @CsvSource({
            "49, 50, false",
            "50, 50, false",
            "51, 50, true",
            "0, 0, false",
            "1, 0, true"
    })
    void integratesComplexityThreshold(
            int complexity,
            int threshold,
            boolean expectedFinding) {

        QualityReport report = evaluate(
                metrics(complexity, true),
                Map.of(CHECK, (double) threshold),
                Map.of(CHECK, FindingSeverity.ERROR)
        );

        assertEquals(
                expectedFinding ? 1 : 0,
                report.getFindings().size()
        );

        assertTrue(report.getDiagnostics().isEmpty());

        assertFalse(
                report.getSkippedChecks().contains(CHECK)
        );
    }

    @Test
    void usesDefaultWarningSeverity() {

        QualityReport report = evaluate(
                metrics(70, true),
                Map.of(CHECK, 50.0),
                Map.of()
        );

        assertEquals(1, report.getFindings().size());

        assertEquals(
                FindingSeverity.WARNING,
                report.getFindings().get(0).getSeverity()
        );
    }

    @ParameterizedTest
    @EnumSource(FindingSeverity.class)
    void preservesConfiguredSeverity(
            FindingSeverity severity) {

        QualityReport report = evaluate(
                metrics(70, true),
                Map.of(CHECK, 50.0),
                Map.of(CHECK, severity)
        );

        assertEquals(1, report.getFindings().size());

        QualityFinding finding =
                report.getFindings().get(0);

        assertEquals(CHECK, finding.getFindingId());
        assertEquals(severity, finding.getSeverity());

        assertEquals(
                CLASS_ID,
                finding.getElementId().orElseThrow()
        );
    }

    @Test
    void runsIndependentlyOfGodClassDetection() {

        QualityReport report = evaluate(
                metrics(100, true),
                Map.of(CHECK, 50.0),
                Map.of(CHECK, FindingSeverity.ERROR)
        );

        assertEquals(1, report.getFindings().size());

        assertEquals(
                CHECK,
                report.getFindings().get(0).getFindingId()
        );

        assertTrue(
                report.getSkippedChecks().contains("GOD_CLASS")
        );

        assertTrue(report.getDiagnostics().isEmpty());
    }

    @Test
    void skipsCheckWithoutThreshold() {

        QualityReport report = evaluate(
                metrics(100, true),
                Map.of(),
                Map.of()
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());

        assertTrue(
                report.getSkippedChecks().contains(CHECK)
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = FindingSeverity.class,
            names = {"INFO", "WARNING"}
    )
    void skipsOptionalCheckWithoutThreshold(
            FindingSeverity severity) {

        QualityReport report = evaluate(
                metrics(100, true),
                Map.of(),
                Map.of(CHECK, severity)
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());

        assertTrue(
                report.getSkippedChecks().contains(CHECK)
        );
    }

    @Test
    void rejectsMissingMandatoryThreshold() {

        assertThrows(
                IllegalArgumentException.class,
                () -> evaluate(
                        metrics(100, true),
                        Map.of(),
                        Map.of(CHECK, FindingSeverity.ERROR)
                )
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {
            -1.0,
            1.5,
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY,
            2147483648.0
    })
    void rejectsInvalidThreshold(double threshold) {

        assertThrows(
                IllegalArgumentException.class,
                () -> evaluate(
                        metrics(100, true),
                        Map.of(CHECK, threshold),
                        Map.of()
                )
        );
    }

    @Test
    void rejectsNullThreshold() {

        Map<String, Double> thresholds =
                new HashMap<>();

        thresholds.put(CHECK, null);

        assertThrows(
                IllegalArgumentException.class,
                () -> evaluate(
                        metrics(100, true),
                        thresholds,
                        Map.of()
                )
        );
    }

    @Test
    void rejectsNullSeverity() {

        Map<String, FindingSeverity> severities =
                new HashMap<>();

        severities.put(CHECK, null);

        assertThrows(
                IllegalArgumentException.class,
                () -> evaluate(
                        metrics(100, true),
                        Map.of(CHECK, 50.0),
                        severities
                )
        );
    }

    @Test
    void preservesIncompleteComplexityDiagnostics() {

        QualityReport report = evaluate(
                metrics(100, false),
                Map.of(CHECK, 50.0),
                Map.of(CHECK, FindingSeverity.ERROR)
        );

        assertTrue(report.getFindings().isEmpty());

        assertEquals(1, report.getDiagnostics().size());

        AnalysisDiagnostic diagnostic =
                report.getDiagnostics().get(0);

        assertEquals(
                "INCOMPLETE_METRIC",
                diagnostic.getCode()
        );

        assertEquals(
                DiagnosticSeverity.ERROR,
                diagnostic.getSeverity()
        );

        assertEquals(
                CLASS_ID,
                diagnostic.getAffectedElementId().orElseThrow()
        );

        assertFalse(
                report.getSkippedChecks().contains(CHECK)
        );
    }

    @Test
    void reportsMissingMandatoryComplexity() {

        QualityReport report = evaluate(
                new MetricsReport(List.of()),
                Map.of(CHECK, 50.0),
                Map.of(CHECK, FindingSeverity.ERROR)
        );

        assertTrue(report.getFindings().isEmpty());

        assertEquals(1, report.getDiagnostics().size());

        assertEquals(
                DiagnosticSeverity.ERROR,
                report.getDiagnostics().get(0).getSeverity()
        );
    }

    @Test
    void doesNotReportIncompleteMetricsWhenDisabled() {

        QualityReport report = evaluate(
                new MetricsReport(List.of()),
                Map.of(),
                Map.of()
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());

        assertTrue(
                report.getSkippedChecks().contains(CHECK)
        );
    }

    @Test
    void acceptsMaximumIntegerThreshold() {

        QualityReport report = evaluate(
                metrics(Integer.MAX_VALUE, true),
                Map.of(CHECK, (double) Integer.MAX_VALUE),
                Map.of(CHECK, FindingSeverity.ERROR)
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());

        assertFalse(
                report.getSkippedChecks().contains(CHECK)
        );
    }

    private QualityReport evaluate(
            MetricsReport metrics,
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {

        return engine.evaluate(
                project,
                metrics,
                List.of(),
                thresholds,
                severities
        );
    }

    private MetricsReport metrics(
            Integer complexity,
            boolean complete) {

        return new MetricsReport(
                List.of(
                        new MetricValue(
                                MetricKind.CC,
                                CLASS_ID,
                                complexity,
                                complete
                        )
                )
        );
    }
}