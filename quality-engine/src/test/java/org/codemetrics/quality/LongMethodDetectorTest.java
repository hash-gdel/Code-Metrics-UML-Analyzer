
package org.codemetrics.quality;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class LongMethodDetectorTest {

    private final LongMethodDetector detector =
            new LongMethodDetector();

    private final SourceLocation location =
            new SourceLocation(Path.of("Example.java"), 2, 1, 20, 2);

    private MethodInfo method(String name, Set<Modifier> modifiers) {
        return new MethodInfo(
                "example.Example#" + name + "()",
                "example.Example",
                name,
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(),
                modifiers,
                location,
                0
        );
    }

    private ProjectModel project(MethodInfo... methods) {
        ClassInfo classInfo = new ClassInfo(
                "example.Example",
                "example",
                TypeKind.CLASS,
                Set.of(),
                Optional.empty(),
                List.of(),
                List.of(),
                List.of(methods),
                location
        );

        return new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(classInfo),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    private MetricValue loc(MethodInfo method,
                            Integer value,
                            boolean complete) {
        return new MetricValue(
                MetricKind.LOC,
                method.getId(),
                value,
                complete
        );
    }

    // Test 1: Below threshold
    @Test
    void testBelowThreshold() {
        MethodInfo m = method("work", Set.of());

        QualityReport result = detector.detect(
                project(m),
                new MetricsReport(List.of(loc(m, 9, true))),
                10,
                FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    // Test 2: Equal to threshold
    @Test
    void testEqualToThreshold() {
        MethodInfo m = method("work", Set.of());

        QualityReport result = detector.detect(
                project(m),
                new MetricsReport(List.of(loc(m, 10, true))),
                10,
                FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    // Test 3: Above threshold
    @Test
    void testAboveThreshold() {
        MethodInfo m = method("work", Set.of());

        QualityReport result = detector.detect(
                project(m),
                new MetricsReport(List.of(loc(m, 11, true))),
                10,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());

        QualityFinding finding = result.getFindings().get(0);

        assertEquals("LONG_METHOD", finding.getFindingId());
        assertEquals(FindingSeverity.WARNING, finding.getSeverity());
        assertEquals(m.getId(), finding.getElementId().orElseThrow());
        assertEquals(location, finding.getLocation().orElseThrow());
        assertTrue(finding.getMessage().contains("LOC: 11"));
        assertTrue(finding.getMessage().contains("threshold: 10"));

        assertTrue(result.getDiagnostics().isEmpty());
    }

    // Test 4: Incomplete LOC
    @Test
    void testIncompleteMetric() {
        MethodInfo m = method("work", Set.of());

        QualityReport result = detector.detect(
                project(m),
                new MetricsReport(List.of(loc(m, 100, false))),
                10,
                FindingSeverity.ERROR
        );

        assertTrue(result.getFindings().isEmpty());
        assertEquals(1, result.getDiagnostics().size());

        AnalysisDiagnostic diagnostic =
                result.getDiagnostics().get(0);

        assertEquals("INCOMPLETE_METRIC", diagnostic.getCode());
        assertEquals(DiagnosticSeverity.ERROR,
                diagnostic.getSeverity());
        assertEquals(m.getId(),
                diagnostic.getAffectedElementId().orElseThrow());
        assertEquals(location,
                diagnostic.getLocation().orElseThrow());
    }

    // Test 5: Unknown LOC
    @Test
    void testUnknownMetric() {
        MethodInfo m = method("work", Set.of());

        QualityReport result = detector.detect(
                project(m),
                new MetricsReport(List.of(loc(m, null, false))),
                10,
                FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
        assertEquals("INCOMPLETE_METRIC",
                result.getDiagnostics().get(0).getCode());
    }

    // Test 6: Missing LOC
    @Test
    void testMissingMetric() {
        MethodInfo m = method("work", Set.of());

        QualityReport result = detector.detect(
                project(m),
                new MetricsReport(List.of()),
                10,
                FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
        assertEquals(1, result.getDiagnostics().size());
    }

    // Test 7: A valid finding survives another incomplete method
    @Test
    void testPartialAnalysis() {
        MethodInfo good = method("good", Set.of());
        MethodInfo unknown = method("unknown", Set.of());

        QualityReport result = detector.detect(
                project(good, unknown),
                new MetricsReport(List.of(
                        loc(good, 20, true),
                        loc(unknown, null, false)
                )),
                10,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());
        assertEquals(1, result.getDiagnostics().size());
        assertEquals(good.getId(),
                result.getFindings().get(0)
                        .getElementId().orElseThrow());
    }

    // Test 8: Severity is configurable
    @Test
    void testConfigurableSeverity() {
        MethodInfo m = method("work", Set.of());
        ProjectModel p = project(m);
        MetricsReport metrics =
                new MetricsReport(List.of(loc(m, 20, true)));

        QualityFinding warning = detector.detect(
                p, metrics, 10, FindingSeverity.WARNING
        ).getFindings().get(0);

        QualityFinding error = detector.detect(
                p, metrics, 10, FindingSeverity.ERROR
        ).getFindings().get(0);

        assertEquals(FindingSeverity.WARNING, warning.getSeverity());
        assertEquals(FindingSeverity.ERROR, error.getSeverity());
    }

    // Test 9: No executable method body
    @Test
    void testAbstractAndNativeMethods() {
        MethodInfo abstractMethod =
                method("abstractWork", Set.of(Modifier.ABSTRACT));
        MethodInfo nativeMethod =
                method("nativeWork", Set.of(Modifier.NATIVE));

        QualityReport result = detector.detect(
                project(abstractMethod, nativeMethod),
                new MetricsReport(List.of()),
                10,
                FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    // Test 10: Duplicate LOC metrics
    @Test
    void testDuplicateMetrics() {
        MethodInfo m = method("work", Set.of());

        QualityReport result = detector.detect(
                project(m),
                new MetricsReport(List.of(
                        loc(m, 20, true),
                        loc(m, 30, true)
                )),
                10,
                FindingSeverity.ERROR
        );

        assertTrue(result.getFindings().isEmpty());
        assertEquals(1, result.getDiagnostics().size());
    }

    // Test 11: Invalid threshold
    @Test
    void testNegativeThreshold() {
        MethodInfo m = method("work", Set.of());

        assertThrows(IllegalArgumentException.class,
                () -> detector.detect(
                        project(m),
                        new MetricsReport(List.of(loc(m, 5, true))),
                        -1,
                        FindingSeverity.WARNING
                ));
    }
}
