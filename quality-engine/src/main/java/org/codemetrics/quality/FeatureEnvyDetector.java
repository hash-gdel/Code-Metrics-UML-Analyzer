package org.codemetrics.quality;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.model.MemberKind;
import org.codemetrics.model.MemberReference;
import org.codemetrics.model.MemberReferenceKind;
import org.codemetrics.model.MemberReferenceOrigin;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.QualityFinding;
import org.codemetrics.model.QualityReport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class FeatureEnvyDetector {

    public QualityReport detect(
            ProjectModel project,
            int maxForeignAccesses,
            FindingSeverity severity) {

        validateArguments(project, maxForeignAccesses, severity);

        Map<String, List<MemberReference>> referencesByMethod =
                indexReferences(project);

        ReferenceCompleteness completeness =
                assessCompleteness(project.getDiagnostics());

        List<QualityFinding> findings = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        for (ClassInfo classInfo : project.getClasses()) {
            for (MethodInfo method : classInfo.getMethods()) {

                if (!isEligibleMethod(method)) {
                    continue;
                }

                AccessCounts counts = countAccesses(
                        method,
                        referencesByMethod.getOrDefault(
                                method.getId(), List.of()
                        )
                );

                if (completeness.isIncomplete(method)
                        || counts.incomplete()) {

                    diagnostics.add(createDiagnostic(method));

                } else if (counts.exceeds(maxForeignAccesses)) {

                    findings.add(createFinding(
                            method,
                            counts,
                            maxForeignAccesses,
                            severity
                    ));
                }
            }
        }

        return new QualityReport(
                findings,
                List.of(),
                diagnostics
        );
    }

    private void validateArguments(
            ProjectModel project,
            int threshold,
            FindingSeverity severity) {

        Objects.requireNonNull(project);
        Objects.requireNonNull(severity);

        if (threshold < 0) {
            throw new IllegalArgumentException(
                    "Feature Envy threshold cannot be negative"
            );
        }
    }

    private boolean isEligibleMethod(MethodInfo method) {

        return method.getKind() == MemberKind.METHOD
                && !method.getModifiers().contains(Modifier.ABSTRACT)
                && !method.getModifiers().contains(Modifier.NATIVE);
    }

    private ReferenceCompleteness assessCompleteness(
            List<AnalysisDiagnostic> diagnostics) {

        Set<String> incompleteElements = new HashSet<>();
        boolean projectIncomplete = false;

        for (AnalysisDiagnostic diagnostic : diagnostics) {

            if (isReferenceDiagnostic(diagnostic)) {

                Optional<String> affectedElement =
                        diagnostic.getAffectedElementId();

                if (affectedElement.isPresent()) {
                    incompleteElements.add(affectedElement.get());
                } else {
                    projectIncomplete = true;
                }
            }

            if (affectsEntireProject(diagnostic)) {
                projectIncomplete = true;
            }
        }

        return new ReferenceCompleteness(
                projectIncomplete,
                incompleteElements
        );
    }

    private boolean isReferenceDiagnostic(
            AnalysisDiagnostic diagnostic) {

        return diagnostic.getCode().equals("UNRESOLVED_MEMBER")
                || diagnostic.getCode().equals("MISSING_SOURCE_POSITION");
    }

    private boolean affectsEntireProject(
            AnalysisDiagnostic diagnostic) {

        return diagnostic.getSeverity() == DiagnosticSeverity.ERROR
                || diagnostic.getCode().equals("UNSUPPORTED_CONSTRUCT")
                || diagnostic.getCode().equals("DUPLICATE_CLASS_IDENTIFIER");
    }

    private AccessCounts countAccesses(
            MethodInfo method,
            List<MemberReference> references) {

        int localAccesses = 0;
        int foreignAccesses = 0;
        boolean incomplete = false;

        for (MemberReference reference : references) {

            if (reference.getTargetMemberId().isEmpty()
                    || reference.getTargetOwnerClassName().isEmpty()) {

                incomplete = true;
                continue;
            }

            String owner =
                    reference.getTargetOwnerClassName().orElseThrow();

            if (owner.equals(method.getDeclaringClassName())) {
                localAccesses++;
            } else {
                foreignAccesses++;
            }
        }

        return new AccessCounts(
                localAccesses,
                foreignAccesses,
                incomplete
        );
    }

    private Map<String, List<MemberReference>> indexReferences(
            ProjectModel project) {

        Map<String, List<MemberReference>> index = new HashMap<>();

        for (MemberReference reference : project.getMemberReferences()) {

            if (reference.getOrigin() != MemberReferenceOrigin.METHOD) {
                continue;
            }

            if (reference.getKind() != MemberReferenceKind.METHOD_CALL
                    && reference.getKind() != MemberReferenceKind.FIELD_ACCESS) {
                continue;
            }

            index.computeIfAbsent(
                    reference.getSourceElementId(),
                    id -> new ArrayList<>()
            ).add(reference);
        }

        return index;
    }

    private AnalysisDiagnostic createDiagnostic(MethodInfo method) {

        return new AnalysisDiagnostic(
                "INCOMPLETE_REFERENCE_ANALYSIS",
                DiagnosticSeverity.ERROR,
                "Cannot reliably evaluate Feature Envy for "
                        + method.getId(),
                Optional.of(method.getLocation()),
                Optional.of(method.getId())
        );
    }

    private QualityFinding createFinding(
            MethodInfo method,
            AccessCounts counts,
            int threshold,
            FindingSeverity severity) {

        return new QualityFinding(
                "FEATURE_ENVY",
                severity,
                "Feature Envy: " + method.getId()
                        + " (local accesses: " + counts.local()
                        + ", foreign accesses: " + counts.foreign()
                        + ", threshold: " + threshold + ")",
                Optional.of(method.getId()),
                Optional.of(method.getLocation())
        );
    }

    private record AccessCounts(
            int local,
            int foreign,
            boolean incomplete) {

        private boolean exceeds(int threshold) {
            return foreign > local && foreign > threshold;
        }
    }

    private record ReferenceCompleteness(
            boolean projectIncomplete,
            Set<String> incompleteElements) {

        private ReferenceCompleteness {
            incompleteElements = Set.copyOf(incompleteElements);
        }

        private boolean isIncomplete(MethodInfo method) {

            return projectIncomplete
                    || incompleteElements.contains(method.getId())
                    || incompleteElements.contains(
                    method.getDeclaringClassName()
            );
        }
    }
}