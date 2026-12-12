package org.codemetrics.quality;

import org.codemetrics.model.*;

import java.util.*;

public class GodClassDetector {

    private static final List<MetricKind> REQUIRED_METRICS =
            List.of(MetricKind.LOC, MetricKind.CC, MetricKind.CBO);

    public QualityReport detect(
            ProjectModel project,
            MetricsReport metrics,
            int maxLoc,
            int maxCc,
            int maxCbo,
            FindingSeverity severity) {

        Objects.requireNonNull(project);
        Objects.requireNonNull(metrics);
        Objects.requireNonNull(severity);

        validateThreshold(maxLoc, "LOC");
        validateThreshold(maxCc, "CC");
        validateThreshold(maxCbo, "CBO");

        List<QualityFinding> findings = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        Map<String, Map<MetricKind, List<MetricValue>>> metricIndex =
                indexMetrics(metrics);

        for (ClassInfo classInfo : project.getClasses()) {

            String classId = classInfo.getQualifiedName();

            Map<MetricKind, List<MetricValue>> classMetrics =
                    metricIndex.getOrDefault(classId, Map.of());

            Map<MetricKind, Integer> values =
                    new EnumMap<>(MetricKind.class);

            for (MetricKind kind : REQUIRED_METRICS) {

                List<MetricValue> matching =
                        classMetrics.getOrDefault(kind, List.of());

                if (matching.size() != 1
                        || !matching.get(0).isComplete()
                        || matching.get(0).getValue().isEmpty()
                        || matching.get(0).getValue().getAsInt() < 0) {

                    diagnostics.add(new AnalysisDiagnostic(
                            "INCOMPLETE_METRIC",
                            DiagnosticSeverity.ERROR,
                            "Cannot reliably evaluate " + kind
                                    + " for God Class detection: "
                                    + classId,
                            Optional.of(classInfo.getLocation()),
                            Optional.of(classId)
                    ));

                    continue;
                }

                values.put(
                        kind,
                        matching.get(0).getValue().getAsInt()
                );
            }

            // Do not classify a class using incomplete metrics.
            if (values.size() != REQUIRED_METRICS.size()) {
                continue;
            }

            int actualLoc = values.get(MetricKind.LOC);
            int actualCc = values.get(MetricKind.CC);
            int actualCbo = values.get(MetricKind.CBO);

            if (actualLoc > maxLoc
                    && actualCc > maxCc
                    && actualCbo > maxCbo) {

                findings.add(new QualityFinding(
                        "GOD_CLASS",
                        severity,
                        "God Class: " + classId
                                + " (LOC: " + actualLoc
                                + ", threshold: " + maxLoc
                                + "; CC: " + actualCc
                                + ", threshold: " + maxCc
                                + "; CBO: " + actualCbo
                                + ", threshold: " + maxCbo + ")",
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

    private Map<String, Map<MetricKind, List<MetricValue>>> indexMetrics(
            MetricsReport metrics) {

        Map<String, Map<MetricKind, List<MetricValue>>> index =
                new HashMap<>();

        for (MetricValue metric : metrics.getValues()) {

            if (!REQUIRED_METRICS.contains(metric.getKind())) {
                continue;
            }

            index.computeIfAbsent(
                            metric.getElementId(),
                            id -> new EnumMap<>(MetricKind.class)
                    )
                    .computeIfAbsent(
                            metric.getKind(),
                            kind -> new ArrayList<>()
                    )
                    .add(metric);
        }

        return index;
    }

    private void validateThreshold(int threshold, String name) {

        if (threshold < 0) {
            throw new IllegalArgumentException(
                    name + " threshold cannot be negative"
            );
        }
    }
}