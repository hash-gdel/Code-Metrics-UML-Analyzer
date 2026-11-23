
package org.codemetrics.model;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

public final class ProjectModel {
    private final Path rootPath;
    private final List<SourceFileInfo> sourceFiles;
    private final List<ClassInfo> classes;
    private final List<TypeReference> typeReferences;
    private final List<MemberReference> memberReferences;
    private final List<DependencyEdge> dependencies;
    private final List<AnalysisDiagnostic> diagnostics;

    public ProjectModel(Path rootPath,
                        List<SourceFileInfo> sourceFiles,
                        List<ClassInfo> classes,
                        List<TypeReference> typeReferences,
                        List<MemberReference> memberReferences,
                        List<DependencyEdge> dependencies,
                        List<AnalysisDiagnostic> diagnostics) {
        this.rootPath = Objects.requireNonNull(rootPath);
        this.sourceFiles = List.copyOf(sourceFiles);
        this.classes = List.copyOf(classes);
        this.typeReferences = List.copyOf(typeReferences);
        this.memberReferences = List.copyOf(memberReferences);
        this.dependencies = List.copyOf(dependencies);
        this.diagnostics = List.copyOf(diagnostics);
    }

    public Path getRootPath() { return rootPath; }
    public List<SourceFileInfo> getSourceFiles() { return sourceFiles; }
    public List<ClassInfo> getClasses() { return classes; }
    public List<TypeReference> getTypeReferences() { return typeReferences; }
    public List<MemberReference> getMemberReferences() {
        return memberReferences;
    }
    public List<DependencyEdge> getDependencies() { return dependencies; }
    public List<AnalysisDiagnostic> getDiagnostics() { return diagnostics; }
}
