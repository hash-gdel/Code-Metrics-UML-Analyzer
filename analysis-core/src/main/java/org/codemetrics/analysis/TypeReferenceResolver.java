package org.codemetrics.analysis;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.lang.model.element.Element;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.SourceLocation;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;

import com.sun.source.tree.AnnotatedTypeTree;
import com.sun.source.tree.ArrayTypeTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.ParameterizedTypeTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.WildcardTree;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePath;
import com.sun.source.util.Trees;

final class TypeReferenceResolver {

    private final Trees trees;
    private final List<AnalysisDiagnostic> diagnostics;
    private final Set<String> excludedClassNames;

    TypeReferenceResolver(
            Trees trees,
            List<AnalysisDiagnostic> diagnostics,
            Set<String> excludedClassNames
    ) {
        this.trees = trees;
        this.diagnostics = diagnostics;
        this.excludedClassNames = excludedClassNames;
    }

    List<TypeReference> resolve(
            List<TypeReference> references,
            Map<TypeReference, TreePath> paths
    ) {
        List<TypeReference> resolvedReferences =
                new ArrayList<>();

        for (TypeReference reference : references) {
            TreePath path = paths.get(reference);

            if (isInheritanceReference(reference.getKind())) {
                resolveInheritanceReference(
                        reference,
                        path,
                        resolvedReferences
                );

            } else {
                resolveStructuralReference(
                        reference,
                        path,
                        resolvedReferences
                );
            }
        }

        return List.copyOf(resolvedReferences);
    }

    private boolean isInheritanceReference(
            TypeReferenceKind kind
    ) {
        return kind == TypeReferenceKind.EXTENDS
                || kind == TypeReferenceKind.IMPLEMENTS
                || kind == TypeReferenceKind.INTERFACE_EXTENDS;
    }

    private void resolveInheritanceReference(
            TypeReference reference,
            TreePath path,
            List<TypeReference> result
    ) {
        result.add(resolveReference(reference, path));

        if (path == null) {
            return;
        }

        resolveTypeArguments(
                reference,
                path,
                TypeReferenceKind.GENERIC_ARGUMENT,
                result
        );
    }

    private void resolveStructuralReference(
            TypeReference reference,
            TreePath path,
            List<TypeReference> result
    ) {
        if (path == null) {
            result.add(resolveReference(reference, null));
            return;
        }

        Tree node = path.getLeaf();

        if (node instanceof AnnotatedTypeTree annotatedType) {
            resolveStructuralReference(
                    reference,
                    new TreePath(
                            path,
                            annotatedType.getUnderlyingType()
                    ),
                    result
            );

            return;
        }

        if (node instanceof ArrayTypeTree arrayType) {
            resolveStructuralReference(
                    reference,
                    new TreePath(
                            path,
                            arrayType.getType()
                    ),
                    result
            );

            return;
        }

        if (node instanceof WildcardTree wildcard) {
            if (wildcard.getBound() != null) {
                resolveNestedReference(
                        reference,
                        new TreePath(
                                path,
                                wildcard.getBound()
                        ),
                        reference.getKind(),
                        result
                );
            }

            return;
        }

        if (node.getKind() == Tree.Kind.PRIMITIVE_TYPE) {
            return;
        }

        TypeMirror type = trees.getTypeMirror(path);

        if (type != null
                && (type.getKind().isPrimitive()
                    || type.getKind() == TypeKind.VOID
                    || type.getKind() == TypeKind.TYPEVAR)) {

            return;
        }

        result.add(resolveReference(reference, path));

        resolveTypeArguments(
                reference,
                path,
                reference.getKind(),
                result
        );
    }

    private void resolveTypeArguments(
            TypeReference reference,
            TreePath path,
            TypeReferenceKind kind,
            List<TypeReference> result
    ) {
        Tree node = path.getLeaf();

        if (node instanceof AnnotatedTypeTree annotatedType) {
            resolveTypeArguments(
                    reference,
                    new TreePath(
                            path,
                            annotatedType.getUnderlyingType()
                    ),
                    kind,
                    result
            );

        } else if (node instanceof ParameterizedTypeTree genericType) {

            for (Tree argument : genericType.getTypeArguments()) {
                resolveNestedReference(
                        reference,
                        new TreePath(path, argument),
                        kind,
                        result
                );
            }

            resolveTypeArguments(
                    reference,
                    new TreePath(
                            path,
                            genericType.getType()
                    ),
                    kind,
                    result
            );

        } else if (node instanceof MemberSelectTree selection) {

            resolveEnclosingType(
                    reference,
                    new TreePath(
                            path,
                            selection.getExpression()
                    ),
                    kind,
                    result
            );
        }
    }

