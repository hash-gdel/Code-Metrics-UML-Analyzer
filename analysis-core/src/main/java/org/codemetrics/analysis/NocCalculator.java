package org.codemetrics.analysis;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;

final class NocCalculator {

    static MetricValue calculate(
            String className,
            InheritanceHierarchy hierarchy
    ) {
        if (hierarchy.findClass(className) == null) {
            return new MetricValue(
                    MetricKind.NOC, className, null, false
            );
        }

        return new MetricValue(
                MetricKind.NOC,
                className,
                hierarchy.childrenOf(className).size(),
                hierarchy.isComplete()
        );
    }
}
