package org.codemetrics.quality;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.QualityFinding;
import org.codemetrics.model.QualityReport;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

public class LongMethodDetector {

    public QualityReport detect(
            ProjectModel project,
            MetricsReport metrics,
            int maxLoc,
            FindingSeverity severity) {

        validateArguments(project, metrics, maxLoc, severity);

        MetricIndex index = new MetricIndex(metrics);

        List<QualityFinding> findings = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        for (ClassInfo classInfo : project.getClasses()) {
            for (MethodInfo method : classInfo.getMethods()) {

                if (!hasExecutableBody(method)) {
                    continue;
                }

                OptionalInt loc = index.findCompleteValue(
                        method.getId(), MetricKind.LOC
                );

                if (loc.isEmpty() || loc.getAsInt() < 0) {
                    diagnostics.add(createDiagnostic(method, loc));
                } else if (loc.getAsInt() > maxLoc) {
                    findings.add(createFinding(
                            method, loc.getAsInt(), maxLoc, severity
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
                    "LOC threshold cannot be negative"
            );
        }
    }

    private boolean hasExecutableBody(MethodInfo method) {

        return !method.getModifiers().contains(Modifier.ABSTRACT)
                && !method.getModifiers().contains(Modifier.NATIVE);
    }

    private AnalysisDiagnostic createDiagnostic(
            MethodInfo method,
            OptionalInt loc) {

        String message = loc.isEmpty()
                ? "Cannot reliably evaluate LOC for " + method.getId()
                : "Invalid negative LOC for " + method.getId()
                + ": " + loc.getAsInt();

        return new AnalysisDiagnostic(
                "INCOMPLETE_METRIC",
                DiagnosticSeverity.ERROR,
                message,
                Optional.of(method.getLocation()),
                Optional.of(method.getId())
        );
    }

    private QualityFinding createFinding(
            MethodInfo method,
            int actualLoc,
            int threshold,
            FindingSeverity severity) {

        return new QualityFinding(
                "LONG_METHOD",
                severity,
                "Long method: " + method.getId()
                        + " (LOC: " + actualLoc
                        + ", threshold: " + threshold + ")",
                Optional.of(method.getId()),
                Optional.of(method.getLocation())
        );
    }
}