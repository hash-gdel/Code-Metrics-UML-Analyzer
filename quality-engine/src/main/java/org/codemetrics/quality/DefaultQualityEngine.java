package org.codemetrics.quality;

import org.codemetrics.api.QualityEngine;
import org.codemetrics.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DefaultQualityEngine implements QualityEngine {

    private static final Set<String> SUPPORTED_CHECKS = Set.of(
            "LONG_METHOD",
            "LONG_PARAMETER_LIST"
    );

    @Override
    public QualityReport evaluate(
            ProjectModel project,
            MetricsReport metrics,
            List<ArchitectureRule> rules,
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {

        validateConfiguration(thresholds, severities);

        TarjanSCC tarjan = new TarjanSCC();

        List<List<String>> cycles = tarjan
                .findCycles(project.getDependencies())
                .stream()
                .map(List::copyOf)
                .toList();

        ArchitectureRuleChecker checker =
                new ArchitectureRuleChecker();

        List<QualityFinding> findings = new ArrayList<>(
                checker.check(rules, project.getDependencies())
        );

        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();
        List<String> skippedChecks = new ArrayList<>();

        if (thresholds.containsKey("LONG_METHOD")) {

            int threshold = thresholds.get("LONG_METHOD").intValue();

            QualityReport report = new LongMethodDetector().detect(
                    project,
                    metrics,
                    threshold,
                    severities.getOrDefault(
                            "LONG_METHOD", FindingSeverity.WARNING
                    )
            );

            findings.addAll(report.getFindings());
            diagnostics.addAll(report.getDiagnostics());

        } else {
            skippedChecks.add("LONG_METHOD");
        }

        if (thresholds.containsKey("LONG_PARAMETER_LIST")) {

            int threshold = thresholds.get("LONG_PARAMETER_LIST").intValue();

            QualityReport report = new LongParameterListDetector().detect(
                    project,
                    threshold,
                    severities.getOrDefault(
                            "LONG_PARAMETER_LIST", FindingSeverity.WARNING
                    )
            );

            findings.addAll(report.getFindings());
            diagnostics.addAll(report.getDiagnostics());

        } else {
            skippedChecks.add("LONG_PARAMETER_LIST");
        }

        return new QualityReport(
                findings, cycles, diagnostics, skippedChecks
        );
    }

    private void validateConfiguration(
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {

        for (Map.Entry<String, Double> entry : thresholds.entrySet()) {

            String check = entry.getKey();

            if (check == null || !SUPPORTED_CHECKS.contains(check)) {
                throw new IllegalArgumentException(
                        "Unknown threshold key: " + check
                );
            }

            validateThreshold(entry.getValue(), check);
        }

        for (Map.Entry<String, FindingSeverity> entry
                : severities.entrySet()) {

            String check = entry.getKey();
            FindingSeverity severity = entry.getValue();

            if (check == null || !SUPPORTED_CHECKS.contains(check)) {
                throw new IllegalArgumentException(
                        "Unknown severity key: " + check
                );
            }

            if (severity == null) {
                throw new IllegalArgumentException(
                        "Null severity for check: " + check
                );
            }

            if (severity == FindingSeverity.ERROR
                    && !thresholds.containsKey(check)) {

                throw new IllegalArgumentException(
                        "Missing threshold for mandatory check: " + check
                );
            }
        }
    }

    private void validateThreshold(Double threshold, String name) {

        if (threshold == null
                || !Double.isFinite(threshold)
                || threshold < 0
                || threshold > Integer.MAX_VALUE
                || threshold != Math.floor(threshold)) {

            throw new IllegalArgumentException(
                    "Invalid " + name + " threshold"
            );
        }
    }
}