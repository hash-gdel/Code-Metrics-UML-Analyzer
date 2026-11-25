package org.codemetrics.analysis;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.LineMap;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ModifiersTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.SourcePositions;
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

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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

    @Override
    public Void visitClass(ClassTree node, String parentName) {

        String simpleName = node.getSimpleName().toString();

        if (simpleName.isEmpty()) {
            return null;
        }

        String qualifiedName = parentName.isEmpty()
                ? simpleName
                : parentName + "." + simpleName;

        TypeKind kind = switch (node.getKind()) {
            case CLASS -> TypeKind.CLASS;
            case INTERFACE -> TypeKind.INTERFACE;
            case ENUM -> TypeKind.ENUM;
            case RECORD -> TypeKind.RECORD;
            case ANNOTATION_TYPE -> TypeKind.ANNOTATION;
            default -> throw new IllegalArgumentException(
                    "Unsupported declaration kind"
            );
        };

        Optional<SourceLocation> location =
                extractLocation(node, qualifiedName);

        if (location.isEmpty()) {
            return null;
        }

        Set<Modifier> modifiers =
                extractModifiers(node.getModifiers());

        Optional<String> superclassName =
                Optional.ofNullable(node.getExtendsClause())
                        .map(Tree::toString);

        List<String> interfaceNames =
                node.getImplementsClause().stream()
                        .map(Tree::toString)
                        .toList();

        List<FieldInfo> fields = new ArrayList<>();
        List<MethodInfo> methods = new ArrayList<>();

        for (Tree member : node.getMembers()) {

            if (member instanceof VariableTree field) {

                extractField(field, qualifiedName)
                        .ifPresent(fields::add);

            } else if (member instanceof MethodTree method) {

                extractMethod(
                        method,
                        qualifiedName,
                        simpleName
                ).ifPresent(methods::add);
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
                location.get()
        );

        classes.add(classInfo);

        for (Tree member : node.getMembers()) {
            if (member instanceof ClassTree) {
                scan(member, qualifiedName);
            }
        }

        return null;
    }

    private Optional<FieldInfo> extractField(
            VariableTree node,
            String className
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

        FieldInfo field = new FieldInfo(
                id,
                className,
                name,
                node.getType().toString(),
                extractModifiers(node.getModifiers()),
                location.get()
        );

        return Optional.of(field);
    }

    private Optional<MethodInfo> extractMethod(
            MethodTree node,
            String className,
            String simpleClassName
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
                        extractLocation(node, className + "#" + name),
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

        Optional<String> returnType = isConstructor
                ? Optional.empty()
                : Optional.of(node.getReturnType().toString());

        MethodInfo method = new MethodInfo(
                id,
                className,
                name,
                kind,
                returnType,
                parameters,
                extractModifiers(node.getModifiers()),
                location.get(),
                0
        );

        return Optional.of(method);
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

    private Optional<SourceLocation> extractLocation(
            Tree node,
            String elementId
    ) {
        long start = positions.getStartPosition(unit, node);
        long end = positions.getEndPosition(unit, node);

        LineMap lineMap = unit.getLineMap();

        if (start < 0 || end < start || lineMap == null) {

            diagnostics.add(new AnalysisDiagnostic(
                    "MISSING_SOURCE_POSITION",
                    DiagnosticSeverity.WARNING,
                    "Missing source position for " + elementId,
                    Optional.empty(),
                    Optional.of(elementId)
            ));

            return Optional.empty();
        }

        SourceLocation location = new SourceLocation(
                filePath,
                (int) lineMap.getLineNumber(start),
                (int) lineMap.getColumnNumber(start),
                (int) lineMap.getLineNumber(end),
                (int) lineMap.getColumnNumber(end)
        );

        return Optional.of(location);
    }
}