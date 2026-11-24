
package org.codemetrics.model;

import java.util.Objects;

public final class DependencyEdge {
    private final String sourcePackage;
    private final String targetPackage;
    private final String reason;
    private final SourceLocation location;

    public DependencyEdge(String sourcePackage,
                          String targetPackage,
                          String reason,
                          SourceLocation location) {
        this.sourcePackage = Objects.requireNonNull(sourcePackage);
        this.targetPackage = Objects.requireNonNull(targetPackage);
        this.reason = Objects.requireNonNull(reason);
        this.location = Objects.requireNonNull(location);
    }

    public String getSourcePackage() { return sourcePackage; }
    public String getTargetPackage() { return targetPackage; }
    public String getReason() { return reason; }
    public SourceLocation getLocation() { return location; }
}
