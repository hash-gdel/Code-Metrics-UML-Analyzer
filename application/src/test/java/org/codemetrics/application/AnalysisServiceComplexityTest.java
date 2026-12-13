package org.codemetrics.application;

import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.model.*;
import org.codemetrics.quality.DefaultQualityEngine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AnalysisServiceComplexityTest {

    private static final String CHECK = "MAX_CLASS_CC";

    @TempDir
    Path projectDir;

    private final AnalysisService service =
            new AnalysisService(
                    new JavaProjectAnalyzer(),
                    new JavaMetricsEngine(),
                    new DefaultQualityEngine()
            );

    @ParameterizedTest
    @CsvSource({
            "2, true",
            "3, false",
            "4, false"
    })
    void evaluatesRealClassComplexity(
            int threshold,
            boolean expectedViolation) throws IOException {

        writeComplexClass();

        AnalysisResult result = analyze(
                Map.of(CHECK, (double) threshold),
                Map.of(CHECK, FindingSeverity.ERROR)
        );

        assertClassComplexity(result, "Example", 3);

        assertEquals(
                expectedViolation ? 1 : 0,
                result.getQuality().getFindings().size()
        );

        assertTrue(result.getQuality().getDiagnostics().isEmpty());

        assertFalse(
                result.getQuality().getSkippedChecks().contains(CHECK)
        );

        if (expectedViolation) {

            QualityFinding finding =
                    result.getQuality().getFindings().get(0);

            assertEquals(CHECK, finding.getFindingId());

            assertEquals(
                    FindingSeverity.ERROR,
                    finding.getSeverity()
            );

            assertEquals(
                    "Example",
                    finding.getElementId().orElseThrow()
            );

            assertTrue(finding.getLocation().isPresent());

            assertTrue(finding.getMessage().contains("CC: 3"));
        }
    }

    @Test
    void skipsComplexityCheckWhenNotConfigured()
            throws IOException {

        writeComplexClass();

        AnalysisResult result = analyze(
                Map.of(),
                Map.of()
        );

        assertClassComplexity(result, "Example", 3);

        assertTrue(result.getQuality().getFindings().isEmpty());
        assertTrue(result.getQuality().getDiagnostics().isEmpty());

        assertTrue(
                result.getQuality().getSkippedChecks().contains(CHECK)
        );
    }

    @Test
    void rejectsMissingMandatoryThreshold()
            throws IOException {

        writeComplexClass();

        assertThrows(
                IllegalArgumentException.class,
                () -> analyze(
                        Map.of(),
                        Map.of(CHECK, FindingSeverity.ERROR)
                )
        );
    }

    @Test
    void evaluatesMultipleRealClassesIndependently()
            throws IOException {

        writeComplexClass();

        Files.writeString(
                projectDir.resolve("Simple.java"),
                """
                class Simple {
                    void execute() {
                    }
                }
                """
        );

        AnalysisResult result = analyze(
                Map.of(CHECK, 2.0),
                Map.of(CHECK, FindingSeverity.ERROR)
        );

        assertClassComplexity(result, "Example", 3);
        assertClassComplexity(result, "Simple", 1);

        assertEquals(
                1,
                result.getQuality().getFindings().size()
        );

        assertEquals(
                "Example",
                result.getQuality().getFindings().get(0)
                        .getElementId().orElseThrow()
        );

        assertTrue(result.getQuality().getDiagnostics().isEmpty());
    }

    @Test
    void preservesArchitectureAndComplexityViolations()
            throws IOException {

        Path ui = Files.createDirectories(
                projectDir.resolve("ui")
        );

        Path database = Files.createDirectories(
                projectDir.resolve("database")
        );

        Files.writeString(
                database.resolve("Repository.java"),
                """
                package database;

                public class Repository {
                }
                """
        );

        Files.writeString(
                ui.resolve("Dashboard.java"),
                """
                package ui;

                import database.Repository;

                public class Dashboard {

                    private Repository repository;

                    void execute(int value) {

                        if (value > 0) {
                            value++;
                        }

                        if (value < 10) {
                            value--;
                        }
                    }
                }
                """
        );

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(
                        new ArchitectureRule("ui", "database")
                ),
                Map.of(CHECK, 2.0),
                Map.of(CHECK, FindingSeverity.ERROR)
        );

        assertClassComplexity(
                result, "ui.Dashboard", 3
        );

        List<QualityFinding> findings =
                result.getQuality().getFindings();

        assertEquals(2, findings.size());

        assertTrue(findings.stream().anyMatch(
                finding -> finding.getFindingId()
                        .equals("FORBIDDEN_DEPENDENCY")
        ));

        assertTrue(findings.stream().anyMatch(
                finding -> finding.getFindingId()
                        .equals(CHECK)
                        && finding.getSeverity()
                        == FindingSeverity.ERROR
        ));

        assertTrue(result.getQuality().getDiagnostics().isEmpty());
    }

    private void writeComplexClass() throws IOException {

        Files.writeString(
                projectDir.resolve("Example.java"),
                """
                class Example {

                    void execute(int value) {

                        if (value > 0) {
                            value++;
                        }

                        if (value < 10) {
                            value--;
                        }
                    }
                }
                """
        );
    }

    private AnalysisResult analyze(
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {

        return service.analyze(
                projectDir,
                List.of(),
                List.of(),
                thresholds,
                severities
        );
    }

    private void assertClassComplexity(
            AnalysisResult result,
            String classId,
            int expected) {

        List<MetricValue> matching =
                result.getMetrics().getValues().stream()
                        .filter(metric ->
                                metric.getKind() == MetricKind.CC
                                        && metric.getElementId()
                                        .equals(classId)
                        )
                        .toList();

        assertEquals(1, matching.size());

        MetricValue metric = matching.get(0);

        assertTrue(metric.isComplete());
        assertTrue(metric.getValue().isPresent());

        assertEquals(
                expected,
                metric.getValue().getAsInt()
        );
    }
}