package org.codemetrics.quality;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.QualityFinding;
import org.codemetrics.model.QualityReport;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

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

        ClassMetrics limits =
                new ClassMetrics(maxLoc, maxCc, maxCbo);

        validateThresholds(limits);

        MetricIndex index = new MetricIndex(metrics);

        List<QualityFinding> findings = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        for (ClassInfo classInfo : project.getClasses()) {

            Optional<ClassMetrics> actual =
                    readClassMetrics(classInfo, index, diagnostics);

            if (actual.isPresent()
                    && actual.get().exceeds(limits)) {

                findings.add(createFinding(
                        classInfo,
                        actual.get(),
                        limits,
                        severity
                ));
            }
        }

        return new QualityReport(
                findings,
                List.of(),
                diagnostics
        );
    }

    private Optional<ClassMetrics> readClassMetrics(
            ClassInfo classInfo,
            MetricIndex index,
            List<AnalysisDiagnostic> diagnostics) {

        Map<MetricKind, Integer> values =
                new EnumMap<>(MetricKind.class);

        for (MetricKind kind : REQUIRED_METRICS) {

            OptionalInt value = index.findValidValue(
                    classInfo.getQualifiedName(),
                    kind
            );

            if (value.isEmpty()) {
                diagnostics.add(createDiagnostic(classInfo, kind));
            } else {
                values.put(kind, value.getAsInt());
            }
        }

        if (values.size() != REQUIRED_METRICS.size()) {
            return Optional.empty();
        }

        return Optional.of(new ClassMetrics(
                values.get(MetricKind.LOC),
                values.get(MetricKind.CC),
                values.get(MetricKind.CBO)
        ));
    }

    private void validateThresholds(ClassMetrics limits) {

        validateThreshold(limits.loc(), "LOC");
        validateThreshold(limits.cc(), "CC");
        validateThreshold(limits.cbo(), "CBO");
    }

    private void validateThreshold(int threshold, String name) {

        if (threshold < 0) {
            throw new IllegalArgumentException(
                    name + " threshold cannot be negative"
            );
        }
    }

    private AnalysisDiagnostic createDiagnostic(
            ClassInfo classInfo,
            MetricKind kind) {

        return new AnalysisDiagnostic(
                "INCOMPLETE_METRIC",
                DiagnosticSeverity.ERROR,
                "Cannot reliably evaluate " + kind
                        + " for God Class detection: "
                        + classInfo.getQualifiedName(),
                Optional.of(classInfo.getLocation()),
                Optional.of(classInfo.getQualifiedName())
        );
    }

    private QualityFinding createFinding(
            ClassInfo classInfo,
            ClassMetrics actual,
            ClassMetrics limits,
            FindingSeverity severity) {

        return new QualityFinding(
                "GOD_CLASS",
                severity,
                "God Class: " + classInfo.getQualifiedName()
                        + " (LOC: " + actual.loc()
                        + ", threshold: " + limits.loc()
                        + "; CC: " + actual.cc()
                        + ", threshold: " + limits.cc()
                        + "; CBO: " + actual.cbo()
                        + ", threshold: " + limits.cbo() + ")",
                Optional.of(classInfo.getQualifiedName()),
                Optional.of(classInfo.getLocation())
        );
    }

    private record ClassMetrics(int loc, int cc, int cbo) {

        private boolean exceeds(ClassMetrics limits) {

            return loc > limits.loc()
                    && cc > limits.cc()
                    && cbo > limits.cbo();
        }
    }
}