package org.codemetrics.analysis;

import java.util.List;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;

final class ClassComplexityCalculator {

    static MetricValue calculate(
            String className,
            List<MetricValue> methodComplexities
    ) {
        int total = 0;
        boolean complete = true;
        boolean hasKnownValue = false;

        for (MetricValue metric : methodComplexities) {

            if (!metric.isComplete()) {
                complete = false;
            }

            if (metric.getValue().isPresent()) {
                total += metric.getValue().getAsInt();
                hasKnownValue = true;
            } else {
                complete = false;
            }
        }

        if (!methodComplexities.isEmpty() && !hasKnownValue) {
            return new MetricValue(
                    MetricKind.CC, className, null, false
            );
        }

        return new MetricValue(
                MetricKind.CC, className, total, complete
        );
    }
}
