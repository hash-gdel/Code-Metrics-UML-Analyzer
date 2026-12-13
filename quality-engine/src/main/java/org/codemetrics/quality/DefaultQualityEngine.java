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

        QualityConfigurationValidator.validate(
                thresholds, severities
        );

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

        if (QualityConfigurationValidator.hasRequiredThresholds(
                "LONG_METHOD", thresholds)) {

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

        if (QualityConfigurationValidator.hasRequiredThresholds(
                "LONG_PARAMETER_LIST", thresholds)) {

            int threshold =
                    thresholds.get("LONG_PARAMETER_LIST").intValue();

            QualityReport report =
                    new LongParameterListDetector().detect(
                            project,
                            threshold,
                            severities.getOrDefault(
                                    "LONG_PARAMETER_LIST",
                                    FindingSeverity.WARNING
                            )
                    );

            findings.addAll(report.getFindings());
            diagnostics.addAll(report.getDiagnostics());

        } else {
            skippedChecks.add("LONG_PARAMETER_LIST");
        }

        if (QualityConfigurationValidator.hasRequiredThresholds(
                "GOD_CLASS", thresholds)) {

            int maxLoc =
                    thresholds.get("GOD_CLASS_LOC").intValue();

            int maxCc =
                    thresholds.get("GOD_CLASS_CC").intValue();

            int maxCbo =
                    thresholds.get("GOD_CLASS_CBO").intValue();

            QualityReport report = new GodClassDetector().detect(
                    project,
                    metrics,
                    maxLoc,
                    maxCc,
                    maxCbo,
                    severities.getOrDefault(
                            "GOD_CLASS", FindingSeverity.WARNING
                    )
            );

            findings.addAll(report.getFindings());
            diagnostics.addAll(report.getDiagnostics());

        } else {
            skippedChecks.add("GOD_CLASS");
        }

        return new QualityReport(
                findings,
                cycles,
                diagnostics,
                skippedChecks
        );
    }
}