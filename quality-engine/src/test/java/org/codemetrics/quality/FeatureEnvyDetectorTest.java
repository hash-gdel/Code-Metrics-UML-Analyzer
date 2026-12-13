package org.codemetrics.quality;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.codemetrics.quality.CodeSmellTestFixtures.*;

class FeatureEnvyDetectorTest {

    private static final String CLASS_ID = "example.Example";
    private static final String METHOD_ID = CLASS_ID + "#work()";

    private final FeatureEnvyDetector detector =
            new FeatureEnvyDetector();

    private final SourceLocation location =
            new SourceLocation(
                    Path.of("Example.java"), 1, 1, 20, 2
            );

    @ParameterizedTest
    @CsvSource({
            "0, 0, 0, false",
            "0, 1, 0, true",
            "0, 3, 3, false",
            "0, 4, 3, true",
            "2, 4, 3, true",
            "4, 4, 3, false",
            "5, 4, 3, false",
            "5, 0, 0, false",
            "1, 2, 3, false",
            "3, 4, 3, true"
    })
    void evaluatesBothConditions(
            int local,
            int foreign,
            int threshold,
            boolean expectedFinding) {

        QualityReport result = detector.detect(
                project(
                        references(local, foreign),
                        List.of(),
                        method()
                ),
                threshold,
                FindingSeverity.WARNING
        );

        assertEquals(
                expectedFinding ? 1 : 0,
                result.getFindings().size()
        );

        assertTrue(result.getDiagnostics().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(FindingSeverity.class)
    void preservesFindingEvidence(FindingSeverity severity) {

        QualityReport result = detector.detect(
                project(references(1, 4), List.of(), method()),
                2,
                severity
        );

        assertEquals(1, result.getFindings().size());

        QualityFinding finding = result.getFindings().get(0);

        assertEquals("FEATURE_ENVY", finding.getFindingId());
        assertEquals(severity, finding.getSeverity());
        assertEquals(METHOD_ID, finding.getElementId().orElseThrow());

        assertSameCoordinates(
                location,
                finding.getLocation().orElseThrow()
        );

        assertTrue(finding.getMessage().contains("local accesses: 1"));
        assertTrue(finding.getMessage().contains("foreign accesses: 4"));
        assertTrue(finding.getMessage().contains("threshold: 2"));
    }

    @ParameterizedTest
    @EnumSource(
            value = MemberReferenceKind.class,
            names = {"METHOD_CALL", "FIELD_ACCESS"}
    )
    void countsBothSupportedReferenceKinds(
            MemberReferenceKind kind) {

        MemberReference reference = reference(
                METHOD_ID,
                MemberReferenceOrigin.METHOD,
                Optional.of("example.Other#member"),
                Optional.of("example.Other"),
                kind
        );

        QualityReport result = detector.detect(
                project(List.of(reference), List.of(), method()),
                0,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());
    }

    @Test
    void countsRepeatedAccessOccurrences() {

        MemberReference reference = reference(
                METHOD_ID,
                MemberReferenceOrigin.METHOD,
                Optional.of("example.Other#save()"),
                Optional.of("example.Other"),
                MemberReferenceKind.METHOD_CALL
        );

        QualityReport result = detector.detect(
                project(
                        List.of(reference, reference, reference),
                        List.of(),
                        method()
                ),
                2,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());

        assertTrue(
                result.getFindings().get(0).getMessage()
                        .contains("foreign accesses: 3")
        );
    }

    @Test
    void ignoresReferencesFromOtherMethods() {

        MemberReference reference = reference(
                CLASS_ID + "#other()",
                MemberReferenceOrigin.METHOD,
                Optional.of("example.Other#save()"),
                Optional.of("example.Other"),
                MemberReferenceKind.METHOD_CALL
        );

        QualityReport result = detector.detect(
                project(List.of(reference), List.of(), method()),
                0,
                FindingSeverity.WARNING
        );

        assertClean(result);
    }

    @ParameterizedTest
    @EnumSource(
            value = MemberReferenceOrigin.class,
            names = {"METHOD"},
            mode = EnumSource.Mode.EXCLUDE
    )
    void ignoresNonMethodReferenceOrigins(
            MemberReferenceOrigin origin) {

        MemberReference reference = reference(
                METHOD_ID,
                origin,
                Optional.of("example.Other#save()"),
                Optional.of("example.Other"),
                MemberReferenceKind.METHOD_CALL
        );

        QualityReport result = detector.detect(
                project(List.of(reference), List.of(), method()),
                0,
                FindingSeverity.WARNING
        );

        assertClean(result);
    }

    @Test
    void distinguishesOverloadedMethods() {

        MethodInfo overloaded = new MethodInfo(
                CLASS_ID + "#work(int)",
                CLASS_ID,
                "work",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(new ParameterInfo("n", "int")),
                Set.of(),
                location,
                0
        );

        QualityReport result = detector.detect(
                project(
                        references(0, 4),
                        List.of(),
                        method(),
                        overloaded
                ),
                2,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());

        assertEquals(
                METHOD_ID,
                result.getFindings().get(0)
                        .getElementId().orElseThrow()
        );
    }

    @Test
    void excludesConstructors() {

        MethodInfo constructor = new MethodInfo(
                CLASS_ID + "#<init>()",
                CLASS_ID,
                "<init>",
                MemberKind.CONSTRUCTOR,
                Optional.empty(),
                List.of(),
                Set.of(),
                location,
                0
        );

        MemberReference reference = reference(
                constructor.getId(),
                MemberReferenceOrigin.CONSTRUCTOR,
                Optional.of("example.Other#save()"),
                Optional.of("example.Other"),
                MemberReferenceKind.METHOD_CALL
        );

        QualityReport result = detector.detect(
                project(List.of(reference), List.of(), constructor),
                0,
                FindingSeverity.WARNING
        );

        assertClean(result);
    }

    @ParameterizedTest
    @EnumSource(
            value = Modifier.class,
            names = {"ABSTRACT", "NATIVE"}
    )
    void excludesMethodsWithoutExecutableBodies(
            Modifier modifier) {

        MethodInfo method = new MethodInfo(
                METHOD_ID,
                CLASS_ID,
                "work",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(),
                Set.of(modifier),
                location,
                0
        );

        QualityReport result = detector.detect(
                project(List.of(), List.of(), method),
                0,
                FindingSeverity.WARNING
        );

        assertClean(result);
    }

    @Test
    void suppressesFindingsForUnresolvedReferences() {

        List<MemberReference> references = references(0, 5);

        references.add(reference(
                METHOD_ID,
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.empty(),
                MemberReferenceKind.METHOD_CALL
        ));

        QualityReport result = detector.detect(
                project(references, List.of(), method()),
                2,
                FindingSeverity.ERROR
        );

        assertIncomplete(result);
    }

    @Test
    void suppressesFindingsForPartiallyResolvedReferences() {

        List<MemberReference> references = references(0, 5);

        references.add(reference(
                METHOD_ID,
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.of("example.Other"),
                MemberReferenceKind.METHOD_CALL
        ));

        QualityReport result = detector.detect(
                project(references, List.of(), method()),
                2,
                FindingSeverity.WARNING
        );

        assertIncomplete(result);
    }

    @Test
    void reportsIncompleteAnalysisWhenOwnerIsMissing() {

        MemberReference reference = reference(
                METHOD_ID,
                MemberReferenceOrigin.METHOD,
                Optional.of("example.Other#save()"),
                Optional.empty(),
                MemberReferenceKind.METHOD_CALL
        );

        QualityReport result = detector.detect(
                project(List.of(reference), List.of(), method()),
                0,
                FindingSeverity.WARNING
        );

        assertIncomplete(result);
    }

    @Test
    void preservesMissingReferencePositionDiagnostic() {

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "MISSING_SOURCE_POSITION",
                DiagnosticSeverity.WARNING,
                "Missing member reference location",
                Optional.empty(),
                Optional.of(METHOD_ID)
        );

        QualityReport result = detector.detect(
                project(
                        references(0, 5),
                        List.of(diagnostic),
                        method()
                ),
                2,
                FindingSeverity.WARNING
        );

        assertIncomplete(result);
    }

    @Test
    void continuesWithIndependentMethods() {

        MethodInfo other = new MethodInfo(
                CLASS_ID + "#other()",
                CLASS_ID,
                "other",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(),
                Set.of(),
                location,
                0
        );

        List<MemberReference> references = references(0, 5);

        references.add(reference(
                other.getId(),
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.empty(),
                MemberReferenceKind.METHOD_CALL
        ));

        QualityReport result = detector.detect(
                project(references, List.of(), method(), other),
                2,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());
        assertEquals(1, result.getDiagnostics().size());

        assertEquals(
                METHOD_ID,
                result.getFindings().get(0)
                        .getElementId().orElseThrow()
        );

        assertEquals(
                other.getId(),
                result.getDiagnostics().get(0)
                        .getAffectedElementId().orElseThrow()
        );
    }

    @Test
    void handlesEmptyProject() {

        assertClean(
                detector.detect(
                        projectWithClasses(),
                        0,
                        FindingSeverity.WARNING
                )
        );
    }

    @Test
    void handlesMaximumThreshold() {

        assertClean(
                detector.detect(
                        project(references(0, 5), List.of(), method()),
                        Integer.MAX_VALUE,
                        FindingSeverity.WARNING
                )
        );
    }

    @Test
    void rejectsNegativeThreshold() {

        assertThrows(
                IllegalArgumentException.class,
                () -> detector.detect(
                        projectWithClasses(),
                        -1,
                        FindingSeverity.WARNING
                )
        );
    }

    @Test
    void rejectsNullProject() {

        assertThrows(
                NullPointerException.class,
                () -> detector.detect(
                        null,
                        0,
                        FindingSeverity.WARNING
                )
        );
    }

    @Test
    void rejectsNullSeverity() {

        assertThrows(
                NullPointerException.class,
                () -> detector.detect(
                        projectWithClasses(),
                        0,
                        null
                )
        );
    }


    @ParameterizedTest
    @CsvSource({
            "PARSE_ERROR, ERROR",
            "UNSUPPORTED_CONSTRUCT, WARNING",
            "DUPLICATE_CLASS_IDENTIFIER, WARNING",
            "UNRESOLVED_MEMBER, WARNING",
            "MISSING_SOURCE_POSITION, WARNING"
    })
    void suppressesFindingsForGlobalDiagnostics(
            String code,
            DiagnosticSeverity severity) {

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                code,
                severity,
                "Incomplete project analysis",
                Optional.empty(),
                Optional.empty()
        );

        QualityReport result = detector.detect(
                project(
                        references(0, 5),
                        List.of(diagnostic),
                        method()
                ),
                2,
                FindingSeverity.ERROR
        );

        assertIncomplete(result);
    }

