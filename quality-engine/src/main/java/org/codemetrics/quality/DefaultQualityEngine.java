package org.codemetrics.quality;

import org.codemetrics.api.QualityEngine;
import org.codemetrics.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DefaultQualityEngine implements QualityEngine {

    @Override
    public QualityReport evaluate(
            ProjectModel project,
            MetricsReport metrics,
            List<ArchitectureRule> rules,
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {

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

            int threshold = validateThreshold(
                    thresholds.get("LONG_METHOD"),
                    "LONG_METHOD"
            );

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

            int threshold = validateThreshold(
                    thresholds.get("LONG_PARAMETER_LIST"),
                    "LONG_PARAMETER_LIST"
            );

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

    private int validateThreshold(Double threshold, String name) {

        if (threshold == null
                || !Double.isFinite(threshold)
                || threshold < 0
                || threshold > Integer.MAX_VALUE
                || threshold != Math.floor(threshold)) {

            throw new IllegalArgumentException(
                    "Invalid " + name + " threshold"
            );
        }

        return threshold.intValue();
    }
}