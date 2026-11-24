
package org.codemetrics.model;

import java.util.Objects;
import java.util.Optional;

public final class MemberReference {
    private final String sourceMethodId;
    private final Optional<String> targetMemberId;
    private final Optional<String> targetOwnerClassName;
    private final MemberReferenceKind kind;
    private final SourceLocation location;

    public MemberReference(String sourceMethodId,
                           Optional<String> targetMemberId,
                           Optional<String> targetOwnerClassName,
                           MemberReferenceKind kind,
                           SourceLocation location) {
        this.sourceMethodId = Objects.requireNonNull(sourceMethodId);
        this.targetMemberId = Objects.requireNonNull(targetMemberId);
        this.targetOwnerClassName = Objects.requireNonNull(targetOwnerClassName);
        this.kind = Objects.requireNonNull(kind);
        this.location = Objects.requireNonNull(location);
    }

    public String getSourceMethodId() { return sourceMethodId; }
    public Optional<String> getTargetMemberId() { return targetMemberId; }
    public Optional<String> getTargetOwnerClassName() {
        return targetOwnerClassName;
    }
    public MemberReferenceKind getKind() { return kind; }
    public SourceLocation getLocation() { return location; }
}
