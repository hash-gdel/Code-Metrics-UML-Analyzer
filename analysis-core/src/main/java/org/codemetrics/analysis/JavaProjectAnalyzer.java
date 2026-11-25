package org.codemetrics.analysis;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.codemetrics.api.ProjectAnalyzer;
import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.SourceFileInfo;

public class JavaProjectAnalyzer implements ProjectAnalyzer {

    @Override
    public ProjectModel analyze(
            Path projectPath,
            List<Path> classpathEntries
    ) {
        List<SourceFileInfo> sourceFiles = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(projectPath)) {

            List<Path> javaFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .sorted()
                    .toList();

            for (Path javaFile : javaFiles) {
                sourceFiles.add(new SourceFileInfo(
                        javaFile,
                        "",
                        Set.of()
                ));
            }

        } catch (IOException | UncheckedIOException e) {
            diagnostics.add(new AnalysisDiagnostic(
                    "SOURCE_DISCOVERY_FAILED",
                    DiagnosticSeverity.ERROR,
                    "Unable to discover Java source files: "
                            + e.getMessage(),
                    Optional.empty(),
                    Optional.empty()
            ));
        }

        if (!sourceFiles.isEmpty()) {
            diagnostics.add(new AnalysisDiagnostic(
                    "DECLARATION_EXTRACTION_PENDING",
                    DiagnosticSeverity.WARNING,
                    "Source files discovered but not yet parsed",
                    Optional.empty(),
                    Optional.empty()
            ));
        }

        return new ProjectModel(
                projectPath,
                sourceFiles,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                diagnostics
        );
    }
}