package org.codemetrics.application;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.analysis.JavaPlantUmlExporter;
import org.codemetrics.model.ArchitectureRule;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.QualityFinding;
import org.codemetrics.quality.ArchitectureRuleChecker;
import org.codemetrics.quality.TarjanSCC;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AnalysisIntegrationTest {

    @TempDir
    Path projectDir;

    @Test
    void verifiesConsistentAnalysisResults()
            throws IOException {

        createProject();

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        verifyParser(project);

        MetricsReport metrics =
                new JavaMetricsEngine().calculate(project);

        verifyMetrics(metrics);
        verifyPlantUml(project);
        verifyDependencies(project);
    }

    @Test
    void verifiesCleanProject() throws IOException {

        writeSource("core/Service.java", """
                package core;

                public class Service {}
                """);

        writeSource("ui/View.java", """
                package ui;

                import core.Service;

                public class View {
                    private Service service;
                }
                """);

        ProjectModel project = new JavaProjectAnalyzer()
                .analyze(projectDir, List.of());

        assertEquals(2, project.getClasses().size());
        assertEquals(1, project.getDependencies().size());

        assertEquals(
                "ui",
                project.getDependencies().get(0)
                        .getSourcePackage()
        );

        assertEquals(
                "core",
                project.getDependencies().get(0)
                        .getTargetPackage()
        );

        assertTrue(new TarjanSCC()
                .findCycles(project.getDependencies())
                .isEmpty());

        List<QualityFinding> findings =
                new ArchitectureRuleChecker().check(
                        List.of(
                                new ArchitectureRule("ui", "database")
                        ),
                        project.getDependencies()
                );

        assertTrue(findings.isEmpty());

        assertFalse(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getSeverity()
                                == DiagnosticSeverity.ERROR
                        || diagnostic.getCode().equals(
                                "INCOMPLETE_ARCHITECTURE_CHECK"
                        )
                ));
    }

    private void createProject() throws IOException {

        writeSource("ui/BaseView.java", """
                package ui;

                public class BaseView {}
                """);

        writeSource("ui/Dashboard.java", """
                package ui;

                import database.Repository;

                public class Dashboard extends BaseView {
                    private Repository repository;

                    public Dashboard() {}

                    public void refresh(int n) {
                        if (n > 0) {
                            n--;
                        }
                    }
                }
                """);

        writeSource("database/Repository.java", """
                package database;

                import ui.Dashboard;

                public class Repository {
                    private Dashboard dashboard;
                }
                """);
    }

    private void verifyParser(ProjectModel project) {

        assertEquals(3, project.getSourceFiles().size());
        assertEquals(3, project.getClasses().size());

        Set<String> classNames = project.getClasses()
                .stream()
                .map(ClassInfo::getQualifiedName)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of(
                        "ui.BaseView",
                        "ui.Dashboard",
                        "database.Repository"
                ),
                classNames
        );

        ClassInfo dashboard = project.getClasses()
                .stream()
                .filter(info -> info.getQualifiedName()
                        .equals("ui.Dashboard"))
                .findFirst()
                .orElseThrow();

        assertEquals(1, dashboard.getFields().size());
        assertEquals(2, dashboard.getMethods().size());

        assertEquals(
                "repository",
                dashboard.getFields().get(0).getName()
        );

        assertFalse(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getSeverity()
                                == DiagnosticSeverity.ERROR
                ));

        assertFalse(project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode().equals(
                                "INCOMPLETE_ARCHITECTURE_CHECK"
                        )
                ));
    }

    private void verifyMetrics(MetricsReport report) {

        assertMetric(report, MetricKind.LOC, "ui.BaseView", 1);
        assertMetric(report, MetricKind.LOC, "database.Repository", 3);

        assertMetric(report, MetricKind.LCOM4, "ui.BaseView", 0);
        assertMetric(report, MetricKind.CBO, "ui.BaseView", 0);
        assertMetric(report, MetricKind.CC, "ui.BaseView", 0);
        assertMetric(report, MetricKind.DIT, "ui.BaseView", 0);
        assertMetric(report, MetricKind.NOC, "ui.BaseView", 1);

        assertMetric(report, MetricKind.LCOM4, "ui.Dashboard", 1);
        assertMetric(report, MetricKind.CBO, "ui.Dashboard", 2);
        assertMetric(report, MetricKind.CC, "ui.Dashboard", 3);
        assertMetric(report, MetricKind.DIT, "ui.Dashboard", 1);
        assertMetric(report, MetricKind.NOC, "ui.Dashboard", 0);

        assertMetric(report, MetricKind.LCOM4, "database.Repository", 0);
        assertMetric(report, MetricKind.CBO, "database.Repository", 1);
        assertMetric(report, MetricKind.CC, "database.Repository", 0);
        assertMetric(report, MetricKind.DIT, "database.Repository", 0);
        assertMetric(report, MetricKind.NOC, "database.Repository", 0);

        assertMetric(
                report, MetricKind.LOC,
                "ui.Dashboard", 9
        );

        assertMetric(
                report, MetricKind.LOC,
                "ui.Dashboard#<init>()", 1
        );

        assertMetric(
                report, MetricKind.CC,
                "ui.Dashboard#<init>()", 1
        );

        assertMetric(
                report, MetricKind.LOC,
                "ui.Dashboard#refresh(int)", 5
        );

        assertMetric(
                report, MetricKind.CC,
                "ui.Dashboard#refresh(int)", 2
        );
    }

    private void verifyPlantUml(ProjectModel project) {

        String uml = new JavaPlantUmlExporter()
                .export(project, null);

        assertTrue(uml.startsWith("@startuml"));
        assertTrue(uml.endsWith("@enduml\n"));

        assertTrue(uml.contains(
                "class \"database.Repository\" as C0"
        ));

        assertTrue(uml.contains(
                "class \"ui.BaseView\" as C1"
        ));

        assertTrue(uml.contains(
                "class \"ui.Dashboard\" as C2"
        ));

        assertTrue(uml.contains("C1 <|-- C2"));
        assertTrue(uml.contains("C2 --> C0"));
        assertTrue(uml.contains("C0 --> C2"));

        assertTrue(uml.contains("- repository : Repository"));
        assertTrue(uml.contains("+ refresh(n : int) : void"));
    }

    private void verifyDependencies(ProjectModel project) {

        List<Set<String>> cycles = new TarjanSCC()
                .findCycles(project.getDependencies());

        assertEquals(
                List.of(Set.of("ui", "database")),
                cycles
        );

        List<QualityFinding> findings =
                new ArchitectureRuleChecker().check(
                        List.of(
                                new ArchitectureRule("ui", "database")
                        ),
                        project.getDependencies()
                );

        assertEquals(1, findings.size());

        assertEquals(
                "FORBIDDEN_DEPENDENCY",
                findings.get(0).getFindingId()
        );

        assertTrue(findings.get(0).getLocation().isPresent());

        assertEquals(
                projectDir.resolve("ui/Dashboard.java"),
                findings.get(0).getLocation()
                        .orElseThrow().getFilePath()
        );
    }

    private void assertMetric(
            MetricsReport report,
            MetricKind kind,
            String elementId,
            int expected
    ) {

        List<MetricValue> matching = report.getValues()
                .stream()
                .filter(metric -> metric.getKind() == kind)
                .filter(metric -> metric.getElementId()
                        .equals(elementId))
                .toList();

        assertEquals(1, matching.size());

        MetricValue metric = matching.get(0);

        assertTrue(metric.isComplete());
        assertEquals(expected, metric.getValue().orElseThrow());
    }

    private void writeSource(
            String relativePath,
            String source
    ) throws IOException {

        Path file = projectDir.resolve(relativePath);

        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
    }
}
