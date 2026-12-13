package org.codemetrics.analysis;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.FieldInfo;
import org.codemetrics.model.MemberKind;
import org.codemetrics.model.MemberReference;
import org.codemetrics.model.MemberReferenceKind;
import org.codemetrics.model.MemberReferenceOrigin;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.MetricKind;
import org.codemetrics.model.MetricValue;
import org.codemetrics.model.Modifier;

final class Lcom4Calculator {

    static MetricValue calculate(
            ClassInfo classInfo,
            List<MemberReference> references
    ) {
        Map<String, Set<String>> graph = new HashMap<>();
        Set<String> instanceFields = new HashSet<>();

        for (MethodInfo method : classInfo.getMethods()) {
            if (isEligible(method)) {
                graph.put(method.getId(), new HashSet<>());
            }
        }

        for (FieldInfo field : classInfo.getFields()) {
            if (!field.getModifiers().contains(Modifier.STATIC)) {
                instanceFields.add(field.getId());
            }
        }

        Map<String, String> firstAccessor = new HashMap<>();
        boolean complete = true;

        for (MemberReference reference : references) {

            if (reference.getKind() != MemberReferenceKind.METHOD_CALL
                    && reference.getKind() != MemberReferenceKind.FIELD_ACCESS) {
                continue;
            }

            String source = reference.getSourceElementId();

            if (!reference.getSourceClassName()
                    .equals(classInfo.getQualifiedName())
                    || reference.getOrigin()
                            != MemberReferenceOrigin.METHOD
                    || !graph.containsKey(source)) {
                continue;
            }

            if (reference.getTargetOwnerClassName().isPresent()
                    && !reference.getTargetOwnerClassName().get()
                            .equals(classInfo.getQualifiedName())) {
                continue;
            }

            if (reference.getTargetMemberId().isEmpty()
                    || reference.getTargetOwnerClassName().isEmpty()) {
                complete = false;
                continue;
            }

            String target = reference.getTargetMemberId().get();

            if (reference.getKind()
                    == MemberReferenceKind.METHOD_CALL) {

                if (graph.containsKey(target)) {
                    connect(graph, source, target);
                }

            } else if (reference.getKind()
                    == MemberReferenceKind.FIELD_ACCESS
                    && instanceFields.contains(target)) {

                String first = firstAccessor.putIfAbsent(
                        target, source
                );

                if (first != null) {
                    connect(graph, first, source);
                }
            }
        }

        return new MetricValue(
                MetricKind.LCOM4,
                classInfo.getQualifiedName(),
                countComponents(graph),
                complete
        );
    }

    private static boolean isEligible(MethodInfo method) {

        return method.getKind() == MemberKind.METHOD
                && !method.getModifiers().contains(Modifier.STATIC)
                && !method.getModifiers().contains(Modifier.ABSTRACT)
                && !method.getModifiers().contains(Modifier.NATIVE);
    }

    private static void connect(
            Map<String, Set<String>> graph,
            String first,
            String second
    ) {
        if (!first.equals(second)) {
            graph.get(first).add(second);
            graph.get(second).add(first);
        }
    }

    private static int countComponents(
            Map<String, Set<String>> graph
    ) {
        Set<String> visited = new HashSet<>();
        Deque<String> stack = new ArrayDeque<>();
        int components = 0;

        for (String method : graph.keySet()) {

            if (!visited.add(method)) {
                continue;
            }

            components++;
            stack.push(method);

            while (!stack.isEmpty()) {
                String current = stack.pop();

                for (String neighbor : graph.get(current)) {
                    if (visited.add(neighbor)) {
                        stack.push(neighbor);
                    }
                }
            }
        }

        return components;
    }
}
