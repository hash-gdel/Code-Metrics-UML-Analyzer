package org.codemetrics.analysis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;

final class InheritanceHierarchy {

    private final Map<String, ClassInfo> classes =
            new HashMap<>();

    private final Map<String, List<TypeReference>> parents =
            new HashMap<>();

    private final Map<String, Set<String>> children =
            new HashMap<>();

    private boolean complete = true;

    InheritanceHierarchy(
            List<ClassInfo> classInfos,
            List<TypeReference> references
    ) {
        for (ClassInfo classInfo : classInfos) {
            classes.put(classInfo.getQualifiedName(), classInfo);
        }

        for (TypeReference reference : references) {

            if (reference.getKind() != TypeReferenceKind.EXTENDS) {
                continue;
            }

            String source = reference.getSourceClassName();

            if (!classes.containsKey(source)) {
                continue;
            }

            parents.computeIfAbsent(
                    source,
                    name -> new ArrayList<>()
            ).add(reference);

            if (reference.getResolvedTargetName().isEmpty()) {
                complete = false;
                continue;
            }

            String target =
                    reference.getResolvedTargetName().get();

            if (source.equals(target)) {
                complete = false;
                continue;
            }

            if (classes.containsKey(target)) {
                children.computeIfAbsent(
                        target,
                        name -> new HashSet<>()
                ).add(source);
            }
        }

        for (ClassInfo classInfo : classInfos) {

            if (classInfo.getSuperclassName().isPresent()
                    && parentsOf(classInfo.getQualifiedName())
                            .isEmpty()) {
                complete = false;
            }
        }
    }

    ClassInfo findClass(String className) {
        return classes.get(className);
    }

    List<TypeReference> parentsOf(String className) {
        return List.copyOf(
                parents.getOrDefault(className, List.of())
        );
    }

    Set<String> childrenOf(String className) {
        return Set.copyOf(
                children.getOrDefault(className, Set.of())
        );
    }

    boolean isComplete() {
        return complete;
    }
}
