package org.codemetrics.api;

import java.util.List;
import java.util.Map;

import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.ArchitectureRule;
import org.codemetrics.model.QualityReport;
import org.codemetrics.model.FindingSeverity;

public interface QualityEngine {

    QualityReport evaluate(
            ProjectModel project,
            MetricsReport metrics,
            List<ArchitectureRule> rules,
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities
    );
}