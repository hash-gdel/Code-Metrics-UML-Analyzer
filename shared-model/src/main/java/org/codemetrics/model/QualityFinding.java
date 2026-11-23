
package org.codemetrics.model;

import java.util.Objects;
import java.util.Optional;

public final class QualityFinding {
    private final String findingId;
    private final FindingSeverity severity;
    private final String message;
    private final Optional<String> elementId;
    private final Optional<SourceLocation> location;

    public QualityFinding(String findingId,
                          FindingSeverity severity,
                          String message,
                          Optional<String> elementId,
                          Optional<SourceLocation> location) {
        this.findingId = Objects.requireNonNull(findingId);
        this.severity = Objects.requireNonNull(severity);
        this.message = Objects.requireNonNull(message);
        this.elementId = Objects.requireNonNull(elementId);
        this.location = Objects.requireNonNull(location);
    }

    public String getFindingId() { return findingId; }
    public FindingSeverity getSeverity() { return severity; }
    public String getMessage() { return message; }
    public Optional<String> getElementId() { return elementId; }
    public Optional<SourceLocation> getLocation() { return location; }
}
