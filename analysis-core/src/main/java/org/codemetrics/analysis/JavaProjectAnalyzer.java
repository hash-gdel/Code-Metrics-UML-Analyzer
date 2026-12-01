package org.codemetrics.analysis;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;

import org.codemetrics.api.ProjectAnalyzer;
import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.MemberReference;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.SourceFileInfo;
import org.codemetrics.model.SourceLocation;
import org.codemetrics.model.TypeReference;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.LineMap;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePath;
import com.sun.source.util.Trees;

public class JavaProjectAnalyzer implements ProjectAnalyzer {

    private static final java.util.regex.Pattern UNICODE_ESCAPE =
            java.util.regex.Pattern.compile("\\\\u+[0-9a-fA-F]{4}");

    @Override
    public ProjectModel analyze(
            Path projectPath,
            List<Path> classpathEntries
    ) {
        List<SourceFileInfo> sourceFiles = new ArrayList<>();
        List<ClassInfo> classes = new ArrayList<>();
        List<TypeReference> typeReferences = new ArrayList<>();
        List<MemberReference> memberReferences = new ArrayList<>();
        List<DependencyEdge> dependencies = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        List<Path> javaFiles = discoverSourceFiles(
                projectPath,
                diagnostics
        );

        if (!javaFiles.isEmpty()) {
            parseSources(
                    javaFiles,
                    classpathEntries,
                    sourceFiles,
                    classes,
                    typeReferences,
                    memberReferences,
                    dependencies,
                    diagnostics
            );
        }

        evaluateArchitectureCompleteness(
                typeReferences,
                diagnostics
        );

        return new ProjectModel(
                projectPath,
                sourceFiles,
                classes,
                typeReferences,
                memberReferences,
                dependencies,
                diagnostics
        );
    }

    private void evaluateArchitectureCompleteness(
            List<TypeReference> typeReferences,
            List<AnalysisDiagnostic> diagnostics
    ) {
        boolean alreadyReported = diagnostics.stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode().equals(
                                "INCOMPLETE_ARCHITECTURE_CHECK"
                        )
                );

        if (alreadyReported) {
            return;
        }

        boolean unresolvedTypes = typeReferences.stream()
                .anyMatch(reference ->
                        reference.getResolvedTargetName()
                                .isEmpty()
                );

        boolean blockingDiagnostic = diagnostics.stream()
                .anyMatch(this::affectsArchitectureCompleteness);

