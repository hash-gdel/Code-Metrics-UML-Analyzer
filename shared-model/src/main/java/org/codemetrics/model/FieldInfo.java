
package org.codemetrics.model;

import java.util.Objects;
import java.util.Set;

public final class FieldInfo {
    private final String id;
    private final String declaringClassName;
    private final String name;
    private final String typeName;
    private final Set<Modifier> modifiers;
    private final SourceLocation location;

    public FieldInfo(String id, String declaringClassName,
                     String name, String typeName,
                     Set<Modifier> modifiers,
                     SourceLocation location) {
        this.id = Objects.requireNonNull(id);
        this.declaringClassName =
                Objects.requireNonNull(declaringClassName);
        this.name = Objects.requireNonNull(name);
        this.typeName = Objects.requireNonNull(typeName);
        this.modifiers = Set.copyOf(modifiers);
        this.location = Objects.requireNonNull(location);
    }

    public String getId() { return id; }
    public String getDeclaringClassName() { return declaringClassName; }
    public String getName() { return name; }
    public String getTypeName() { return typeName; }
    public Set<Modifier> getModifiers() { return modifiers; }
    public SourceLocation getLocation() { return location; }
}
