package org.codemetrics.quality;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DefaultQualityEngineReferenceSmellsTest {

    @Test
    void integratesReferenceBasedSmells() {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 10, 2
        );

        MethodInfo method = new MethodInfo(
                "Example#work()",
                "Example",
                "work",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(),
                Set.of(),
                location,
                0
        );

        FieldInfo field = new FieldInfo(
                "Example#unused",
                "Example",
                "unused",
                "int",
                Set.of(Modifier.PRIVATE),
                location
        );

        ClassInfo type = new ClassInfo(
                "Example",
                "",
                TypeKind.CLASS,
                Set.of(),
                Optional.empty(),
                List.of(),
                List.of(field),
                List.of(method),
                location
        );

        MemberReference reference = new MemberReference(
                "Example",
                method.getId(),
                MemberReferenceOrigin.METHOD,
                Optional.of("Other#save()"),
                Optional.of("Other"),
                MemberReferenceKind.METHOD_CALL,
                location
        );

        ProjectModel project = new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(type),
                List.of(),
                List.of(reference, reference, reference),
                List.of(),
                List.of()
        );

        QualityReport report = new DefaultQualityEngine().evaluate(
                project,
                new MetricsReport(List.of()),
                List.of(),
                Map.of("FEATURE_ENVY", 2.0),
                Map.of(
                        "FEATURE_ENVY", FindingSeverity.ERROR,
                        "UNUSED_PRIVATE_MEMBERS", FindingSeverity.INFO
                )
        );

        assertEquals(2, report.getFindings().size());

        assertTrue(report.getFindings().stream().anyMatch(finding ->
                finding.getFindingId().equals("FEATURE_ENVY")
                        && finding.getSeverity() == FindingSeverity.ERROR
                        && finding.getElementId()
                        .filter(method.getId()::equals).isPresent()
        ));

        assertTrue(report.getFindings().stream().anyMatch(finding ->
                finding.getFindingId().equals("UNUSED_PRIVATE_MEMBERS")
                        && finding.getSeverity() == FindingSeverity.INFO
                        && finding.getElementId()
                        .filter(field.getId()::equals).isPresent()
        ));

        assertTrue(report.getDiagnostics().isEmpty());

        assertEquals(
                List.of("LONG_METHOD", "LONG_PARAMETER_LIST", "GOD_CLASS", "MAX_CLASS_CC"),
                report.getSkippedChecks()
        );
    }

    @Test
    void usesDefaultWarningSeverityForFeatureEnvy() {

        QualityReport report = evaluateReferenceSmellFixture(
                Map.of("FEATURE_ENVY", 2.0),
                Map.of(),
                false
        );

        assertEquals(1, report.getFindings().size());

        QualityFinding finding = report.getFindings().get(0);

        assertEquals("FEATURE_ENVY", finding.getFindingId());

        assertEquals(
                FindingSeverity.WARNING,
                finding.getSeverity()
        );

        assertTrue(report.getDiagnostics().isEmpty());

        assertFalse(
                report.getSkippedChecks().contains("FEATURE_ENVY")
        );

        assertTrue(
                report.getSkippedChecks()
                        .contains("UNUSED_PRIVATE_MEMBERS")
        );
    }

    @Test
    void doesNotReportReferenceSmellsWhenDisabled() {

        QualityReport report = evaluateReferenceSmellFixture(
                Map.of(),
                Map.of(),
                false
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());

        assertEquals(
                List.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"
                ),
                report.getSkippedChecks()
        );
    }

    @Test
    void doesNotRunFeatureEnvyWithSeverityButNoThreshold() {

        QualityReport report = evaluateReferenceSmellFixture(
                Map.of(),
                Map.of("FEATURE_ENVY", FindingSeverity.WARNING),
                false
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());

        assertTrue(
                report.getSkippedChecks().contains("FEATURE_ENVY")
        );
    }

    @Test
    void runsUnusedPrivateMembersIndependently() {

        QualityReport report = evaluateReferenceSmellFixture(
                Map.of(),
                Map.of(
                        "UNUSED_PRIVATE_MEMBERS",
                        FindingSeverity.ERROR
                ),
                false
        );

        assertEquals(1, report.getFindings().size());

        QualityFinding finding = report.getFindings().get(0);

        assertEquals(
                "UNUSED_PRIVATE_MEMBERS",
                finding.getFindingId()
        );

        assertEquals(FindingSeverity.ERROR, finding.getSeverity());

        assertEquals(
                "Example#unused",
                finding.getElementId().orElseThrow()
        );

        assertTrue(report.getDiagnostics().isEmpty());

        assertTrue(
                report.getSkippedChecks().contains("FEATURE_ENVY")
        );

        assertFalse(
                report.getSkippedChecks()
                        .contains("UNUSED_PRIVATE_MEMBERS")
        );
    }

    @Test
    void preservesIncompleteDiagnosticsFromBothReferenceDetectors() {

        QualityReport report = evaluateReferenceSmellFixture(
                Map.of("FEATURE_ENVY", 2.0),
                Map.of(
                        "FEATURE_ENVY", FindingSeverity.ERROR,
                        "UNUSED_PRIVATE_MEMBERS", FindingSeverity.ERROR
                ),
                true
        );

        assertTrue(report.getFindings().isEmpty());

        assertEquals(2, report.getDiagnostics().size());

        for (AnalysisDiagnostic diagnostic : report.getDiagnostics()) {

            assertEquals(
                    "INCOMPLETE_REFERENCE_ANALYSIS",
                    diagnostic.getCode()
            );

            assertEquals(
                    DiagnosticSeverity.ERROR,
                    diagnostic.getSeverity()
            );
        }

        assertTrue(
                report.getDiagnostics().stream().anyMatch(diagnostic ->
                        diagnostic.getAffectedElementId()
                                .filter("Example#work(int,int,int)"::equals)
                                .isPresent()
                )
        );

        assertTrue(
                report.getDiagnostics().stream().anyMatch(diagnostic ->
                        diagnostic.getAffectedElementId()
                                .filter("Example#unused"::equals)
                                .isPresent()
                )
        );

        assertFalse(
                report.getSkippedChecks().contains("FEATURE_ENVY")
        );

        assertFalse(
                report.getSkippedChecks()
                        .contains("UNUSED_PRIVATE_MEMBERS")
        );
    }

    @Test
    void doesNotProduceIncompleteDiagnosticsForDisabledDetectors() {

        QualityReport report = evaluateReferenceSmellFixture(
                Map.of(),
                Map.of(),
                true
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());

        assertTrue(
                report.getSkippedChecks().contains("FEATURE_ENVY")
        );

        assertTrue(
                report.getSkippedChecks()
                        .contains("UNUSED_PRIVATE_MEMBERS")
        );
    }

    @Test
    void combinesAllFiveSmellDetectors() {

        QualityReport report = evaluateReferenceSmellFixture(
                Map.of(
                        "LONG_METHOD", 10.0,
                        "LONG_PARAMETER_LIST", 2.0,
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0,
                        "FEATURE_ENVY", 2.0
                ),
                Map.of(
                        "LONG_METHOD", FindingSeverity.ERROR,
                        "LONG_PARAMETER_LIST", FindingSeverity.INFO,
                        "GOD_CLASS", FindingSeverity.WARNING,
                        "FEATURE_ENVY", FindingSeverity.ERROR,
                        "UNUSED_PRIVATE_MEMBERS", FindingSeverity.INFO
                ),
                false
        );

        Map<String, FindingSeverity> expected = Map.of(
                "LONG_METHOD", FindingSeverity.ERROR,
                "LONG_PARAMETER_LIST", FindingSeverity.INFO,
                "GOD_CLASS", FindingSeverity.WARNING,
                "FEATURE_ENVY", FindingSeverity.ERROR,
                "UNUSED_PRIVATE_MEMBERS", FindingSeverity.INFO
        );

        assertEquals(5, report.getFindings().size());

        for (QualityFinding finding : report.getFindings()) {

            assertTrue(
                    expected.containsKey(finding.getFindingId())
            );

            assertEquals(
                    expected.get(finding.getFindingId()),
                    finding.getSeverity()
            );

            assertTrue(finding.getElementId().isPresent());
            assertTrue(finding.getLocation().isPresent());
        }

        assertEquals(
                5,
                report.getFindings().stream()
                        .map(QualityFinding::getFindingId)
                        .distinct()
                        .count()
        );

        assertTrue(report.getDiagnostics().isEmpty());
        assertEquals(List.of("MAX_CLASS_CC"), report.getSkippedChecks());
        assertTrue(report.getPackageCycles().isEmpty());
    }

    private QualityReport evaluateReferenceSmellFixture(
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities,
            boolean incomplete) {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"),
                1, 1, 20, 2
        );

        MethodInfo method = new MethodInfo(
                "Example#work(int,int,int)",
                "Example",
                "work",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(
                        new ParameterInfo("a", "int"),
                        new ParameterInfo("b", "int"),
                        new ParameterInfo("c", "int")
                ),
                Set.of(),
                location,
                0
        );

        FieldInfo field = new FieldInfo(
                "Example#unused",
                "Example",
                "unused",
                "int",
                Set.of(Modifier.PRIVATE),
                location
        );

        ClassInfo type = new ClassInfo(
                "Example",
                "",
                TypeKind.CLASS,
                Set.of(),
                Optional.empty(),
                List.of(),
                List.of(field),
                List.of(method),
                location
        );

        List<MemberReference> references = new ArrayList<>();

        for (int i = 0; i < 3; i++) {

            references.add(new MemberReference(
                    "Example",
                    method.getId(),
                    MemberReferenceOrigin.METHOD,
                    Optional.of("Other#call" + i + "()"),
                    Optional.of("Other"),
                    MemberReferenceKind.METHOD_CALL,
                    location
            ));
        }

        if (incomplete) {

            references.add(new MemberReference(
                    "Example",
                    method.getId(),
                    MemberReferenceOrigin.METHOD,
                    Optional.empty(),
                    Optional.empty(),
                    MemberReferenceKind.METHOD_CALL,
                    location
            ));
        }

        ProjectModel project = new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(type),
                List.of(),
                references,
                List.of(),
                List.of()
        );

        MetricsReport metrics = new MetricsReport(
                List.of(
                        new MetricValue(
                                MetricKind.LOC,
                                method.getId(),
                                20,
                                true
                        ),
                        new MetricValue(
                                MetricKind.LOC,
                                "Example",
                                150,
                                true
                        ),
                        new MetricValue(
                                MetricKind.CC,
                                "Example",
                                30,
                                true
                        ),
                        new MetricValue(
                                MetricKind.CBO,
                                "Example",
                                10,
                                true
                        )
                )
        );

        return new DefaultQualityEngine().evaluate(
                project,
                metrics,
                List.of(),
                thresholds,
                severities
        );
    }
}