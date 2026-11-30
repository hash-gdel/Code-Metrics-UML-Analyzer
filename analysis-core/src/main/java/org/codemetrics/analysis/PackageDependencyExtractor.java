package org.codemetrics.analysis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.TypeReference;

final class PackageDependencyExtractor {

    List<DependencyEdge> extract(
            List<ClassInfo> classes,
            List<TypeReference> references,
            Elements elements,
            List<AnalysisDiagnostic> diagnostics
    ) {
        Map<String, String> classPackages = new HashMap<>();

        for (ClassInfo classInfo : classes) {
            classPackages.put(
                    classInfo.getQualifiedName(),
                    classInfo.getPackageName()
            );
        }

        Map<String, Optional<String>> externalPackages =
                new HashMap<>();

        List<DependencyEdge> dependencies =
                new ArrayList<>();

        for (TypeReference reference : references) {
            if (reference.getResolvedTargetName().isEmpty()) {
                continue;
            }

            String sourcePackage = classPackages.get(
                    reference.getSourceClassName()
            );

            if (sourcePackage == null) {
                continue;
            }

            String targetName =
                    reference.getResolvedTargetName().get();

            String targetPackage =
                    classPackages.get(targetName);

            if (targetPackage == null) {
                Optional<String> externalPackage =
                        externalPackages.computeIfAbsent(
                                targetName,
                                name -> resolvePackage(
                                        name,
                                        elements
                                )
                        );

                if (externalPackage.isEmpty()) {
                    diagnostics.add(new AnalysisDiagnostic(
                            "INCOMPLETE_ARCHITECTURE_CHECK",
                            DiagnosticSeverity.WARNING,
                            "Unable to determine package of "
                                    + targetName,
                            Optional.of(reference.getLocation()),
                            Optional.of(
                                    reference.getSourceClassName()
                            )
                    ));

                    continue;
                }

                targetPackage = externalPackage.get();
            }

            if (sourcePackage.equals(targetPackage)) {
                continue;
            }

            dependencies.add(new DependencyEdge(
                    sourcePackage,
                    targetPackage,
                    reference.getKind().name(),
                    reference.getLocation()
            ));
        }

        return List.copyOf(dependencies);
    }

    private Optional<String> resolvePackage(
            String qualifiedName,
            Elements elements
    ) {
        TypeElement type =
                elements.getTypeElement(qualifiedName);

        if (type == null) {
            return Optional.empty();
        }

        return Optional.of(
                elements.getPackageOf(type)
                        .getQualifiedName()
                        .toString()
        );
    }
}