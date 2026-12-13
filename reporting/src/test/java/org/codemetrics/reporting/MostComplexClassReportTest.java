
package org.codemetrics.reporting;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MostComplexClassReportTest {

    private AnalysisResult fixture(MetricValue... values) {

        Path root = Path.of("sample-project");

        ClassInfo student = new ClassInfo(
                "model.Student",
                "model",
                TypeKind.CLASS,
                Set.of(),
                Optional.empty(),
                List.of(),
                List.of(),
                List.of(),
                new SourceLocation(
                        root.resolve("Student.java"),
                        1, 1, 10, 1));

        ProjectModel project = new ProjectModel(
                root,
                List.of(),
                List.of(student),
                List.of(),
                List.of(),
                List.of(),
                List.of());

        return new AnalysisResult(
                project,
                new MetricsReport(List.of(values)),
                new QualityReport(
                        List.of(),
                        List.of(),
                        List.of()));
    }

    @Test
    void displaysMostComplexClass() {

        String html = new HtmlReportGenerator().generate(
                fixture(new MetricValue(
                        MetricKind.CC,
                        "model.Student", 12, true)));

        assertTrue(html.contains(
                "Most complex class (complete measurements): model.Student | CC: 12"));
    }

    @Test
    void excludesMethodComplexityFromRanking() {

        String html = new HtmlReportGenerator().generate(
                fixture(
                        new MetricValue(
                                MetricKind.CC,
                                "model.Student", 12, true),
                        new MetricValue(
                                MetricKind.CC,
                                "model.Student#study()", 50, true)));

        assertTrue(html.contains(
                "Most complex class (complete measurements): model.Student | CC: 12"));
    }

    @Test
    void reportsIncompleteComplexityAsUnavailable() {

        String html = new HtmlReportGenerator().generate(
                fixture(new MetricValue(
                        MetricKind.CC,
                        "model.Student", 12, false)));

        assertTrue(html.contains(
                "Most complex class: Unavailable"));
    }

    @Test
    void reportsMissingComplexityAsUnavailable() {

        String html = new HtmlReportGenerator()
                .generate(fixture());

        assertTrue(html.contains(
                "Most complex class: Unavailable"));
    }
}