    private void resolveEnclosingType(
            TypeReference reference,
            TreePath path,
            TypeReferenceKind kind,
            List<TypeReference> result
    ) {
        Tree node = path.getLeaf();

        if (node instanceof AnnotatedTypeTree annotatedType) {

            resolveEnclosingType(
                    reference,
                    new TreePath(
                            path,
                            annotatedType.getUnderlyingType()
                    ),
                    kind,
                    result
            );

        } else if (node instanceof ParameterizedTypeTree) {

            resolveNestedReference(
                    reference,
                    path,
                    kind,
                    result
            );

        } else if (node instanceof MemberSelectTree selection) {

            resolveEnclosingType(
                    reference,
                    new TreePath(
                            path,
                            selection.getExpression()
                    ),
                    kind,
                    result
            );
        }
    }

    private void resolveNestedReference(
            TypeReference parentReference,
            TreePath path,
            TypeReferenceKind kind,
            List<TypeReference> result
    ) {
        Tree node = path.getLeaf();

        Optional<SourceLocation> location =
                extractLocation(parentReference, path);

        if (location.isEmpty()) {
            diagnostics.add(new AnalysisDiagnostic(
                    "MISSING_SOURCE_POSITION",
                    DiagnosticSeverity.WARNING,
                    "Missing source position for type: " + node,
                    Optional.empty(),
                    Optional.of(
                            parentReference.getSourceClassName()
                    )
            ));

            return;
        }

        TypeReference reference = new TypeReference(
                parentReference.getSourceClassName(),
                node.toString(),
                Optional.empty(),
                kind,
                location.get()
        );

        resolveStructuralReference(
                reference,
                path,
                result
        );
    }

    private Optional<SourceLocation> extractLocation(
            TypeReference parentReference,
            TreePath path
    ) {
        CompilationUnitTree unit =
                path.getCompilationUnit();

        Tree node = path.getLeaf();

        SourcePositions positions =
                trees.getSourcePositions();

        return SourceLocations.fromOffsets(
                parentReference.getLocation().getFilePath(),
                unit.getLineMap(),
                positions.getStartPosition(unit, node),
                positions.getEndPosition(unit, node)
        );
    }

    private TypeReference resolveReference(
            TypeReference reference,
            TreePath path
    ) {
        Optional<String> targetName = resolveTarget(path);

        if (targetName.isEmpty()) {
            diagnostics.add(new AnalysisDiagnostic(
                    "UNRESOLVED_TYPE",
                    DiagnosticSeverity.WARNING,
                    "Unable to resolve type: "
                            + reference.getReferencedTypeName(),
                    Optional.of(reference.getLocation()),
                    Optional.of(reference.getSourceClassName())
            ));
        }

        return new TypeReference(
                reference.getSourceClassName(),
                reference.getReferencedTypeName(),
                targetName,
                resolveReferenceKind(reference, path),
                reference.getLocation()
        );
    }

    private TypeReferenceKind resolveReferenceKind(
            TypeReference reference,
            TreePath path
    ) {
        if (reference.getKind() != TypeReferenceKind.EXTENDS
                || path == null
                || path.getParentPath() == null) {
            return reference.getKind();
        }

        if (path.getParentPath().getLeaf()
                instanceof NewClassTree creation
                && creation.getClassBody() != null
                && creation.getIdentifier() == path.getLeaf()) {

            Element target = trees.getElement(path);

            if (target instanceof TypeElement type
                    && type.getKind().isInterface()) {
                return TypeReferenceKind.IMPLEMENTS;
            }
        }

        return reference.getKind();
    }

    private Optional<String> resolveTarget(TreePath path) {
        if (path == null) {
            return Optional.empty();
        }

        TypeMirror type = trees.getTypeMirror(path);

        if (type == null
                || type.getKind() != TypeKind.DECLARED) {

            return Optional.empty();
        }

        Element element = ((DeclaredType) type).asElement();

        if (!(element instanceof TypeElement typeElement)) {
            return Optional.empty();
        }

        if (!hasQualifiedIdentity(typeElement)) {
            return Optional.empty();
        }

        String name = typeElement.getQualifiedName().toString();

        if (name.isEmpty()
                || excludedClassNames.contains(name)) {

            return Optional.empty();
        }

        return Optional.of(name);
    }

    private boolean hasQualifiedIdentity(TypeElement type) {
        Element current = type;

        while (current instanceof TypeElement currentType) {
            NestingKind kind = currentType.getNestingKind();

            if (kind == NestingKind.LOCAL
                    || kind == NestingKind.ANONYMOUS) {
                return false;
            }

            current = currentType.getEnclosingElement();
        }

        return true;
    }
}