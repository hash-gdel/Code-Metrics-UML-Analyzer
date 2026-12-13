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
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.IntersectionType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;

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
import com.sun.source.tree.MemberReferenceTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.NewClassTree;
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

    private record ResolvedMember(
            Optional<String> memberId,
            Optional<String> ownerName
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
                    createKey(classInfo.getLocation(), ""),
                    classInfo
            );

            for (MethodInfo method : classInfo.getMethods()) {
                String name =
                        method.getKind() == MemberKind.CONSTRUCTOR
                                ? "<init>"
                                : method.getName();

                methods.put(
                        createKey(method.getLocation(), name),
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
            scan(node.getInitializer(), context);
            return null;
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

            if (!constructorInvocation
                    || extractLocation(getCurrentPath())
                            .isPresent()) {

                addReference(
                        context,
                        target,
                        MemberReferenceKind.METHOD_CALL
                );
            }
        }

        return super.visitMethodInvocation(node, context);
    }

    @Override
    public Void visitMemberReference(
            MemberReferenceTree node,
            MemberContext context
    ) {
        TreePath qualifierPath = new TreePath(
                getCurrentPath(),
                node.getQualifierExpression()
        );

        TypeMirror qualifierType =
                trees.getTypeMirror(qualifierPath);

        boolean arrayConstructor =
                node.getMode() == MemberReferenceTree.ReferenceMode.NEW
                && qualifierType != null
                && qualifierType.getKind() == TypeKind.ARRAY;

        if (context != null && !arrayConstructor) {
            Element target = trees.getElement(
                    getCurrentPath()
            );

            addReference(
                    context,
                    target,
                    MemberReferenceKind.METHOD_REFERENCE
            );
        }

        return super.visitMemberReference(node, context);
    }

    @Override
    public Void visitNewClass(
            NewClassTree node,
            MemberContext context
    ) {
        if (context != null) {
            Element target = trees.getElement(
                    getCurrentPath()
            );

            addReference(
                    context,
                    target,
                    MemberReferenceKind.METHOD_CALL
            );
        }

        scan(node.getEnclosingExpression(), context);
        scan(node.getArguments(), context);
        scan(node.getClassBody(), context);

        return null;
    }

    @Override
    public Void visitIdentifier(
            IdentifierTree node,
            MemberContext context
    ) {
        if (context != null) {
            String name = node.getName().toString();

            if (!name.equals("this")
                    && !name.equals("super")
                    && !isMethodSelection()) {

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
                    && !name.equals("class")
                    && !isMethodSelection()) {

                extractFieldAccess(context);
            }
        }

        return super.visitMemberSelect(node, context);
    }

    private boolean isMethodSelection() {
        TreePath parentPath =
                getCurrentPath().getParentPath();

        if (parentPath == null) {
            return false;
        }

        if (parentPath.getLeaf()
                instanceof MethodInvocationTree invocation) {

            return invocation.getMethodSelect()
                    == getCurrentPath().getLeaf();
        }

        return false;
    }

    private void extractFieldAccess(
            MemberContext context
    ) {
        Element target = trees.getElement(
                getCurrentPath()
        );

        if (target != null
                && (target.getKind() == ElementKind.FIELD
                    || target.getKind()
                    == ElementKind.ENUM_CONSTANT)) {

            if (!isArrayLength()) {
                addReference(
                        context,
                        target,
                        MemberReferenceKind.FIELD_ACCESS
                );
            }

        } else if (isUnresolvedQualifiedField()) {
            addReference(
                    context,
                    null,
                    MemberReferenceKind.FIELD_ACCESS
            );
        }
    }

    private boolean isArrayLength() {
        if (!(getCurrentPath().getLeaf()
                instanceof MemberSelectTree selection)) {

            return false;
        }

        if (!selection.getIdentifier().contentEquals("length")) {
            return false;
        }

        TreePath receiverPath = new TreePath(
                getCurrentPath(),
                selection.getExpression()
        );

        TypeMirror receiverType =
                trees.getTypeMirror(receiverPath);

        return receiverType != null
                && receiverType.getKind() == TypeKind.ARRAY;
    }

    private boolean isUnresolvedQualifiedField() {
        if (!(getCurrentPath().getLeaf()
                instanceof MemberSelectTree selection)) {

            return false;
        }

        TypeMirror selectedType =
                trees.getTypeMirror(getCurrentPath());

        if (selectedType != null
                && selectedType.getKind() != TypeKind.ERROR) {

            return false;
        }

        Tree receiver = selection.getExpression();

        if (receiver.toString().equals("this")
                || receiver.toString().equals("super")) {

            return true;
        }

        TreePath receiverPath = new TreePath(
                getCurrentPath(),
                receiver
        );

        Element receiverElement =
                trees.getElement(receiverPath);

        TypeMirror receiverType =
                trees.getTypeMirror(receiverPath);

        return receiverElement instanceof VariableElement
                && receiverType != null
                && receiverType.getKind() == TypeKind.DECLARED;
    }

    private void addReference(
            MemberContext context,
            Element target,
            MemberReferenceKind kind
    ) {
        Optional<SourceLocation> location =
                extractLocation(getCurrentPath());

        if (location.isEmpty()
                && kind == MemberReferenceKind.METHOD_CALL) {

            location = enumConstantLocation();
        }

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

        ResolvedMember resolved =
                resolveMember(target, kind);

        if (resolved.memberId().isEmpty()
                || resolved.ownerName().isEmpty()) {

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
                resolved.memberId(),
                resolved.ownerName(),
                kind,
                location.get()
        ));
    }

    private Optional<SourceLocation> enumConstantLocation() {
        TreePath current = getCurrentPath();
        TreePath parent = current.getParentPath();

        if (!(current.getLeaf() instanceof NewClassTree)
                || parent == null
                || !(parent.getLeaf() instanceof VariableTree variable)
                || variable.getInitializer() != current.getLeaf()) {
            return Optional.empty();
        }

        Element element = trees.getElement(parent);

        if (element == null
                || element.getKind() != ElementKind.ENUM_CONSTANT) {
            return Optional.empty();
        }

        return extractLocation(parent);
    }

    private ResolvedMember resolveMember(
            Element target,
            MemberReferenceKind kind
    ) {
        if (target == null) {
            return unresolvedMember();
        }

        boolean executableReference =
                kind == MemberReferenceKind.METHOD_CALL
                || kind == MemberReferenceKind.METHOD_REFERENCE;

        boolean validTarget =
                executableReference
                        ? target.getKind() == ElementKind.METHOD
                            || target.getKind()
                            == ElementKind.CONSTRUCTOR
                        : target.getKind() == ElementKind.FIELD
                            || target.getKind()
                            == ElementKind.ENUM_CONSTANT;

        if (!validTarget) {
            return unresolvedMember();
        }

        TreePath declarationPath = trees.getPath(target);

        if (declarationPath != null) {
            Optional<DeclarationKey> key = createKey(
                    declarationPath,
                    target.getSimpleName().toString()
            );

            if (key.isPresent()) {
                if (executableReference) {
                    MethodInfo method = methods.get(key.get());

                    if (method != null) {
                        return new ResolvedMember(
                                Optional.of(method.getId()),
                                Optional.of(
                                        method.getDeclaringClassName()
                                )
                        );
                    }

                } else {
                    FieldInfo field = fields.get(key.get());

                    if (field != null) {
                        return new ResolvedMember(
                                Optional.of(field.getId()),
                                Optional.of(
                                        field.getDeclaringClassName()
                                )
                        );
                    }
                }
            }
        }

        Optional<String> ownerName = resolveOwner(target);

        if (ownerName.isEmpty()) {
            return unresolvedMember();
        }

        Optional<String> memberId =
                createSemanticMemberId(
                        target,
                        ownerName.get()
                );

        return new ResolvedMember(
                memberId,
                ownerName
        );
    }

    private ResolvedMember unresolvedMember() {
        return new ResolvedMember(
                Optional.empty(),
                Optional.empty()
        );
    }

    private Optional<String> createSemanticMemberId(
            Element target,
            String ownerName
    ) {
        if (target instanceof ExecutableElement executable) {
            List<String> parameterTypes =
                    new ArrayList<>();

            for (VariableElement parameter
                    : executable.getParameters()) {

                Optional<String> typeName =
                        erasedTypeName(
                                parameter.asType(),
                                0
                        );

                if (typeName.isEmpty()) {
                    return Optional.empty();
                }

                parameterTypes.add(typeName.get());
            }

            String name =
                    target.getKind() == ElementKind.CONSTRUCTOR
                            ? "<init>"
                            : target.getSimpleName().toString();

            return Optional.of(
                    ownerName + "#" + name
                    + "("
                    + String.join(",", parameterTypes)
                    + ")"
            );
        }

        if (target.getKind() == ElementKind.FIELD
                || target.getKind()
                == ElementKind.ENUM_CONSTANT) {

            if (target.asType().getKind() == TypeKind.ERROR) {
                return Optional.empty();
            }

            return Optional.of(
                    ownerName + "#"
                    + target.getSimpleName()
            );
        }

        return Optional.empty();
    }

    private Optional<String> erasedTypeName(
            TypeMirror type,
            int depth
    ) {
        if (type == null || depth > 32) {
            return Optional.empty();
        }

        if (type.getKind().isPrimitive()) {
            return Optional.of(type.toString());
        }

        return switch (type.getKind()) {
            case ARRAY -> erasedTypeName(
                    ((ArrayType) type).getComponentType(),
                    depth + 1
            ).map(name -> name + "[]");

            case DECLARED -> {
                Element element =
                        ((DeclaredType) type).asElement();

                yield element instanceof TypeElement owner
                        ? resolveClassName(owner)
                        : Optional.empty();
            }

            case TYPEVAR -> erasedTypeName(
                    ((TypeVariable) type).getUpperBound(),
                    depth + 1
            );

            case INTERSECTION -> {
                List<? extends TypeMirror> bounds =
                        ((IntersectionType) type).getBounds();

                yield bounds.isEmpty()
                        ? Optional.empty()
                        : erasedTypeName(
                                bounds.get(0),
                                depth + 1
                        );
            }

            default -> Optional.empty();
        };
    }

    private Optional<String> resolveOwner(Element target) {
        Element enclosing = target.getEnclosingElement();

        if (!(enclosing instanceof TypeElement owner)) {
            return Optional.empty();
        }

        return resolveClassName(owner);
    }

    private Optional<String> resolveClassName(
            TypeElement owner
    ) {
        if (owner.asType().getKind() == TypeKind.ERROR) {
            return Optional.empty();
        }

        TreePath declarationPath = trees.getPath(owner);

        if (declarationPath != null) {
            Optional<DeclarationKey> key =
                    createKey(declarationPath, "");

            if (key.isPresent()) {
                ClassInfo classInfo = classes.get(key.get());

                if (classInfo != null) {
                    return Optional.of(
                            classInfo.getQualifiedName()
                    );
                }
            }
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