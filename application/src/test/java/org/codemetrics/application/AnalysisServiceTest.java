package org.codemetrics.application;

import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.quality.DefaultQualityEngine;
import org.codemetrics.model.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AnalysisServiceTest {

    @TempDir
    Path projectDir;

    private final AnalysisService service = new AnalysisService(
            new JavaProjectAnalyzer(),
            new JavaMetricsEngine(),
            new DefaultQualityEngine()
    );

    @Test
    void analyzesRealJavaProject() throws IOException {

        writeSource("Example.java", """
                class Example {
                    void work(int a, int b, int c) {
                        int x = 0;
                        x++;
                        x++;
                        x++;
                    }
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of(
                        "LONG_METHOD", 5.0,
                        "LONG_PARAMETER_LIST", 2.0
                ),
                Map.of(
                        "LONG_METHOD", FindingSeverity.ERROR
                )
        );

        assertEquals(1, result.getProject().getClasses().size());

        ClassInfo example = result.getProject().getClasses().get(0);

        assertEquals("Example", example.getQualifiedName());
        assertFalse(example.getMethods().isEmpty());

        assertMetric(
                result.getMetrics(),
                MetricKind.LOC,
                "Example#work(int,int,int)",
                6
        );

        assertMetric(
                result.getMetrics(),
                MetricKind.CC,
                "Example#work(int,int,int)",
                1
        );

        assertEquals(2, result.getQuality().getFindings().size());

        assertTrue(
                result.getQuality().getFindings().stream()
                        .anyMatch(finding ->
                                finding.getFindingId().equals("LONG_METHOD")
                                        && finding.getSeverity()
                                        == FindingSeverity.ERROR
                        )
        );

        assertTrue(
                result.getQuality().getFindings().stream()
                        .anyMatch(finding ->
                                finding.getFindingId()
                                        .equals("LONG_PARAMETER_LIST")
                                        && finding.getSeverity()
                                        == FindingSeverity.WARNING
                        )
        );

        assertTrue(result.getQuality().getPackageCycles().isEmpty());
        assertTrue(result.getQuality().getDiagnostics().isEmpty());

        assertEquals(
                List.of("GOD_CLASS", "FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"),
                result.getQuality().getSkippedChecks()
        );
    }

    @Test
    void detectsArchitectureViolationsAndPackageCycles()
            throws IOException {

        Path dashboardFile = writeSource(
                "ui/Dashboard.java",
                """
                package ui;

                import database.Repository;

                public class Dashboard {
                    private Repository repository;
                }
                """
        );

        writeSource("database/Repository.java", """
                package database;

                import ui.Dashboard;

                public class Repository {
                    private Dashboard dashboard;
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(new ArchitectureRule("ui", "database")),
                Map.of(),
                Map.of()
        );

        assertEquals(2, result.getProject().getClasses().size());
        assertEquals(2, result.getProject().getDependencies().size());

        assertTrue(
                result.getProject().getDependencies().stream()
                        .anyMatch(edge ->
                                edge.getSourcePackage().equals("ui")
                                        && edge.getTargetPackage().equals("database")
                        )
        );

        assertTrue(
                result.getProject().getDependencies().stream()
                        .anyMatch(edge ->
                                edge.getSourcePackage().equals("database")
                                        && edge.getTargetPackage().equals("ui")
                        )
        );

        assertEquals(
                List.of(List.of("database", "ui")),
                result.getQuality().getPackageCycles()
        );

        assertEquals(1, result.getQuality().getFindings().size());

        QualityFinding finding =
                result.getQuality().getFindings().get(0);

        assertEquals("FORBIDDEN_DEPENDENCY", finding.getFindingId());
        assertEquals(FindingSeverity.ERROR, finding.getSeverity());

        assertEquals(
                dashboardFile,
                finding.getLocation().orElseThrow().getFilePath()
        );

        assertFalse(
                hasProjectDiagnostic(
                        result,
                        "INCOMPLETE_ARCHITECTURE_CHECK"
                )
        );

        assertTrue(result.getQuality().getDiagnostics().isEmpty());

        assertEquals(6, result.getQuality().getSkippedChecks().size());

        assertTrue(
                result.getQuality().getSkippedChecks()
                        .containsAll(List.of(
                                "LONG_METHOD",
                                "LONG_PARAMETER_LIST",
                                "GOD_CLASS", "FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"
                        ))
        );
    }

    @Test
    void analyzesHealthyProjectWithoutFindings()
            throws IOException {

        writeSource("Example.java", """
                class Example {
                    void work(int a) {
                        if (a > 0) {
                            a--;
                        }
                    }
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(new ArchitectureRule("ui", "database")),
                Map.of(
                        "LONG_METHOD", 10.0,
                        "LONG_PARAMETER_LIST", 2.0,
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0
                ),
                Map.of(
                        "LONG_METHOD", FindingSeverity.ERROR,
                        "LONG_PARAMETER_LIST", FindingSeverity.ERROR,
                        "GOD_CLASS", FindingSeverity.ERROR
                )
        );

        assertEquals(1, result.getProject().getClasses().size());

        assertMetric(
                result.getMetrics(),
                MetricKind.LOC,
                "Example#work(int)",
                5
        );

        assertMetric(
                result.getMetrics(),
                MetricKind.CC,
                "Example#work(int)",
                2
        );

        assertTrue(result.getProject().getDiagnostics().isEmpty());
        assertCleanQuality(result);
    }

    @Test
    void preservesIncompleteArchitectureDiagnostics()
            throws IOException {

        writeSource("ui/Dashboard.java", """
                package ui;

                public class Dashboard {
                    private MissingRepository repository;
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(new ArchitectureRule("ui", "database")),
                Map.of(),
                Map.of()
        );

        assertTrue(hasProjectDiagnostic(result, "UNRESOLVED_TYPE"));

        assertTrue(
                hasProjectDiagnostic(
                        result,
                        "INCOMPLETE_ARCHITECTURE_CHECK"
                )
        );

        assertTrue(result.getProject().getDependencies().isEmpty());
        assertTrue(result.getQuality().getPackageCycles().isEmpty());
        assertTrue(result.getQuality().getFindings().isEmpty());
    }

    @Test
    void preservesIncompleteLocDiagnostics()
            throws IOException {

        String slash = "\\" + "u002f";

        writeSource(
                "Example.java",
                "class Example {\n"
                        + "    void run() {\n"
                        + "        " + slash + slash + " Comment\n"
                        + "        int x = 0;\n"
                        + "    }\n"
                        + "}\n"
        );

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of("LONG_METHOD", 2.0),
                Map.of("LONG_METHOD", FindingSeverity.ERROR)
        );

        MetricValue loc = findMetric(
                result.getMetrics(),
                MetricKind.LOC,
                "Example#run()"
        );

        assertFalse(loc.isComplete());

        assertTrue(
                result.getQuality().getDiagnostics().stream()
                        .anyMatch(diagnostic ->
                                diagnostic.getCode().equals("INCOMPLETE_METRIC")
                                        && diagnostic.getSeverity()
                                        == DiagnosticSeverity.ERROR
                                        && diagnostic.getAffectedElementId()
                                        .filter("Example#run()"::equals)
                                        .isPresent()
                        )
        );

        assertTrue(result.getQuality().getFindings().isEmpty());

        assertFalse(
                result.getQuality().getSkippedChecks()
                        .contains("LONG_METHOD")
        );
    }

    @Test
    void handlesEmptyProject() {

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of(
                        "LONG_METHOD", 10.0,
                        "LONG_PARAMETER_LIST", 2.0,
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0
                ),
                Map.of()
        );

        assertTrue(result.getProject().getSourceFiles().isEmpty());
        assertTrue(result.getProject().getClasses().isEmpty());
        assertTrue(result.getMetrics().getValues().isEmpty());

        assertCleanQuality(result);
    }

    @Test
    void preservesInvalidDirectoryDiagnostic() {

        Path missingDirectory = projectDir.resolve("missing");

        AnalysisResult result = service.analyze(
                missingDirectory,
                List.of(),
                List.of(),
                Map.of(),
                Map.of()
        );

        assertTrue(
                result.getProject().getDiagnostics().stream()
                        .anyMatch(diagnostic ->
                                diagnostic.getCode()
                                        .equals("SOURCE_DISCOVERY_FAILED")
                                        && diagnostic.getSeverity()
                                        == DiagnosticSeverity.ERROR
                        )
        );

        assertTrue(result.getProject().getClasses().isEmpty());
        assertTrue(result.getQuality().getFindings().isEmpty());
    }

    @Test
    void preservesSyntaxErrorDiagnostics() throws IOException {

        writeSource("Broken.java", """
                class Broken {
                    void run() {
                        int x = ;
                    }
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of(),
                Map.of()
        );

        assertTrue(
                result.getProject().getDiagnostics().stream()
                        .anyMatch(diagnostic ->
                                diagnostic.getCode().equals("PARSE_ERROR")
                                        && diagnostic.getSeverity()
                                        == DiagnosticSeverity.ERROR
                        )
        );
    }

    @Test
    void preservesConfirmedFindingsDuringIncompleteAnalysis()
            throws IOException {

        writeSource("ui/Dashboard.java", """
                package ui;

                import database.Repository;

                public class Dashboard {
                    private Repository repository;
                    private MissingType missing;
                }
                """);

        writeSource("database/Repository.java", """
                package database;

                public class Repository {}
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(new ArchitectureRule("ui", "database")),
                Map.of(),
                Map.of()
        );

        assertTrue(
                hasProjectDiagnostic(
                        result,
                        "INCOMPLETE_ARCHITECTURE_CHECK"
                )
        );

        assertTrue(
                result.getQuality().getFindings().stream()
                        .anyMatch(finding ->
                                finding.getFindingId()
                                        .equals("FORBIDDEN_DEPENDENCY")
                                        && finding.getSeverity()
                                        == FindingSeverity.ERROR
                        )
        );
    }

    @Test
    void allowsValidAcyclicDependencies() throws IOException {

        writeSource("domain/Customer.java", """
                package domain;

                public class Customer {}
                """);

        writeSource("ui/Dashboard.java", """
                package ui;

                import domain.Customer;

                public class Dashboard {
                    private Customer customer;
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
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

        assertEquals(2, result.getProject().getClasses().size());
        assertEquals(1, result.getProject().getDependencies().size());

        DependencyEdge edge =
                result.getProject().getDependencies().get(0);

        assertEquals("ui", edge.getSourcePackage());
        assertEquals("domain", edge.getTargetPackage());

        assertFalse(
                hasProjectDiagnostic(
                        result,
                        "INCOMPLETE_ARCHITECTURE_CHECK"
                )
        );

        assertCleanQuality(result);
    }

    @Test
    void resolvesTypesFromExternalClasspath()
            throws IOException {

        Path libraryDir = Files.createTempDirectory(
                projectDir.getParent(), "library-"
        );

        Path librarySource = libraryDir.resolve("ExternalType.java");

        Files.writeString(
                librarySource,
                """
                package external;
                public class ExternalType {}
                """
        );

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();

        assertNotNull(compiler);

        int compilationResult = compiler.run(
                null,
                null,
                null,
                "-d",
                libraryDir.toString(),
                librarySource.toString()
        );

        assertEquals(0, compilationResult);

        writeSource("Example.java", """
                import external.ExternalType;

                class Example {
                    private ExternalType external;
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(libraryDir),
                List.of(),
                Map.of(),
                Map.of()
        );

        assertEquals(1, result.getProject().getClasses().size());

        assertFalse(
                hasProjectDiagnostic(result, "UNRESOLVED_TYPE")
        );

        assertFalse(
                hasProjectDiagnostic(
                        result,
                        "INCOMPLETE_ARCHITECTURE_CHECK"
                )
        );
    }

    @Test
    void rejectsNullProjectAnalyzer() {

        assertThrows(
                NullPointerException.class,
                () -> new AnalysisService(
                        null,
                        new JavaMetricsEngine(),
                        new DefaultQualityEngine()
                )
        );
    }

    @Test
    void rejectsNullMetricsEngine() {

        assertThrows(
                NullPointerException.class,
                () -> new AnalysisService(
                        new JavaProjectAnalyzer(),
                        null,
                        new DefaultQualityEngine()
                )
        );
    }

    @Test
    void rejectsNullQualityEngine() {

        assertThrows(
                NullPointerException.class,
                () -> new AnalysisService(
                        new JavaProjectAnalyzer(),
                        new JavaMetricsEngine(),
                        null
                )
        );
    }

    @Test
    void detectsGodClassUsingRealSourceMetrics()
            throws IOException {

        writeSource("domain/Customer.java", """
                package domain;

                public class Customer {}
                """);

        Path dashboardFile = writeSource(
                "ui/Dashboard.java",
                """
                package ui;

                import domain.Customer;

                public class Dashboard {
                    private Customer customer;

                    void work(int n) {
                        if (n > 0) {
                            n--;
                        }
                    }
                }
                """
        );

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of(
                        "GOD_CLASS_LOC", 5.0,
                        "GOD_CLASS_CC", 1.0,
                        "GOD_CLASS_CBO", 0.0
                ),
                Map.of("GOD_CLASS", FindingSeverity.ERROR)
        );

        MetricValue loc = findMetric(
                result.getMetrics(),
                MetricKind.LOC,
                "ui.Dashboard"
        );

        assertTrue(loc.isComplete());
        assertTrue(loc.getValue().orElseThrow() > 5);

        assertMetric(
                result.getMetrics(),
                MetricKind.CC,
                "ui.Dashboard",
                2
        );

        assertMetric(
                result.getMetrics(),
                MetricKind.CBO,
                "ui.Dashboard",
                1
        );

        assertEquals(1, result.getQuality().getFindings().size());

        QualityFinding finding =
                result.getQuality().getFindings().get(0);

        assertEquals("GOD_CLASS", finding.getFindingId());
        assertEquals(FindingSeverity.ERROR, finding.getSeverity());

        assertEquals(
                "ui.Dashboard",
                finding.getElementId().orElseThrow()
        );

        assertEquals(
                dashboardFile,
                finding.getLocation().orElseThrow().getFilePath()
        );

        assertTrue(result.getQuality().getDiagnostics().isEmpty());

        assertEquals(
                List.of("LONG_METHOD", "LONG_PARAMETER_LIST", "FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"),
                result.getQuality().getSkippedChecks()
        );
    }

    @Test
    void preservesIncompleteGodClassDiagnosticsFromRealSource()
            throws IOException {

        writeSource("ui/Dashboard.java", """
                package ui;

                public class Dashboard {
                    private MissingType missing;

                    void work(int n) {
                        if (n > 0) {
                            n--;
                        }
                    }
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of(
                        "GOD_CLASS_LOC", 0.0,
                        "GOD_CLASS_CC", 0.0,
                        "GOD_CLASS_CBO", 0.0
                ),
                Map.of("GOD_CLASS", FindingSeverity.ERROR)
        );

        assertTrue(
                hasProjectDiagnostic(result, "UNRESOLVED_TYPE")
        );

        MetricValue cbo = findMetric(
                result.getMetrics(),
                MetricKind.CBO,
                "ui.Dashboard"
        );

        assertFalse(cbo.isComplete());

        assertTrue(
                result.getQuality().getFindings().isEmpty()
        );

        assertTrue(
                result.getQuality().getDiagnostics().stream()
                        .anyMatch(diagnostic ->
                                diagnostic.getCode()
                                        .equals("INCOMPLETE_METRIC")
                                        && diagnostic.getSeverity()
                                        == DiagnosticSeverity.ERROR
                                        && diagnostic.getAffectedElementId()
                                        .filter("ui.Dashboard"::equals)
                                        .isPresent()
                                        && diagnostic.getMessage().contains("CBO")
                        )
        );

        assertEquals(
                List.of("LONG_METHOD", "LONG_PARAMETER_LIST", "FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"),
                result.getQuality().getSkippedChecks()
        );
    }

    @Test
    void skipsOptionalGodClassWithPartialConfiguration()
            throws IOException {

        writeSource("Example.java", """
                class Example {
                    void work() {
                        int x = 0;
                        x++;
                    }
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of(
                        "GOD_CLASS_LOC", 0.0,
                        "LONG_METHOD", 1.0
                ),
                Map.of("GOD_CLASS", FindingSeverity.WARNING)
        );

        assertEquals(1, result.getQuality().getFindings().size());

        assertEquals(
                "LONG_METHOD",
                result.getQuality().getFindings().get(0)
                        .getFindingId()
        );

        assertEquals(
                List.of("LONG_PARAMETER_LIST", "GOD_CLASS", "FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"),
                result.getQuality().getSkippedChecks()
        );

        assertTrue(result.getQuality().getDiagnostics().isEmpty());
    }

    private Path writeSource(
            String relativePath,
            String source
    ) throws IOException {

        Path file = projectDir.resolve(relativePath);

        Files.createDirectories(file.getParent());
        Files.writeString(file, source);

        return file;
    }

    private MetricValue findMetric(
            MetricsReport report,
            MetricKind kind,
            String elementId
    ) {

        List<MetricValue> matching = report.getValues().stream()
                .filter(metric -> metric.getKind() == kind)
                .filter(metric -> metric.getElementId().equals(elementId))
                .toList();

        assertEquals(1, matching.size());

        return matching.get(0);
    }

    private void assertMetric(
            MetricsReport report,
            MetricKind kind,
            String elementId,
            int expected
    ) {

        MetricValue metric = findMetric(report, kind, elementId);

        assertTrue(metric.isComplete());
        assertEquals(expected, metric.getValue().orElseThrow());
    }

    private boolean hasProjectDiagnostic(
            AnalysisResult result,
            String code
    ) {

        return result.getProject().getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode().equals(code)
                );
    }

    private void assertCleanQuality(AnalysisResult result) {

        assertTrue(result.getQuality().getFindings().isEmpty());
        assertTrue(result.getQuality().getPackageCycles().isEmpty());
        assertTrue(result.getQuality().getDiagnostics().isEmpty());
        assertEquals(List.of("FEATURE_ENVY", "UNUSED_PRIVATE_MEMBERS", "MAX_CLASS_CC"), result.getQuality().getSkippedChecks());
    }

    @Test
    void detectsReferenceBasedSmellsFromRealSource()
            throws IOException {

        writeSource("Example.java", """
                class Example {

                    private int unused;

                    private int used;

                    private void helper() {}

                    void work(Other other) {
                        other.first();
                        other.second();
                        other.third();
                    }

                    int read() {
                        return used;
                    }
                }

                class Other {
                    void first() {}
                    void second() {}
                    void third() {}
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of("FEATURE_ENVY", 2.0),
                Map.of(
                        "FEATURE_ENVY", FindingSeverity.ERROR,
                        "UNUSED_PRIVATE_MEMBERS", FindingSeverity.WARNING
                )
        );

        List<QualityFinding> findings =
                result.getQuality().getFindings();

        assertEquals(3, findings.size());

        assertTrue(findings.stream().anyMatch(finding ->
                finding.getFindingId().equals("FEATURE_ENVY")
                        && finding.getSeverity() == FindingSeverity.ERROR
                        && finding.getElementId()
                            .filter("Example#work(Other)"::equals).isPresent()
        ));

        assertTrue(findings.stream().anyMatch(finding ->
                finding.getFindingId().equals("UNUSED_PRIVATE_MEMBERS")
                        && finding.getElementId()
                            .filter("Example#unused"::equals).isPresent()
        ));

        assertTrue(findings.stream().anyMatch(finding ->
                finding.getFindingId().equals("UNUSED_PRIVATE_MEMBERS")
                        && finding.getElementId()
                            .filter("Example#helper()"::equals).isPresent()
        ));

        assertFalse(findings.stream().anyMatch(finding ->
                finding.getElementId()
                        .filter("Example#used"::equals).isPresent()
        ));

        assertTrue(result.getQuality().getDiagnostics().isEmpty());
    }

    @Test
    void recognizesPrivateMembersUsedByInitializersAndNestedClasses()
            throws IOException {

        writeSource("Example.java", """
                class Example {

                    private static int count;

                    private int value;

                    private int initialized = initialize();

                    private int initialize() {
                        return 1;
                    }

                    static {
                        count = 10;
                    }

                    class Nested {
                        int read() {
                            return value + initialized;
                        }
                    }
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of(),
                Map.of(
                        "UNUSED_PRIVATE_MEMBERS",
                        FindingSeverity.WARNING
                )
        );

        assertTrue(result.getQuality().getFindings().isEmpty());
        assertTrue(result.getQuality().getDiagnostics().isEmpty());

        assertFalse(result.getQuality().getSkippedChecks()
                .contains("UNUSED_PRIVATE_MEMBERS"));
    }

    @Test
    void suppressesReferenceSmellsWhenResolutionIsIncomplete()
            throws IOException {

        writeSource("Example.java", """
                class Example {

                    private int unused;

                    void work() {
                        unknownMethod();
                    }
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of("FEATURE_ENVY", 0.0),
                Map.of(
                        "UNUSED_PRIVATE_MEMBERS",
                        FindingSeverity.WARNING
                )
        );

        assertTrue(result.getQuality().getFindings().isEmpty());

        assertTrue(result.getQuality().getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("INCOMPLETE_REFERENCE_ANALYSIS")
                ));
    }

}
