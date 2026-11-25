
package org.codemetrics.quality;

import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.SourceLocation;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TarjanSCCTest {

    // Helper to create edges using the shared model
    private DependencyEdge edge(String from, String to) {
        SourceLocation location =
                new SourceLocation(Path.of("Example.java"), 1, 1, 1, 2);

        return new DependencyEdge(from, to, "TEST", location);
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

    // Test 3: A <-> B (two-node cycle)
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
    // A is a singleton SCC, B and C form a cycle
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
    // B was isolated in the original test, but cannot
    // be represented by a dependency-edge list alone
    @Test
    void testSelfLoop() {
        List<DependencyEdge> edges = List.of(
                edge("A", "A")
        );

        TarjanSCC tarjan = new TarjanSCC();

        Set<Set<String>> expected = Set.of(
                Set.of("A")
        );

        assertEquals(
                expected,
                Set.copyOf(tarjan.findSCCs(edges))
        );

        assertEquals(
                List.of(Set.of("A")),
                tarjan.findCycles(edges)
        );
    }

    // Test 6: Two cycles
    // A <-> B, C <-> D
    // E was isolated in the original test
    @Test
    void testMultipleSCCs() {
        List<DependencyEdge> edges = List.of(
                edge("A", "B"),
                edge("B", "A"),
                edge("C", "D"),
                edge("D", "C")
        );

        TarjanSCC tarjan = new TarjanSCC();

        Set<Set<String>> expectedSCCs = Set.of(
                Set.of("A", "B"),
                Set.of("C", "D")
        );

        Set<Set<String>> expectedCycles = Set.of(
                Set.of("A", "B"),
                Set.of("C", "D")
        );

        assertEquals(
                expectedSCCs,
                Set.copyOf(tarjan.findSCCs(edges))
        );

        assertEquals(
                expectedCycles,
                Set.copyOf(tarjan.findCycles(edges))
        );
    }

    // Test 7: B appears only as a target package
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

    // Test 8: Same graph with different edge ordering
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

    // Test 9: A -> B -> C -> A (larger cycle)
    // D was isolated in the original test
    @Test
    void testLargerCycle() {
        List<DependencyEdge> edges = List.of(
                edge("A", "B"),
                edge("B", "C"),
                edge("C", "A")
        );

        TarjanSCC tarjan = new TarjanSCC();

        Set<Set<String>> expected = Set.of(
                Set.of("A", "B", "C")
        );

        assertEquals(
                expected,
                Set.copyOf(tarjan.findSCCs(edges))
        );

        assertEquals(
                List.of(Set.of("A", "B", "C")),
                tarjan.findCycles(edges)
        );
    }
}
