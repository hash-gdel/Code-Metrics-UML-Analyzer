
package org.codemetrics.model;

import java.util.Objects;

public final class AnalysisResult {
    private final ProjectModel project;
    private final MetricsReport metrics;
    private final QualityReport quality;

    public AnalysisResult(ProjectModel project,
                          MetricsReport metrics,
                          QualityReport quality) {
        this.project = Objects.requireNonNull(project);
        this.metrics = Objects.requireNonNull(metrics);
        this.quality = Objects.requireNonNull(quality);
    }

    public ProjectModel getProject() { return project; }
    public MetricsReport getMetrics() { return metrics; }
    public QualityReport getQuality() { return quality; }
}
