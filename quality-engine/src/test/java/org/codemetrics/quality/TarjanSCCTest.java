
package org.codemetrics.quality;

import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.SourceLocation;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TarjanSCCTest {

    // Create test edges using the shared model.
    private DependencyEdge edge(String from, String to) {
        SourceLocation location =
                new SourceLocation(
                        Path.of("Example.java"), 1, 1, 1, 2
                );

        return new DependencyEdge(
                from, to, "TEST", location
        );
    }

    // Test 1: Empty graph
    @Test
    void testEmptyGraph() {
        List<DependencyEdge> edges = List.of();
        TarjanSCC tarjan = new TarjanSCC();

        assertEquals(List.of(), tarjan.findSCCs(edges));
        assertEquals(List.of(), tarjan.findCycles(edges));
    }

    // Test 2: A -> B -> C (no cycles)
    @Test
    void testAcyclicGraph() {
        List<DependencyEdge> edges = List.of(
                edge("A", "B"),
                edge("B", "C")
        );

        TarjanSCC tarjan = new TarjanSCC();

        Set<Set<String>> expected = Set.of(
                Set.of("A"),
                Set.of("B"),
                Set.of("C")
        );

        assertEquals(
                expected,
                Set.copyOf(tarjan.findSCCs(edges))
        );

        assertEquals(List.of(), tarjan.findCycles(edges));
    }

    // Test 3: A <-> B
    @Test
    void testTwoNodeCycle() {
        List<DependencyEdge> edges = List.of(
                edge("A", "B"),
                edge("B", "A")
        );

        TarjanSCC tarjan = new TarjanSCC();

        assertEquals(
                List.of(Set.of("A", "B")),
                tarjan.findSCCs(edges)
        );

        assertEquals(
                List.of(Set.of("A", "B")),
                tarjan.findCycles(edges)
        );
    }

    // Test 4: A -> B -> C -> B
    @Test
    void testCycleAndSingleton() {
        List<DependencyEdge> edges = List.of(
                edge("A", "B"),
                edge("B", "C"),
                edge("C", "B")
        );

        TarjanSCC tarjan = new TarjanSCC();

        Set<Set<String>> expected = Set.of(
                Set.of("A"),
                Set.of("B", "C")
        );

        assertEquals(
                expected,
                Set.copyOf(tarjan.findSCCs(edges))
        );

        assertEquals(
                List.of(Set.of("B", "C")),
                tarjan.findCycles(edges)
        );
    }

    // Test 5: A has a self-loop
    @Test
    void testSelfLoop() {
        List<DependencyEdge> edges = List.of(
                edge("A", "A")
        );

        TarjanSCC tarjan = new TarjanSCC();

        assertEquals(
                List.of(Set.of("A")),
                tarjan.findSCCs(edges)
        );

        assertEquals(
                List.of(Set.of("A")),
                tarjan.findCycles(edges)
        );
    }

    // Test 6: Two separate cycles
    @Test
    void testMultipleSCCs() {
        List<DependencyEdge> edges = List.of(
                edge("A", "B"),
                edge("B", "A"),
                edge("C", "D"),
                edge("D", "C")
        );

        TarjanSCC tarjan = new TarjanSCC();

        Set<Set<String>> expected = Set.of(
                Set.of("A", "B"),
                Set.of("C", "D")
        );

        assertEquals(
                expected,
                Set.copyOf(tarjan.findSCCs(edges))
        );

        assertEquals(
                expected,
                Set.copyOf(tarjan.findCycles(edges))
        );
    }

    // Test 7: B appears only as a target
    @Test
    void testNodeOnlyAsNeighbor() {
        List<DependencyEdge> edges = List.of(
                edge("A", "B")
        );

        TarjanSCC tarjan = new TarjanSCC();

        Set<Set<String>> expected = Set.of(
                Set.of("A"),
                Set.of("B")
        );

        assertEquals(
                expected,
                Set.copyOf(tarjan.findSCCs(edges))
        );

        assertEquals(
                List.of(),
                tarjan.findCycles(edges)
        );
    }

    // Test 8: Different edge order, same result
    @Test
    void testDeterministicResults() {
        List<DependencyEdge> edges1 = List.of(
                edge("A", "B"),
                edge("A", "C"),
                edge("B", "A"),
                edge("C", "D"),
                edge("D", "C")
        );

        List<DependencyEdge> edges2 = List.of(
                edge("D", "C"),
                edge("C", "D"),
                edge("B", "A"),
                edge("A", "C"),
                edge("A", "B")
        );

        TarjanSCC tarjan = new TarjanSCC();

        assertEquals(
                tarjan.findSCCs(edges1),
                tarjan.findSCCs(edges2)
        );

        assertEquals(
                tarjan.findCycles(edges1),
                tarjan.findCycles(edges2)
        );
    }

    // Test 9: A -> B -> C -> A
    @Test
    void testLargerCycle() {
        List<DependencyEdge> edges = List.of(
                edge("A", "B"),
                edge("B", "C"),
                edge("C", "A")
        );

        TarjanSCC tarjan = new TarjanSCC();

        assertEquals(
                List.of(Set.of("A", "B", "C")),
                tarjan.findSCCs(edges)
        );

        assertEquals(
                List.of(Set.of("A", "B", "C")),
                tarjan.findCycles(edges)
        );
    }

    // Test 10: Duplicate dependency edges
    @Test
    void testDuplicateEdges() {
        List<DependencyEdge> edges = List.of(
                edge("A", "B"),
                edge("A", "B"),
                edge("B", "A"),
                edge("B", "A"),
                edge("C", "D")
        );

        TarjanSCC tarjan = new TarjanSCC();

        assertEquals(
                List.of(
                        Set.of("A", "B"),
                        Set.of("C"),
                        Set.of("D")
                ),
                tarjan.findSCCs(edges)
        );

        assertEquals(
                List.of(Set.of("A", "B")),
                tarjan.findCycles(edges)
        );
    }

    // Test 11: Isolated packages are SCCs,
    // but are not reported as cycles.
    @Test
    void testIsolatedPackages() {
        List<DependencyEdge> edges = List.of(
                edge("A", "B"),
                edge("B", "A")
        );

        Set<String> packages =
                Set.of("A", "B", "C", "D");

        TarjanSCC tarjan = new TarjanSCC();

        assertEquals(
                List.of(
                        Set.of("A", "B"),
                        Set.of("C"),
                        Set.of("D")
                ),
                tarjan.findSCCs(packages, edges)
        );

        assertEquals(
                List.of(Set.of("A", "B")),
                tarjan.findCycles(packages, edges)
        );

        // A graph containing only an isolated package.
        assertEquals(
                List.of(Set.of("C")),
                tarjan.findSCCs(
                        Set.of("C"),
                        List.of()
                )
        );

        assertEquals(
                List.of(),
                tarjan.findCycles(
                        Set.of("C"),
                        List.of()
                )
        );
    }

    // Test 12: Reuse the same object with different graphs.
    @Test
    void testReuseWithDifferentGraphs() {
        TarjanSCC tarjan = new TarjanSCC();

        List<DependencyEdge> graph1 = List.of(
                edge("A", "B"),
                edge("B", "A")
        );

        List<DependencyEdge> graph2 = List.of(
                edge("X", "Y")
        );

        assertEquals(
                List.of(Set.of("A", "B")),
                tarjan.findCycles(graph1)
        );

        assertEquals(
                List.of(
                        Set.of("X"),
                        Set.of("Y")
                ),
                tarjan.findSCCs(graph2)
        );

        assertEquals(
                List.of(),
                tarjan.findCycles(graph2)
        );

        // Previous vertices must be cleared.
        assertEquals(
                List.of(Set.of("Z")),
                tarjan.findSCCs(
                        Set.of("Z"),
                        List.of()
                )
        );

        // Previous self-loops must also be cleared.
        assertEquals(
                List.of(Set.of("Q")),
                tarjan.findCycles(
                        List.of(edge("Q", "Q"))
                )
        );

        assertEquals(
                List.of(),
                tarjan.findCycles(
                        List.of(edge("Q", "R"))
                )
        );
    }
}
