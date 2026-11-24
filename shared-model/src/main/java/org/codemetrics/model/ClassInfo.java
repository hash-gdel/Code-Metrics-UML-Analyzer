
package org.codemetrics.model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class ClassInfo {
    private final String qualifiedName;
    private final String packageName;
    private final TypeKind kind;
    private final Set<Modifier> modifiers;
    private final Optional<String> superclassName;
    private final List<String> interfaceNames;
    private final List<FieldInfo> fields;
    private final List<MethodInfo> methods;
    private final SourceLocation location;

    public ClassInfo(String qualifiedName, String packageName,
                     TypeKind kind, Set<Modifier> modifiers,
                     Optional<String> superclassName,
                     List<String> interfaceNames,
                     List<FieldInfo> fields,
                     List<MethodInfo> methods,
                     SourceLocation location) {
        this.qualifiedName = Objects.requireNonNull(qualifiedName);
        this.packageName = Objects.requireNonNull(packageName);
        this.kind = Objects.requireNonNull(kind);
        this.modifiers = Set.copyOf(modifiers);
        this.superclassName = Objects.requireNonNull(superclassName);
        this.interfaceNames = List.copyOf(interfaceNames);
        this.fields = List.copyOf(fields);
        this.methods = List.copyOf(methods);
        this.location = Objects.requireNonNull(location);
    }

    public String getQualifiedName() { return qualifiedName; }
    public String getPackageName() { return packageName; }
    public TypeKind getKind() { return kind; }
    public Set<Modifier> getModifiers() { return modifiers; }
    public Optional<String> getSuperclassName() { return superclassName; }
    public List<String> getInterfaceNames() { return interfaceNames; }
    public List<FieldInfo> getFields() { return fields; }
    public List<MethodInfo> getMethods() { return methods; }
    public SourceLocation getLocation() { return location; }
}
