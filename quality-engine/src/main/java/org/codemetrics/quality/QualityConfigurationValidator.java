package org.codemetrics.quality;

import org.codemetrics.model.FindingSeverity;

import java.util.Map;
import java.util.Set;

public final class QualityConfigurationValidator {

    private static final Set<String> SUPPORTED_CHECKS = Set.of(
            "LONG_METHOD",
            "LONG_PARAMETER_LIST"
    );

    private QualityConfigurationValidator() {
    }

    public static void validate(
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {
        if (thresholds == null) {
            throw new IllegalArgumentException(
                    "Threshold configuration must not be null"
            );
        }

        if (severities == null) {
            throw new IllegalArgumentException(
                    "Severity configuration must not be null"
            );
        }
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

    private static void validateThreshold(
            Double threshold, String name) {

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