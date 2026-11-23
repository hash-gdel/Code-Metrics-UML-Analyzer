
package org.codemetrics.model;

import java.util.Objects;
import java.util.Optional;

public final class TypeReference {
    private final String sourceClassName;
    private final String referencedTypeName;
    private final Optional<String> resolvedTargetName;
    private final TypeReferenceKind kind;
    private final SourceLocation location;

    public TypeReference(String sourceClassName,
                         String referencedTypeName,
                         Optional<String> resolvedTargetName,
                         TypeReferenceKind kind,
                         SourceLocation location) {
        this.sourceClassName = Objects.requireNonNull(sourceClassName);
        this.referencedTypeName = Objects.requireNonNull(referencedTypeName);
        this.resolvedTargetName = Objects.requireNonNull(resolvedTargetName);
        this.kind = Objects.requireNonNull(kind);
        this.location = Objects.requireNonNull(location);
    }

    public String getSourceClassName() { return sourceClassName; }
    public String getReferencedTypeName() { return referencedTypeName; }
    public Optional<String> getResolvedTargetName() { return resolvedTargetName; }
    public TypeReferenceKind getKind() { return kind; }
    public SourceLocation getLocation() { return location; }
}
