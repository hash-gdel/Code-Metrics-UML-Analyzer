
package org.codemetrics.model;

import java.util.List;

public final class MetricsReport {
    private final List<MetricValue> values;

    public MetricsReport(List<MetricValue> values) {
        this.values = List.copyOf(values);
    }

    public List<MetricValue> getValues() {
        return values;
    }
}
