package org.codemetrics.analysis;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.lang.model.element.Element;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.TypeReference;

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
        return references.stream()
                .map(reference -> resolveReference(
                        reference,
                        paths.get(reference)
                ))
                .toList();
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
                reference.getKind(),
                reference.getLocation()
        );
    }

    private Optional<String> resolveTarget(TreePath path) {
        if (path == null) {
            return Optional.empty();
        }

        TypeMirror type = trees.getTypeMirror(path);

        if (type == null
                || type.getKind()
                != javax.lang.model.type.TypeKind.DECLARED) {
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