package org.codemetrics.quality;

import org.codemetrics.model.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.codemetrics.quality.CodeSmellTestFixtures.*;

class GodClassDetectorTest {

    private static final String CLASS_ID = "example.Example";

    private static final int MAX_LOC = 100;
    private static final int MAX_CC = 20;
    private static final int MAX_CBO = 5;

    private final GodClassDetector detector =
            new GodClassDetector();

    private final SourceLocation location =
            new SourceLocation(
                    Path.of("Example.java"),
                    1, 1, 150, 2
            );

    private final ProjectModel project =
            projectWithClasses(
                    createClass(CLASS_ID, location)
            );

    // All eight combinations of the three conditions.
    @ParameterizedTest
    @CsvSource({
            "101, 21, 6, true",
            "101, 21, 4, false",
            "101, 19, 6, false",
            "99, 21, 6, false",
            "101, 19, 4, false",
            "99, 21, 4, false",
            "99, 19, 6, false",
            "99, 19, 4, false"
    })
    void requiresAllThreeThresholdsToBeExceeded(
            int loc,
            int cc,
            int cbo,
            boolean expectedFinding) {

        QualityReport result = analyze(
                completeMetrics(CLASS_ID, loc, cc, cbo)
        );

        assertEquals(
                expectedFinding ? 1 : 0,
                result.getFindings().size()
        );

        assertTrue(result.getDiagnostics().isEmpty());
    }

    // Equality with any maximum threshold is allowed.
    @ParameterizedTest
    @CsvSource({
            "100, 21, 6",
            "101, 20, 6",
            "101, 21, 5",
            "100, 20, 5"
    })
    void allowsValuesEqualToThreshold(
            int loc,
            int cc,
            int cbo) {

        assertClean(
                analyze(
                        completeMetrics(CLASS_ID, loc, cc, cbo)
                )
        );
    }

