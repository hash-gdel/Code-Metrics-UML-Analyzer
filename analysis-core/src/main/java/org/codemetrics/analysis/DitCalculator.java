package org.codemetrics.analysis;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.TypeReference;

final class DitCalculator {

    static MetricValue calculate(
            String className,
            InheritanceHierarchy hierarchy
    ) {
        Set<String> visited = new HashSet<>();
        String current = className;
        int depth = 0;

        while (true) {

            if (!visited.add(current)) {
                return new MetricValue(
                        MetricKind.DIT, className, null, false
                );
            }

            ClassInfo currentClass = hierarchy.findClass(current);

            if (currentClass == null) {
                return new MetricValue(
                        MetricKind.DIT, className, depth, false
                );
            }

            List<TypeReference> parents =
                    hierarchy.parentsOf(current);

            if (parents.isEmpty()) {
                return new MetricValue(
                        MetricKind.DIT,
                        className,
                        depth,
                        currentClass.getSuperclassName().isEmpty()
                );
            }

            if (parents.size() != 1) {
                return new MetricValue(
                        MetricKind.DIT, className, null, false
                );
            }

            TypeReference parent = parents.get(0);

            if (parent.getResolvedTargetName().isEmpty()) {
                return new MetricValue(
                        MetricKind.DIT, className, depth, false
                );
            }

            current = parent.getResolvedTargetName().get();
            depth++;

            if (current.equals("java.lang.Object")) {
                return new MetricValue(
                        MetricKind.DIT, className, depth, true
                );
            }
        }
    }
}
