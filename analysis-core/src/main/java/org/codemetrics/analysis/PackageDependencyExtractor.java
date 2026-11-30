package org.codemetrics.analysis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.TypeReference;

final class PackageDependencyExtractor {

    List<DependencyEdge> extract(
            List<ClassInfo> classes,
            List<TypeReference> references
    ) {
        Map<String, String> classPackages = new HashMap<>();

        for (ClassInfo classInfo : classes) {
            classPackages.put(
                    classInfo.getQualifiedName(),
                    classInfo.getPackageName()
            );
        }

        List<DependencyEdge> dependencies =
                new ArrayList<>();

        for (TypeReference reference : references) {
            if (reference.getResolvedTargetName().isEmpty()) {
                continue;
            }

            String sourcePackage = classPackages.get(
                    reference.getSourceClassName()
            );

            String targetPackage = classPackages.get(
                    reference.getResolvedTargetName().get()
            );

            if (sourcePackage == null
                    || targetPackage == null) {
                continue;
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
}