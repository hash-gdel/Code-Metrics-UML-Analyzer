
package org.codemetrics.quality;

import org.codemetrics.model.*;

import java.util.*;

public class LongMethodDetector {

    public QualityReport detect(
            ProjectModel project,
            MetricsReport metrics,
            int maxLoc,
            FindingSeverity severity) {

        Objects.requireNonNull(project);
        Objects.requireNonNull(metrics);
        Objects.requireNonNull(severity);

        if (maxLoc < 0) {
            throw new IllegalArgumentException(
                    "LOC threshold cannot be negative"
            );
        }

        List<QualityFinding> findings = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        // Index LOC metrics by method ID for efficient lookup.
        Map<String, List<MetricValue>> locMetrics = new HashMap<>();

        for (MetricValue metric : metrics.getValues()) {
            if (metric.getKind() == MetricKind.LOC) {
                locMetrics.computeIfAbsent(
                        metric.getElementId(),
                        k -> new ArrayList<>()
                ).add(metric);
            }
        }

        for (ClassInfo classInfo : project.getClasses()) {
            for (MethodInfo method : classInfo.getMethods()) {

                // Constructors are included.
                // Abstract and native methods have no executable body.
                if (method.getModifiers().contains(Modifier.ABSTRACT)
                        || method.getModifiers().contains(Modifier.NATIVE)) {
                    continue;
                }

                List<MetricValue> matching =
                        locMetrics.getOrDefault(
                                method.getId(), List.of()
                        );

                // Missing, duplicate, or incomplete metrics
                // must not silently count as passing.
                if (matching.size() != 1
                        || !matching.get(0).isComplete()
                        || matching.get(0).getValue().isEmpty()) {

                    diagnostics.add(new AnalysisDiagnostic(
                            "INCOMPLETE_METRIC",
                            DiagnosticSeverity.ERROR,
                            "Cannot reliably evaluate LOC for "
                                    + method.getId(),
                            Optional.of(method.getLocation()),
                            Optional.of(method.getId())
                    ));

                    continue;
                }

                int actualLoc =
                        matching.get(0).getValue().getAsInt();

                // Negative LOC is invalid metric data.
                if (actualLoc < 0) {
                    diagnostics.add(new AnalysisDiagnostic(
                            "INCOMPLETE_METRIC",
                            DiagnosticSeverity.ERROR,
                            "Invalid negative LOC for "
                                    + method.getId()
                                    + ": " + actualLoc,
                            Optional.of(method.getLocation()),
                            Optional.of(method.getId())
                    ));

                    continue;
                }

                if (actualLoc > maxLoc) {
                    findings.add(new QualityFinding(
                            "LONG_METHOD",
                            severity,
                            "Long method: " + method.getId()
                                    + " (LOC: " + actualLoc
                                    + ", threshold: " + maxLoc + ")",
                            Optional.of(method.getId()),
                            Optional.of(method.getLocation())
                    ));
                }
            }
        }

        return new QualityReport(
                findings,
                List.of(),
                diagnostics
        );
    }
}
