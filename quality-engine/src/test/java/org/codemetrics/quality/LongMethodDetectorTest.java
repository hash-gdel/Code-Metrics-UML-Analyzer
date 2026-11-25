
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
            new SourceLocation(
                    Path.of("Example.java"), 2, 1, 20, 2
            );

    private MethodInfo method(
            String name, Set<Modifier> modifiers) {

        return createMethod(
                "example.Example",
                name,
                MemberKind.METHOD,
                modifiers,
                location
        );
    }

    private MethodInfo createMethod(
            String className,
            String name,
            MemberKind kind,
            Set<Modifier> modifiers,
            SourceLocation sourceLocation) {

        String identifierName =
                kind == MemberKind.CONSTRUCTOR
                        ? "<init>" : name;

        return new MethodInfo(
                className + "#" + identifierName + "()",
                className,
                identifierName,
                kind,
                kind == MemberKind.CONSTRUCTOR
                        ? Optional.empty()
                        : Optional.of("void"),
                List.of(),
                modifiers,
                sourceLocation,
                0
        );
    }

    private ClassInfo createClass(
            String className,
            MethodInfo... methods) {

        return new ClassInfo(
                className,
                "example",
                TypeKind.CLASS,
                Set.of(),
                Optional.empty(),
                List.of(),
                List.of(),
                List.of(methods),
                location
        );
    }

    private ProjectModel project(MethodInfo... methods) {
        return projectWithClasses(
                createClass("example.Example", methods)
        );
    }

    private ProjectModel projectWithClasses(
            ClassInfo... classes) {

        return new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(classes),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    private MetricValue loc(
            MethodInfo method,
            Integer value,
            boolean complete) {

        return new MetricValue(
                MetricKind.LOC,
                method.getId(),
                value,
                complete
        );
    }

    private void assertSameCoordinates(
            SourceLocation expected,
            SourceLocation actual) {

        assertEquals(
                expected.getFilePath(), actual.getFilePath());
        assertEquals(
                expected.getStartLine(), actual.getStartLine());
        assertEquals(
                expected.getStartColumn(), actual.getStartColumn());
        assertEquals(
                expected.getEndLine(), actual.getEndLine());
        assertEquals(
                expected.getEndColumn(), actual.getEndColumn());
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
        assertEquals(
                FindingSeverity.WARNING, finding.getSeverity());
        assertEquals(
                m.getId(), finding.getElementId().orElseThrow());

        assertSameCoordinates(
                location, finding.getLocation().orElseThrow());

        assertTrue(finding.getMessage().contains("LOC: 11"));
        assertTrue(
                finding.getMessage().contains("threshold: 10"));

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

        assertEquals(
                "INCOMPLETE_METRIC", diagnostic.getCode());
        assertEquals(
                DiagnosticSeverity.ERROR,
                diagnostic.getSeverity());
        assertEquals(
                m.getId(),
                diagnostic.getAffectedElementId().orElseThrow());

        assertSameCoordinates(
                location,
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
        assertEquals(1, result.getDiagnostics().size());

        AnalysisDiagnostic diagnostic =
                result.getDiagnostics().get(0);

        assertEquals("INCOMPLETE_METRIC", diagnostic.getCode());
        assertEquals(
                DiagnosticSeverity.ERROR,
                diagnostic.getSeverity());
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

        assertEquals(
                DiagnosticSeverity.ERROR,
                result.getDiagnostics().get(0).getSeverity());
    }

    // Test 7: Valid findings survive incomplete methods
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

        assertEquals(
                good.getId(),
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

        assertEquals(
                FindingSeverity.WARNING, warning.getSeverity());
        assertEquals(
                FindingSeverity.ERROR, error.getSeverity());
    }

    // Test 9: Abstract and native methods are excluded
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

        assertEquals(
                DiagnosticSeverity.ERROR,
                result.getDiagnostics().get(0).getSeverity());
    }

    // Test 11: Invalid threshold
    @Test
    void testNegativeThreshold() {
        MethodInfo m = method("work", Set.of());

        assertThrows(
                IllegalArgumentException.class,
                () -> detector.detect(
                        project(m),
                        new MetricsReport(
                                List.of(loc(m, 5, true))),
                        -1,
                        FindingSeverity.WARNING
                )
        );
    }

    // Test 12: Constructors are included
    @Test
    void testLongConstructor() {
        MethodInfo constructor = createMethod(
                "example.Example",
                "<init>",
                MemberKind.CONSTRUCTOR,
                Set.of(),
                location
        );

        QualityReport result = detector.detect(
                project(constructor),
                new MetricsReport(
                        List.of(loc(constructor, 25, true))),
                10,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());

        QualityFinding finding = result.getFindings().get(0);

        assertEquals("LONG_METHOD", finding.getFindingId());
        assertEquals(
                constructor.getId(),
                finding.getElementId().orElseThrow());

        assertSameCoordinates(
                location,
                finding.getLocation().orElseThrow());

        assertTrue(result.getDiagnostics().isEmpty());
    }

    // Test 13: Multiple long methods, distinct source locations
    @Test
    void testMultipleLongMethods() {
        SourceLocation location1 = new SourceLocation(
                Path.of("Example.java"), 5, 2, 30, 3
        );

        SourceLocation location2 = new SourceLocation(
                Path.of("Example.java"), 40, 2, 80, 3
        );

        MethodInfo first = createMethod(
                "example.Example", "first",
                MemberKind.METHOD, Set.of(), location1
        );

        MethodInfo second = createMethod(
                "example.Example", "second",
                MemberKind.METHOD, Set.of(), location2
        );

        QualityReport result = detector.detect(
                project(first, second),
                new MetricsReport(List.of(
                        loc(first, 20, true),
                        loc(second, 30, true)
                )),
                10,
                FindingSeverity.WARNING
        );

        assertEquals(2, result.getFindings().size());

        assertEquals(
                first.getId(),
                result.getFindings().get(0)
                        .getElementId().orElseThrow());

        assertEquals(
                second.getId(),
                result.getFindings().get(1)
                        .getElementId().orElseThrow());

        assertSameCoordinates(
                location1,
                result.getFindings().get(0)
                        .getLocation().orElseThrow());

        assertSameCoordinates(
                location2,
                result.getFindings().get(1)
                        .getLocation().orElseThrow());

        assertTrue(result.getDiagnostics().isEmpty());
    }

    // Test 14: Methods belonging to different classes
    @Test
    void testMultipleClasses() {
        MethodInfo first = createMethod(
                "example.First",
                "work",
                MemberKind.METHOD,
                Set.of(),
                location
        );

        MethodInfo second = createMethod(
                "example.Second",
                "work",
                MemberKind.METHOD,
                Set.of(),
                location
        );

        ProjectModel p = projectWithClasses(
                createClass("example.First", first),
                createClass("example.Second", second)
        );

        QualityReport result = detector.detect(
                p,
                new MetricsReport(List.of(
                        loc(first, 15, true),
                        loc(second, 25, true)
                )),
                10,
                FindingSeverity.ERROR
        );

        assertEquals(2, result.getFindings().size());

        assertEquals(
                first.getId(),
                result.getFindings().get(0)
                        .getElementId().orElseThrow());

        assertEquals(
                second.getId(),
                result.getFindings().get(1)
                        .getElementId().orElseThrow());
    }

    // Test 15: Unrelated metrics must not affect LOC checking
    @Test
    void testUnrelatedMetricsAreIgnored() {
        MethodInfo m = method("work", Set.of());

        MetricsReport metrics = new MetricsReport(List.of(
                new MetricValue(
                        MetricKind.CC,
                        m.getId(),
                        50,
                        true
                ),
                new MetricValue(
                        MetricKind.LOC,
                        "example.Other#work()",
                        100,
                        true
                ),
                loc(m, 8, true)
        ));

        QualityReport result = detector.detect(
                project(m),
                metrics,
                10,
                FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    // Test 16: An empty project produces no findings
    @Test
    void testEmptyProject() {
        ProjectModel empty = projectWithClasses();

        QualityReport result = detector.detect(
                empty,
                new MetricsReport(List.of()),
                10,
                FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
    }
}
