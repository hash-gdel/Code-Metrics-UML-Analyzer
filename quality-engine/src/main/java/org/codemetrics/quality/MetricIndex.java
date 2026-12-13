package org.codemetrics.quality;

import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.MetricsReport;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

final class MetricIndex {

    private final Map<String, Map<MetricKind, List<MetricValue>>> index;

    MetricIndex(MetricsReport metrics) {

        Objects.requireNonNull(metrics);

        index = new HashMap<>();

        for (MetricValue metric : metrics.getValues()) {

            index.computeIfAbsent(
                    metric.getElementId(),
                    id -> new EnumMap<>(MetricKind.class)
            ).computeIfAbsent(
                    metric.getKind(),
                    kind -> new ArrayList<>()
            ).add(metric);
        }
    }

    OptionalInt findCompleteValue(
            String elementId,
            MetricKind kind) {

        List<MetricValue> matching = index
                .getOrDefault(elementId, Map.of())
                .getOrDefault(kind, List.of());

        if (matching.size() != 1) {
            return OptionalInt.empty();
        }

        MetricValue metric = matching.get(0);

        if (!metric.isComplete()) {
            return OptionalInt.empty();
        }

        return metric.getValue();
    }

    OptionalInt findValidValue(
            String elementId,
            MetricKind kind) {

        OptionalInt value = findCompleteValue(elementId, kind);

        if (value.isPresent() && value.getAsInt() >= 0) {
            return value;
        }

        return OptionalInt.empty();
    }
}