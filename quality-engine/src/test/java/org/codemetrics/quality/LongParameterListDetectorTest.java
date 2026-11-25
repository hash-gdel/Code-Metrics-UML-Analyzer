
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
            new SourceLocation(Path.of("Example.java"), 2, 1, 10, 2);

    private MethodInfo method(int count, MemberKind kind) {
        List<ParameterInfo> parameters = new ArrayList<>();
        List<String> types = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            parameters.add(new ParameterInfo("p" + i, "int"));
            types.add("int");
        }

        String name = kind == MemberKind.CONSTRUCTOR
                ? "<init>" : "work";

        String id = "example.Example#" + name
                + "(" + String.join(",", types) + ")";

        return new MethodInfo(
                id,
                "example.Example",
                name,
                kind,
                kind == MemberKind.CONSTRUCTOR
                        ? Optional.empty()
                        : Optional.of("void"),
                parameters,
                Set.of(),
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

        assertEquals("LONG_PARAMETER_LIST", finding.getFindingId());
        assertEquals(FindingSeverity.ERROR, finding.getSeverity());
        assertEquals(m.getId(), finding.getElementId().orElseThrow());
        assertEquals(location, finding.getLocation().orElseThrow());

        assertTrue(finding.getMessage().contains("parameters: 4"));
        assertTrue(finding.getMessage().contains("threshold: 3"));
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
        assertEquals(constructor.getId(),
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

        assertEquals(FindingSeverity.WARNING, warning.getSeverity());
        assertEquals(FindingSeverity.ERROR, error.getSeverity());
    }

    // Test 7: Multiple methods
    @Test
    void testMultipleMethods() {
        MethodInfo shortMethod = method(1, MemberKind.METHOD);
        MethodInfo longMethod = method(5, MemberKind.METHOD);

        QualityReport result = detector.detect(
                project(shortMethod, longMethod),
                3,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());
        assertEquals(longMethod.getId(),
                result.getFindings().get(0)
                        .getElementId().orElseThrow());
    }

    // Test 8: No violations means no diagnostics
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

        assertThrows(IllegalArgumentException.class,
                () -> detector.detect(
                        p, -1, FindingSeverity.WARNING
                ));
    }
}
