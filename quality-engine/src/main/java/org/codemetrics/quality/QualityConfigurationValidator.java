package org.codemetrics.quality;

import org.codemetrics.model.FindingSeverity;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class QualityConfigurationValidator {

    private static final Map<String, Set<String>> REQUIRED_THRESHOLDS =
            Map.of(
                    "LONG_METHOD",
                    Set.of("LONG_METHOD"),

                    "LONG_PARAMETER_LIST",
                    Set.of("LONG_PARAMETER_LIST"),

                    "GOD_CLASS",
                    Set.of(
                            "GOD_CLASS_LOC",
                            "GOD_CLASS_CC",
                            "GOD_CLASS_CBO"
                    ),

                    "FEATURE_ENVY",
                    Set.of("FEATURE_ENVY"),

                    "UNUSED_PRIVATE_MEMBERS",
                    Set.of(),

                    "MAX_CLASS_CC",
                    Set.of("MAX_CLASS_CC")
            );

    private static final Set<String> SUPPORTED_THRESHOLDS =
            REQUIRED_THRESHOLDS.values()
                    .stream()
                    .flatMap(Set::stream)
                    .collect(Collectors.toUnmodifiableSet());

    private QualityConfigurationValidator() {
    }

    public static void validate(
            Map<String, Double> thresholds,
            Map<String, FindingSeverity> severities) {

        validateConfigurationMaps(thresholds, severities);
        validateThresholds(thresholds);
        validateSeverities(severities, thresholds);
    }

    private static void validateConfigurationMaps(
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
    }

    private static void validateThresholds(
            Map<String, Double> thresholds) {

        for (Map.Entry<String, Double> entry : thresholds.entrySet()) {

            String key = entry.getKey();

            if (key == null || !SUPPORTED_THRESHOLDS.contains(key)) {
                throw new IllegalArgumentException(
                        "Unknown threshold key: " + key
                );
            }

            validateThreshold(entry.getValue(), key);
        }
    }

    private static void validateSeverities(
            Map<String, FindingSeverity> severities,
            Map<String, Double> thresholds) {

        for (Map.Entry<String, FindingSeverity> entry
                : severities.entrySet()) {

            String check = entry.getKey();
            FindingSeverity severity = entry.getValue();

            validateSeverity(check, severity);
            validateMandatoryCheck(check, severity, thresholds);
        }
    }

    private static void validateSeverity(
            String check,
            FindingSeverity severity) {

        if (check == null || !REQUIRED_THRESHOLDS.containsKey(check)) {
            throw new IllegalArgumentException(
                    "Unknown severity key: " + check
            );
        }

        if (severity == null) {
            throw new IllegalArgumentException(
                    "Null severity for check: " + check
            );
        }
    }

    private static void validateMandatoryCheck(
            String check,
            FindingSeverity severity,
            Map<String, Double> thresholds) {

        if (severity == FindingSeverity.ERROR
                && !hasRequiredThresholds(check, thresholds)) {

            throw new IllegalArgumentException(
                    "Missing threshold for mandatory check: " + check
            );
        }
    }

    static boolean hasRequiredThresholds(
            String check,
            Map<String, Double> thresholds) {

        return thresholds.keySet().containsAll(
                REQUIRED_THRESHOLDS.get(check)
        );
    }

    private static void validateThreshold(
            Double threshold,
            String name) {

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