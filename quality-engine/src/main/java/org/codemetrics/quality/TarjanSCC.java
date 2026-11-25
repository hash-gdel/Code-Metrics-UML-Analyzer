
package org.codemetrics.quality;

import org.codemetrics.model.DependencyEdge;

import java.util.*;

public class TarjanSCC {

    private final Map<String, Set<String>> graph = new TreeMap<>();
    private final Map<String, Integer> indices = new HashMap<>();
    private final Map<String, Integer> lowLinks = new HashMap<>();
    private final Deque<String> stack = new ArrayDeque<>();
    private final Set<String> onStack = new HashSet<>();
    private final List<Set<String>> components = new ArrayList<>();

    private int index;

    // Original API: uses vertices found in the edges.
    public List<Set<String>> findSCCs(List<DependencyEdge> edges) {
        return findSCCs(Set.of(), edges);
    }

    // Complete API: also supports isolated vertices.
    public List<Set<String>> findSCCs(
            Set<String> packages,
            List<DependencyEdge> edges) {

        Objects.requireNonNull(packages);
        Objects.requireNonNull(edges);

        // Reset all state for each execution.
        graph.clear();
        indices.clear();
        lowLinks.clear();
        stack.clear();
        onStack.clear();
        components.clear();
        index = 0;

        // Include all known packages, even isolated ones.
        for (String name : packages) {
            graph.put(
                    Objects.requireNonNull(name),
                    new TreeSet<>()
            );
        }

        // Build the directed dependency graph.
        for (DependencyEdge edge : edges) {
            Objects.requireNonNull(edge);

            String source = edge.getSourcePackage();
            String target = edge.getTargetPackage();

            graph.computeIfAbsent(
                    source, k -> new TreeSet<>()
            ).add(target);

            graph.computeIfAbsent(
                    target, k -> new TreeSet<>()
            );
        }

        // Run Tarjan on every vertex.
        for (String vertex : graph.keySet()) {
            if (!indices.containsKey(vertex)) {
                strongConnect(vertex);
            }
        }

        // Return SCCs in a deterministic order.
        List<Set<String>> result = new ArrayList<>(components);

        result.sort(Comparator.comparing(
                component -> component.iterator().next()
        ));

        return List.copyOf(result);
    }

    private void strongConnect(String vertex) {

        indices.put(vertex, index);
        lowLinks.put(vertex, index);
        index++;

        stack.push(vertex);
        onStack.add(vertex);

        for (String neighbor : graph.get(vertex)) {

            if (!indices.containsKey(neighbor)) {

                strongConnect(neighbor);

                lowLinks.put(vertex, Math.min(
                        lowLinks.get(vertex),
                        lowLinks.get(neighbor)
                ));

            } else if (onStack.contains(neighbor)) {

                lowLinks.put(vertex, Math.min(
                        lowLinks.get(vertex),
                        indices.get(neighbor)
                ));
            }
        }

        if (lowLinks.get(vertex).equals(indices.get(vertex))) {

            Set<String> component = new TreeSet<>();
            String current;

            do {
                current = stack.pop();
                onStack.remove(current);
                component.add(current);

            } while (!current.equals(vertex));

            components.add(
                    Collections.unmodifiableSet(component)
            );
        }
    }

    // Original API: detects cycles from dependency edges.
    public List<Set<String>> findCycles(
            List<DependencyEdge> edges) {

        return findCycles(Set.of(), edges);
    }

    // Complete API: accepts all packages.
    public List<Set<String>> findCycles(
            Set<String> packages,
            List<DependencyEdge> edges) {

        List<Set<String>> allComponents =
                findSCCs(packages, edges);

        List<Set<String>> cycles = new ArrayList<>();

        for (Set<String> component : allComponents) {

            // Every SCC with multiple vertices is cyclic.
            if (component.size() > 1) {
                cycles.add(component);

            } else {
                String node = component.iterator().next();

                // Optimized: check the adjacency graph directly.
                boolean selfLoop =
                        graph.get(node).contains(node);

                if (selfLoop) {
                    cycles.add(component);
                }
            }
        }

        return List.copyOf(cycles);
    }
}
