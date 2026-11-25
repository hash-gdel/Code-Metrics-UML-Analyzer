
package org.codemetrics.quality;

import org.codemetrics.model.ArchitectureRule;
import org.codemetrics.model.DependencyEdge;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.model.QualityFinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class ArchitectureRuleChecker {

    public List<QualityFinding> check(
            List<ArchitectureRule> rules,
            List<DependencyEdge> dependencies) {

        Objects.requireNonNull(rules);
        Objects.requireNonNull(dependencies);

        List<QualityFinding> violations = new ArrayList<>();

        for (ArchitectureRule rule : rules) {
            for (DependencyEdge edge : dependencies) {

                boolean matches =
                        rule.getSourcePackage().equals(edge.getSourcePackage())
                                && rule.getTargetPackage().equals(edge.getTargetPackage());

                if (matches) {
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
        }

        return List.copyOf(violations);
    }
}
