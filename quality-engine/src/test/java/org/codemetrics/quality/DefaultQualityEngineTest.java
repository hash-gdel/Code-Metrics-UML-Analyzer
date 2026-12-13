package org.codemetrics.quality;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DefaultQualityEngineTest {

    @Test
    void returnsNoFindingsForEmptyProject() {

        ProjectModel project = new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );

        MetricsReport metrics = new MetricsReport(List.of());

        DefaultQualityEngine engine = new DefaultQualityEngine();

        QualityReport report = engine.evaluate(
                project,
                metrics,
                List.of(),
                Map.of(),
                Map.of()
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getPackageCycles().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());

        assertEquals(
                Set.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"
                ),
                Set.copyOf(report.getSkippedChecks())
        );
    }

    @Test
    void detectsPackageCycles() {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 1, 10
        );

        List<DependencyEdge> dependencies = List.of(
                new DependencyEdge(
                        "ui", "database", "FIELD_TYPE", location
                ),
                new DependencyEdge(
                        "database", "ui", "FIELD_TYPE", location
                )
        );

        ProjectModel project = new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                dependencies,
                List.of()
        );

        DefaultQualityEngine engine = new DefaultQualityEngine();

        QualityReport report = engine.evaluate(
                project,
                new MetricsReport(List.of()),
                List.of(),
                Map.of(),
                Map.of()
        );

        assertEquals(
                List.of(List.of("database", "ui")),
                report.getPackageCycles()
        );
    }

    @Test
    void detectsForbiddenDependencies() {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 1, 10
        );

        List<DependencyEdge> dependencies = List.of(
                new DependencyEdge(
                        "ui", "database", "FIELD_TYPE", location
                )
        );

        ProjectModel project = new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                dependencies,
                List.of()
        );

        List<ArchitectureRule> rules = List.of(
                new ArchitectureRule("ui", "database")
        );

        DefaultQualityEngine engine = new DefaultQualityEngine();

        QualityReport report = engine.evaluate(
                project,
                new MetricsReport(List.of()),
                rules,
                Map.of(),
                Map.of()
        );

        assertEquals(1, report.getFindings().size());

        assertEquals(
                "FORBIDDEN_DEPENDENCY",
                report.getFindings().get(0).getFindingId()
        );
    }

    @Test
    void combinesAllQualityResults() {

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

        List<DependencyEdge> dependencies = List.of(
                new DependencyEdge(
                        "ui", "database", "FIELD_TYPE", location
                ),
                new DependencyEdge(
                        "database", "ui", "FIELD_TYPE", location
                )
        );

        ProjectModel project = new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(classInfo),
                List.of(),
                List.of(),
                dependencies,
                List.of()
        );

        MetricsReport metrics = new MetricsReport(
                List.of(
                        new MetricValue(
                                MetricKind.LOC, method.getId(), 20, true
                        ),
                        new MetricValue(
                                MetricKind.LOC, "ui.Example", 150, true
                        ),
                        new MetricValue(
                                MetricKind.CC, "ui.Example", 30, true
                        ),
                        new MetricValue(
                                MetricKind.CBO, "ui.Example", 10, true
                        )
                )
        );

        List<ArchitectureRule> rules = List.of(
                new ArchitectureRule("ui", "database")
        );

        Map<String, Double> thresholds = Map.of(
                "LONG_METHOD", 10.0,
                "LONG_PARAMETER_LIST", 2.0,
                "GOD_CLASS_LOC", 100.0,
                "GOD_CLASS_CC", 20.0,
                "GOD_CLASS_CBO", 5.0
        );

        Map<String, FindingSeverity> severities = Map.of(
                "LONG_METHOD", FindingSeverity.ERROR,
                "LONG_PARAMETER_LIST", FindingSeverity.INFO,
                "GOD_CLASS", FindingSeverity.WARNING
        );

        QualityReport report = new DefaultQualityEngine().evaluate(
                project,
                metrics,
                rules,
                thresholds,
                severities
        );

        assertEquals(4, report.getFindings().size());

        assertTrue(report.getFindings().stream().anyMatch(
                f -> f.getFindingId().equals("FORBIDDEN_DEPENDENCY")
        ));

        assertTrue(report.getFindings().stream().anyMatch(
                f -> f.getFindingId().equals("LONG_METHOD")
                        && f.getSeverity() == FindingSeverity.ERROR
        ));

        assertTrue(report.getFindings().stream().anyMatch(
                f -> f.getFindingId().equals("LONG_PARAMETER_LIST")
                        && f.getSeverity() == FindingSeverity.INFO
        ));

        assertTrue(report.getFindings().stream().anyMatch(
                f -> f.getFindingId().equals("GOD_CLASS")
                        && f.getSeverity() == FindingSeverity.WARNING
        ));

        assertEquals(
                List.of(List.of("database", "ui")),
                report.getPackageCycles()
        );

        assertTrue(report.getDiagnostics().isEmpty());

        assertEquals(
                List.of("FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"),
                report.getSkippedChecks()
        );
    }

    @Test
    void rejectsInvalidThresholds() {

        ProjectModel project =
                CodeSmellTestFixtures.projectWithClasses();

        MetricsReport metrics = new MetricsReport(List.of());

        DefaultQualityEngine engine = new DefaultQualityEngine();

        List<Double> invalidThresholds = List.of(
                -1.0,
                2.5,
                Double.NaN,
                Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY,
                (double) Integer.MAX_VALUE + 1
        );

        for (String check : List.of(
                "LONG_METHOD",
                "LONG_PARAMETER_LIST",
                "GOD_CLASS_LOC",
                "GOD_CLASS_CC",
                "GOD_CLASS_CBO")) {

            for (Double threshold : invalidThresholds) {

                assertThrows(
                        IllegalArgumentException.class,
                        () -> engine.evaluate(
                                project,
                                metrics,
                                List.of(),
                                Map.of(check, threshold),
                                Map.of()
                        ),
                        "Expected rejection of " + check
                                + " threshold: " + threshold
                );
            }
        }
    }

    @Test
    void reportsSkippedLongParameterList() {

        QualityReport report = new DefaultQualityEngine().evaluate(
                CodeSmellTestFixtures.projectWithClasses(),
                new MetricsReport(List.of()),
                List.of(),
                Map.of("LONG_METHOD", 50.0),
                Map.of()
        );

        assertEquals(
                List.of(
                        "LONG_PARAMETER_LIST",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"
                ),
                report.getSkippedChecks()
        );
    }

    @Test
    void reportsSkippedLongMethod() {

        QualityReport report = new DefaultQualityEngine().evaluate(
                CodeSmellTestFixtures.projectWithClasses(),
                new MetricsReport(List.of()),
                List.of(),
                Map.of("LONG_PARAMETER_LIST", 5.0),
                Map.of()
        );

        assertEquals(
                List.of(
                        "LONG_METHOD",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"
                ),
                report.getSkippedChecks()
        );
    }

    @Test
    void reportsAllSkippedChecks() {

        QualityReport report = new DefaultQualityEngine().evaluate(
                CodeSmellTestFixtures.projectWithClasses(),
                new MetricsReport(List.of()),
                List.of(),
                Map.of(),
                Map.of()
        );

        assertEquals(
                Set.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"
                ),
                Set.copyOf(report.getSkippedChecks())
        );
    }

    @Test
    void returnsNoFindingsForHealthyProject() {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 5, 2
        );

        MethodInfo method = new MethodInfo(
                "ui.Example#work(int)",
                "ui.Example",
                "work",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(new ParameterInfo("a", "int")),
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
                                "ui", "service", "FIELD_TYPE", location
                        )
                ),
                List.of()
        );

        MetricsReport metrics = new MetricsReport(
                List.of(
                        new MetricValue(
                                MetricKind.LOC, method.getId(), 5, true
                        ),
                        new MetricValue(
                                MetricKind.LOC, "ui.Example", 20, true
                        ),
                        new MetricValue(
                                MetricKind.CC, "ui.Example", 1, true
                        ),
                        new MetricValue(
                                MetricKind.CBO, "ui.Example", 1, true
                        )
                )
        );

        QualityReport report = new DefaultQualityEngine().evaluate(
                project,
                metrics,
                List.of(new ArchitectureRule("ui", "database")),
                Map.of(
                        "LONG_METHOD", 10.0,
                        "LONG_PARAMETER_LIST", 2.0,
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0
                ),
                Map.of()
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getPackageCycles().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());

        assertEquals(
                List.of("FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"),
                report.getSkippedChecks()
        );
    }

    @Test
    void doesNotDetectSmellsWhenThresholdsAreMissing() {

        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 100, 2
        );

        MethodInfo method = new MethodInfo(
                "example.Example#work(int,int,int,int,int,int)",
                "example.Example",
                "work",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(
                        new ParameterInfo("a", "int"),
                        new ParameterInfo("b", "int"),
                        new ParameterInfo("c", "int"),
                        new ParameterInfo("d", "int"),
                        new ParameterInfo("e", "int"),
                        new ParameterInfo("f", "int")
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

        MetricsReport metrics = new MetricsReport(
                List.of(
                        new MetricValue(
                                MetricKind.LOC, method.getId(), 100, true
                        ),
                        new MetricValue(
                                MetricKind.LOC, "example.Example", 150, true
                        ),
                        new MetricValue(
                                MetricKind.CC, "example.Example", 30, true
                        ),
                        new MetricValue(
                                MetricKind.CBO, "example.Example", 10, true
                        )
                )
        );

        QualityReport report = new DefaultQualityEngine().evaluate(
                project,
                metrics,
                List.of(),
                Map.of(),
                Map.of()
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());
        assertTrue(report.getPackageCycles().isEmpty());

        assertEquals(6, report.getSkippedChecks().size());

        assertEquals(
                Set.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"
                ),
                Set.copyOf(report.getSkippedChecks())
        );
    }

    @Test
    void handlesEmptyProjectWithAllChecksEnabled() {

        ProjectModel project =
                CodeSmellTestFixtures.projectWithClasses();

        QualityReport report = new DefaultQualityEngine().evaluate(
                project,
                new MetricsReport(List.of()),
                List.of(),
                Map.of(
                        "LONG_METHOD", 50.0,
                        "LONG_PARAMETER_LIST", 5.0,
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0
                ),
                Map.of()
        );

        assertTrue(report.getFindings().isEmpty());
        assertTrue(report.getPackageCycles().isEmpty());
        assertTrue(report.getDiagnostics().isEmpty());

        assertEquals(
                List.of("FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"),
                report.getSkippedChecks()
        );
    }
}