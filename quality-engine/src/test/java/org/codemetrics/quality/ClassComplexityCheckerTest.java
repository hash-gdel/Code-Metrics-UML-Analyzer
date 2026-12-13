package org.codemetrics.quality;

import org.codemetrics.model.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.codemetrics.quality.CodeSmellTestFixtures.*;

class ClassComplexityCheckerTest {

    private static final String CLASS_ID = "example.Example";

    private static final int THRESHOLD = 50;

    private final ClassComplexityChecker checker =
            new ClassComplexityChecker();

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
            "0, 50, false",
            "49, 50, false",
            "50, 50, false",
            "51, 50, true",
            "100, 50, true",
            "0, 0, false",
            "1, 0, true"
    })
    void respectsComplexityThreshold(
            int complexity,
            int threshold,
            boolean expectedFinding) {

        QualityReport result = checker.check(
                project,
                metrics(cc(CLASS_ID, complexity, true)),
                threshold,
                FindingSeverity.ERROR
        );

        assertEquals(
                expectedFinding ? 1 : 0,
                result.getFindings().size()
        );

        assertTrue(result.getDiagnostics().isEmpty());
        assertTrue(result.getPackageCycles().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(FindingSeverity.class)
    void preservesSeverityAndEvidence(
            FindingSeverity severity) {

        QualityReport result = checker.check(
                project,
                metrics(cc(CLASS_ID, 70, true)),
                THRESHOLD,
                severity
        );

        assertEquals(1, result.getFindings().size());

        QualityFinding finding =
                result.getFindings().get(0);

        assertEquals(
                "MAX_CLASS_CC",
                finding.getFindingId()
        );

        assertEquals(severity, finding.getSeverity());

        assertEquals(
                CLASS_ID,
                finding.getElementId().orElseThrow()
        );

        assertSameCoordinates(
                location,
                finding.getLocation().orElseThrow()
        );

        assertTrue(finding.getMessage().contains(CLASS_ID));
        assertTrue(finding.getMessage().contains("CC: 70"));
        assertTrue(finding.getMessage().contains("threshold: 50"));

        assertTrue(result.getDiagnostics().isEmpty());
    }

    @Test
    void reportsMissingComplexity() {

        assertIncomplete(
                analyze(metrics())
        );
    }

    @Test
    void reportsIncompleteKnownComplexity() {

        assertIncomplete(
                analyze(
                        metrics(cc(CLASS_ID, 100, false))
                )
        );
    }

    @Test
    void reportsIncompleteUnknownComplexity() {

        assertIncomplete(
                analyze(
                        metrics(cc(CLASS_ID, null, false))
                )
        );
    }

    @Test
    void reportsNegativeComplexity() {

        assertIncomplete(
                analyze(
                        metrics(cc(CLASS_ID, -1, true))
                )
        );
    }

    @Test
    void reportsIdenticalDuplicateComplexities() {

        assertIncomplete(
                analyze(metrics(
                        cc(CLASS_ID, 60, true),
                        cc(CLASS_ID, 60, true)
                ))
        );
    }

    @Test
    void reportsConflictingDuplicateComplexities() {

        assertIncomplete(
                analyze(metrics(
                        cc(CLASS_ID, 20, true),
                        cc(CLASS_ID, 100, true)
                ))
        );
    }

    @Test
    void ignoresOtherMetricKinds() {

        QualityReport result = analyze(metrics(
                cc(CLASS_ID, 20, true),
                new MetricValue(
                        MetricKind.LOC, CLASS_ID, 500, true
                ),
                new MetricValue(
                        MetricKind.CBO, CLASS_ID, 100, true
                )
        ));

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    @Test
    void otherMetricKindsCannotReplaceComplexity() {

        assertIncomplete(
                analyze(metrics(
                        new MetricValue(
                                MetricKind.LOC,
                                CLASS_ID,
                                100,
                                true
                        )
                ))
        );
    }

    @Test
    void ignoresMethodLevelComplexity() {

        QualityReport result = analyze(metrics(
                cc(CLASS_ID, 20, true),
                cc(CLASS_ID + "#execute()", 100, true)
        ));

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    @Test
    void methodComplexityCannotReplaceClassComplexity() {

        assertIncomplete(
                analyze(metrics(
                        cc(CLASS_ID + "#execute()", 100, true)
                ))
        );
    }

    @Test
    void ignoresMetricsForUnknownClasses() {

        QualityReport result = analyze(metrics(
                cc(CLASS_ID, 20, true),
                cc("external.Unknown", 100, true)
        ));

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    @Test
    void evaluatesClassesIndependently() {

        String cleanId = "example.Clean";
        String complexId = "example.Complex";
        String incompleteId = "example.Incomplete";

        ProjectModel multipleClasses = projectWithClasses(
                createClass(cleanId, location),
                createClass(complexId, location),
                createClass(incompleteId, location)
        );

        QualityReport result = checker.check(
                multipleClasses,
                metrics(
                        cc(cleanId, 20, true),
                        cc(complexId, 80, true),
                        cc(incompleteId, null, false)
                ),
                THRESHOLD,
                FindingSeverity.ERROR
        );

        assertEquals(1, result.getFindings().size());
        assertEquals(1, result.getDiagnostics().size());

        assertEquals(
                complexId,
                result.getFindings().get(0)
                        .getElementId().orElseThrow()
        );

        assertEquals(
                incompleteId,
                result.getDiagnostics().get(0)
                        .getAffectedElementId().orElseThrow()
        );
    }

    @Test
    void reportsMultipleViolatingClasses() {

        String first = "example.First";
        String second = "example.Second";

        ProjectModel multipleClasses = projectWithClasses(
                createClass(first, location),
                createClass(second, location)
        );

        QualityReport result = checker.check(
                multipleClasses,
                metrics(
                        cc(first, 60, true),
                        cc(second, 70, true)
                ),
                THRESHOLD,
                FindingSeverity.ERROR
        );

        assertEquals(2, result.getFindings().size());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    @Test
    void handlesEmptyProject() {

        QualityReport result = checker.check(
                projectWithClasses(),
                metrics(),
                THRESHOLD,
                FindingSeverity.ERROR
        );

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
        assertTrue(result.getPackageCycles().isEmpty());
        assertTrue(result.getSkippedChecks().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    void rejectsNegativeThreshold(int threshold) {

        assertThrows(
                IllegalArgumentException.class,
                () -> checker.check(
                        project,
                        metrics(),
                        threshold,
                        FindingSeverity.ERROR
                )
        );
    }

    @Test
    void supportsMaximumIntegerThreshold() {

        QualityReport result = checker.check(
                project,
                metrics(
                        cc(CLASS_ID, Integer.MAX_VALUE, true)
                ),
                Integer.MAX_VALUE,
                FindingSeverity.ERROR
        );

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    @Test
    void supportsMaximumIntegerComplexity() {

        QualityReport result = checker.check(
                project,
                metrics(
                        cc(CLASS_ID, Integer.MAX_VALUE, true)
                ),
                Integer.MAX_VALUE - 1,
                FindingSeverity.ERROR
        );

        assertEquals(1, result.getFindings().size());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    @Test
    void rejectsNullProject() {

        assertThrows(
                NullPointerException.class,
                () -> checker.check(
                        null,
                        metrics(),
                        THRESHOLD,
                        FindingSeverity.ERROR
                )
        );
    }

    @Test
    void rejectsNullMetrics() {

        assertThrows(
                NullPointerException.class,
                () -> checker.check(
                        project,
                        null,
                        THRESHOLD,
                        FindingSeverity.ERROR
                )
        );
    }

    @Test
    void rejectsNullSeverity() {

        assertThrows(
                NullPointerException.class,
                () -> checker.check(
                        project,
                        metrics(),
                        THRESHOLD,
                        null
                )
        );
    }

    private QualityReport analyze(MetricsReport metrics) {

        return checker.check(
                project,
                metrics,
                THRESHOLD,
                FindingSeverity.ERROR
        );
    }

    private MetricsReport metrics(MetricValue... values) {

        return new MetricsReport(List.of(values));
    }

    private MetricValue cc(
            String id,
            Integer value,
            boolean complete) {

        return new MetricValue(
                MetricKind.CC,
                id,
                value,
                complete
        );
    }

    private void assertIncomplete(QualityReport result) {

        assertTrue(result.getFindings().isEmpty());

        assertEquals(1, result.getDiagnostics().size());

        AnalysisDiagnostic diagnostic =
                result.getDiagnostics().get(0);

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

        assertSameCoordinates(
                location,
                diagnostic.getLocation().orElseThrow()
        );
    }
}