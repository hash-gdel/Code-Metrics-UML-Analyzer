package org.codemetrics.application;

import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.model.AnalysisResult;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.quality.DefaultQualityEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MethodReferenceIntegrationTest {

    @TempDir
    Path projectDir;

    private final AnalysisService service = new AnalysisService(
            new JavaProjectAnalyzer(),
            new JavaMetricsEngine(),
            new DefaultQualityEngine()
    );

    @Test
    void recognizesPrivateMethodUsedThroughReference()
            throws IOException {

        Files.writeString(projectDir.resolve("Example.java"), """
                class Example {
                    private void used() {}
                    private void unused() {}

                    Runnable task() {
                        return this::used;
                    }
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of(),
                Map.of("UNUSED_PRIVATE_MEMBERS",
                        FindingSeverity.WARNING)
        );

        var findings = result.getQuality().getFindings();

        assertEquals(1, findings.size());
        assertEquals("UNUSED_PRIVATE_MEMBERS",
                findings.get(0).getFindingId());
        assertEquals("Example#unused()",
                findings.get(0).getElementId().orElseThrow());

        assertTrue(result.getQuality().getDiagnostics().isEmpty());
    }

    @Test
    void recognizesPrivateConstructorUsedThroughReference()
            throws IOException {

        Files.writeString(projectDir.resolve("Example.java"), """
                import java.util.function.Supplier;

                class Example {
                    private Example() {}

                    static Supplier<Example> factory() {
                        return Example::new;
                    }
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of(),
                Map.of("UNUSED_PRIVATE_MEMBERS",
                        FindingSeverity.WARNING)
        );

        assertTrue(result.getQuality().getFindings().isEmpty());
        assertTrue(result.getQuality().getDiagnostics().isEmpty());

        assertFalse(result.getQuality().getSkippedChecks()
                .contains("UNUSED_PRIVATE_MEMBERS"));
    }

    @Test
    void excludesMethodReferencesFromFeatureEnvy()
            throws IOException {

        Files.writeString(projectDir.resolve("Example.java"), """
                class Example {
                    Runnable reference(Other other) {
                        return other::work;
                    }

                    void invocation(Other other) {
                        other.work();
                    }
                }

                class Other {
                    void work() {}
                }
                """);

        AnalysisResult result = service.analyze(
                projectDir,
                List.of(),
                List.of(),
                Map.of("FEATURE_ENVY", 0.0),
                Map.of("FEATURE_ENVY", FindingSeverity.WARNING)
        );

        var findings = result.getQuality().getFindings();

        assertEquals(1, findings.size());
        assertEquals("FEATURE_ENVY",
                findings.get(0).getFindingId());

        assertEquals("Example#invocation(Other)",
                findings.get(0).getElementId().orElseThrow());

        assertTrue(result.getQuality().getDiagnostics().isEmpty());
    }
}
