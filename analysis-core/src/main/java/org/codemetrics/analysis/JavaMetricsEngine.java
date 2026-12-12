package org.codemetrics.analysis;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import org.codemetrics.api.MetricsEngine;
import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.SourceFileInfo;
import org.codemetrics.model.SourceLocation;
import org.codemetrics.model.TypeKind;

public final class JavaMetricsEngine implements MetricsEngine {

    @Override
    public MetricsReport calculate(ProjectModel project) {

        List<MetricValue> values = new ArrayList<>();
        Map<Path, SourceFileInfo> files = new HashMap<>();

        InheritanceHierarchy hierarchy =
                new InheritanceHierarchy(
                        project.getClasses(),
                        project.getTypeReferences()
                );

        boolean hierarchyComplete =
                isStructureComplete(project, null);

        for (SourceFileInfo file : project.getSourceFiles()) {

            files.put(file.getPath(), file);

            values.add(new MetricValue(
                    MetricKind.LOC,
                    file.getPath().toString(),
                    LocCalculator.count(file),
                    isLocComplete(project, file.getPath())
            ));
        }

        for (ClassInfo classInfo : project.getClasses()) {

            String className = classInfo.getQualifiedName();
            Path filePath = classInfo.getLocation().getFilePath();

            addLoc(
                    values,
                    project,
                    files,
                    className,
                    classInfo.getLocation()
            );

            List<MetricValue> methodComplexities =
                    new ArrayList<>();

            for (MethodInfo method : classInfo.getMethods()) {

                addLoc(
                        values,
                        project,
                        files,
                        method.getId(),
                        method.getLocation()
                );

                MetricValue complexity =
                        calculateMethodComplexity(project, method);

                if (complexity != null) {
                    values.add(complexity);
                    methodComplexities.add(complexity);
                }
            }

            values.add(withCompleteness(
                    ClassComplexityCalculator.calculate(
                            className,
                            methodComplexities
                    ),
                    isMethodStructureComplete(project, filePath)
            ));

            values.add(withCompleteness(
                    CboCalculator.calculate(
                            className,
                            project.getTypeReferences()
                    ),
                    isStructureComplete(project, filePath)
            ));

            values.add(withCompleteness(
                    Lcom4Calculator.calculate(
                            classInfo,
                            project.getMemberReferences()
                    ),
                    isLcom4Complete(project, classInfo)
            ));

            if (supportsInheritanceMetrics(classInfo)) {

                values.add(withCompleteness(
                        DitCalculator.calculate(
                                className, hierarchy
                        ),
                        hierarchyComplete
                ));

                values.add(withCompleteness(
                        NocCalculator.calculate(
                                className, hierarchy
                        ),
                        hierarchyComplete
                ));
            }
        }

        return new MetricsReport(values);
    }

    private MetricValue calculateMethodComplexity(
            ProjectModel project,
            MethodInfo method
    ) {
        if (hasIncompleteMetric(project, method.getId())) {

            return new MetricValue(
                    MetricKind.CC,
                    method.getId(),
                    null,
                    false
            );
        }

        OptionalInt complexity =
                CyclomaticComplexityCalculator.calculate(method);

        if (complexity.isEmpty()) {
            return null;
        }

        return new MetricValue(
                MetricKind.CC,
                method.getId(),
                complexity.getAsInt(),
                isComplete(
                        project,
                        method.getLocation().getFilePath()
                )
        );
    }

    private boolean supportsInheritanceMetrics(
            ClassInfo classInfo
    ) {
        return classInfo.getKind() != TypeKind.INTERFACE
                && classInfo.getKind() != TypeKind.ANNOTATION;
    }

    private MetricValue withCompleteness(
            MetricValue metric,
            boolean complete
    ) {
        if (complete || !metric.isComplete()) {
            return metric;
        }

        return new MetricValue(
                metric.getKind(),
                metric.getElementId(),
                metric.getValue().isPresent()
                        ? metric.getValue().getAsInt()
                        : null,
                false
        );
    }

    private void addLoc(
            List<MetricValue> values,
            ProjectModel project,
            Map<Path, SourceFileInfo> files,
            String elementId,
            SourceLocation location
    ) {
        SourceFileInfo file =
                files.get(location.getFilePath());

        if (file == null) {

            values.add(new MetricValue(
                    MetricKind.LOC,
                    elementId,
                    null,
                    false
            ));

            return;
        }

        values.add(new MetricValue(
                MetricKind.LOC,
                elementId,
                LocCalculator.count(file, location),
                isLocComplete(project, file.getPath())
        ));
    }