    @Test
    void suppressesFindingForClassLevelDiagnostic() {

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "UNRESOLVED_MEMBER",
                DiagnosticSeverity.WARNING,
                "Incomplete class analysis",
                Optional.of(location),
                Optional.of(CLASS_ID)
        );

        QualityReport result = detector.detect(
                project(
                        references(0, 5),
                        List.of(diagnostic),
                        method()
                ),
                2,
                FindingSeverity.WARNING
        );

        assertIncomplete(result);
    }

    @Test
    void preservesFindingForUnrelatedDiagnostic() {

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "UNRESOLVED_MEMBER",
                DiagnosticSeverity.WARNING,
                "Unresolved member in another method",
                Optional.of(location),
                Optional.of(CLASS_ID + "#other()")
        );

        QualityReport result = detector.detect(
                project(
                        references(0, 5),
                        List.of(diagnostic),
                        method()
                ),
                2,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());
        assertTrue(result.getDiagnostics().isEmpty());

        assertEquals(
                METHOD_ID,
                result.getFindings().get(0)
                        .getElementId().orElseThrow()
        );
    }

    @Test
    void ignoresUnrelatedNonBlockingDiagnostic() {

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "UNRESOLVED_TYPE",
                DiagnosticSeverity.WARNING,
                "Unresolved structural type",
                Optional.of(location),
                Optional.of(CLASS_ID)
        );

        QualityReport result = detector.detect(
                project(
                        references(0, 5),
                        List.of(diagnostic),
                        method()
                ),
                2,
                FindingSeverity.WARNING
        );

        assertEquals(1, result.getFindings().size());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    private MethodInfo method() {

        return new MethodInfo(
                METHOD_ID,
                CLASS_ID,
                "work",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(),
                Set.of(),
                location,
                0
        );
    }

    private ProjectModel project(
            List<MemberReference> references,
            List<AnalysisDiagnostic> diagnostics,
            MethodInfo... methods) {

        return new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(createClass(CLASS_ID, location, methods)),
                List.of(),
                references,
                List.of(),
                diagnostics
        );
    }

    private List<MemberReference> references(
            int local,
            int foreign) {

        List<MemberReference> references = new ArrayList<>();

        for (int i = 0; i < local; i++) {

            references.add(reference(
                    METHOD_ID,
                    MemberReferenceOrigin.METHOD,
                    Optional.of(CLASS_ID + "#local" + i),
                    Optional.of(CLASS_ID),
                    MemberReferenceKind.FIELD_ACCESS
            ));
        }

        for (int i = 0; i < foreign; i++) {

            references.add(reference(
                    METHOD_ID,
                    MemberReferenceOrigin.METHOD,
                    Optional.of("example.Other#foreign" + i + "()"),
                    Optional.of("example.Other"),
                    MemberReferenceKind.METHOD_CALL
            ));
        }

        return references;
    }

    private MemberReference reference(
            String sourceId,
            MemberReferenceOrigin origin,
            Optional<String> targetId,
            Optional<String> owner,
            MemberReferenceKind kind) {

        return new MemberReference(
                CLASS_ID,
                sourceId,
                origin,
                targetId,
                owner,
                kind,
                location
        );
    }

    private void assertClean(QualityReport result) {

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
        assertTrue(result.getPackageCycles().isEmpty());
        assertTrue(result.getSkippedChecks().isEmpty());
    }

    private void assertIncomplete(QualityReport result) {

        assertTrue(result.getFindings().isEmpty());
        assertEquals(1, result.getDiagnostics().size());

        AnalysisDiagnostic diagnostic =
                result.getDiagnostics().get(0);

        assertEquals(
                "INCOMPLETE_REFERENCE_ANALYSIS",
                diagnostic.getCode()
        );

        assertEquals(
                DiagnosticSeverity.ERROR,
                diagnostic.getSeverity()
        );

        assertEquals(
                METHOD_ID,
                diagnostic.getAffectedElementId().orElseThrow()
        );
    }
}