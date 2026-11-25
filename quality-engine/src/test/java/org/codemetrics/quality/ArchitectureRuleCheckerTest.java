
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
        SourceLocation location =
                new SourceLocation(Path.of("Example.java"), 1, 1, 1, 2);

        return new DependencyEdge(
                source, target, "FIELD_TYPE", location
        );
    }

    // Test 1: A forbidden direct dependency exists
    @Test
    void testForbiddenDirectDependency() {
        List<DependencyEdge> edges = List.of(
                edge("ui", "database")
        );

        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "# comment",
                "forbid ui -> database"
        ));

        List<QualityFinding> violations = checker.check(rules, edges);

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

        assertTrue(violations.get(0).getLocation().isPresent());
    }

    // Test 2: No forbidden dependency exists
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

    // Test 3: Only direct dependencies are forbidden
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

    // Test 4: Multiple forbidden dependencies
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

    // Test 5: Exact and case-sensitive package matching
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

    // Test 6: No rules means no violations
    @Test
    void testNoRulesProducesNoViolations() {
        List<DependencyEdge> edges = List.of(
                edge("ui", "database")
        );

        assertTrue(
                checker.check(List.of(), edges).isEmpty()
        );
    }
}
