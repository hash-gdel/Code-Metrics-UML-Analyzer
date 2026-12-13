
package org.codemetrics.application.configuration;

import org.codemetrics.model.FindingSeverity;
import org.codemetrics.quality.QualityConfigurationValidator;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class QualityCheckSelection {

    public record CheckDefinition(
            String id,
            List<String> thresholdKeys) {

        public CheckDefinition {
            Objects.requireNonNull(id);
            thresholdKeys = List.copyOf(thresholdKeys);
        }
    }

    private static final List<CheckDefinition> SUPPORTED_CHECKS =
            List.of(
                    new CheckDefinition(
                            "LONG_METHOD",
                            List.of("LONG_METHOD")),

                    new CheckDefinition(
                            "LONG_PARAMETER_LIST",
                            List.of("LONG_PARAMETER_LIST")),

                    new CheckDefinition(
                            "GOD_CLASS",
                            List.of(
                                    "GOD_CLASS_LOC",
                                    "GOD_CLASS_CC",
                                    "GOD_CLASS_CBO")),

                    new CheckDefinition(
                            "FEATURE_ENVY",
                            List.of("FEATURE_ENVY")),

                    new CheckDefinition(
                            "UNUSED_PRIVATE_MEMBERS",
                            List.of()),

                    new CheckDefinition(
                            "MAX_CLASS_CC",
                            List.of("MAX_CLASS_CC"))
            );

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
                new LinkedHashMap<>();

        for (CheckDefinition check : SUPPORTED_CHECKS) {

            if (check.thresholdKeys().isEmpty()
                    && !severities.containsKey(check.id())) {
                continue;
            }

            configuredSeverities.put(
                    check.id(),
                    severities.getOrDefault(
                            check.id(),
                            FindingSeverity.WARNING));
        }

        this.severities = Map.copyOf(configuredSeverities);
    }

    public static List<CheckDefinition> supportedChecks() {
        return SUPPORTED_CHECKS;
    }

    public Map<String, Double> getThresholds() {
        return thresholds;
    }

    public Map<String, FindingSeverity> getSeverities() {
        return severities;
    }

    private boolean isConfigured(CheckDefinition check) {

        if (check.thresholdKeys().isEmpty()) {
            return severities.containsKey(check.id());
        }

        return thresholds.keySet()
                .containsAll(check.thresholdKeys());
    }

    public List<String> getMissingOptionalChecks() {

        return SUPPORTED_CHECKS.stream()

                .filter(check -> !isConfigured(check))

                .filter(check ->
                        severities.get(check.id())
                                != FindingSeverity.ERROR)

                .map(CheckDefinition::id)

                .toList();
    }
}