        if (unresolvedTypes || blockingDiagnostic) {
            diagnostics.add(new AnalysisDiagnostic(
                    "INCOMPLETE_ARCHITECTURE_CHECK",
                    DiagnosticSeverity.WARNING,
                    "Package dependency analysis is incomplete "
                            + "because source analysis contains "
                            + "unresolved or unsupported information",
                    Optional.empty(),
                    Optional.empty()
            ));
        }
    }

    private boolean affectsArchitectureCompleteness(
            AnalysisDiagnostic diagnostic
    ) {
        if (diagnostic.getSeverity()
                == DiagnosticSeverity.ERROR) {
            return true;
        }

        return switch (diagnostic.getCode()) {
            case "UNRESOLVED_TYPE",
                 "MISSING_SOURCE_POSITION",
                 "UNSUPPORTED_CONSTRUCT",
                 "DUPLICATE_CLASS_IDENTIFIER",
                 "SOURCE_DISCOVERY_FAILED",
                 "COMPILER_UNAVAILABLE" -> true;

            default -> false;
        };
    }

    private void removeExcludedTypeReferences(
            List<ClassInfo> classes,
            List<TypeReference> typeReferences
    ) {
        Set<String> validClassNames = new HashSet<>();

        for (ClassInfo classInfo : classes) {
            validClassNames.add(
                    classInfo.getQualifiedName()
            );
        }

        typeReferences.removeIf(reference ->
                !validClassNames.contains(
                        reference.getSourceClassName()
                )
        );
    }

    private void removeDuplicateClasses(
            List<ClassInfo> classes,
            List<AnalysisDiagnostic> diagnostics
    ) {
        Map<String, ClassInfo> firstDeclarations =
                new HashMap<>();

        Map<Path, Set<String>> excludedClasses =
                new HashMap<>();

        for (ClassInfo current : classes) {
            String identifier = current.getQualifiedName();

            ClassInfo first = firstDeclarations.putIfAbsent(
                    identifier,
                    current
            );

            if (first == null) {
                continue;
            }

            Path firstFile =
                    first.getLocation().getFilePath();

            Path currentFile =
                    current.getLocation().getFilePath();

            excludedClasses
                    .computeIfAbsent(
                            firstFile,
                            key -> new HashSet<>()
                    )
                    .add(identifier);

            excludedClasses
                    .computeIfAbsent(
                            currentFile,
                            key -> new HashSet<>()
                    )
                    .add(identifier);

            diagnostics.add(new AnalysisDiagnostic(
                    "DUPLICATE_CLASS_IDENTIFIER",
                    DiagnosticSeverity.ERROR,
                    "Duplicate class identifier: "
                            + identifier
                            + " declared in "
                            + firstFile
                            + " and "
                            + currentFile
                            + ". Conflicting declarations are excluded. "
                            + "Analysis is incomplete.",
                    Optional.of(current.getLocation()),
                    Optional.of(identifier)
            ));
        }

        classes.removeIf(classInfo ->
                isExcludedClass(classInfo, excludedClasses)
        );
    }

    private boolean isExcludedClass(
            ClassInfo classInfo,
            Map<Path, Set<String>> excludedClasses
    ) {
        Path filePath =
                classInfo.getLocation().getFilePath();

        Set<String> excludedIdentifiers =
                excludedClasses.getOrDefault(
                        filePath,
                        Set.of()
                );

        String identifier = classInfo.getQualifiedName();

        for (String excluded : excludedIdentifiers) {
            if (identifier.equals(excluded)
                    || identifier.startsWith(excluded + ".")
                    || identifier.startsWith(excluded + "#")) {
                return true;
            }
        }

        return false;
    }

    private List<Path> discoverSourceFiles(
            Path projectPath,
            List<AnalysisDiagnostic> diagnostics
    ) {
        if (!Files.isDirectory(projectPath)) {
            diagnostics.add(new AnalysisDiagnostic(
                    "SOURCE_DISCOVERY_FAILED",
                    DiagnosticSeverity.ERROR,
                    "Invalid project directory: " + projectPath,
                    Optional.empty(),
                    Optional.empty()
            ));

            return List.of();
        }

        try (Stream<Path> paths = Files.walk(projectPath)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .sorted()
                    .toList();

        } catch (IOException | UncheckedIOException e) {
            diagnostics.add(new AnalysisDiagnostic(
                    "SOURCE_DISCOVERY_FAILED",
                    DiagnosticSeverity.ERROR,
                    "Unable to discover Java source files: "
                            + e.getMessage(),
                    Optional.empty(),
                    Optional.empty()
            ));

            return List.of();
        }
    }

    private void parseSources(
            List<Path> javaFiles,
            List<Path> classpathEntries,
            List<SourceFileInfo> sourceFiles,
            List<ClassInfo> classes,
            List<TypeReference> typeReferences,
            List<MemberReference> memberReferences,
            List<DependencyEdge> dependencies,
            List<AnalysisDiagnostic> diagnostics
    ) {
        JavaCompiler compiler =
                ToolProvider.getSystemJavaCompiler();

        if (compiler == null) {
            diagnostics.add(new AnalysisDiagnostic(
                    "COMPILER_UNAVAILABLE",
                    DiagnosticSeverity.ERROR,
                    "Java compiler is not available",
                    Optional.empty(),
                    Optional.empty()
            ));

            return;
        }

        DiagnosticCollector<JavaFileObject> collector =
                new DiagnosticCollector<>();

        Map<Path, LineMap> lineMaps = new HashMap<>();

        Map<TypeReference, TreePath> referencePaths =
                new HashMap<>();

        int semanticStart = -1;

        try (StandardJavaFileManager fileManager =
                     compiler.getStandardFileManager(
                             collector,
                             Locale.ROOT,
                             StandardCharsets.UTF_8
                     )) {

            fileManager.setLocationFromPaths(
                    StandardLocation.CLASS_PATH,
                    classpathEntries
            );

            fileManager.setLocationFromPaths(
                    StandardLocation.SOURCE_PATH,
                    List.of()
            );

            fileManager.setLocationFromPaths(
                    StandardLocation.ANNOTATION_PROCESSOR_PATH,
                    List.of()
            );

            Iterable<? extends JavaFileObject> files =
                    fileManager.getJavaFileObjectsFromPaths(
                            javaFiles
                    );

            JavacTask task = (JavacTask) compiler.getTask(
                    null,
                    fileManager,
                    collector,
                    List.of("--release", "17", "-proc:none"),
                    null,
                    files
            );

            List<CompilationUnitTree> units =
                    new ArrayList<>();

            task.parse().forEach(units::add);

            Trees trees = Trees.instance(task);

            SourcePositions positions =
                    trees.getSourcePositions();

            for (CompilationUnitTree unit : units) {
                Path filePath = Path.of(
                        unit.getSourceFile().toUri()
                );

                lineMaps.put(filePath, unit.getLineMap());

                String packageName =
                        unit.getPackageName() == null
                                ? ""
                                : unit.getPackageName().toString();

                String source = unit.getSourceFile()
                        .getCharContent(false)
                        .toString();

                if (UNICODE_ESCAPE.matcher(source).find()) {
                    diagnostics.add(new AnalysisDiagnostic(
                            "INCOMPLETE_METRIC",
                            DiagnosticSeverity.WARNING,
                            "LOC may be inaccurate due to Unicode escapes",
                            Optional.empty(),
                            Optional.of(filePath.toString())
                    ));
                }

                Set<Integer> codeLines =
                        CodeLineExtractor.extract(source);

                sourceFiles.add(new SourceFileInfo(
                        filePath,
                        packageName,
                        codeLines
                ));

                DeclarationScanner scanner =
                        new DeclarationScanner(
                                unit,
                                positions,
                                filePath,
                                packageName,
                                diagnostics
                        );

                scanner.scan(unit, packageName);

                classes.addAll(scanner.getClasses());

                typeReferences.addAll(
                        scanner.getTypeReferences()
                );

                referencePaths.putAll(
                        scanner.getReferencePaths()
                );
            }

            Set<String> excludedClassNames = new HashSet<>();

            for (ClassInfo classInfo : classes) {
                excludedClassNames.add(
                        classInfo.getQualifiedName()
                );
            }

            removeDuplicateClasses(classes, diagnostics);

            removeExcludedTypeReferences(
                    classes,
                    typeReferences
            );

            for (ClassInfo classInfo : classes) {
                excludedClassNames.remove(
                        classInfo.getQualifiedName()
                );
            }

            semanticStart = collector.getDiagnostics().size();

            try {
                task.analyze();

                TypeReferenceResolver resolver =
                        new TypeReferenceResolver(
                                trees,
                                diagnostics,
                                excludedClassNames
                        );

                List<TypeReference> resolvedReferences =
                        resolver.resolve(
                                typeReferences,
                                referencePaths
                        );

                typeReferences.clear();

                typeReferences.addAll(resolvedReferences);

                MemberIdentifierNormalizer normalizer =
                        new MemberIdentifierNormalizer(
                                trees,
                                task.getTypes()
                        );

                normalizer.normalize(
                        units,
                        classes,
                        typeReferences,
                        diagnostics
                );

                PackageDependencyExtractor dependencyExtractor =
                        new PackageDependencyExtractor();

                dependencies.addAll(
                        dependencyExtractor.extract(
                                classes,
                                typeReferences,
                                task.getElements(),
                                diagnostics
                        )
                );

                MemberReferenceScanner memberScanner =
                        new MemberReferenceScanner(
                                trees,
                                classes,
                                diagnostics,
                                excludedClassNames
                        );

                for (CompilationUnitTree unit : units) {
                    memberScanner.scan(unit, null);
                }

                memberReferences.addAll(
                        memberScanner.getReferences()
                );

            } catch (IOException | RuntimeException e) {
                diagnostics.add(new AnalysisDiagnostic(
                        "INCOMPLETE_ARCHITECTURE_CHECK",
                        DiagnosticSeverity.ERROR,
                        "Unable to complete semantic analysis: "
                                + e.getMessage(),
                        Optional.empty(),
                        Optional.empty()
                ));
            }

        } catch (IOException | UncheckedIOException e) {
            diagnostics.add(new AnalysisDiagnostic(
                    "PARSE_ERROR",
                    DiagnosticSeverity.ERROR,
                    "Unable to parse Java source files: "
                            + e.getMessage(),
                    Optional.empty(),
                    Optional.empty()
            ));
        }

        List<Diagnostic<? extends JavaFileObject>>
                compilerDiagnostics = collector.getDiagnostics();

        int parseCount = semanticStart < 0
                ? compilerDiagnostics.size()
                : semanticStart;

        collectCompilerDiagnostics(
                compilerDiagnostics.subList(0, parseCount),
                lineMaps,
                diagnostics,
                "PARSE"
        );

        collectCompilerDiagnostics(
                compilerDiagnostics.subList(
                        parseCount,
                        compilerDiagnostics.size()
                ),
                lineMaps,
                diagnostics,
                "SEMANTIC"
        );
    }

    private void collectCompilerDiagnostics(
            List<Diagnostic<? extends JavaFileObject>>
                    compilerDiagnostics,
            Map<Path, LineMap> lineMaps,
            List<AnalysisDiagnostic> diagnostics,
            String phase
    ) {
        for (Diagnostic<? extends JavaFileObject> diagnostic
                : compilerDiagnostics) {

            String code;
            DiagnosticSeverity severity;

            switch (diagnostic.getKind()) {
                case ERROR -> {
                    code = phase + "_ERROR";
                    severity = DiagnosticSeverity.ERROR;
                }

                case WARNING, MANDATORY_WARNING -> {
                    code = phase + "_WARNING";
                    severity = DiagnosticSeverity.WARNING;
                }

                case NOTE -> {
                    code = phase + "_NOTE";
                    severity = DiagnosticSeverity.INFO;
                }

                default -> {
                    continue;
                }
            }

            diagnostics.add(new AnalysisDiagnostic(
                    code,
                    severity,
                    diagnostic.getMessage(Locale.ROOT),
                    extractDiagnosticLocation(
                            diagnostic,
                            lineMaps
                    ),
                    Optional.empty()
            ));
        }
    }

    private Optional<SourceLocation> extractDiagnosticLocation(
            Diagnostic<? extends JavaFileObject> diagnostic,
            Map<Path, LineMap> lineMaps
    ) {
        if (diagnostic.getSource() == null) {
            return Optional.empty();
        }

        Path filePath = Path.of(
                diagnostic.getSource().toUri()
        );

        LineMap lineMap = lineMaps.get(filePath);

        Optional<SourceLocation> location =
                SourceLocations.fromOffsets(
                        filePath,
                        lineMap,
                        diagnostic.getStartPosition(),
                        diagnostic.getEndPosition()
                );

        if (location.isPresent()) {
            return location;
        }

        long position = diagnostic.getPosition();

        location = SourceLocations.fromOffsets(
                filePath,
                lineMap,
                position,
                position
        );

        if (location.isPresent()) {
            return location;
        }

        long line = diagnostic.getLineNumber();
        long column = diagnostic.getColumnNumber();

        if (line < 1 || column < 1
                || line > Integer.MAX_VALUE
                || column > Integer.MAX_VALUE) {
            return Optional.empty();
        }

        return Optional.of(new SourceLocation(
                filePath,
                (int) line,
                (int) column,
                (int) line,
                (int) column
        ));
    }
}