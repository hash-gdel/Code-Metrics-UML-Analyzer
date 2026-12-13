package org.codemetrics.desktop;

import org.codemetrics.model.*;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class SampleAnalysis {
    private SampleAnalysis() {
    }

    public static AnalysisResult create() {
        Path root = Path.of("sample-project");
        Path personPath = root.resolve("model/Person.java");
        Path studentPath = root.resolve("model/Student.java");
        Path servicePath = root.resolve("service/StudentService.java");

        FieldInfo name = new FieldInfo(
                "model.Person#name", "model.Person",
                "name", "java.lang.String",
                Set.of(Modifier.PRIVATE),
                new SourceLocation(personPath, 4, 5, 4, 25));

        MethodInfo getName = new MethodInfo(
                "model.Person#getName()", "model.Person",
                "getName", MemberKind.METHOD,
                Optional.of("java.lang.String"), List.of(),
                Set.of(Modifier.PUBLIC),
                new SourceLocation(personPath, 6, 5, 8, 6), 0);

        ClassInfo person = new ClassInfo(
                "model.Person", "model", TypeKind.CLASS,
                Set.of(Modifier.PUBLIC), Optional.empty(),
                List.of(), List.of(name), List.of(getName),
                new SourceLocation(personPath, 3, 1, 9, 2));

        FieldInfo grade = new FieldInfo(
                "model.Student#grade", "model.Student",
                "grade", "int", Set.of(Modifier.PRIVATE),
                new SourceLocation(studentPath, 4, 5, 4, 23));

        MethodInfo isPassing = new MethodInfo(
                "model.Student#isPassing()", "model.Student",
                "isPassing", MemberKind.METHOD,
                Optional.of("boolean"), List.of(),
                Set.of(Modifier.PUBLIC),
                new SourceLocation(studentPath, 6, 5, 8, 6), 0);

        ClassInfo student = new ClassInfo(
                "model.Student", "model", TypeKind.CLASS,
                Set.of(Modifier.PUBLIC), Optional.of("model.Person"),
                List.of(), List.of(grade), List.of(isPassing),
                new SourceLocation(studentPath, 3, 1, 9, 2));

        MethodInfo evaluate = new MethodInfo(
                "service.StudentService#evaluate(model.Student)",
                "service.StudentService", "evaluate",
                MemberKind.METHOD, Optional.of("boolean"),
                List.of(new ParameterInfo("student", "model.Student")),
                Set.of(Modifier.PUBLIC),
                new SourceLocation(servicePath, 6, 5, 10, 6), 1);

        ClassInfo service = new ClassInfo(
                "service.StudentService", "service", TypeKind.CLASS,
                Set.of(Modifier.PUBLIC), Optional.empty(),
                List.of(), List.of(), List.of(evaluate),
                new SourceLocation(servicePath, 5, 1, 11, 2));

        List<SourceFileInfo> files = List.of(
                new SourceFileInfo(personPath, "model",
                        Set.of(1, 3, 4, 6, 7, 8, 9)),
                new SourceFileInfo(studentPath, "model",
                        Set.of(1, 3, 4, 6, 7, 8, 9)),
                new SourceFileInfo(servicePath, "service",
                        Set.of(1, 3, 5, 6, 7, 8, 9, 10, 11)));

        TypeReference inheritance = new TypeReference(
                "model.Student", "Person",
                Optional.of("model.Person"),
                TypeReferenceKind.EXTENDS,
                new SourceLocation(studentPath, 3, 30, 3, 36));

        TypeReference reference = new TypeReference(
                "service.StudentService", "Student",
                Optional.of("model.Student"),
                TypeReferenceKind.PARAMETER_TYPE,
                new SourceLocation(servicePath, 6, 29, 6, 36));

        DependencyEdge dependency = new DependencyEdge(
                "service", "model", "PARAMETER_TYPE",
                new SourceLocation(servicePath, 6, 29, 6, 36));

        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "PREVIEW_MODE", DiagnosticSeverity.INFO,
                "Sample project loaded. Open a Java project folder to begin real analysis.",
                Optional.empty(), Optional.empty());

        ProjectModel project = new ProjectModel(
                root, files, List.of(person, student, service),
                List.of(inheritance, reference), List.of(),
                List.of(dependency), List.of(diagnostic));

        MetricsReport metrics = new MetricsReport(List.of(
                new MetricValue(MetricKind.LOC, "model.Person", 7, true),
                new MetricValue(MetricKind.CC, "model.Person#getName()", 1, true),
                new MetricValue(MetricKind.CBO, "model.Student", 1, true),
                new MetricValue(MetricKind.LCOM4, "model.Person", 1, true),
                new MetricValue(MetricKind.DIT, "model.Student", 1, true),
                new MetricValue(MetricKind.NOC, "model.Person", 1, true)));

        QualityReport quality = new QualityReport(
                List.of(), List.of(), List.of());

        return new AnalysisResult(project, metrics, quality);
    }
}
