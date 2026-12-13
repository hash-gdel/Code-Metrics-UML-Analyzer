
package org.codemetrics.application;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.MetricsReport;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class MostComplexClass {

    private MostComplexClass() {
    }

    public static Optional<MetricValue> find(
            MetricsReport report,
            Collection<String> classIds) {

        Objects.requireNonNull(report);
        Objects.requireNonNull(classIds);

        Set<String> classes = new HashSet<>(classIds);

        return report.getValues().stream()

                .filter(metric ->
                        metric.getKind() == MetricKind.CC)

                .filter(metric ->
                        classes.contains(metric.getElementId()))

                .filter(MetricValue::isComplete)

                .filter(metric ->
                        metric.getValue().isPresent())

                .filter(metric ->
                        metric.getValue().getAsInt() >= 0)

                .sorted(
                        Comparator
                                .comparingInt(
                                        (MetricValue metric) ->
                                                metric.getValue()
                                                        .getAsInt())
                                .reversed()
                                .thenComparing(
                                        MetricValue::getElementId))

                .findFirst();
    }
}
