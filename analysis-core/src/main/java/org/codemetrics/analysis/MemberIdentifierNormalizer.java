package org.codemetrics.analysis;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.lang.model.element.NestingKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.WildcardType;
import javax.lang.model.util.Types;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.FieldInfo;
import org.codemetrics.model.MemberKind;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.SourceLocation;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;

final class MemberIdentifierNormalizer {

    private final Trees trees;
    private final Types types;
    private final SourcePositions positions;

    private final Map<DeclarationKey, TreePath> methodPaths =
            new HashMap<>();

    private final Map<String, String> renamedIdentifiers =
            new HashMap<>();

    private record DeclarationKey(
            Path filePath,
            int line,
            int column,
            String name
    ) {}

    MemberIdentifierNormalizer(Trees trees, Types types) {
        this.trees = trees;
        this.types = types;
        this.positions = trees.getSourcePositions();
    }

    void normalize(
            List<CompilationUnitTree> units,
            List<ClassInfo> classes,
            List<TypeReference> references,
            List<AnalysisDiagnostic> diagnostics
    ) {
        indexMethods(units);

        List<ClassInfo> normalizedClasses =
                new ArrayList<>();

        Map<String, List<TypeReference>> inheritance =
                new HashMap<>();

        for (TypeReference reference : references) {
            if (reference.getResolvedTargetName().isPresent()
                    && (reference.getKind() == TypeReferenceKind.EXTENDS
                    || reference.getKind() == TypeReferenceKind.IMPLEMENTS)) {

                inheritance.computeIfAbsent(
                        reference.getSourceClassName(),
                        name -> new ArrayList<>()
                ).add(reference);
            }
        }

        for (ClassInfo classInfo : classes) {
            normalizedClasses.add(
                    normalizeClass(
                            classInfo,
                            diagnostics,
                            inheritance.getOrDefault(
                                    classInfo.getQualifiedName(),
                                    List.of()
                            )
                    )
            );
        }

        List<TypeReference> normalizedReferences =
                new ArrayList<>();

        for (TypeReference reference : references) {
            normalizedReferences.add(new TypeReference(
                    rename(reference.getSourceClassName()),
                    reference.getReferencedTypeName(),
                    reference.getResolvedTargetName()
                            .map(this::rename),
                    reference.getKind(),
                    reference.getLocation()
            ));
        }

        List<AnalysisDiagnostic> normalizedDiagnostics =
                new ArrayList<>();

        for (AnalysisDiagnostic diagnostic : diagnostics) {
            normalizedDiagnostics.add(new AnalysisDiagnostic(
                    diagnostic.getCode(),
                    diagnostic.getSeverity(),
                    diagnostic.getMessage(),
                    diagnostic.getLocation(),
                    diagnostic.getAffectedElementId()
                            .map(this::rename)
            ));
        }

        classes.clear();
        classes.addAll(normalizedClasses);

        references.clear();
        references.addAll(normalizedReferences);

        diagnostics.clear();
        diagnostics.addAll(normalizedDiagnostics);
    }

    private void indexMethods(
            List<CompilationUnitTree> units
    ) {
        TreePathScanner<Void, Void> scanner =
                new TreePathScanner<>() {

            @Override
            public Void visitMethod(
                    MethodTree node,
                    Void unused
            ) {
                TreePath path = getCurrentPath();

                CompilationUnitTree unit =
                        path.getCompilationUnit();

                Path filePath = Path.of(
                        unit.getSourceFile().toUri()
                );

                long start = positions.getStartPosition(
                        unit, node
                );

                long end = positions.getEndPosition(
                        unit, node
                );

                SourceLocations.fromOffsets(
                        filePath,
                        unit.getLineMap(),
                        start,
                        end
                ).ifPresent(location ->
                        methodPaths.put(
                                createKey(
                                        location,
                                        node.getName().toString()
                                ),
                                path
                        )
                );

                return super.visitMethod(node, unused);
            }
        };

        for (CompilationUnitTree unit : units) {
            scanner.scan(unit, null);
        }
    }

    private ClassInfo normalizeClass(
            ClassInfo classInfo,
            List<AnalysisDiagnostic> diagnostics,
            List<TypeReference> inheritance
    ) {
        String oldClassName =
                classInfo.getQualifiedName();

        String className =
                normalizeClassName(oldClassName);

        renamedIdentifiers.put(
                oldClassName,
                className
        );

        List<FieldInfo> fields = new ArrayList<>();
        List<MethodInfo> methods = new ArrayList<>();

        Set<String> usedIdentifiers = new HashSet<>();

        for (FieldInfo field : classInfo.getFields()) {
            String fieldId = className
                    + field.getId()
                            .substring(oldClassName.length());

            renamedIdentifiers.put(
                    field.getId(),
                    fieldId
            );

            usedIdentifiers.add(fieldId);

            fields.add(new FieldInfo(
                    fieldId,
                    className,
                    field.getName(),
                    field.getTypeName(),
                    field.getModifiers(),
                    field.getLocation()
            ));
        }

        for (MethodInfo method : classInfo.getMethods()) {
            methods.add(normalizeMethod(
                    method,
                    className,
                    usedIdentifiers,
                    diagnostics
            ));
        }

        return new ClassInfo(
                className,
                classInfo.getPackageName(),
                classInfo.getKind(),
                classInfo.getModifiers(),
                classInfo.getSuperclassName().or(() ->
                        inheritance.stream()
                                .filter(reference -> reference.getKind()
                                        == TypeReferenceKind.EXTENDS)
                                .map(TypeReference::getReferencedTypeName)
                                .findFirst()),
                classInfo.getInterfaceNames().isEmpty()
                        ? inheritance.stream()
                                .filter(reference -> reference.getKind()
                                        == TypeReferenceKind.IMPLEMENTS)
                                .map(TypeReference::getReferencedTypeName)
                                .distinct()
                                .toList()
                        : classInfo.getInterfaceNames(),
                fields,
                methods,
                classInfo.getLocation()
        );
    }

