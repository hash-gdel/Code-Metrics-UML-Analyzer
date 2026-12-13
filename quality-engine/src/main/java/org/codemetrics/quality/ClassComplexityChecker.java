package org.codemetrics.quality;

import org.codemetrics.model.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class ClassComplexityChecker {

    public QualityReport check(
            ProjectModel project,
            MetricsReport metrics,
            int threshold,
            FindingSeverity severity) {

        Objects.requireNonNull(project);
        Objects.requireNonNull(metrics);
        Objects.requireNonNull(severity);

        if (threshold < 0) {
            throw new IllegalArgumentException(
                    "Class complexity threshold cannot be negative"
            );
        }

        List<QualityFinding> findings = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        Map<String, List<MetricValue>> complexityIndex =
                indexComplexities(metrics);

        for (ClassInfo classInfo : project.getClasses()) {

            String classId = classInfo.getQualifiedName();

            List<MetricValue> matching =
                    complexityIndex.getOrDefault(
                            classId, List.of()
                    );

            if (!isValidComplexity(matching)) {

                diagnostics.add(new AnalysisDiagnostic(
                        "INCOMPLETE_METRIC",
                        DiagnosticSeverity.ERROR,
                        "Cannot reliably evaluate class complexity: "
                                + classId,
                        Optional.of(classInfo.getLocation()),
                        Optional.of(classId)
                ));

                continue;
            }

            int complexity =
                    matching.get(0).getValue().getAsInt();

            if (complexity > threshold) {

                findings.add(new QualityFinding(
                        "MAX_CLASS_CC",
                        severity,
                        "Class complexity limit exceeded: "
                                + classId
                                + " (CC: " + complexity
                                + ", threshold: " + threshold + ")",
                        Optional.of(classId),
                        Optional.of(classInfo.getLocation())
                ));
            }
        }

        return new QualityReport(
                findings,
                List.of(),
                diagnostics
        );
    }

    private Map<String, List<MetricValue>> indexComplexities(
            MetricsReport metrics) {

        Map<String, List<MetricValue>> index = new HashMap<>();

        for (MetricValue metric : metrics.getValues()) {

            if (metric.getKind() != MetricKind.CC) {
                continue;
            }

            index.computeIfAbsent(
                    metric.getElementId(),
                    id -> new ArrayList<>()
            ).add(metric);
        }

        return index;
    }

    private boolean isValidComplexity(
            List<MetricValue> matching) {

        return matching.size() == 1
                && matching.get(0).isComplete()
                && matching.get(0).getValue().isPresent()
                && matching.get(0).getValue().getAsInt() >= 0;
    }
}