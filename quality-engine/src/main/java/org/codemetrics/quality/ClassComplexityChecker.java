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
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

public class ClassComplexityChecker {

    public QualityReport check(
            ProjectModel project,
            MetricsReport metrics,
            int threshold,
            FindingSeverity severity) {

        validateArguments(project, metrics, threshold, severity);

        MetricIndex index = new MetricIndex(metrics);

        List<QualityFinding> findings = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        for (ClassInfo classInfo : project.getClasses()) {

            OptionalInt complexity = index.findValidValue(
                    classInfo.getQualifiedName(),
                    MetricKind.CC
            );

            if (complexity.isEmpty()) {
                diagnostics.add(createDiagnostic(classInfo));
            } else if (complexity.getAsInt() > threshold) {
                findings.add(createFinding(
                        classInfo,
                        complexity.getAsInt(),
                        threshold,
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

    private void validateArguments(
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
    }

    private AnalysisDiagnostic createDiagnostic(
            ClassInfo classInfo) {

        return new AnalysisDiagnostic(
                "INCOMPLETE_METRIC",
                DiagnosticSeverity.ERROR,
                "Cannot reliably evaluate class complexity: "
                        + classInfo.getQualifiedName(),
                Optional.of(classInfo.getLocation()),
                Optional.of(classInfo.getQualifiedName())
        );
    }

    private QualityFinding createFinding(
            ClassInfo classInfo,
            int complexity,
            int threshold,
            FindingSeverity severity) {

        return new QualityFinding(
                "MAX_CLASS_CC",
                severity,
                "Class complexity limit exceeded: "
                        + classInfo.getQualifiedName()
                        + " (CC: " + complexity
                        + ", threshold: " + threshold + ")",
                Optional.of(classInfo.getQualifiedName()),
                Optional.of(classInfo.getLocation())
        );
    }
}