    private MethodInfo normalizeMethod(
            MethodInfo method,
            String className,
            Set<String> usedIdentifiers,
            List<AnalysisDiagnostic> diagnostics
    ) {
        String name =
                method.getKind() == MemberKind.CONSTRUCTOR
                        ? "<init>"
                        : method.getName();

        DeclarationKey key = createKey(
                method.getLocation(),
                name
        );

        TreePath methodPath = methodPaths.get(key);

        List<String> parameterTypes =
                new ArrayList<>();

        for (int i = 0;
                i < method.getParameters().size();
                i++) {

            String originalType =
                    method.getParameters()
                            .get(i)
                            .getTypeName();

            parameterTypes.add(
                    normalizeParameterType(
                            methodPath,
                            i,
                            originalType
                    )
            );
        }

        String identifier = className
                + "#" + name
                + "("
                + String.join(",", parameterTypes)
                + ")";

        if (!usedIdentifiers.add(identifier)) {
            SourceLocation location =
                    method.getLocation();

            identifier += "@"
                    + location.getStartLine()
                    + ":"
                    + location.getStartColumn();

            usedIdentifiers.add(identifier);

            diagnostics.add(new AnalysisDiagnostic(
                    "UNSUPPORTED_CONSTRUCT",
                    DiagnosticSeverity.WARNING,
                    "Ambiguous normalized member identifier: "
                            + identifier,
                    Optional.of(location),
                    Optional.of(identifier)
            ));
        }

        renamedIdentifiers.put(
                method.getId(),
                identifier
        );

        return new MethodInfo(
                identifier,
                className,
                method.getName(),
                method.getKind(),
                method.getReturnTypeName(),
                method.getParameters(),
                method.getModifiers(),
                method.getLocation(),
                method.getDecisionPointCount()
        );
    }

    private String normalizeParameterType(
            TreePath methodPath,
            int index,
            String originalType
    ) {
        if (methodPath == null) {
            return originalType;
        }

        MethodTree method =
                (MethodTree) methodPath.getLeaf();

        if (index >= method.getParameters().size()) {
            return originalType;
        }

        VariableTree parameter =
                method.getParameters().get(index);

        if (parameter.getType() == null) {
            return originalType;
        }

        TreePath parameterPath =
                new TreePath(methodPath, parameter);

        TreePath typePath = new TreePath(
                parameterPath,
                parameter.getType()
        );

        TypeMirror type = trees.getTypeMirror(typePath);

        if (type == null || containsError(type)) {
            return originalType;
        }

        TypeMirror erasedType = types.erasure(type);

        return qualifiedTypeName(erasedType)
                .orElse(originalType);
    }

    private boolean containsError(TypeMirror type) {
        return switch (type.getKind()) {
            case ERROR -> true;

            case ARRAY -> containsError(
                    ((ArrayType) type).getComponentType()
            );

            case DECLARED -> {
                DeclaredType declared =
                        (DeclaredType) type;

                yield declared.getTypeArguments()
                        .stream()
                        .anyMatch(this::containsError);
            }

            case WILDCARD -> {
                WildcardType wildcard =
                        (WildcardType) type;

                TypeMirror upper =
                        wildcard.getExtendsBound();

                TypeMirror lower =
                        wildcard.getSuperBound();

                yield (upper != null && containsError(upper))
                        || (lower != null
                            && containsError(lower));
            }

            default -> false;
        };
    }

    private Optional<String> qualifiedTypeName(
            TypeMirror type
    ) {
        if (type.getKind().isPrimitive()) {
            return Optional.of(type.toString());
        }

        if (type.getKind() == TypeKind.ARRAY) {
            ArrayType arrayType = (ArrayType) type;

            return qualifiedTypeName(
                    arrayType.getComponentType()
            ).map(name -> name + "[]");
        }

        if (type.getKind() != TypeKind.DECLARED) {
            return Optional.empty();
        }

        DeclaredType declaredType =
                (DeclaredType) type;

        if (!(declaredType.asElement()
                instanceof TypeElement element)) {

            return Optional.empty();
        }

        javax.lang.model.element.Element current =
                element;

        while (current instanceof TypeElement owner) {
            NestingKind kind = owner.getNestingKind();

            if (kind == NestingKind.LOCAL
                    || kind == NestingKind.ANONYMOUS) {
                return Optional.empty();
            }

            current = owner.getEnclosingElement();
        }

        String name =
                element.getQualifiedName().toString();

        return name.isEmpty()
                ? Optional.empty()
                : Optional.of(name);
    }

    private String normalizeClassName(
            String className
    ) {
        int separator = className.lastIndexOf('.');

        while (separator >= 0) {
            String prefix =
                    className.substring(0, separator);

            String normalizedPrefix =
                    renamedIdentifiers.get(prefix);

            if (normalizedPrefix != null) {
                return normalizedPrefix
                        + className.substring(separator);
            }

            separator = className.lastIndexOf(
                    '.', separator - 1
            );
        }

        return className;
    }

    private String rename(String identifier) {
        return renamedIdentifiers.getOrDefault(
                identifier,
                identifier
        );
    }

    private DeclarationKey createKey(
            SourceLocation location,
            String name
    ) {
        return new DeclarationKey(
                location.getFilePath(),
                location.getStartLine(),
                location.getStartColumn(),
                name
        );
    }
}