    private boolean isLocComplete(
            ProjectModel project,
            Path filePath
    ) {
        return isComplete(project, filePath)
                && !hasIncompleteMetric(
                        project,
                        filePath.toString()
                );
    }

    private boolean hasIncompleteMetric(
            ProjectModel project,
            String elementId
    ) {
        return project.getDiagnostics().stream()
                .anyMatch(diagnostic ->
                        diagnostic.getCode()
                                .equals("INCOMPLETE_METRIC")
                        && diagnostic.getAffectedElementId()
                                .filter(elementId::equals)
                                .isPresent()
                );
    }

    private boolean isComplete(
            ProjectModel project,
            Path filePath
    ) {
        for (AnalysisDiagnostic diagnostic :
                project.getDiagnostics()) {

            if (diagnostic.getCode().equals("PARSE_ERROR")) {

                boolean affectsFile = diagnostic.getLocation()
                        .map(location ->
                                location.getFilePath()
                                        .equals(filePath)
                        )
                        .orElse(true);

                if (affectsFile) {
                    return false;
                }
            }

            if (diagnostic.getCode().equals("COMPILER_UNAVAILABLE")
                    || diagnostic.getCode()
                            .equals("SOURCE_DISCOVERY_FAILED")) {

                return false;
            }
        }

        return true;
    }

    private boolean isMethodStructureComplete(
            ProjectModel project,
            Path filePath
    ) {
        if (!isComplete(project, filePath)) {
            return false;
        }

        for (AnalysisDiagnostic diagnostic :
                project.getDiagnostics()) {

            if (diagnostic.getCode().equals("MISSING_SOURCE_POSITION")
                    || diagnostic.getCode().equals("UNSUPPORTED_CONSTRUCT")) {

                boolean affectsFile = diagnostic.getLocation()
                        .map(location ->
                                location.getFilePath().equals(filePath))
                        .orElse(true);

                if (affectsFile) {
                    return false;
                }
            }
        }

        return true;
    }

    private boolean isLcom4Complete(
            ProjectModel project,
            ClassInfo classInfo
    ) {
        Path filePath = classInfo.getLocation().getFilePath();

        if (!isMethodStructureComplete(project, filePath)) {
            return false;
        }

        for (MethodInfo method : classInfo.getMethods()) {
            if (hasIncompleteMetric(project, method.getId())) {
                return false;
            }
        }

        for (AnalysisDiagnostic diagnostic :
                project.getDiagnostics()) {

            if (diagnostic.getCode()
                    .equals("INCOMPLETE_ARCHITECTURE_CHECK")
                    && diagnostic.getSeverity()
                            == DiagnosticSeverity.ERROR) {
                return false;
            }

            if (diagnostic.getCode().equals("SEMANTIC_ERROR")
                    || diagnostic.getCode()
                            .equals("DUPLICATE_CLASS_IDENTIFIER")) {

                boolean affectsFile = diagnostic.getLocation()
                        .map(location -> location.getFilePath()
                                .equals(filePath))
                        .orElse(true);

                if (affectsFile) {
                    return false;
                }
            }
        }

        return true;
    }

    private boolean isStructureComplete(
            ProjectModel project,
            Path filePath
    ) {
        for (AnalysisDiagnostic diagnostic :
                project.getDiagnostics()) {

            switch (diagnostic.getCode()) {

                case "COMPILER_UNAVAILABLE",
                     "SOURCE_DISCOVERY_FAILED":
                    return false;

                case "INCOMPLETE_ARCHITECTURE_CHECK":

                    if (diagnostic.getSeverity()
                            == DiagnosticSeverity.ERROR) {
                        return false;
                    }

                    break;

                case "UNRESOLVED_TYPE":

                    if (diagnostic.getAffectedElementId()
                            .filter(id -> id.contains("$anonymous@"))
                            .isPresent()
                            && (filePath == null
                                || diagnostic.getLocation()
                                        .map(location ->
                                                location.getFilePath()
                                                        .equals(filePath))
                                        .orElse(true))) {
                        return false;
                    }

                    break;

                case "PARSE_ERROR",
                     "SEMANTIC_ERROR",
                     "MISSING_SOURCE_POSITION",
                     "UNSUPPORTED_CONSTRUCT",
                     "DUPLICATE_CLASS_IDENTIFIER":

                    if (filePath == null
                            || diagnostic.getLocation()
                                    .map(location ->
                                            location.getFilePath()
                                                    .equals(filePath))
                                    .orElse(true)) {

                        return false;
                    }

                    break;

                default:
                    break;
            }
        }

        return true;
    }
}
