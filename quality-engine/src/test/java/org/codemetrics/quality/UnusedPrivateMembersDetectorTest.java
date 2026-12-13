package org.codemetrics.quality;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class UnusedPrivateMembersDetectorTest {

    private static final String CLASS_ID = "example.Example";

    private final UnusedPrivateMembersDetector detector =
            new UnusedPrivateMembersDetector();

    private final SourceLocation location =
            new SourceLocation(
                    Path.of("Example.java"), 1, 1, 20, 2
            );

    @Test
    void detectsUnusedPrivateField() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(),
                List.of()
        );

        assertFinding(result, field.getId(), "field");
    }

    @Test
    void detectsUnusedPrivateMethod() {

        MethodInfo method = method("work", Set.of(Modifier.PRIVATE));

        QualityReport result = analyze(
                List.of(),
                List.of(method),
                List.of(),
                List.of()
        );

        assertFinding(result, method.getId(), "method");
    }

    @Test
    void detectsUnusedPrivateConstructor() {

        MethodInfo constructor = constructor();

        QualityReport result = analyze(
                List.of(),
                List.of(constructor),
                List.of(),
                List.of()
        );

        assertFinding(result, constructor.getId(), "constructor");
    }

    @Test
    void ignoresReferencedPrivateField() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(reference(
                        CLASS_ID,
                        field.getId(),
                        MemberReferenceOrigin.METHOD,
                        MemberReferenceKind.FIELD_ACCESS
                )),
                List.of()
        );

        assertClean(result);
    }

    @Test
    void ignoresReferencedPrivateMethod() {

        MethodInfo method = method("work", Set.of(Modifier.PRIVATE));

        QualityReport result = analyze(
                List.of(),
                List.of(method),
                List.of(reference(
                        CLASS_ID,
                        method.getId(),
                        MemberReferenceOrigin.METHOD,
                        MemberReferenceKind.METHOD_CALL
                )),
                List.of()
        );

        assertClean(result);
    }

    @Test
    void ignoresReferencedPrivateConstructor() {

        MethodInfo constructor = constructor();

        QualityReport result = analyze(
                List.of(),
                List.of(constructor),
                List.of(reference(
                        CLASS_ID,
                        constructor.getId(),
                        MemberReferenceOrigin.METHOD,
                        MemberReferenceKind.METHOD_CALL
                )),
                List.of()
        );

        assertClean(result);
    }

    @ParameterizedTest
    @EnumSource(
            value = Modifier.class,
            names = {"PUBLIC", "PROTECTED"}
    )
    void ignoresNonPrivateMembers(Modifier modifier) {

        QualityReport result = analyze(
                List.of(field("value", Set.of(modifier))),
                List.of(method("work", Set.of(modifier))),
                List.of(),
                List.of()
        );

        assertClean(result);
    }

    @Test
    void ignoresPackagePrivateMembers() {

        QualityReport result = analyze(
                List.of(field("value", Set.of())),
                List.of(method("work", Set.of())),
                List.of(),
                List.of()
        );

        assertClean(result);
    }

    @ParameterizedTest
    @EnumSource(MemberReferenceOrigin.class)
    void recognizesReferencesFromEverySupportedOrigin(
            MemberReferenceOrigin origin) {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(reference(
                        CLASS_ID,
                        field.getId(),
                        origin,
                        MemberReferenceKind.FIELD_ACCESS
                )),
                List.of()
        );

        assertClean(result);
    }

    @Test
    void recognizesReferencesFromNestedClasses() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(reference(
                        CLASS_ID + ".Nested",
                        field.getId(),
                        MemberReferenceOrigin.METHOD,
                        MemberReferenceKind.FIELD_ACCESS
                )),
                List.of()
        );

        assertClean(result);
    }

    @Test
    void distinguishesOverloadedMethods() {

        MethodInfo first = method("work", Set.of(Modifier.PRIVATE));

        MethodInfo second = new MethodInfo(
                CLASS_ID + "#work(int)",
                CLASS_ID,
                "work",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(new ParameterInfo("n", "int")),
                Set.of(Modifier.PRIVATE),
                location,
                0
        );

        QualityReport result = analyze(
                List.of(),
                List.of(first, second),
                List.of(reference(
                        CLASS_ID,
                        second.getId(),
                        MemberReferenceOrigin.METHOD,
                        MemberReferenceKind.METHOD_CALL
                )),
                List.of()
        );

        assertFinding(result, first.getId(), "method");
    }

    @Test
    void distinguishesOverloadedConstructors() {

        MethodInfo first = constructor();

        MethodInfo second = new MethodInfo(
                CLASS_ID + "#<init>(int)",
                CLASS_ID,
                "<init>",
                MemberKind.CONSTRUCTOR,
                Optional.empty(),
                List.of(new ParameterInfo("n", "int")),
                Set.of(Modifier.PRIVATE),
                location,
                0
        );

        QualityReport result = analyze(
                List.of(),
                List.of(first, second),
                List.of(reference(
                        CLASS_ID,
                        second.getId(),
                        MemberReferenceOrigin.METHOD,
                        MemberReferenceKind.METHOD_CALL
                )),
                List.of()
        );

        assertFinding(result, first.getId(), "constructor");
    }

    @Test
    void unrelatedMemberDoesNotCountAsUsage() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(new MemberReference(
                        CLASS_ID,
                        CLASS_ID + "#run()",
                        MemberReferenceOrigin.METHOD,
                        Optional.of("example.Other#value"),
                        Optional.of("example.Other"),
                        MemberReferenceKind.FIELD_ACCESS,
                        location
                )),
                List.of()
        );

        assertFinding(result, field.getId(), "field");
    }

    @Test
    void handlesRepeatedReferences() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        MemberReference reference = reference(
                CLASS_ID,
                field.getId(),
                MemberReferenceOrigin.METHOD,
                MemberReferenceKind.FIELD_ACCESS
        );

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(reference, reference, reference),
                List.of()
        );

        assertClean(result);
    }

    @Test
    void detectsSeveralUnusedMembers() {

        QualityReport result = analyze(
                List.of(field("value", Set.of(Modifier.PRIVATE))),
                List.of(
                        method("work", Set.of(Modifier.PRIVATE)),
                        constructor()
                ),
                List.of(),
                List.of()
        );

        assertEquals(3, result.getFindings().size());
        assertTrue(result.getDiagnostics().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(FindingSeverity.class)
    void supportsEveryFindingSeverity(FindingSeverity severity) {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        QualityReport result = detector.detect(
                project(
                        List.of(field),
                        List.of(),
                        List.of(),
                        List.of()
                ),
                severity
        );

        assertEquals(1, result.getFindings().size());

        assertEquals(
                severity,
                result.getFindings().get(0).getSeverity()
        );
    }

    @Test
    void suppressesFindingForUnresolvedTarget() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        MemberReference unresolved = new MemberReference(
                CLASS_ID,
                CLASS_ID + "#run()",
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.empty(),
                MemberReferenceKind.FIELD_ACCESS,
                location
        );

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(unresolved),
                List.of()
        );

        assertIncomplete(result, field.getId());
    }

    @Test
    void suppressesFindingForPartiallyResolvedTarget() {

        MethodInfo method = method("work", Set.of(Modifier.PRIVATE));

        MemberReference unresolved = new MemberReference(
                CLASS_ID,
                CLASS_ID + "#run()",
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.of(CLASS_ID),
                MemberReferenceKind.METHOD_CALL,
                location
        );

        QualityReport result = analyze(
                List.of(),
                List.of(method),
                List.of(unresolved),
                List.of()
        );

        assertIncomplete(result, method.getId());
    }

    @Test
    void partialReferenceToOtherOwnerDoesNotSuppressFinding() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        MemberReference unresolved = new MemberReference(
                CLASS_ID,
                CLASS_ID + "#run()",
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.of("example.Other"),
                MemberReferenceKind.FIELD_ACCESS,
                location
        );

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(unresolved),
                List.of()
        );

        assertFinding(result, field.getId(), "field");
    }

    @Test
    void preservesConfirmedUsageDuringIncompleteAnalysis() {

        FieldInfo used = field("used", Set.of(Modifier.PRIVATE));
        FieldInfo unknown = field("unknown", Set.of(Modifier.PRIVATE));

        MemberReference unresolved = new MemberReference(
                CLASS_ID,
                CLASS_ID + "#run()",
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.empty(),
                MemberReferenceKind.FIELD_ACCESS,
                location
        );

        QualityReport result = analyze(
                List.of(used, unknown),
                List.of(),
                List.of(
                        reference(
                                CLASS_ID,
                                used.getId(),
                                MemberReferenceOrigin.METHOD,
                                MemberReferenceKind.FIELD_ACCESS
                        ),
                        unresolved
                ),
                List.of()
        );

        assertIncomplete(result, unknown.getId());
    }

    @Test
    void suppressesFindingWhenReferenceLocationIsMissing() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "MISSING_SOURCE_POSITION",
                DiagnosticSeverity.WARNING,
                "Missing member reference location",
                Optional.empty(),
                Optional.of(CLASS_ID + "#run()")
        );

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(),
                List.of(diagnostic)
        );

        assertIncomplete(result, field.getId());
    }

    @Test
    void suppressesFindingForUnsupportedConstruct() {

        MethodInfo method = method("work", Set.of(Modifier.PRIVATE));

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "UNSUPPORTED_CONSTRUCT",
                DiagnosticSeverity.WARNING,
                "Unsupported source construct",
                Optional.empty(),
                Optional.empty()
        );

        QualityReport result = analyze(
                List.of(),
                List.of(method),
                List.of(),
                List.of(diagnostic)
        );

        assertIncomplete(result, method.getId());
    }

    @Test
    void suppressesFindingWhenParsingFailed() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "PARSE_ERROR",
                DiagnosticSeverity.ERROR,
                "Unable to parse source",
                Optional.empty(),
                Optional.empty()
        );

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(),
                List.of(diagnostic)
        );

        assertIncomplete(result, field.getId());
    }

    @Test
    void suppressesFindingForUnrepresentedUnresolvedDiagnostic() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "UNRESOLVED_MEMBER",
                DiagnosticSeverity.WARNING,
                "Unable to resolve member",
                Optional.of(location),
                Optional.of(CLASS_ID + "#run()")
        );

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(),
                List.of(diagnostic)
        );

        assertIncomplete(result, field.getId());
    }

    @Test
    void handlesEmptyProject() {

        ProjectModel project = new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );

        assertClean(
                detector.detect(project, FindingSeverity.WARNING)
        );
    }

    @Test
    void handlesClassWithoutMembers() {

        assertClean(
                analyze(
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void rejectsNullProject() {

        assertThrows(
                NullPointerException.class,
                () -> detector.detect(
                        null,
                        FindingSeverity.WARNING
                )
        );
    }

    @Test
    void rejectsNullSeverity() {

        assertThrows(
                NullPointerException.class,
                () -> detector.detect(
                        project(
                                List.of(),
                                List.of(),
                                List.of(),
                                List.of()
                        ),
                        null
                )
        );
    }


    @Test
    void preservesKnownUsageWhenTargetOwnerIsMissing() {

        FieldInfo used = field("used", Set.of(Modifier.PRIVATE));
        FieldInfo unknown = field("unknown", Set.of(Modifier.PRIVATE));

        MemberReference reference = new MemberReference(
                CLASS_ID,
                CLASS_ID + "#run()",
                MemberReferenceOrigin.METHOD,
                Optional.of(used.getId()),
                Optional.empty(),
                MemberReferenceKind.FIELD_ACCESS,
                location
        );

        QualityReport result = analyze(
                List.of(used, unknown),
                List.of(),
                List.of(reference),
                List.of()
        );

        assertIncomplete(result, unknown.getId());
    }

    @Test
    void suppressesFindingForDuplicateClassDiagnostic() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "DUPLICATE_CLASS_IDENTIFIER",
                DiagnosticSeverity.WARNING,
                "Duplicate class declaration",
                Optional.of(location),
                Optional.of(CLASS_ID)
        );

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(),
                List.of(diagnostic)
        );

        assertIncomplete(result, field.getId());
    }

    @Test
    void localizesRepresentedUnresolvedDiagnostic() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        String sourceId = CLASS_ID + "#run()";

        MemberReference unresolved = new MemberReference(
                CLASS_ID,
                sourceId,
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.of("example.Other"),
                MemberReferenceKind.METHOD_CALL,
                location
        );

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "UNRESOLVED_MEMBER",
                DiagnosticSeverity.WARNING,
                "Unresolved member of another class",
                Optional.of(location),
                Optional.of(sourceId)
        );

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(unresolved),
                List.of(diagnostic)
        );

        assertFinding(result, field.getId(), "field");
    }

    @Test
    void suppressesFindingForMismatchedUnresolvedDiagnostic() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        MemberReference unresolved = new MemberReference(
                CLASS_ID,
                CLASS_ID + "#run()",
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.of("example.Other"),
                MemberReferenceKind.METHOD_CALL,
                location
        );

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "UNRESOLVED_MEMBER",
                DiagnosticSeverity.WARNING,
                "Unrepresented unresolved member",
                Optional.of(location),
                Optional.of(CLASS_ID + "#other()")
        );

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(unresolved),
                List.of(diagnostic)
        );

        assertIncomplete(result, field.getId());
    }

    @Test
    void resolvedReferenceDoesNotRepresentUnresolvedDiagnostic() {

        FieldInfo used = field("used", Set.of(Modifier.PRIVATE));
        FieldInfo unknown = field("unknown", Set.of(Modifier.PRIVATE));

        MemberReference resolved = reference(
                CLASS_ID,
                used.getId(),
                MemberReferenceOrigin.METHOD,
                MemberReferenceKind.FIELD_ACCESS
        );

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "UNRESOLVED_MEMBER",
                DiagnosticSeverity.WARNING,
                "Another member could not be resolved",
                Optional.of(location),
                Optional.of(resolved.getSourceElementId())
        );

        QualityReport result = analyze(
                List.of(used, unknown),
                List.of(),
                List.of(resolved),
                List.of(diagnostic)
        );

        assertIncomplete(result, unknown.getId());
    }


    @Test
    void ignoresUnrelatedNonBlockingDiagnostic() {

        FieldInfo field = field("value", Set.of(Modifier.PRIVATE));

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "UNRESOLVED_TYPE",
                DiagnosticSeverity.WARNING,
                "Unresolved structural type",
                Optional.of(location),
                Optional.of(CLASS_ID)
        );

        QualityReport result = analyze(
                List.of(field),
                List.of(),
                List.of(),
                List.of(diagnostic)
        );

        assertFinding(result, field.getId(), "field");
    }

    private FieldInfo field(
            String name,
            Set<Modifier> modifiers) {

        return new FieldInfo(
                CLASS_ID + "#" + name,
                CLASS_ID,
                name,
                "int",
                modifiers,
                location
        );
    }

    private MethodInfo method(
            String name,
            Set<Modifier> modifiers) {

        return new MethodInfo(
                CLASS_ID + "#" + name + "()",
                CLASS_ID,
                name,
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(),
                modifiers,
                location,
                0
        );
    }

    private MethodInfo constructor() {

        return new MethodInfo(
                CLASS_ID + "#<init>()",
                CLASS_ID,
                "<init>",
                MemberKind.CONSTRUCTOR,
                Optional.empty(),
                List.of(),
                Set.of(Modifier.PRIVATE),
                location,
                0
        );
    }

    private MemberReference reference(
            String sourceClass,
            String targetId,
            MemberReferenceOrigin origin,
            MemberReferenceKind kind) {

        return new MemberReference(
                sourceClass,
                sourceClass + "#run()",
                origin,
                Optional.of(targetId),
                Optional.of(CLASS_ID),
                kind,
                location
        );
    }

    private ProjectModel project(
            List<FieldInfo> fields,
            List<MethodInfo> methods,
            List<MemberReference> references,
            List<AnalysisDiagnostic> diagnostics) {

        ClassInfo classInfo = new ClassInfo(
                CLASS_ID,
                "example",
                TypeKind.CLASS,
                Set.of(),
                Optional.empty(),
                List.of(),
                fields,
                methods,
                location
        );

        return new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(classInfo),
                List.of(),
                references,
                List.of(),
                diagnostics
        );
    }

    private QualityReport analyze(
            List<FieldInfo> fields,
            List<MethodInfo> methods,
            List<MemberReference> references,
            List<AnalysisDiagnostic> diagnostics) {

        return detector.detect(
                project(fields, methods, references, diagnostics),
                FindingSeverity.WARNING
        );
    }

    private void assertFinding(
            QualityReport result,
            String memberId,
            String kind) {

        assertEquals(1, result.getFindings().size());
        assertTrue(result.getDiagnostics().isEmpty());

        QualityFinding finding = result.getFindings().get(0);

        assertEquals(
                "UNUSED_PRIVATE_MEMBERS",
                finding.getFindingId()
        );

        assertEquals(
                FindingSeverity.WARNING,
                finding.getSeverity()
        );

        assertEquals(
                memberId,
                finding.getElementId().orElseThrow()
        );

        assertTrue(finding.getMessage().contains(kind));

        assertTrue(
                finding.getMessage().contains("no resolved reference")
        );

        CodeSmellTestFixtures.assertSameCoordinates(
                location,
                finding.getLocation().orElseThrow()
        );
    }

    private void assertIncomplete(
            QualityReport result,
            String memberId) {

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
                memberId,
                diagnostic.getAffectedElementId().orElseThrow()
        );
    }

    private void assertClean(QualityReport result) {

        assertTrue(result.getFindings().isEmpty());
        assertTrue(result.getDiagnostics().isEmpty());
        assertTrue(result.getPackageCycles().isEmpty());
        assertTrue(result.getSkippedChecks().isEmpty());
    }
}