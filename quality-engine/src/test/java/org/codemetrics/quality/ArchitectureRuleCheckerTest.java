
package org.codemetrics.quality;

import org.codemetrics.model.ArchitectureRule;
import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.model.QualityFinding;
import org.codemetrics.model.SourceLocation;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ArchitectureRuleCheckerTest {

    private final ArchitectureRuleParser parser =
            new ArchitectureRuleParser();

    private final ArchitectureRuleChecker checker =
            new ArchitectureRuleChecker();

    private DependencyEdge edge(String source, String target) {
        SourceLocation location = new SourceLocation(
                Path.of("Example.java"), 1, 1, 1, 2
        );

        return new DependencyEdge(
                source, target, "FIELD_TYPE", location
        );
    }

    private DependencyEdge edge(
            String source,
            String target,
            String reason,
            SourceLocation location) {

        return new DependencyEdge(
                source, target, reason, location
        );
    }

    // Test 1: A forbidden direct dependency exists.
    @Test
    void testForbiddenDirectDependency() {
        List<DependencyEdge> edges = List.of(
                edge("ui", "database")
        );

        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "# comment",
                "forbid ui -> database"
        ));

        List<QualityFinding> violations =
                checker.check(rules, edges);

        assertEquals(1, violations.size());

        assertEquals(
                "FORBIDDEN_DEPENDENCY",
                violations.get(0).getFindingId()
        );

        assertEquals(
                FindingSeverity.ERROR,
                violations.get(0).getSeverity()
        );

        assertTrue(
                violations.get(0).getMessage()
                        .contains("ui -> database")
        );

        assertTrue(
                violations.get(0).getLocation().isPresent()
        );
    }

    // Test 2: No forbidden dependency exists.
    @Test
    void testCleanGraph() {
        List<DependencyEdge> edges = List.of(
                edge("ui", "service")
        );

        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "forbid ui -> database"
        ));

        assertTrue(checker.check(rules, edges).isEmpty());
    }

    // Test 3: Only direct dependencies are checked.
    @Test
    void testOnlyDirectDependenciesAreChecked() {
        List<DependencyEdge> edges = List.of(
                edge("ui", "service"),
                edge("service", "database")
        );

        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "forbid ui -> database"
        ));

        assertTrue(checker.check(rules, edges).isEmpty());
    }

    // Test 4: Multiple forbidden dependencies.
    @Test
    void testMultipleViolations() {
        List<DependencyEdge> edges = List.of(
                edge("ui", "database"),
                edge("service", "ui")
        );

        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "forbid ui -> database",
                "forbid service -> ui"
        ));

        assertEquals(
                2,
                checker.check(rules, edges).size()
        );
    }

    // Test 5: Exact and case-sensitive package matching.
    @Test
    void testPackageMatchingIsExactAndCaseSensitive() {
        List<DependencyEdge> edges = List.of(
                edge("com.app.ui", "com.app.database")
        );

        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "forbid ui -> database",
                "forbid com.app.UI -> com.app.database"
        ));

        assertTrue(checker.check(rules, edges).isEmpty());
    }

    // Test 6: No rules means no violations.
    @Test
    void testNoRulesProducesNoViolations() {
        List<DependencyEdge> edges = List.of(
                edge("ui", "database")
        );

        assertTrue(
                checker.check(List.of(), edges).isEmpty()
        );
    }

    // Test 7: Verify the exact source evidence.
    @Test
    void testExactSourceEvidence() {
        SourceLocation location = new SourceLocation(
                Path.of("src/main/java/com/app/ui/Screen.java"),
                12, 5, 12, 28
        );

        DependencyEdge dependency = edge(
                "ui",
                "database",
                "FIELD_TYPE",
                location
        );

        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "forbid ui -> database"
        ));

        List<QualityFinding> violations = checker.check(
                rules, List.of(dependency)
        );

        assertEquals(1, violations.size());

        QualityFinding finding = violations.get(0);
        SourceLocation actual =
                finding.getLocation().orElseThrow();

        // Verify all source coordinates, not just presence.
        assertEquals(
                location.getFilePath(),
                actual.getFilePath()
        );
        assertEquals(
                location.getStartLine(),
                actual.getStartLine()
        );
        assertEquals(
                location.getStartColumn(),
                actual.getStartColumn()
        );
        assertEquals(
                location.getEndLine(),
                actual.getEndLine()
        );
        assertEquals(
                location.getEndColumn(),
                actual.getEndColumn()
        );

        assertEquals(
                "ui",
                finding.getElementId().orElseThrow()
        );

        assertTrue(
                finding.getMessage().contains("FIELD_TYPE")
        );
    }

    // Test 8: Dependency direction must be respected.
    @Test
    void testReverseDependencyDirection() {
        List<DependencyEdge> edges = List.of(
                edge("database", "ui")
        );

        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "forbid ui -> database"
        ));

        // database -> ui is not the same as ui -> database.
        assertTrue(
                checker.check(rules, edges).isEmpty()
        );
    }

    // Test 9: Multiple edges violating the same rule
    // must preserve their individual source locations.
    @Test
    void testMultipleEdgesSameRuleDifferentLocations() {
        SourceLocation location1 = new SourceLocation(
                Path.of("First.java"), 5, 3, 5, 20
        );

        SourceLocation location2 = new SourceLocation(
                Path.of("Second.java"), 18, 7, 18, 30
        );

        DependencyEdge first = edge(
                "ui", "database", "FIELD_TYPE", location1
        );

        DependencyEdge second = edge(
                "ui", "database", "METHOD_CALL", location2
        );

        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "forbid ui -> database"
        ));

        List<QualityFinding> violations = checker.check(
                rules,
                List.of(first, second)
        );

        assertEquals(2, violations.size());

        SourceLocation actual1 =
                violations.get(0).getLocation().orElseThrow();

        SourceLocation actual2 =
                violations.get(1).getLocation().orElseThrow();

        assertEquals(
                location1.getFilePath(),
                actual1.getFilePath()
        );
        assertEquals(
                location1.getStartLine(),
                actual1.getStartLine()
        );
        assertEquals(
                location1.getStartColumn(),
                actual1.getStartColumn()
        );
        assertEquals(
                location1.getEndLine(),
                actual1.getEndLine()
        );
        assertEquals(
                location1.getEndColumn(),
                actual1.getEndColumn()
        );

        assertEquals(
                location2.getFilePath(),
                actual2.getFilePath()
        );
        assertEquals(
                location2.getStartLine(),
                actual2.getStartLine()
        );
        assertEquals(
                location2.getStartColumn(),
                actual2.getStartColumn()
        );
        assertEquals(
                location2.getEndLine(),
                actual2.getEndLine()
        );
        assertEquals(
                location2.getEndColumn(),
                actual2.getEndColumn()
        );

        assertTrue(
                violations.get(0).getMessage()
                        .contains("FIELD_TYPE")
        );

        assertTrue(
                violations.get(1).getMessage()
                        .contains("METHOD_CALL")
        );
    }
}
