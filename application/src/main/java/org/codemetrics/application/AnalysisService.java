package org.codemetrics.application;

import org.codemetrics.api.ProjectAnalyzer;
import org.codemetrics.api.MetricsEngine;
import org.codemetrics.api.QualityEngine;
import org.codemetrics.model.*;
import org.codemetrics.quality.QualityConfigurationValidator;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class AnalysisService {

    private final ProjectAnalyzer projectAnalyzer;
    private final MetricsEngine metricsEngine;
    private final QualityEngine qualityEngine;

    public AnalysisService(
            ProjectAnalyzer projectAnalyzer,
            MetricsEngine metricsEngine,
            QualityEngine qualityEngine) {

        this.projectAnalyzer =
                Objects.requireNonNull(projectAnalyzer);

        this.metricsEngine =
                Objects.requireNonNull(metricsEngine);

        this.qualityEngine =
                Objects.requireNonNull(qualityEngine);
    }

    public AnalysisResult analyze(
            Path projectPath,
            List<Path> classpathEntries,
            List<ArchitectureRule> rules,
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {

        QualityConfigurationValidator.validate(
                thresholds, severities
        );

        ProjectModel project = projectAnalyzer.analyze(
                projectPath, classpathEntries
        );

        MetricsReport metrics = metricsEngine.calculate(
                project
        );

        QualityReport quality = qualityEngine.evaluate(
                project,
                metrics,
                rules,
                thresholds,
                severities
        );

        return new AnalysisResult(
                project,
                metrics,
                quality
        );
    }
}