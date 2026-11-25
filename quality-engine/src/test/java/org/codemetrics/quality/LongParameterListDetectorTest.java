
package org.codemetrics.quality;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class LongParameterListDetectorTest {

    private final LongParameterListDetector detector =
            new LongParameterListDetector();

    private final SourceLocation location =
            new SourceLocation(
                    Path.of("Example.java"), 2, 1, 10, 2
            );

    private MethodInfo method(int count, MemberKind kind) {
        return createMethod(
                "example.Example",
                count,
                kind,
                location
        );
    }

    private MethodInfo createMethod(
            String className,
            int count,
            MemberKind kind,
            SourceLocation sourceLocation) {

        List<ParameterInfo> parameters = new ArrayList<>();
        List<String> types = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            parameters.add(
                    new ParameterInfo("p" + i, "int")
            );
            types.add("int");
        }

        String name = kind == MemberKind.CONSTRUCTOR
                ? "<init>" : "work";

        String id = className + "#" + name
                + "(" + String.join(",", types) + ")";

        return new MethodInfo(
                id,
                className,
                name,
                kind,
                kind == MemberKind.CONSTRUCTOR
                        ? Optional.empty()
                        : Optional.of("void"),
                parameters,
                Set.of(),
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
        MethodInfo m = method(2, MemberKind.METHOD);

        QualityReport result = detector.detect(
                project(m), 3, FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
    }

    // Test 2: Equal to threshold
    @Test
    void testEqualToThreshold() {
        MethodInfo m = method(3, MemberKind.METHOD);

        QualityReport result = detector.detect(
                project(m), 3, FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
    }

    // Test 3: Above threshold
    @Test
    void testAboveThreshold() {
        MethodInfo m = method(4, MemberKind.METHOD);

        QualityReport result = detector.detect(
                project(m), 3, FindingSeverity.ERROR
        );

        assertEquals(1, result.getFindings().size());

        QualityFinding finding = result.getFindings().get(0);

        assertEquals(
                "LONG_PARAMETER_LIST",
                finding.getFindingId());

        assertEquals(
                FindingSeverity.ERROR,
                finding.getSeverity());

        assertEquals(
                m.getId(),
                finding.getElementId().orElseThrow());

        assertSameCoordinates(
                location,
                finding.getLocation().orElseThrow());

        assertTrue(
                finding.getMessage().contains("parameters: 4"));

        assertTrue(
                finding.getMessage().contains("threshold: 3"));
    }

    // Test 4: Constructor with too many parameters
    @Test
    void testConstructor() {
        MethodInfo constructor =
                method(5, MemberKind.CONSTRUCTOR);

        QualityReport result = detector.detect(
                project(constructor),
                3,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());

        assertEquals(
                constructor.getId(),
                result.getFindings().get(0)
                        .getElementId().orElseThrow());
    }

    // Test 5: No parameters
    @Test
    void testNoParameters() {
        MethodInfo m = method(0, MemberKind.METHOD);

        QualityReport result = detector.detect(
                project(m), 3, FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
    }

    // Test 6: Severity is configurable
    @Test
    void testConfigurableSeverity() {
        ProjectModel p =
                project(method(5, MemberKind.METHOD));

        QualityFinding warning = detector.detect(
                p, 3, FindingSeverity.WARNING
        ).getFindings().get(0);

        QualityFinding error = detector.detect(
                p, 3, FindingSeverity.ERROR
        ).getFindings().get(0);

        assertEquals(
                FindingSeverity.WARNING,
                warning.getSeverity());

        assertEquals(
                FindingSeverity.ERROR,
                error.getSeverity());
    }

    // Test 7: Multiple methods
    @Test
    void testMultipleMethods() {
        MethodInfo shortMethod =
                method(1, MemberKind.METHOD);

        MethodInfo longMethod =
                method(5, MemberKind.METHOD);

        QualityReport result = detector.detect(
                project(shortMethod, longMethod),
                3,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());

        assertEquals(
                longMethod.getId(),
                result.getFindings().get(0)
                        .getElementId().orElseThrow());
    }

    // Test 8: Clean report
    @Test
    void testCleanReport() {
        MethodInfo m = method(2, MemberKind.METHOD);

        QualityReport result = detector.detect(
                project(m), 3, FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
        assertTrue(result.getPackageCycles().isEmpty());
    }

    // Test 9: Invalid threshold
    @Test
    void testNegativeThreshold() {
        ProjectModel p =
                project(method(2, MemberKind.METHOD));

        assertThrows(
                IllegalArgumentException.class,
                () -> detector.detect(
                        p, -1, FindingSeverity.WARNING
                )
        );
    }

    // Test 10: Multiple violations, different source locations
    @Test
    void testMultipleViolationsWithDifferentLocations() {
        SourceLocation location1 = new SourceLocation(
                Path.of("Example.java"), 5, 3, 5, 45
        );

        SourceLocation location2 = new SourceLocation(
                Path.of("Example.java"), 15, 3, 15, 55
        );

        MethodInfo first = createMethod(
                "example.First",
                4,
                MemberKind.METHOD,
                location1
        );

        MethodInfo second = createMethod(
                "example.Second",
                6,
                MemberKind.METHOD,
                location2
        );

        ProjectModel p = projectWithClasses(
                createClass("example.First", first),
                createClass("example.Second", second)
        );

        QualityReport result = detector.detect(
                p,
                3,
                FindingSeverity.WARNING
        );

        assertEquals(2, result.getFindings().size());

        QualityFinding finding1 =
                result.getFindings().get(0);

        QualityFinding finding2 =
                result.getFindings().get(1);

        assertEquals(
                first.getId(),
                finding1.getElementId().orElseThrow());

        assertEquals(
                second.getId(),
                finding2.getElementId().orElseThrow());

        assertSameCoordinates(
                location1,
                finding1.getLocation().orElseThrow());

        assertSameCoordinates(
                location2,
                finding2.getLocation().orElseThrow());

        assertTrue(
                finding1.getMessage().contains("parameters: 4"));

        assertTrue(
                finding2.getMessage().contains("parameters: 6"));
    }

    // Test 11: Overloaded methods retain distinct identifiers
    @Test
    void testOverloadedMethods() {
        MethodInfo first =
                method(4, MemberKind.METHOD);

        MethodInfo second =
                method(5, MemberKind.METHOD);

        assertNotEquals(first.getId(), second.getId());

        QualityReport result = detector.detect(
                project(first, second),
                3,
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

    // Test 12: Both constructors and methods can violate
    @Test
    void testMethodAndConstructorViolations() {
        MethodInfo regularMethod =
                method(4, MemberKind.METHOD);

        MethodInfo constructor =
                method(5, MemberKind.CONSTRUCTOR);

        QualityReport result = detector.detect(
                project(regularMethod, constructor),
                3,
                FindingSeverity.WARNING
        );

        assertEquals(2, result.getFindings().size());

        assertEquals(
                regularMethod.getId(),
                result.getFindings().get(0)
                        .getElementId().orElseThrow());

        assertEquals(
                constructor.getId(),
                result.getFindings().get(1)
                        .getElementId().orElseThrow());
    }

    // Test 13: Empty project
    @Test
    void testEmptyProject() {
        QualityReport result = detector.detect(
                projectWithClasses(),
                3,
                FindingSeverity.WARNING
        );

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
        assertTrue(result.getPackageCycles().isEmpty());
    }
}
