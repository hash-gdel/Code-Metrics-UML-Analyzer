
package org.codemetrics.model;

import java.util.Objects;
import java.util.OptionalInt;

public final class MetricValue {
    private final MetricKind kind;
    private final String elementId;
    private final Integer value;
    private final boolean complete;

    public MetricValue(MetricKind kind, String elementId,
                       Integer value, boolean complete) {
        if (complete && value == null) {
            throw new IllegalArgumentException(
                "Complete metric must have a value"
            );
        }

        this.kind = Objects.requireNonNull(kind);
        this.elementId = Objects.requireNonNull(elementId);
        this.value = value;
        this.complete = complete;
    }

    public MetricKind getKind() { return kind; }
    public String getElementId() { return elementId; }

    public OptionalInt getValue() {
        return value == null
                ? OptionalInt.empty()
                : OptionalInt.of(value);
    }

    public boolean isComplete() { return complete; }
}