    @ParameterizedTest
    @EnumSource(FindingSeverity.class)
    void preservesFindingSeverityAndEvidence(
            FindingSeverity severity) {

        QualityReport result = detector.detect(
                project,
                completeMetrics(CLASS_ID, 150, 30, 10),
                MAX_LOC,
                MAX_CC,
                MAX_CBO,
                severity
        );

        assertEquals(1, result.getFindings().size());

        QualityFinding finding =
                result.getFindings().get(0);

        assertEquals("GOD_CLASS", finding.getFindingId());
        assertEquals(severity, finding.getSeverity());

        assertEquals(
                CLASS_ID,
                finding.getElementId().orElseThrow()
        );

        assertSameCoordinates(
                location,
                finding.getLocation().orElseThrow()
        );

        String message = finding.getMessage();

        assertTrue(message.contains(CLASS_ID));
        assertTrue(message.contains("LOC: 150, threshold: 100"));
        assertTrue(message.contains("CC: 30, threshold: 20"));
        assertTrue(message.contains("CBO: 10, threshold: 5"));

        assertTrue(result.getDiagnostics().isEmpty());
        assertTrue(result.getPackageCycles().isEmpty());
        assertTrue(result.getSkippedChecks().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(
            value = MetricKind.class,
            names = {"LOC", "CC", "CBO"}
    )
    void reportsMissingMetric(MetricKind missingKind) {

        List<MetricValue> values = validHighMetrics();

        values.removeIf(
                metric -> metric.getKind() == missingKind
        );

        assertIncomplete(
                analyze(new MetricsReport(values)),
                missingKind
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = MetricKind.class,
            names = {"LOC", "CC", "CBO"}
    )
    void reportsIncompleteMetricWithKnownValue(
            MetricKind kind) {

        assertIncomplete(
                analyze(replaceMetric(kind, 500, false)),
                kind
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = MetricKind.class,
            names = {"LOC", "CC", "CBO"}
    )
    void reportsIncompleteMetricWithUnknownValue(
            MetricKind kind) {

        assertIncomplete(
                analyze(replaceMetric(kind, null, false)),
                kind
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = MetricKind.class,
            names = {"LOC", "CC", "CBO"}
    )
    void reportsNegativeMetric(MetricKind kind) {

        assertIncomplete(
                analyze(replaceMetric(kind, -1, true)),
                kind
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = MetricKind.class,
            names = {"LOC", "CC", "CBO"}
    )
    void reportsConflictingDuplicateMetrics(
            MetricKind kind) {

        List<MetricValue> values = validHighMetrics();

        values.add(
                metric(CLASS_ID, kind, 999, true)
        );

        assertIncomplete(
                analyze(new MetricsReport(values)),
                kind
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = MetricKind.class,
            names = {"LOC", "CC", "CBO"}
    )
    void reportsIdenticalDuplicateMetrics(
            MetricKind kind) {

        List<MetricValue> values = validHighMetrics();

        MetricValue duplicate = values.stream()
                .filter(metric -> metric.getKind() == kind)
                .findFirst()
                .orElseThrow();

        values.add(duplicate);

        assertIncomplete(
                analyze(new MetricsReport(values)),
                kind
        );
    }

    @Test
    void reportsAllMissingRequiredMetrics() {

        QualityReport result = analyze(
                new MetricsReport(List.of())
        );

        assertTrue(result.getFindings().isEmpty());
        assertEquals(3, result.getDiagnostics().size());

        for (MetricKind kind :
                List.of(MetricKind.LOC, MetricKind.CC, MetricKind.CBO)) {

            assertTrue(
                    result.getDiagnostics().stream()
                            .anyMatch(diagnostic ->
                                    diagnostic.getMessage()
                                            .contains(kind.name())
                            )
            );
        }
    }

    @Test
    void reportsIncompleteMetricsEvenWhenAnotherMetricIsLow() {

        MetricsReport metrics = new MetricsReport(
                List.of(
                        metric(CLASS_ID, MetricKind.LOC, 10, true),
                        metric(CLASS_ID, MetricKind.CC, null, false),
                        metric(CLASS_ID, MetricKind.CBO, 10, true)
                )
        );

        assertIncomplete(analyze(metrics), MetricKind.CC);
    }

    @ParameterizedTest
    @CsvSource({
            "-1, 20, 5",
            "100, -1, 5",
            "100, 20, -1",
            "-1, -1, -1"
    })
    void rejectsNegativeThresholds(
            int maxLoc,
            int maxCc,
            int maxCbo) {

        assertThrows(
                IllegalArgumentException.class,
                () -> detector.detect(
                        project,
                        completeMetrics(CLASS_ID, 150, 30, 10),
                        maxLoc,
                        maxCc,
                        maxCbo,
                        FindingSeverity.WARNING
                )
        );
    }

    @Test
    void allowsZeroThresholds() {

        QualityReport result = detector.detect(
                project,
                completeMetrics(CLASS_ID, 1, 1, 1),
                0,
                0,
                0,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    @Test
    void allowsZeroMetricValues() {

        QualityReport result = detector.detect(
                project,
                completeMetrics(CLASS_ID, 0, 0, 0),
                0,
                0,
                0,
                FindingSeverity.WARNING
        );

        assertClean(result);
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MAX_VALUE - 1, Integer.MAX_VALUE})
    void handlesMaximumIntegerThreshold(int value) {

        QualityReport result = detector.detect(
                project,
                completeMetrics(
                        CLASS_ID,
                        value,
                        value,
                        value
                ),
                Integer.MAX_VALUE,
                Integer.MAX_VALUE,
                Integer.MAX_VALUE,
                FindingSeverity.WARNING
        );

        assertClean(result);
    }

    @Test
    void ignoresUnrelatedMethodFileAndClassMetrics() {

        List<MetricValue> values = new ArrayList<>(
                completeMetrics(CLASS_ID, 50, 10, 2)
                        .getValues()
        );

        values.add(
                metric(
                        CLASS_ID + "#work()",
                        MetricKind.LOC,
                        1000,
                        true
                )
        );

        values.add(
                metric(
                        CLASS_ID + "#work()",
                        MetricKind.CC,
                        1000,
                        true
                )
        );

        values.add(
                metric(
                        "Example.java",
                        MetricKind.LOC,
                        1000,
                        true
                )
        );

        values.add(
                metric(
                        "example.Other",
                        MetricKind.CBO,
                        1000,
                        true
                )
        );

        values.add(
                metric(
                        CLASS_ID,
                        MetricKind.DIT,
                        1000,
                        true
                )
        );

        assertClean(
                analyze(new MetricsReport(values))
        );
    }

    @Test
    void analyzesMultipleClassesIndependently() {

        SourceLocation otherLocation =
                new SourceLocation(
                        Path.of("Other.java"),
                        1, 1, 200, 2
                );

        ProjectModel multipleClasses = projectWithClasses(
                createClass(CLASS_ID, location),
                createClass("example.Other", otherLocation),
                createClass("example.Healthy", location)
        );

        List<MetricValue> values = new ArrayList<>();

        values.addAll(
                completeMetrics(CLASS_ID, 150, 30, 10)
                        .getValues()
        );

        values.addAll(
                completeMetrics("example.Other", 200, 40, 15)
                        .getValues()
        );

        values.addAll(
                completeMetrics("example.Healthy", 50, 10, 2)
                        .getValues()
        );

        QualityReport result = detector.detect(
                multipleClasses,
                new MetricsReport(values),
                MAX_LOC,
                MAX_CC,
                MAX_CBO,
                FindingSeverity.WARNING
        );

        assertEquals(2, result.getFindings().size());

        QualityFinding first = result.getFindings().get(0);
        QualityFinding second = result.getFindings().get(1);

        assertEquals(
                CLASS_ID,
                first.getElementId().orElseThrow()
        );

        assertEquals(
                "example.Other",
                second.getElementId().orElseThrow()
        );

        assertSameCoordinates(
                location,
                first.getLocation().orElseThrow()
        );

        assertSameCoordinates(
                otherLocation,
                second.getLocation().orElseThrow()
        );

        assertTrue(result.getDiagnostics().isEmpty());
    }

    @Test
    void continuesAnalysisWhenOneClassIsIncomplete() {

        ProjectModel multipleClasses = projectWithClasses(
                createClass("example.Incomplete", location),
                createClass(CLASS_ID, location)
        );

        List<MetricValue> values = validHighMetrics();

        values.add(
                metric(
                        "example.Incomplete",
                        MetricKind.LOC,
                        200,
                        true
                )
        );

        values.add(
                metric(
                        "example.Incomplete",
                        MetricKind.CC,
                        40,
                        true
                )
        );

        values.add(
                metric(
                        "example.Incomplete",
                        MetricKind.CBO,
                        null,
                        false
                )
        );

        QualityReport result = detector.detect(
                multipleClasses,
                new MetricsReport(values),
                MAX_LOC,
                MAX_CC,
                MAX_CBO,
                FindingSeverity.ERROR
        );

        assertEquals(1, result.getFindings().size());
        assertEquals(1, result.getDiagnostics().size());

        assertEquals(
                CLASS_ID,
                result.getFindings().get(0)
                        .getElementId().orElseThrow()
        );

        assertEquals(
                "example.Incomplete",
                result.getDiagnostics().get(0)
                        .getAffectedElementId().orElseThrow()
        );
    }

    @Test
    void handlesEmptyProject() {

        QualityReport result = detector.detect(
                projectWithClasses(),
                new MetricsReport(List.of()),
                MAX_LOC,
                MAX_CC,
                MAX_CBO,
                FindingSeverity.WARNING
        );

        assertClean(result);
    }

    @Test
    void rejectsNullProject() {

        assertThrows(
                NullPointerException.class,
                () -> detector.detect(
                        null,
                        completeMetrics(CLASS_ID, 150, 30, 10),
                        MAX_LOC,
                        MAX_CC,
                        MAX_CBO,
                        FindingSeverity.WARNING
                )
        );
    }

    @Test
    void rejectsNullMetrics() {

        assertThrows(
                NullPointerException.class,
                () -> detector.detect(
                        project,
                        null,
                        MAX_LOC,
                        MAX_CC,
                        MAX_CBO,
                        FindingSeverity.WARNING
                )
        );
    }

    @Test
    void rejectsNullSeverity() {

        assertThrows(
                NullPointerException.class,
                () -> detector.detect(
                        project,
                        completeMetrics(CLASS_ID, 150, 30, 10),
                        MAX_LOC,
                        MAX_CC,
                        MAX_CBO,
                        null
                )
        );
    }

    private QualityReport analyze(MetricsReport metrics) {

        return detector.detect(
                project,
                metrics,
                MAX_LOC,
                MAX_CC,
                MAX_CBO,
                FindingSeverity.WARNING
        );
    }

    private MetricValue metric(
            String id,
            MetricKind kind,
            Integer value,
            boolean complete) {

        return new MetricValue(
                kind,
                id,
                value,
                complete
        );
    }

    private MetricsReport completeMetrics(
            String id,
            int loc,
            int cc,
            int cbo) {

        return new MetricsReport(
                List.of(
                        metric(id, MetricKind.LOC, loc, true),
                        metric(id, MetricKind.CC, cc, true),
                        metric(id, MetricKind.CBO, cbo, true)
                )
        );
    }

    private List<MetricValue> validHighMetrics() {

        return new ArrayList<>(
                completeMetrics(CLASS_ID, 150, 30, 10)
                        .getValues()
        );
    }

    private MetricsReport replaceMetric(
            MetricKind kind,
            Integer value,
            boolean complete) {

        List<MetricValue> values = validHighMetrics();

        values.removeIf(
                metric -> metric.getKind() == kind
        );

        values.add(
                metric(CLASS_ID, kind, value, complete)
        );

        return new MetricsReport(values);
    }

    private void assertClean(QualityReport result) {

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
        assertTrue(result.getPackageCycles().isEmpty());
        assertTrue(result.getSkippedChecks().isEmpty());
    }

    private void assertIncomplete(
            QualityReport result,
            MetricKind kind) {

        assertTrue(result.getFindings().isEmpty());
        assertEquals(1, result.getDiagnostics().size());

        AnalysisDiagnostic diagnostic =
                result.getDiagnostics().get(0);

        assertEquals("INCOMPLETE_METRIC", diagnostic.getCode());

        assertEquals(
                DiagnosticSeverity.ERROR,
                diagnostic.getSeverity()
        );

        assertEquals(
                CLASS_ID,
                diagnostic.getAffectedElementId().orElseThrow()
        );

        assertSameCoordinates(
                location,
                diagnostic.getLocation().orElseThrow()
        );

        assertTrue(
                diagnostic.getMessage().contains(kind.name())
        );
    }
}