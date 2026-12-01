package org.codemetrics.desktop;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

class SampleAnalysisTest {
    @Test
    void containsThreeClasses() {
        AnalysisResult result = SampleAnalysis.create();
        assertEquals(3, result.getProject().getClasses().size());
    }
    @Test
    void containsExpectedPackages() {
        Set<String> packages = SampleAnalysis.create()
                .getProject().getClasses().stream()
                .map(ClassInfo::getPackageName)
                .collect(Collectors.toSet());
        assertEquals(Set.of("model", "service"), packages);
    }
    @Test
    void containsAllMetricKinds() {
        Set<MetricKind> kinds = SampleAnalysis.create()
                .getMetrics().getValues().stream()
                .map(MetricValue::getKind)
                .collect(Collectors.toSet());
        assertEquals(Set.of(MetricKind.values()), kinds);
    }
    @Test
    void containsPreviewDiagnostic() {
        AnalysisResult result = SampleAnalysis.create();
        assertTrue(result.getProject().getDiagnostics().stream()
                .anyMatch(d -> d.getCode().equals("PREVIEW_MODE")));
    }
    @Test
    void containsClassRelationships() {
        ProjectModel project = SampleAnalysis.create().getProject();
        assertEquals(2, project.getTypeReferences().size());
        assertEquals(1, project.getDependencies().size());
    }
}
