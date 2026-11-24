
package org.codemetrics.model;

import java.util.Objects;
import java.util.Optional;

public final class AnalysisDiagnostic {
    private final String code;
    private final DiagnosticSeverity severity;
    private final String message;
    private final Optional<SourceLocation> location;
    private final Optional<String> affectedElementId;

    public AnalysisDiagnostic(String code,
                              DiagnosticSeverity severity,
                              String message,
                              Optional<SourceLocation> location,
                              Optional<String> affectedElementId) {
        this.code = Objects.requireNonNull(code);
        this.severity = Objects.requireNonNull(severity);
        this.message = Objects.requireNonNull(message);
        this.location = Objects.requireNonNull(location);
        this.affectedElementId = Objects.requireNonNull(affectedElementId);
    }

    public String getCode() { return code; }
    public DiagnosticSeverity getSeverity() { return severity; }
    public String getMessage() { return message; }
    public Optional<SourceLocation> getLocation() { return location; }
    public Optional<String> getAffectedElementId() {
        return affectedElementId;
    }
}
