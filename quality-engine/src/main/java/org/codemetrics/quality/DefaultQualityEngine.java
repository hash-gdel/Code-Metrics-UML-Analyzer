package org.codemetrics.quality;

import org.codemetrics.api.QualityEngine;
import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ArchitectureRule;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.QualityFinding;
import org.codemetrics.model.QualityReport;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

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

        List<List<String>> cycles = findPackageCycles(project);

        List<QualityFinding> findings = new ArrayList<>(
                new ArchitectureRuleChecker().check(
                        rules, project.getDependencies()
                )
        );

        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();
        List<String> skippedChecks = new ArrayList<>();

        for (ConfiguredCheck check :
                createChecks(project, metrics, thresholds)) {

            if (!isEnabled(check.id(), thresholds, severities)) {

                skippedChecks.add(check.id());
                continue;
            }

            FindingSeverity severity = severities.getOrDefault(
                    check.id(), FindingSeverity.WARNING
            );

            QualityReport report = check.execute(severity);

            findings.addAll(report.getFindings());
            diagnostics.addAll(report.getDiagnostics());
        }

        return new QualityReport(
                findings,
                cycles,
                diagnostics,
                skippedChecks
        );
    }

    private List<List<String>> findPackageCycles(
            ProjectModel project) {

        return new TarjanSCC()
                .findCycles(project.getDependencies())
                .stream()
                .map(List::copyOf)
                .toList();
    }

    private boolean isEnabled(
            String checkId,
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {

        if ("UNUSED_PRIVATE_MEMBERS".equals(checkId)) {
            return severities.containsKey(checkId);
        }

        return QualityConfigurationValidator.hasRequiredThresholds(
                checkId, thresholds
        );
    }

    private List<ConfiguredCheck> createChecks(
            ProjectModel project,
            MetricsReport metrics,
            Map<String, Double> thresholds) {

        return List.of(
                new ConfiguredCheck(
                        "LONG_METHOD",
                        severity -> new LongMethodDetector().detect(
                                project,
                                metrics,
                                thresholds.get("LONG_METHOD").intValue(),
                                severity
                        )
                ),

                new ConfiguredCheck(
                        "LONG_PARAMETER_LIST",
                        severity -> new LongParameterListDetector().detect(
                                project,
                                thresholds.get("LONG_PARAMETER_LIST").intValue(),
                                severity
                        )
                ),

                new ConfiguredCheck(
                        "GOD_CLASS",
                        severity -> new GodClassDetector().detect(
                                project,
                                metrics,
                                thresholds.get("GOD_CLASS_LOC").intValue(),
                                thresholds.get("GOD_CLASS_CC").intValue(),
                                thresholds.get("GOD_CLASS_CBO").intValue(),
                                severity
                        )
                ),

                new ConfiguredCheck(
                        "FEATURE_ENVY",
                        severity -> new FeatureEnvyDetector().detect(
                                project,
                                thresholds.get("FEATURE_ENVY").intValue(),
                                severity
                        )
                ),

                new ConfiguredCheck(
                        "UNUSED_PRIVATE_MEMBERS",
                        severity -> new UnusedPrivateMembersDetector().detect(
                                project,
                                severity
                        )
                ),

                new ConfiguredCheck(
                        "MAX_CLASS_CC",
                        severity -> new ClassComplexityChecker().check(
                                project,
                                metrics,
                                thresholds.get("MAX_CLASS_CC").intValue(),
                                severity
                        )
                )
        );
    }

    private record ConfiguredCheck(
            String id,
            Function<FindingSeverity, QualityReport> operation) {

        private QualityReport execute(FindingSeverity severity) {
            return operation.apply(severity);
        }
    }
}