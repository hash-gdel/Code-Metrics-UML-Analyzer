package org.codemetrics.analysis;

import com.sun.source.tree.BlockTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ModifiersTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.FieldInfo;
import org.codemetrics.model.MemberKind;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.ParameterInfo;
import org.codemetrics.model.SourceLocation;
import org.codemetrics.model.TypeKind;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class DeclarationScanner
        extends TreePathScanner<Void, String> {

    private final CompilationUnitTree unit;
    private final SourcePositions positions;
    private final Path filePath;
    private final String packageName;
    private final List<AnalysisDiagnostic> diagnostics;

    private final List<ClassInfo> classes = new ArrayList<>();

    private final List<TypeReference> typeReferences =
            new ArrayList<>();

    private final Map<TypeReference, TreePath> referencePaths =
            new IdentityHashMap<>();

    public DeclarationScanner(
            CompilationUnitTree unit,
            SourcePositions positions,
            Path filePath,
            String packageName,
            List<AnalysisDiagnostic> diagnostics
    ) {
        this.unit = unit;
        this.positions = positions;
        this.filePath = filePath;
        this.packageName = packageName;
        this.diagnostics = diagnostics;
    }

    public List<ClassInfo> getClasses() {
        return List.copyOf(classes);
    }

    public List<TypeReference> getTypeReferences() {
        return List.copyOf(typeReferences);
    }

    public Map<TypeReference, TreePath> getReferencePaths() {
        return Map.copyOf(referencePaths);
    }

    @Override
    public Void visitClass(ClassTree node, String parentName) {
        String simpleName = node.getSimpleName().toString();

        boolean anonymous = simpleName.isEmpty();

        Tree parent = getCurrentPath()
                .getParentPath()
                .getLeaf();

        boolean local = !anonymous
                && !(parent instanceof CompilationUnitTree)
                && !(parent instanceof ClassTree);

        String tentativeName = parentName.isEmpty()
                ? simpleName
                : parentName + "." + simpleName;

        Optional<SourceLocation> location =
                extractLocation(node, tentativeName);

        if (location.isEmpty()) {
            return null;
        }

        SourceLocation sourceLocation = location.get();

        String qualifiedName = createClassName(
                simpleName,
                parentName,
                local,
                anonymous,
                sourceLocation
        );

        TypeKind kind = anonymous
                ? TypeKind.CLASS
                : switch (node.getKind()) {
                    case CLASS -> TypeKind.CLASS;
                    case INTERFACE -> TypeKind.INTERFACE;
                    case ENUM -> TypeKind.ENUM;
                    case RECORD -> TypeKind.RECORD;
                    case ANNOTATION_TYPE -> TypeKind.ANNOTATION;
                    default -> throw new IllegalArgumentException(
                            "Unsupported declaration kind"
                    );
                };

        Set<Modifier> modifiers =
                extractClassModifiers(node, kind, parent);

        Optional<String> superclassName =
                Optional.ofNullable(node.getExtendsClause())
                        .map(Tree::toString);

        List<String> interfaceNames =
                node.getImplementsClause().stream()
                        .map(Tree::toString)
                        .toList();

        if (!anonymous) {
            extractInheritanceReferences(
                    node,
                    qualifiedName,
                    kind
            );
        }

        if (anonymous && parent instanceof NewClassTree creation
                && creation.getIdentifier() != null) {

            TreePath creationPath =
                    getCurrentPath().getParentPath();

            addTypeReference(
                    new TreePath(
                            creationPath,
                            creation.getIdentifier()
                    ),
                    qualifiedName,
                    TypeReferenceKind.EXTENDS
            );
        }

        List<FieldInfo> fields = new ArrayList<>();
        List<MethodInfo> methods = new ArrayList<>();

        Set<String> memberIds = new HashSet<>();
        Map<Tree, String> memberOwners = new IdentityHashMap<>();

        for (Tree member : node.getMembers()) {
            if (member instanceof VariableTree field) {
                extractField(
                        field,
                        qualifiedName,
                        kind,
                        memberIds
                ).ifPresent(info -> {
                    fields.add(info);
                    memberOwners.put(member, info.getId());

                    if (!hasImplicitEnumConstantType(field, kind)) {
                        extractFieldTypeReference(
                                field,
                                qualifiedName
                        );
                    }
                });

            } else if (member instanceof MethodTree method) {
                extractMethod(
                        method,
                        qualifiedName,
                        simpleName,
                        kind,
                        memberIds
                ).ifPresent(info -> {
                    methods.add(info);
                    memberOwners.put(member, info.getId());

                    extractMethodTypeReferences(
                            method,
                            qualifiedName
                    );
                });
            }
        }

        ClassInfo classInfo = new ClassInfo(
                qualifiedName,
                packageName,
                kind,
                modifiers,
                superclassName,
                interfaceNames,
                fields,
                methods,
                sourceLocation
        );

        classes.add(classInfo);

        int staticIndex = 0;
        int instanceIndex = 0;

        for (Tree member : node.getMembers()) {
            if (member instanceof ClassTree) {
                scan(member, qualifiedName);

            } else if (member instanceof BlockTree block) {
                String owner;

                if (block.isStatic()) {
                    owner = qualifiedName
                            + "#<clinit>:" + staticIndex++;
                } else {
                    owner = qualifiedName
                            + "#<instance-init>:" + instanceIndex++;
                }

                scan(member, owner);

            } else {
                String owner = memberOwners.getOrDefault(
                        member,
                        qualifiedName
                );

                scan(member, owner);
            }
        }

        return null;
    }

    private void extractInheritanceReferences(
            ClassTree node,
            String className,
            TypeKind kind
    ) {
        Tree superclass = node.getExtendsClause();

        if (superclass != null) {
            addTypeReference(
                    new TreePath(
                            getCurrentPath(),
                            superclass
                    ),
                    className,
                    TypeReferenceKind.EXTENDS
            );
        }

        TypeReferenceKind interfaceKind =
                kind == TypeKind.INTERFACE
                        ? TypeReferenceKind.INTERFACE_EXTENDS
                        : TypeReferenceKind.IMPLEMENTS;

        for (Tree interfaceType : node.getImplementsClause()) {
            addTypeReference(
                    new TreePath(
                            getCurrentPath(),
                            interfaceType
                    ),
                    className,
                    interfaceKind
            );
        }
    }

    private boolean hasImplicitEnumConstantType(
            VariableTree field,
            TypeKind ownerKind
    ) {
        return ownerKind == TypeKind.ENUM
                && field.getType() != null
                && field.getInitializer() instanceof NewClassTree
                && positions.getStartPosition(unit, field.getType())
                        == positions.getStartPosition(unit, field)
                && positions.getEndPosition(unit, field.getType()) < 0;
    }

    private void extractFieldTypeReference(
            VariableTree field,
            String className
    ) {
        if (field.getType() == null) {
            return;
        }

        TreePath fieldPath = new TreePath(
                getCurrentPath(),
                field
        );

        TreePath typePath = new TreePath(
                fieldPath,
                field.getType()
        );

        addTypeReference(
                typePath,
                className,
                TypeReferenceKind.FIELD_TYPE
        );
    }

    private void extractMethodTypeReferences(
            MethodTree method,
            String className
    ) {
        TreePath methodPath = new TreePath(
                getCurrentPath(),
                method
        );

        if (method.getReturnType() != null) {
            TreePath returnTypePath = new TreePath(
                    methodPath,
                    method.getReturnType()
            );

            addTypeReference(
                    returnTypePath,
                    className,
                    TypeReferenceKind.RETURN_TYPE
            );
        }

        for (VariableTree parameter : method.getParameters()) {
            if (parameter.getType() == null) {
                continue;
            }

            TreePath parameterPath = new TreePath(
                    methodPath,
                    parameter
            );

            TreePath parameterTypePath = new TreePath(
                    parameterPath,
                    parameter.getType()
            );

            addTypeReference(
                    parameterTypePath,
                    className,
                    TypeReferenceKind.PARAMETER_TYPE
            );
        }
    }

    private void addTypeReference(
            TreePath typePath,
            String className,
            TypeReferenceKind kind
    ) {
        Tree type = typePath.getLeaf();

        if (type.getKind() == Tree.Kind.PRIMITIVE_TYPE) {
            return;
        }

        Optional<SourceLocation> location =
                extractLocation(type, className);

        if (location.isEmpty()) {
            return;
        }

        TypeReference reference = new TypeReference(
                className,
                type.toString(),
                Optional.empty(),
                kind,
                location.get()
        );

        typeReferences.add(reference);

        referencePaths.put(
                reference,
                typePath
        );
    }

    private String createClassName(
            String simpleName,
            String parentName,
            boolean local,
            boolean anonymous,
            SourceLocation location
    ) {
        String prefix = parentName.isEmpty()
                ? ""
                : parentName + ".";

        if (anonymous) {
            return prefix + "$anonymous@"
                    + location.getStartLine()
                    + ":" + location.getStartColumn();
        }

        if (local) {
            return prefix + "$local." + simpleName + "@"
                    + location.getStartLine()
                    + ":" + location.getStartColumn();
        }

        return prefix + simpleName;
    }

    private Optional<FieldInfo> extractField(
            VariableTree node,
            String className,
            TypeKind ownerKind,
            Set<String> memberIds
    ) {
        String name = node.getName().toString();
        String id = className + "#" + name;

        Optional<SourceLocation> location =
                extractLocation(node, id);

        if (location.isEmpty()) {
            return Optional.empty();
        }

        if (node.getType() == null) {
            diagnostics.add(new AnalysisDiagnostic(
                    "UNSUPPORTED_CONSTRUCT",
                    DiagnosticSeverity.WARNING,
                    "Missing field type for " + id,
                    location,
                    Optional.of(id)
            ));

            return Optional.empty();
        }

        Optional<String> uniqueId = reserveMemberId(
                id,
                location.get(),
                memberIds
        );

        if (uniqueId.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new FieldInfo(
                uniqueId.get(),
                className,
                name,
                node.getType().toString(),
                extractFieldModifiers(node, ownerKind),
                location.get()
        ));
    }

    private Optional<MethodInfo> extractMethod(
            MethodTree node,
            String className,
            String simpleClassName,
            TypeKind ownerKind,
            Set<String> memberIds
    ) {
        boolean isConstructor =
                node.getReturnType() == null;

        String name = isConstructor
                ? simpleClassName
                : node.getName().toString();

        MemberKind kind = isConstructor
                ? MemberKind.CONSTRUCTOR
                : MemberKind.METHOD;

        List<ParameterInfo> parameters = new ArrayList<>();

        for (VariableTree parameter : node.getParameters()) {
            if (parameter.getType() == null) {
                diagnostics.add(new AnalysisDiagnostic(
                        "UNSUPPORTED_CONSTRUCT",
                        DiagnosticSeverity.WARNING,
                        "Missing parameter type in "
                                + className + "#" + name,
                        extractLocation(
                                node,
                                className + "#" + name
                        ),
                        Optional.of(className)
                ));

                return Optional.empty();
            }

            parameters.add(new ParameterInfo(
                    parameter.getName().toString(),
                    parameter.getType().toString()
            ));
        }

        List<String> parameterTypes = parameters.stream()
                .map(ParameterInfo::getTypeName)
                .toList();

        String signatureName = isConstructor
                ? "<init>"
                : name;

        String id = className + "#"
                + signatureName + "("
                + String.join(",", parameterTypes) + ")";

        Optional<SourceLocation> location =
                extractLocation(node, id);

        if (location.isEmpty()) {
            return Optional.empty();
        }

        Optional<String> uniqueId = reserveMemberId(
                id,
                location.get(),
                memberIds
        );

        if (uniqueId.isEmpty()) {
            return Optional.empty();
        }

        Optional<String> returnType = isConstructor
                ? Optional.empty()
                : Optional.of(node.getReturnType().toString());

        Set<Modifier> modifiers =
                extractMethodModifiers(node, ownerKind);

        if (node.getBody() == null
                && !modifiers.contains(Modifier.ABSTRACT)
                && !modifiers.contains(Modifier.NATIVE)) {
            diagnostics.add(new AnalysisDiagnostic(
                    "INCOMPLETE_METRIC",
                    DiagnosticSeverity.WARNING,
                    "CC unavailable: method has no executable body",
                    location,
                    Optional.of(uniqueId.get())
            ));
        }

        return Optional.of(new MethodInfo(
                uniqueId.get(),
                className,
                name,
                kind,
                returnType,
                parameters,
                modifiers,
                location.get(),
                DecisionPointCounter.count(node)
        ));
    }

    private Optional<String> reserveMemberId(
            String id,
            SourceLocation location,
            Set<String> memberIds
    ) {
        if (memberIds.add(id)) {
            return Optional.of(id);
        }

        String alternativeId = id + "@"
                + location.getStartLine()
                + ":" + location.getStartColumn();

        boolean available = memberIds.add(alternativeId);

        diagnostics.add(new AnalysisDiagnostic(
                "UNSUPPORTED_CONSTRUCT",
                DiagnosticSeverity.WARNING,
                available
                        ? "Ambiguous member identifier: " + id
                        : "Unable to distinguish member: " + id,
                Optional.of(location),
                Optional.of(available ? alternativeId : id)
        ));

        return available
                ? Optional.of(alternativeId)
                : Optional.empty();
    }

    private Set<Modifier> extractModifiers(
            ModifiersTree node
    ) {
        Set<Modifier> modifiers = new HashSet<>();

        for (javax.lang.model.element.Modifier modifier
                : node.getFlags()) {
            modifiers.add(Modifier.valueOf(modifier.name()));
        }

        return modifiers;
    }

    private boolean isInterfaceLike(TypeKind kind) {
        return kind == TypeKind.INTERFACE
                || kind == TypeKind.ANNOTATION;
    }

    private Set<Modifier> extractClassModifiers(
            ClassTree node,
            TypeKind kind,
            Tree parent
    ) {
        Set<Modifier> modifiers =
                extractModifiers(node.getModifiers());

        if (isInterfaceLike(kind)) {
            modifiers.add(Modifier.ABSTRACT);
        }

        if (parent instanceof ClassTree enclosingClass) {
            Tree.Kind enclosingKind = enclosingClass.getKind();

            if (enclosingKind == Tree.Kind.INTERFACE
                    || enclosingKind == Tree.Kind.ANNOTATION_TYPE) {
                modifiers.add(Modifier.PUBLIC);
                modifiers.add(Modifier.STATIC);
            }

            if (isInterfaceLike(kind)) {
                modifiers.add(Modifier.STATIC);
            }
        }

        return modifiers;
    }

    private Set<Modifier> extractFieldModifiers(
            VariableTree node,
            TypeKind ownerKind
    ) {
        Set<Modifier> modifiers =
                extractModifiers(node.getModifiers());

        if (isInterfaceLike(ownerKind)) {
            modifiers.add(Modifier.PUBLIC);
            modifiers.add(Modifier.STATIC);
            modifiers.add(Modifier.FINAL);
        }

        return modifiers;
    }

    private Set<Modifier> extractMethodModifiers(
            MethodTree node,
            TypeKind ownerKind
    ) {
        Set<Modifier> modifiers =
                extractModifiers(node.getModifiers());

        if (node.getReturnType() == null) {
            return modifiers;
        }

        if (ownerKind == TypeKind.ANNOTATION) {
            modifiers.add(Modifier.PUBLIC);
            modifiers.add(Modifier.ABSTRACT);

        } else if (ownerKind == TypeKind.INTERFACE) {
            if (!modifiers.contains(Modifier.PRIVATE)) {
                modifiers.add(Modifier.PUBLIC);
            }

            if (!modifiers.contains(Modifier.PRIVATE)
                    && !modifiers.contains(Modifier.STATIC)
                    && !modifiers.contains(Modifier.DEFAULT)) {
                modifiers.add(Modifier.ABSTRACT);
            }
        }

        return modifiers;
    }

    private Optional<SourceLocation> extractLocation(
            Tree node,
            String elementId
    ) {
        long start = positions.getStartPosition(unit, node);
        long end = positions.getEndPosition(unit, node);

        Optional<SourceLocation> location =
                SourceLocations.fromOffsets(
                        filePath,
                        unit.getLineMap(),
                        start,
                        end
                );

        if (location.isEmpty()) {
            diagnostics.add(new AnalysisDiagnostic(
                    "MISSING_SOURCE_POSITION",
                    DiagnosticSeverity.WARNING,
                    "Missing source position for " + elementId,
                    Optional.empty(),
                    Optional.of(elementId)
            ));
        }

        return location;
    }
}