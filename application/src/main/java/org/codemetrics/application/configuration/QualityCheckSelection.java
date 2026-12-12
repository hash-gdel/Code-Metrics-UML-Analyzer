package org.codemetrics.application.configuration;

import org.codemetrics.model.FindingSeverity;
import org.codemetrics.quality.QualityConfigurationValidator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class QualityCheckSelection {

    private static final List<String> SUPPORTED_CHECKS =
            List.of(
                    "LONG_METHOD",
                    "LONG_PARAMETER_LIST");

    private final Map<String, Double> thresholds;

    private final Map<String, FindingSeverity> severities;

    public QualityCheckSelection(
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {

        Objects.requireNonNull(thresholds);
        Objects.requireNonNull(severities);

        QualityConfigurationValidator.validate(
                thresholds, severities);

        this.thresholds = Map.copyOf(thresholds);

        Map<String, FindingSeverity> configuredSeverities =
                new HashMap<>();

        for (String check : SUPPORTED_CHECKS) {

            configuredSeverities.put(
                    check,
                    severities.getOrDefault(
                            check,
                            FindingSeverity.WARNING));
        }

        this.severities =
                Map.copyOf(configuredSeverities);
    }

    public Map<String, Double> getThresholds() {
        return thresholds;
    }

    public Map<String, FindingSeverity> getSeverities() {
        return severities;
    }

    public List<String> getMissingOptionalChecks() {

        return SUPPORTED_CHECKS.stream()
                .filter(check -> !thresholds.containsKey(check))
                .filter(check -> severities.get(check)
                        != FindingSeverity.ERROR)
                .toList();
    }
}