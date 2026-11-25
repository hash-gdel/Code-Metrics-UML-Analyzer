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

    public List<Set<String>> findSCCs(List<DependencyEdge> edges) {
        Objects.requireNonNull(edges);

        // Reset state for each execution
        graph.clear();
        indices.clear();
        lowLinks.clear();
        stack.clear();
        onStack.clear();
        components.clear();
        index = 0;

        // Build the directed package graph
        for (DependencyEdge edge : edges) {
            String source = edge.getSourcePackage();
            String target = edge.getTargetPackage();

            graph.computeIfAbsent(source, k -> new TreeSet<>())
                    .add(target);
            graph.computeIfAbsent(target, k -> new TreeSet<>());
        }

        // Visit every package
        for (String vertex : graph.keySet()) {
            if (!indices.containsKey(vertex)) {
                strongConnect(vertex);
            }
        }

        // Return deterministic, independent results
        List<Set<String>> result = new ArrayList<>(components);
        result.sort(Comparator.comparing(component -> component.iterator().next()));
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

            components.add(Collections.unmodifiableSet(component));
        }
    }

    public List<Set<String>> findCycles(List<DependencyEdge> edges) {
        List<Set<String>> allComponents = findSCCs(edges);
        List<Set<String>> cycles = new ArrayList<>();

        for (Set<String> component : allComponents) {
            if (component.size() > 1) {
                cycles.add(component);
            } else {
                String node = component.iterator().next();

                boolean selfLoop = edges.stream().anyMatch(edge ->
                        edge.getSourcePackage().equals(node)
                                && edge.getTargetPackage().equals(node)
                );

                if (selfLoop) {
                    cycles.add(component);
                }
            }
        }

        return List.copyOf(cycles);
    }
}
