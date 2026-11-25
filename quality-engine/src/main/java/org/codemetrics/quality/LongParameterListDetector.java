
package org.codemetrics.quality;

import org.codemetrics.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class LongParameterListDetector {

    public QualityReport detect(
            ProjectModel project,
            int maxParameters,
            FindingSeverity severity) {

        Objects.requireNonNull(project);
        Objects.requireNonNull(severity);

        if (maxParameters < 0) {
            throw new IllegalArgumentException(
                    "Parameter threshold cannot be negative"
            );
        }

        List<QualityFinding> findings = new ArrayList<>();

        for (ClassInfo classInfo : project.getClasses()) {
            for (MethodInfo method : classInfo.getMethods()) {

                int actual = method.getParameters().size();

                if (actual > maxParameters) {
                    findings.add(new QualityFinding(
                            "LONG_PARAMETER_LIST",
                            severity,
                            "Long parameter list: " + method.getId()
                                    + " (parameters: " + actual
                                    + ", threshold: "
                                    + maxParameters + ")",
                            Optional.of(method.getId()),
                            Optional.of(method.getLocation())
                    ));
                }
            }
        }

        return new QualityReport(
                findings,
                List.of(),
                List.of()
        );
    }
}
