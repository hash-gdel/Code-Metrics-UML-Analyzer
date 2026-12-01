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
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricsReport;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.SourceFileInfo;
import org.codemetrics.model.SourceLocation;

public final class JavaMetricsEngine implements MetricsEngine {

    @Override
    public MetricsReport calculate(ProjectModel project) {
        List<MetricValue> values = new ArrayList<>();

        Map<Path, SourceFileInfo> files = new HashMap<>();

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

            addLoc(
                    values,
                    project,
                    files,
                    classInfo.getQualifiedName(),
                    classInfo.getLocation()
            );

            for (MethodInfo method : classInfo.getMethods()) {

                addLoc(
                        values,
                        project,
                        files,
                        method.getId(),
                        method.getLocation()
                );

                if (hasIncompleteMetric(project, method.getId())) {
                    values.add(new MetricValue(
                            MetricKind.CC,
                            method.getId(),
                            null,
                            false
                    ));

                    continue;
                }

                OptionalInt complexity =
                        CyclomaticComplexityCalculator
                                .calculate(method);

                if (complexity.isPresent()) {
                    values.add(new MetricValue(
                            MetricKind.CC,
                            method.getId(),
                            complexity.getAsInt(),
                            isComplete(
                                    project,
                                    method.getLocation()
                                            .getFilePath()
                            )
                    ));
                }
            }
        }

        return new MetricsReport(values);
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
        for (AnalysisDiagnostic diagnostic
                : project.getDiagnostics()) {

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
}