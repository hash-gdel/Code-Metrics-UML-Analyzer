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

import com.sun.source.tree.BlockTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;

final class MemberReferenceScanner
        extends TreePathScanner<Void, MemberReferenceScanner.MemberContext> {

    private final Trees trees;
    private final SourcePositions positions;
    private final List<AnalysisDiagnostic> diagnostics;
    private final Set<String> excludedClassNames;

    private final Map<DeclarationKey, ClassInfo> classes =
            new HashMap<>();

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

    record MemberContext(
            String sourceClassName,
            String sourceElementId,
            MemberReferenceOrigin origin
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
            this.classes.put(
                    createKey(
                            classInfo.getLocation(),
                            ""
                    ),
                    classInfo
            );

            for (MethodInfo method : classInfo.getMethods()) {
                String name =
                        method.getKind() == MemberKind.CONSTRUCTOR
                                ? "<init>"
                                : method.getName();

                methods.put(
                        createKey(
                                method.getLocation(),
                                name
                        ),
                        method
                );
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
            MemberContext context
    ) {
        Optional<DeclarationKey> key =
                createKey(getCurrentPath(), "");

        if (key.isEmpty()) {
            return null;
        }

        ClassInfo classInfo = classes.get(key.get());

        if (classInfo == null) {
            return null;
        }

        String className = classInfo.getQualifiedName();

        int staticIndex = 0;
        int instanceIndex = 0;

        for (Tree member : node.getMembers()) {
            if (member instanceof BlockTree block) {
                MemberContext initializerContext;

                if (block.isStatic()) {
                    initializerContext = new MemberContext(
                            className,
                            className + "#<clinit>:"
                                    + staticIndex++,
                            MemberReferenceOrigin.STATIC_INITIALIZER
                    );

                } else {
                    initializerContext = new MemberContext(
                            className,
                            className + "#<instance-init>:"
                                    + instanceIndex++,
                            MemberReferenceOrigin.INSTANCE_INITIALIZER
                    );
                }

                scan(block, initializerContext);

            } else if (member instanceof MethodTree
                    || member instanceof ClassTree
                    || member instanceof VariableTree) {

                scan(member, null);
            }
        }

        return null;
    }

    @Override
    public Void visitMethod(
            MethodTree node,
            MemberContext context
    ) {
        if (node.getBody() == null) {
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

        if (method == null) {
            return null;
        }

        MemberReferenceOrigin origin =
                method.getKind() == MemberKind.CONSTRUCTOR
                        ? MemberReferenceOrigin.CONSTRUCTOR
                        : MemberReferenceOrigin.METHOD;

        MemberContext methodContext = new MemberContext(
                method.getDeclaringClassName(),
                method.getId(),
                origin
        );

        scan(node.getBody(), methodContext);

        return null;
    }

    @Override
    public Void visitVariable(
            VariableTree node,
            MemberContext context
    ) {
        if (context != null) {
            return super.visitVariable(node, context);
        }

        if (node.getInitializer() == null) {
            return null;
        }

        Optional<DeclarationKey> key = createKey(
                getCurrentPath(),
                node.getName().toString()
        );

        if (key.isEmpty()) {
            return null;
        }

        FieldInfo field = fields.get(key.get());

        if (field == null) {
            return null;
        }

        MemberContext fieldContext = new MemberContext(
                field.getDeclaringClassName(),
                field.getId(),
                MemberReferenceOrigin.FIELD_INITIALIZER
        );

        scan(node.getInitializer(), fieldContext);

        return null;
    }

    @Override
    public Void visitMethodInvocation(
            MethodInvocationTree node,
            MemberContext context
    ) {
        if (context != null) {
            TreePath targetPath = new TreePath(
                    getCurrentPath(),
                    node.getMethodSelect()
            );

            Element target = trees.getElement(targetPath);

            String selection =
                    node.getMethodSelect().toString();

            boolean constructorInvocation =
                    selection.equals("super")
                    || selection.equals("this")
                    || (target != null
                        && target.getKind()
                        == ElementKind.CONSTRUCTOR);

            if (!constructorInvocation) {
                addReference(
                        context,
                        target,
                        MemberReferenceKind.METHOD_CALL
                );
            }
        }

        return super.visitMethodInvocation(
                node,
                context
        );
    }

    @Override
    public Void visitIdentifier(
            IdentifierTree node,
            MemberContext context
    ) {
        if (context != null) {
            String name = node.getName().toString();

            if (!name.equals("this")
                    && !name.equals("super")) {

                extractFieldAccess(context);
            }
        }

        return super.visitIdentifier(node, context);
    }

    @Override
    public Void visitMemberSelect(
            MemberSelectTree node,
            MemberContext context
    ) {
        if (context != null) {
            String name = node.getIdentifier().toString();

            if (!name.equals("this")
                    && !name.equals("super")
                    && !name.equals("class")) {

                extractFieldAccess(context);
            }
        }

        return super.visitMemberSelect(
                node,
                context
        );
    }

    private void extractFieldAccess(
            MemberContext context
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
                    context,
                    target,
                    MemberReferenceKind.FIELD_ACCESS
            );
        }
    }

    private void addReference(
            MemberContext context,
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
                    Optional.of(context.sourceElementId())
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
                    Optional.of(context.sourceElementId())
            ));
        }

        references.add(new MemberReference(
                context.sourceClassName(),
                context.sourceElementId(),
                context.origin(),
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