package org.codemetrics.analysis;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.TypeReference;

final class CboCalculator {

    static MetricValue calculate(
            String className,
            List<TypeReference> references
    ) {
        Set<String> dependencies = new HashSet<>();
        boolean complete = true;

        for (TypeReference reference : references) {

            if (!reference.getSourceClassName().equals(className)) {
                continue;
            }

            if (reference.getResolvedTargetName().isEmpty()) {
                complete = false;
                continue;
            }

            String target = reference.getResolvedTargetName().get();

            if (!target.equals(className)) {
                dependencies.add(target);
            }
        }

        return new MetricValue(
                MetricKind.CBO,
                className,
                dependencies.size(),
                complete
        );
    }
}
