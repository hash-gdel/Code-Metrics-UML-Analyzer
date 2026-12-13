package org.codemetrics.quality;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DefaultQualityEngineMetricSmellsTest {

    @Test
    void detectsLongMethods() {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 20, 2
        );

        MethodInfo method = new MethodInfo(
                "example.Example#work()",
                "example.Example",
                "work",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(),
                Set.of(),
                location,
                0
        );

        ClassInfo classInfo = CodeSmellTestFixtures.createClass(
                "example.Example", location, method
        );

        ProjectModel project =
                CodeSmellTestFixtures.projectWithClasses(classInfo);

        MetricsReport metrics = new MetricsReport(
                List.of(new MetricValue(
                        MetricKind.LOC,
                        method.getId(),
                        20,
                        true
                ))
        );

        QualityReport report = new DefaultQualityEngine().evaluate(
                project,
                metrics,
                List.of(),
                Map.of("LONG_METHOD", 10.0),
                Map.of()
        );

        assertEquals(1, report.getFindings().size());

        assertEquals(
                "LONG_METHOD",
                report.getFindings().get(0).getFindingId()
        );

        assertEquals(
                FindingSeverity.WARNING,
                report.getFindings().get(0).getSeverity()
        );
    }

    @Test
    void detectsLongParameterLists() {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 10, 2
        );

        MethodInfo method = new MethodInfo(
                "example.Example#work(int,int,int)",
                "example.Example",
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

        ClassInfo classInfo = CodeSmellTestFixtures.createClass(
                "example.Example", location, method
        );

        ProjectModel project =
                CodeSmellTestFixtures.projectWithClasses(classInfo);

        QualityReport report = new DefaultQualityEngine().evaluate(
                project,
                new MetricsReport(List.of()),
                List.of(),
                Map.of("LONG_PARAMETER_LIST", 2.0),
                Map.of()
        );

        assertEquals(1, report.getFindings().size());

        assertEquals(
                "LONG_PARAMETER_LIST",
                report.getFindings().get(0).getFindingId()
        );

        assertEquals(
                FindingSeverity.WARNING,
                report.getFindings().get(0).getSeverity()
        );
    }

    @Test
    void preservesIncompleteMetricDiagnostics() {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 20, 2
        );

        MethodInfo method = new MethodInfo(
                "example.Example#work()",
                "example.Example",
                "work",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(),
                Set.of(),
                location,
                0
        );

        ClassInfo classInfo = CodeSmellTestFixtures.createClass(
                "example.Example", location, method
        );

        ProjectModel project =
                CodeSmellTestFixtures.projectWithClasses(classInfo);

        MetricsReport metrics = new MetricsReport(List.of());

        QualityReport report = new DefaultQualityEngine().evaluate(
                project,
                metrics,
                List.of(),
                Map.of("LONG_METHOD", 10.0),
                Map.of()
        );

        assertTrue(report.getFindings().isEmpty());

        assertEquals(1, report.getDiagnostics().size());

        assertEquals(
                "INCOMPLETE_METRIC",
                report.getDiagnostics().get(0).getCode()
        );

        assertEquals(
                DiagnosticSeverity.ERROR,
                report.getDiagnostics().get(0).getSeverity()
        );
    }

    @Test
    void continuesAnalysisWhenLocIsMissing() {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 20, 2
        );

        MethodInfo method = new MethodInfo(
                "ui.Example#work(int,int,int)",
                "ui.Example",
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

        ClassInfo classInfo = CodeSmellTestFixtures.createClass(
                "ui.Example", location, method
        );

        ProjectModel project = new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(classInfo),
                List.of(),
                List.of(),
                List.of(
                        new DependencyEdge(
                                "ui", "database", "test", location
                        ),
                        new DependencyEdge(
                                "database", "ui", "test", location
                        )
                ),
                List.of()
        );

        QualityReport report = new DefaultQualityEngine().evaluate(
                project,
                new MetricsReport(List.of()),
                List.of(new ArchitectureRule("ui", "database")),
                Map.of(
                        "LONG_METHOD", 10.0,
                        "LONG_PARAMETER_LIST", 2.0
                ),
                Map.of()
        );

        assertEquals(2, report.getFindings().size());

        assertTrue(report.getFindings().stream().anyMatch(
                f -> f.getFindingId().equals("LONG_PARAMETER_LIST")
        ));

        assertTrue(report.getFindings().stream().anyMatch(
                f -> f.getFindingId().equals("FORBIDDEN_DEPENDENCY")
        ));

        assertEquals(
                List.of(List.of("database", "ui")),
                report.getPackageCycles()
        );

        assertEquals(1, report.getDiagnostics().size());

        assertEquals(
                "INCOMPLETE_METRIC",
                report.getDiagnostics().get(0).getCode()
        );

        assertEquals(
                List.of(
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"
                ),
                report.getSkippedChecks()
        );
    }

    @Test
    void detectsGodClassWithDefaultSeverity() {

        QualityReport report = evaluateGodClass(Map.of());

        assertEquals(1, report.getFindings().size());

        QualityFinding finding = report.getFindings().get(0);

        assertEquals("GOD_CLASS", finding.getFindingId());
        assertEquals(FindingSeverity.WARNING, finding.getSeverity());

        assertEquals(
                "example.Example",
                finding.getElementId().orElseThrow()
        );

        assertTrue(report.getDiagnostics().isEmpty());

        assertEquals(
                List.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"
                ),
                report.getSkippedChecks()
        );
    }

    @ParameterizedTest
    @EnumSource(FindingSeverity.class)
    void detectsGodClassWithConfiguredSeverity(
            FindingSeverity severity) {

        QualityReport report = evaluateGodClass(
                Map.of("GOD_CLASS", severity)
        );

        assertEquals(1, report.getFindings().size());

        assertEquals(
                "GOD_CLASS",
                report.getFindings().get(0).getFindingId()
        );

        assertEquals(
                severity,
                report.getFindings().get(0).getSeverity()
        );

        assertTrue(report.getDiagnostics().isEmpty());

        assertFalse(
                report.getSkippedChecks().contains("GOD_CLASS")
        );
    }

    @Test
    void preservesIncompleteGodClassMetrics() {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 150, 2
        );

        ProjectModel project =
                CodeSmellTestFixtures.projectWithClasses(
                        CodeSmellTestFixtures.createClass(
                                "example.Example", location
                        )
                );

        MetricsReport metrics = new MetricsReport(
                List.of(
                        new MetricValue(
                                MetricKind.LOC,
                                "example.Example",
                                150,
                                true
                        ),
                        new MetricValue(
                                MetricKind.CC,
                                "example.Example",
                                30,
                                true
                        ),
                        new MetricValue(
                                MetricKind.CBO,
                                "example.Example",
                                null,
                                false
                        )
                )
        );

        QualityReport report = new DefaultQualityEngine().evaluate(
                project,
                metrics,
                List.of(),
                Map.of(
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0
                ),
                Map.of("GOD_CLASS", FindingSeverity.ERROR)
        );

        assertTrue(report.getFindings().isEmpty());
        assertEquals(1, report.getDiagnostics().size());

        AnalysisDiagnostic diagnostic =
                report.getDiagnostics().get(0);

        assertEquals("INCOMPLETE_METRIC", diagnostic.getCode());

        assertEquals(
                DiagnosticSeverity.ERROR,
                diagnostic.getSeverity()
        );

        assertTrue(diagnostic.getMessage().contains("CBO"));

        assertFalse(
                report.getSkippedChecks().contains("GOD_CLASS")
        );
    }

    private QualityReport evaluateGodClass(
            Map<String, FindingSeverity> severities) {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 150, 2
        );

        ProjectModel project =
                CodeSmellTestFixtures.projectWithClasses(
                        CodeSmellTestFixtures.createClass(
                                "example.Example", location
                        )
                );

        MetricsReport metrics = new MetricsReport(
                List.of(
                        new MetricValue(
                                MetricKind.LOC,
                                "example.Example",
                                150,
                                true
                        ),
                        new MetricValue(
                                MetricKind.CC,
                                "example.Example",
                                30,
                                true
                        ),
                        new MetricValue(
                                MetricKind.CBO,
                                "example.Example",
                                10,
                                true
                        )
                )
        );

        return new DefaultQualityEngine().evaluate(
                project,
                metrics,
                List.of(),
                Map.of(
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0
                ),
                severities
        );
    }
}