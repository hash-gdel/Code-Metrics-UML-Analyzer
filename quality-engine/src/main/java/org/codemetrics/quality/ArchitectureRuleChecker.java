
package org.codemetrics.quality;

import org.codemetrics.model.ArchitectureRule;
import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.model.QualityFinding;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class ArchitectureRuleChecker {

    public List<QualityFinding> check(
            List<ArchitectureRule> rules,
            List<DependencyEdge> dependencies) {

        Objects.requireNonNull(rules);
        Objects.requireNonNull(dependencies);

        List<QualityFinding> violations = new ArrayList<>();

        // Index dependencies by source and target package.
        Map<String, Map<String, List<DependencyEdge>>> dependencyIndex =
                new HashMap<>();

        for (DependencyEdge edge : dependencies) {
            Objects.requireNonNull(edge);

            dependencyIndex
                    .computeIfAbsent(
                            edge.getSourcePackage(),
                            k -> new HashMap<>()
                    )
                    .computeIfAbsent(
                            edge.getTargetPackage(),
                            k -> new ArrayList<>()
                    )
                    .add(edge);
        }

        // Look up matching dependencies for each rule.
        for (ArchitectureRule rule : rules) {
            Objects.requireNonNull(rule);

            List<DependencyEdge> matchingEdges =
                    dependencyIndex
                            .getOrDefault(
                                    rule.getSourcePackage(),
                                    Map.of()
                            )
                            .getOrDefault(
                                    rule.getTargetPackage(),
                                    List.of()
                            );

            // One finding per matching dependency edge.
            for (DependencyEdge edge : matchingEdges) {

                QualityFinding finding = new QualityFinding(
                        "FORBIDDEN_DEPENDENCY",
                        FindingSeverity.ERROR,
                        "Forbidden dependency: "
                                + edge.getSourcePackage()
                                + " -> "
                                + edge.getTargetPackage()
                                + " (" + edge.getReason() + ")",
                        Optional.of(edge.getSourcePackage()),
                        Optional.of(edge.getLocation())
                );

                violations.add(finding);
            }
        }

        return List.copyOf(violations);
    }
}
