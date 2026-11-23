
package org.codemetrics.model;

import java.util.Objects;

public final class ArchitectureRule {
    private final String sourcePackage;
    private final String targetPackage;

    public ArchitectureRule(String sourcePackage,
                            String targetPackage) {
        this.sourcePackage = Objects.requireNonNull(sourcePackage);
        this.targetPackage = Objects.requireNonNull(targetPackage);
    }

    public String getSourcePackage() { return sourcePackage; }
    public String getTargetPackage() { return targetPackage; }
}
