package org.codemetrics.analysis;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeKind;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.FieldInfo;
import org.codemetrics.model.MemberKind;
import org.codemetrics.model.MemberReference;
import org.codemetrics.model.MemberReferenceKind;
import org.codemetrics.model.MemberReferenceOrigin;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.SourceLocation;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;

final class MemberReferenceScanner
        extends TreePathScanner<Void, MethodInfo> {

    private final Trees trees;
    private final SourcePositions positions;
    private final List<AnalysisDiagnostic> diagnostics;
    private final Set<String> excludedClassNames;

    private final Map<DeclarationKey, MethodInfo> methods =
            new HashMap<>();

    private final Map<DeclarationKey, FieldInfo> fields =
            new HashMap<>();

    private final List<MemberReference> references =
            new ArrayList<>();

    private record DeclarationKey(
            Path filePath,
            int line,
            int column,
            String name
    ) {}

    MemberReferenceScanner(
            Trees trees,
            List<ClassInfo> classes,
            List<AnalysisDiagnostic> diagnostics,
            Set<String> excludedClassNames
    ) {
        this.trees = trees;
        this.positions = trees.getSourcePositions();
        this.diagnostics = diagnostics;
        this.excludedClassNames = excludedClassNames;

        for (ClassInfo classInfo : classes) {
            for (MethodInfo method : classInfo.getMethods()) {
                if (method.getKind() == MemberKind.METHOD) {
                    methods.put(
                            createKey(
                                    method.getLocation(),
                                    method.getName()
                            ),
                            method
                    );
                }
            }

            for (FieldInfo field : classInfo.getFields()) {
                fields.put(
                        createKey(
                                field.getLocation(),
                                field.getName()
                        ),
                        field
                );
            }
        }
    }

    List<MemberReference> getReferences() {
        return List.copyOf(references);
    }

    @Override
    public Void visitClass(
            ClassTree node,
            MethodInfo sourceMethod
    ) {
        for (Tree member : node.getMembers()) {
            if (member instanceof MethodTree
                    || member instanceof ClassTree) {
                scan(member, null);
            }
        }

        return null;
    }

    @Override
    public Void visitMethod(
            MethodTree node,
            MethodInfo sourceMethod
    ) {
        if (node.getReturnType() == null
                || node.getBody() == null) {
            return null;
        }

        Optional<DeclarationKey> key = createKey(
                getCurrentPath(),
                node.getName().toString()
        );

        if (key.isEmpty()) {
            return null;
        }

        MethodInfo method = methods.get(key.get());

        if (method != null) {
            scan(node.getBody(), method);
        }

        return null;
    }

    @Override
    public Void visitMethodInvocation(
            MethodInvocationTree node,
            MethodInfo sourceMethod
    ) {
        if (sourceMethod != null) {
            TreePath targetPath = new TreePath(
                    getCurrentPath(),
                    node.getMethodSelect()
            );

            Element target = trees.getElement(targetPath);

            if (target == null
                    || target.getKind()
                    != ElementKind.CONSTRUCTOR) {

                addReference(
                        sourceMethod,
                        target,
                        MemberReferenceKind.METHOD_CALL
                );
            }
        }

        return super.visitMethodInvocation(
                node,
                sourceMethod
        );
    }

    @Override
    public Void visitIdentifier(
            IdentifierTree node,
            MethodInfo sourceMethod
    ) {
        if (sourceMethod != null) {
            String name = node.getName().toString();

            if (!name.equals("this")
                    && !name.equals("super")) {

                extractFieldAccess(sourceMethod);
            }
        }

        return super.visitIdentifier(node, sourceMethod);
    }

    @Override
    public Void visitMemberSelect(
            MemberSelectTree node,
            MethodInfo sourceMethod
    ) {
        if (sourceMethod != null) {
            String name = node.getIdentifier().toString();

            if (!name.equals("this")
                    && !name.equals("super")
                    && !name.equals("class")) {

                extractFieldAccess(sourceMethod);
            }
        }

        return super.visitMemberSelect(
                node,
                sourceMethod
        );
    }

    private void extractFieldAccess(
            MethodInfo sourceMethod
    ) {
        Element target = trees.getElement(
                getCurrentPath()
        );

        if (target == null) {
            return;
        }

        if (target.getKind() == ElementKind.FIELD
                || target.getKind()
                == ElementKind.ENUM_CONSTANT) {

            addReference(
                    sourceMethod,
                    target,
                    MemberReferenceKind.FIELD_ACCESS
            );
        }
    }

    private void addReference(
            MethodInfo sourceMethod,
            Element target,
            MemberReferenceKind kind
    ) {
        Optional<SourceLocation> location =
                extractLocation(getCurrentPath());

        if (location.isEmpty()) {
            diagnostics.add(new AnalysisDiagnostic(
                    "MISSING_SOURCE_POSITION",
                    DiagnosticSeverity.WARNING,
                    "Missing member reference location",
                    Optional.empty(),
                    Optional.of(sourceMethod.getId())
            ));

            return;
        }

        Optional<String> targetMemberId =
                resolveMemberId(target, kind);

        Optional<String> targetOwner =
                resolveOwner(target);

        if (targetMemberId.isEmpty()
                || targetOwner.isEmpty()) {
            diagnostics.add(new AnalysisDiagnostic(
                    "UNRESOLVED_MEMBER",
                    DiagnosticSeverity.WARNING,
                    "Unable to fully resolve member: "
                            + getCurrentPath().getLeaf(),
                    location,
                    Optional.of(sourceMethod.getId())
            ));
        }

        references.add(new MemberReference(
                sourceMethod.getDeclaringClassName(),
                sourceMethod.getId(),
                MemberReferenceOrigin.METHOD,
                targetMemberId,
                targetOwner,
                kind,
                location.get()
        ));
    }

    private Optional<String> resolveMemberId(
            Element target,
            MemberReferenceKind kind
    ) {
        if (target == null) {
            return Optional.empty();
        }

        TreePath declarationPath =
                trees.getPath(target);

        if (declarationPath == null) {
            return Optional.empty();
        }

        Optional<DeclarationKey> key = createKey(
                declarationPath,
                target.getSimpleName().toString()
        );

        if (key.isEmpty()) {
            return Optional.empty();
        }

        if (kind == MemberReferenceKind.METHOD_CALL) {
            MethodInfo method = methods.get(key.get());

            return method == null
                    ? Optional.empty()
                    : Optional.of(method.getId());
        }

        FieldInfo field = fields.get(key.get());

        return field == null
                ? Optional.empty()
                : Optional.of(field.getId());
    }

    private Optional<String> resolveOwner(Element target) {
        if (target == null) {
            return Optional.empty();
        }

        Element enclosing = target.getEnclosingElement();

        if (!(enclosing instanceof TypeElement owner)) {
            return Optional.empty();
        }

        if (owner.asType().getKind() == TypeKind.ERROR) {
            return Optional.empty();
        }

        Element current = owner;

        while (current instanceof TypeElement type) {
            NestingKind nesting = type.getNestingKind();

            if (nesting == NestingKind.LOCAL
                    || nesting == NestingKind.ANONYMOUS) {
                return Optional.empty();
            }

            current = type.getEnclosingElement();
        }

        String name = owner.getQualifiedName().toString();

        if (name.isEmpty()
                || excludedClassNames.contains(name)) {
            return Optional.empty();
        }

        return Optional.of(name);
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

    private Optional<DeclarationKey> createKey(
            TreePath path,
            String name
    ) {
        CompilationUnitTree unit =
                path.getCompilationUnit();

        long start = positions.getStartPosition(
                unit,
                path.getLeaf()
        );

        Path filePath = Path.of(
                unit.getSourceFile().toUri()
        );

        return SourceLocations.fromOffsets(
                filePath,
                unit.getLineMap(),
                start,
                start
        ).map(location -> createKey(location, name));
    }

    private Optional<SourceLocation> extractLocation(
            TreePath path
    ) {
        CompilationUnitTree unit =
                path.getCompilationUnit();

        Tree node = path.getLeaf();

        Path filePath = Path.of(
                unit.getSourceFile().toUri()
        );

        return SourceLocations.fromOffsets(
                filePath,
                unit.getLineMap(),
                positions.getStartPosition(unit, node),
                positions.getEndPosition(unit, node)
        );
    }
}