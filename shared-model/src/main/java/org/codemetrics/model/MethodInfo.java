
package org.codemetrics.model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class MethodInfo {
    private final String id;
    private final String declaringClassName;
    private final String name;
    private final MemberKind kind;
    private final Optional<String> returnTypeName;
    private final List<ParameterInfo> parameters;
    private final Set<Modifier> modifiers;
    private final SourceLocation location;
    private final int decisionPointCount;

    public MethodInfo(String id, String declaringClassName,
                      String name, MemberKind kind,
                      Optional<String> returnTypeName,
                      List<ParameterInfo> parameters,
                      Set<Modifier> modifiers,
                      SourceLocation location,
                      int decisionPointCount) {

        if (decisionPointCount < 0) {
            throw new IllegalArgumentException(
                "Negative decision count"
            );
        }

        this.id = Objects.requireNonNull(id);
        this.declaringClassName =
                Objects.requireNonNull(declaringClassName);
        this.name = Objects.requireNonNull(name);
        this.kind = Objects.requireNonNull(kind);
        this.returnTypeName = Objects.requireNonNull(returnTypeName);

        if (kind == MemberKind.CONSTRUCTOR &&
            returnTypeName.isPresent()) {
            throw new IllegalArgumentException(
                "Constructor must have no return type"
            );
        }

        this.parameters = List.copyOf(parameters);
        this.modifiers = Set.copyOf(modifiers);
        this.location = Objects.requireNonNull(location);
        this.decisionPointCount = decisionPointCount;
    }

    public String getId() { return id; }
    public String getDeclaringClassName() { return declaringClassName; }
    public String getName() { return name; }
    public MemberKind getKind() { return kind; }
    public Optional<String> getReturnTypeName() { return returnTypeName; }
    public List<ParameterInfo> getParameters() { return parameters; }
    public Set<Modifier> getModifiers() { return modifiers; }
    public SourceLocation getLocation() { return location; }
    public int getDecisionPointCount() { return decisionPointCount; }
}
