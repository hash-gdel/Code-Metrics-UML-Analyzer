package org.codemetrics.analysis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;

final class InheritanceHierarchy {

    private final Map<String, ClassInfo> classes = new HashMap<>();

    private final Map<String, List<TypeReference>> parents =
            new HashMap<>();

    InheritanceHierarchy(
            List<ClassInfo> classInfos,
            List<TypeReference> references
    ) {
        for (ClassInfo classInfo : classInfos) {
            classes.put(classInfo.getQualifiedName(), classInfo);
        }

        for (TypeReference reference : references) {
            if (reference.getKind() == TypeReferenceKind.EXTENDS) {
                parents.computeIfAbsent(
                        reference.getSourceClassName(),
                        name -> new ArrayList<>()
                ).add(reference);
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
}
