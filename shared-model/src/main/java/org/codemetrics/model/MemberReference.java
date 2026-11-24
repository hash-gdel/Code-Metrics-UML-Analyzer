package org.codemetrics.model;

import java.util.Objects;
import java.util.Optional;

public final class MemberReference {
    private final String sourceClassName;
    private final String sourceElementId;
    private final MemberReferenceOrigin origin;
    private final Optional<String> targetMemberId;
    private final Optional<String> targetOwnerClassName;
    private final MemberReferenceKind kind;
    private final SourceLocation location;

    public MemberReference(
            String sourceClassName,
            String sourceElementId,
            MemberReferenceOrigin origin,
            Optional<String> targetMemberId,
            Optional<String> targetOwnerClassName,
            MemberReferenceKind kind,
            SourceLocation location) {

        this.sourceClassName = Objects.requireNonNull(sourceClassName);
        this.sourceElementId = Objects.requireNonNull(sourceElementId);
        this.origin = Objects.requireNonNull(origin);
        this.targetMemberId = Objects.requireNonNull(targetMemberId);
        this.targetOwnerClassName = Objects.requireNonNull(targetOwnerClassName);
        this.kind = Objects.requireNonNull(kind);
        this.location = Objects.requireNonNull(location);
    }

    public String getSourceClassName() {
        return sourceClassName;
    }

    public String getSourceElementId() {
        return sourceElementId;
    }

    public MemberReferenceOrigin getOrigin() {
        return origin;
    }

    public Optional<String> getTargetMemberId() {
        return targetMemberId;
    }

    public Optional<String> getTargetOwnerClassName() {
        return targetOwnerClassName;
    }

    public MemberReferenceKind getKind() {
        return kind;
    }

    public SourceLocation getLocation() {
        return location;
    }
}