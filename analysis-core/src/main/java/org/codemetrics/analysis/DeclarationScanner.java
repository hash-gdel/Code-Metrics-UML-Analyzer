package org.codemetrics.analysis;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.LineMap;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePathScanner;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.Modifier;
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

        Set<Modifier> modifiers = new HashSet<>();

        for (javax.lang.model.element.Modifier modifier
                : node.getModifiers().getFlags()) {

            modifiers.add(Modifier.valueOf(modifier.name()));
        }

        long start = positions.getStartPosition(unit, node);
        long end = positions.getEndPosition(unit, node);

        if (start < 0 || end < start) {
            diagnostics.add(new AnalysisDiagnostic(
                    "MISSING_SOURCE_POSITION",
                    DiagnosticSeverity.WARNING,
                    "Missing source position for " + qualifiedName,
                    Optional.empty(),
                    Optional.of(qualifiedName)
            ));

            return null;
        }

        LineMap lineMap = unit.getLineMap();

        SourceLocation location = new SourceLocation(
                filePath,
                (int) lineMap.getLineNumber(start),
                (int) lineMap.getColumnNumber(start),
                (int) lineMap.getLineNumber(end),
                (int) lineMap.getColumnNumber(end)
        );

        ClassInfo classInfo = new ClassInfo(
                qualifiedName,
                packageName,
                kind,
                modifiers,
                Optional.empty(),
                List.of(),
                List.of(),
                List.of(),
                location
        );

        classes.add(classInfo);

        for (var member : node.getMembers()) {
            if (member instanceof ClassTree) {
                scan(member, qualifiedName);
            }
        }

        return null;
    }
}